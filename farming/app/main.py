import os, datetime as dt
import jwt
import httpx
from fastapi import FastAPI, Depends, HTTPException, BackgroundTasks
from fastapi.security import HTTPBearer, HTTPAuthorizationCredentials
from fastapi.responses import JSONResponse
from fastapi.exceptions import RequestValidationError
from pydantic import BaseModel, Field
from sqlalchemy import (create_engine, Column, Integer, String, DateTime,
                        Boolean, UniqueConstraint, event, func)
from sqlalchemy.orm import declarative_base, sessionmaker, Session

SECRET = os.environ["JWT_SECRET"]
INTERNAL_KEY = os.getenv("INTERNAL_KEY", "")
NOTIFICATIONS_URL = os.getenv("NOTIFICATIONS_URL", "http://notifications:8000")
CONTENT_URL = os.getenv("CONTENT_URL", "http://content:8000")

CROPS = {
    "wheat": {"seconds": 30, "yield": 10, "cost": 10},
    "potato": {"seconds": 45, "yield": 12, "cost": 15},
    "tomato": {"seconds": 60, "yield": 15, "cost": 25},
    "corn": {"seconds": 90, "yield": 20, "cost": 40},
}
START_COINS = 50
MAX_ACTIVE_PLOTS = 6
STEAL_PER_THIEF = 2
STEAL_CAP_PERCENT = 40

engine = create_engine(os.getenv("DATABASE_URL", "sqlite:////data/farming.db"),
                       connect_args={"check_same_thread": False})


@event.listens_for(engine, "connect")
def use_wal(conn, _):
    conn.execute("PRAGMA journal_mode=WAL")
    conn.execute("PRAGMA busy_timeout=5000")


SessionLocal = sessionmaker(bind=engine)
Base = declarative_base()
utcnow = dt.datetime.utcnow


class Plot(Base):
    __tablename__ = "plots"
    id = Column(Integer, primary_key=True)
    user_id = Column(Integer, nullable=False, index=True)
    username = Column(String, nullable=False)
    crop = Column(String, nullable=False)
    planted_at = Column(DateTime, default=utcnow)
    ready_at = Column(DateTime, nullable=False)
    yield_amount = Column(Integer, nullable=False)
    harvested = Column(Boolean, default=False, index=True)


class Steal(Base):
    __tablename__ = "steals"
    id = Column(Integer, primary_key=True)
    plot_id = Column(Integer, index=True, nullable=False)
    thief_id = Column(Integer, nullable=False)
    amount = Column(Integer, nullable=False)
    __table_args__ = (UniqueConstraint("plot_id", "thief_id"),)


class Inventory(Base):
    __tablename__ = "inventory"
    id = Column(Integer, primary_key=True)
    user_id = Column(Integer, index=True, nullable=False)
    crop = Column(String, nullable=False)
    quantity = Column(Integer, default=0)
    __table_args__ = (UniqueConstraint("user_id", "crop"),)


class FarmEvent(Base):
    __tablename__ = "farm_events"
    id = Column(Integer, primary_key=True)
    type = Column(String, nullable=False, index=True)
    user_id = Column(Integer, nullable=False, index=True)
    username = Column(String, nullable=False)
    crop = Column(String, nullable=False)
    quantity = Column(Integer, nullable=False)
    target_user_id = Column(Integer, nullable=True)
    target_username = Column(String, nullable=True)
    created_at = Column(DateTime, default=utcnow, index=True)


class Trade(Base):
    __tablename__ = "trades"
    id = Column(Integer, primary_key=True)
    seller_id = Column(Integer, nullable=False, index=True)
    seller_username = Column(String, nullable=False)
    offer_crop = Column(String, nullable=False)
    offer_qty = Column(Integer, nullable=False)
    want_crop = Column(String, nullable=False)
    want_qty = Column(Integer, nullable=False)
    status = Column(String, default="open", index=True)
    buyer_id = Column(Integer, nullable=True)
    created_at = Column(DateTime, default=utcnow, index=True)


class Wallet(Base):
    __tablename__ = "wallets"
    id = Column(Integer, primary_key=True)
    user_id = Column(Integer, unique=True, nullable=False, index=True)
    coins = Column(Integer, default=0)


class PostPayout(Base):
    __tablename__ = "post_payouts"
    id = Column(Integer, primary_key=True)
    post_id = Column(Integer, unique=True, nullable=False, index=True)
    user_id = Column(Integer, nullable=False, index=True)
    claimed = Column(Integer, default=0)


Base.metadata.create_all(engine)
app = FastAPI(title="Farming service")


@app.exception_handler(HTTPException)
async def http_error(_, exc):
    return JSONResponse({"error": exc.detail}, status_code=exc.status_code)


@app.exception_handler(RequestValidationError)
async def validation_error(_, exc):
    return JSONResponse({"error": "Invalid input"}, status_code=400)


def get_db():
    db = SessionLocal()
    try:
        yield db
    finally:
        db.close()


bearer = HTTPBearer(auto_error=False)


def current_user(creds: HTTPAuthorizationCredentials | None = Depends(bearer)) -> dict:
    if creds is None:
        raise HTTPException(401, "Login required")
    try:
        d = jwt.decode(creds.credentials, SECRET, algorithms=["HS256"])
    except jwt.PyJWTError:
        raise HTTPException(401, "Invalid or expired token")
    return {"id": int(d["sub"]), "username": d["username"]}


def notify(user_id: int, type_: str, text: str, from_id: int):
    try:
        httpx.post(f"{NOTIFICATIONS_URL}/internal/notifications",
                   json={"userId": user_id, "type": type_, "text": text,
                         "fromUserId": from_id},
                   headers={"X-Internal-Key": INTERNAL_KEY}, timeout=2.0)
    except httpx.HTTPError:
        pass


def get_wallet(db, user_id: int) -> Wallet:
    w = db.query(Wallet).filter_by(user_id=user_id).first()
    if not w:
        w = Wallet(user_id=user_id, coins=START_COINS)
        db.add(w)
        db.flush()
    return w


def sync_post_coins(db, me: dict) -> int:
    """Pay the user for score gained by their posts since the last payout."""
    user_id = me["id"]
    try:
        r = httpx.get(f"{CONTENT_URL}/posts",
                      params={"authorId": user_id, "limit": 50}, timeout=3.0)
        r.raise_for_status()
        posts = r.json()
    except (httpx.HTTPError, ValueError):
        return 0
    wallet = get_wallet(db, user_id)
    earned = 0
    for p in posts:
        score = int(p.get("score", 0))
        row = db.query(PostPayout).filter_by(post_id=p["id"]).first()
        if not row:
            row = PostPayout(post_id=p["id"], user_id=user_id, claimed=0)
            db.add(row)
            db.flush()
        if score > row.claimed:
            gained = score - row.claimed
            earned += gained
            row.claimed = score
            log_event(db, "earn", me, "coins", gained,
                      target_username=f"post #{p['id']}")
    wallet.coins += earned
    return earned


def add_inventory(db, user_id: int, crop: str, delta: int):
    row = db.query(Inventory).filter_by(user_id=user_id, crop=crop).first()
    if not row:
        row = Inventory(user_id=user_id, crop=crop, quantity=0)
        db.add(row)
    if row.quantity + delta < 0:
        raise HTTPException(400, f"Not enough {crop}")
    row.quantity += delta


def log_event(db, type_, user, crop, qty, target_id=None, target_username=None):
    e = FarmEvent(type=type_, user_id=user["id"], username=user["username"], crop=crop,
                  quantity=qty, target_user_id=target_id, target_username=target_username)
    db.add(e)
    db.flush()
    return e


def event_out(e: FarmEvent) -> dict:
    return {"id": e.id, "type": e.type, "userId": e.user_id, "username": e.username,
            "crop": e.crop, "quantity": e.quantity, "targetUserId": e.target_user_id,
            "targetUsername": e.target_username,
            "createdAt": e.created_at.isoformat() + "Z"}


def stolen_total(db, plot_id: int) -> int:
    return db.query(func.coalesce(func.sum(Steal.amount), 0)).filter(
        Steal.plot_id == plot_id).scalar()


def plot_out(db, p: Plot) -> dict:
    left = max(0, int((p.ready_at - utcnow()).total_seconds()))
    return {"id": p.id, "userId": p.user_id, "username": p.username, "crop": p.crop,
            "plantedAt": p.planted_at.isoformat() + "Z",
            "readyAt": p.ready_at.isoformat() + "Z", "secondsLeft": left,
            "ready": left == 0 and not p.harvested, "harvested": p.harvested,
            "stolen": stolen_total(db, p.id)}


def trade_out(t: Trade) -> dict:
    return {"id": t.id, "sellerId": t.seller_id, "sellerUsername": t.seller_username,
            "offerCrop": t.offer_crop, "offerQty": t.offer_qty, "wantCrop": t.want_crop,
            "wantQty": t.want_qty, "status": t.status, "buyerId": t.buyer_id,
            "createdAt": t.created_at.isoformat() + "Z"}


class PlantIn(BaseModel):
    crop: str


class TradeIn(BaseModel):
    offerCrop: str
    offerQty: int = Field(ge=1, le=1000)
    wantCrop: str
    wantQty: int = Field(ge=1, le=1000)


@app.get("/health")
def health():
    return {"status": "ok"}


@app.get("/crops")
def crops():
    return CROPS


# ---------- coins ----------
@app.get("/wallet")
def wallet(me: dict = Depends(current_user), db: Session = Depends(get_db)):
    earned = sync_post_coins(db, me)
    w = get_wallet(db, me["id"])
    db.commit()
    return {"coins": w.coins, "earned": earned}


# ---------- farm ----------
@app.post("/plots", status_code=201)
def plant(body: PlantIn, me: dict = Depends(current_user), db: Session = Depends(get_db)):
    if body.crop not in CROPS:
        raise HTTPException(400, "Unknown crop")
    active = db.query(func.count(Plot.id)).filter(
        Plot.user_id == me["id"], Plot.harvested == False).scalar()
    if active >= MAX_ACTIVE_PLOTS:
        raise HTTPException(409, "All your plots are in use")
    cfg = CROPS[body.crop]
    sync_post_coins(db, me)
    w = get_wallet(db, me["id"])
    if w.coins < cfg["cost"]:
        db.commit()
        raise HTTPException(
            400, f"Not enough coins: {body.crop} costs {cfg['cost']}, you have {w.coins}")
    w.coins -= cfg["cost"]
    p = Plot(user_id=me["id"], username=me["username"], crop=body.crop,
             ready_at=utcnow() + dt.timedelta(seconds=cfg["seconds"]),
             yield_amount=cfg["yield"])
    db.add(p)
    log_event(db, "plant", me, body.crop, cfg["yield"])
    db.commit()
    db.refresh(p)
    return plot_out(db, p)


@app.get("/farm")
def my_farm(me: dict = Depends(current_user), db: Session = Depends(get_db)):
    earned = sync_post_coins(db, me)
    w = get_wallet(db, me["id"])
    db.commit()
    plots = db.query(Plot).filter_by(user_id=me["id"], harvested=False).all()
    inv = db.query(Inventory).filter(Inventory.user_id == me["id"],
                                     Inventory.quantity > 0).all()
    return {"plots": [plot_out(db, p) for p in plots],
            "inventory": {i.crop: i.quantity for i in inv},
            "coins": w.coins, "coinsEarned": earned}


@app.get("/users/{user_id}/farm")
def visit_farm(user_id: int, db: Session = Depends(get_db)):
    plots = db.query(Plot).filter_by(user_id=user_id, harvested=False).all()
    return [plot_out(db, p) for p in plots]


@app.post("/plots/{plot_id}/harvest")
def harvest(plot_id: int, me: dict = Depends(current_user), db: Session = Depends(get_db)):
    p = db.get(Plot, plot_id)
    if not p or p.user_id != me["id"]:
        raise HTTPException(404, "Plot not found")
    if p.harvested:
        raise HTTPException(409, "Already harvested")
    if utcnow() < p.ready_at:
        raise HTTPException(409, "Not ready yet")
    amount = p.yield_amount - stolen_total(db, p.id)
    p.harvested = True
    add_inventory(db, me["id"], p.crop, amount)
    e = log_event(db, "harvest", me, p.crop, amount)
    db.commit()
    return {"harvested": amount, "crop": p.crop, "eventId": e.id}


@app.post("/plots/{plot_id}/steal")
def steal(plot_id: int, bg: BackgroundTasks, me: dict = Depends(current_user),
          db: Session = Depends(get_db)):
    p = db.get(Plot, plot_id)
    if not p:
        raise HTTPException(404, "Plot not found")
    if p.user_id == me["id"]:
        raise HTTPException(400, "You cannot steal from yourself")
    if p.harvested or utcnow() < p.ready_at:
        raise HTTPException(409, "Nothing to steal yet")
    if db.query(Steal).filter_by(plot_id=p.id, thief_id=me["id"]).first():
        raise HTTPException(409, "You already stole from this plot")
    cap = p.yield_amount * STEAL_CAP_PERCENT // 100
    left = cap - stolen_total(db, p.id)
    if left <= 0:
        raise HTTPException(409, "Nothing left to steal")
    amount = min(STEAL_PER_THIEF, left)
    db.add(Steal(plot_id=p.id, thief_id=me["id"], amount=amount))
    add_inventory(db, me["id"], p.crop, amount)
    e = log_event(db, "steal", me, p.crop, amount, p.user_id, p.username)
    db.commit()
    bg.add_task(notify, p.user_id, "steal",
                f"{me['username']} stole {amount} {p.crop} from your farm", me["id"])
    return {"stolen": amount, "crop": p.crop, "from": p.username, "eventId": e.id}


@app.get("/inventory")
def inventory(me: dict = Depends(current_user), db: Session = Depends(get_db)):
    inv = db.query(Inventory).filter(Inventory.user_id == me["id"],
                                     Inventory.quantity > 0).all()
    return {i.crop: i.quantity for i in inv}


# ---------- verified events ----------
@app.get("/events/{event_id}")
def get_event(event_id: int, db: Session = Depends(get_db)):
    e = db.get(FarmEvent, event_id)
    if not e:
        raise HTTPException(404, "Event not found")
    return event_out(e)


@app.get("/events")
def list_events(userId: int | None = None, limit: int = 20, db: Session = Depends(get_db)):
    q = db.query(FarmEvent)
    if userId:
        q = q.filter(FarmEvent.user_id == userId)
    rows = q.order_by(FarmEvent.created_at.desc()).limit(min(max(limit, 1), 50)).all()
    return [event_out(e) for e in rows]


# ---------- trades with escrow ----------
@app.post("/trades", status_code=201)
def create_trade(body: TradeIn, me: dict = Depends(current_user),
                 db: Session = Depends(get_db)):
    if body.offerCrop not in CROPS or body.wantCrop not in CROPS:
        raise HTTPException(400, "Unknown crop")
    if body.offerCrop == body.wantCrop:
        raise HTTPException(400, "Offer and requested crops must differ")
    add_inventory(db, me["id"], body.offerCrop, -body.offerQty)
    t = Trade(seller_id=me["id"], seller_username=me["username"],
              offer_crop=body.offerCrop, offer_qty=body.offerQty,
              want_crop=body.wantCrop, want_qty=body.wantQty)
    db.add(t)
    db.commit()
    db.refresh(t)
    return trade_out(t)


@app.get("/trades")
def list_trades(status: str = "open", limit: int = 30, db: Session = Depends(get_db)):
    rows = (db.query(Trade).filter_by(status=status).order_by(Trade.created_at.desc())
              .limit(min(max(limit, 1), 50)).all())
    return [trade_out(t) for t in rows]


@app.post("/trades/{trade_id}/accept")
def accept_trade(trade_id: int, bg: BackgroundTasks, me: dict = Depends(current_user),
                 db: Session = Depends(get_db)):
    t = db.get(Trade, trade_id)
    if not t or t.status != "open":
        raise HTTPException(404, "Trade not available")
    if t.seller_id == me["id"]:
        raise HTTPException(400, "You cannot accept your own trade")
    add_inventory(db, me["id"], t.want_crop, -t.want_qty)
    add_inventory(db, t.seller_id, t.want_crop, t.want_qty)
    add_inventory(db, me["id"], t.offer_crop, t.offer_qty)
    t.status, t.buyer_id = "done", me["id"]
    e = log_event(db, "trade", me, t.offer_crop, t.offer_qty, t.seller_id, t.seller_username)
    db.commit()
    bg.add_task(notify, t.seller_id, "trade",
                f"{me['username']} accepted your trade", me["id"])
    return {"status": "done", "eventId": e.id}


@app.post("/trades/{trade_id}/cancel")
def cancel_trade(trade_id: int, me: dict = Depends(current_user),
                 db: Session = Depends(get_db)):
    t = db.get(Trade, trade_id)
    if not t or t.seller_id != me["id"] or t.status != "open":
        raise HTTPException(404, "Trade not available")
    add_inventory(db, me["id"], t.offer_crop, t.offer_qty)
    t.status = "cancelled"
    db.commit()
    return {"status": "cancelled"}