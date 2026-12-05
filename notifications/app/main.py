import os, datetime as dt
import jwt
from fastapi import FastAPI, Depends, HTTPException, Header
from fastapi.security import HTTPBearer, HTTPAuthorizationCredentials
from fastapi.responses import JSONResponse
from fastapi.exceptions import RequestValidationError
from pydantic import BaseModel, Field
from sqlalchemy import (create_engine, Column, Integer, String, DateTime,
                        Boolean, event, func)
from sqlalchemy.orm import declarative_base, sessionmaker, Session

SECRET = os.environ["JWT_SECRET"]
INTERNAL_KEY = os.getenv("INTERNAL_KEY", "")

engine = create_engine(os.getenv("DATABASE_URL", "sqlite:////data/notifications.db"),
                       connect_args={"check_same_thread": False})


@event.listens_for(engine, "connect")
def use_wal(conn, _):
    conn.execute("PRAGMA journal_mode=WAL")
    conn.execute("PRAGMA busy_timeout=5000")


SessionLocal = sessionmaker(bind=engine)
Base = declarative_base()


class Notification(Base):
    __tablename__ = "notifications"
    id = Column(Integer, primary_key=True)
    user_id = Column(Integer, nullable=False, index=True)
    type = Column(String, nullable=False)
    text = Column(String, nullable=False)
    from_user_id = Column(Integer, nullable=True)
    post_id = Column(Integer, nullable=True)
    is_read = Column(Boolean, default=False, index=True)
    created_at = Column(DateTime, default=dt.datetime.utcnow, index=True)


Base.metadata.create_all(engine)
app = FastAPI(title="Notifications service")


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


def serialize(n: Notification) -> dict:
    return {"id": n.id, "userId": n.user_id, "type": n.type, "text": n.text,
            "fromUserId": n.from_user_id, "postId": n.post_id, "read": n.is_read,
            "createdAt": n.created_at.isoformat() + "Z"}


class NotificationIn(BaseModel):
    userId: int
    type: str = Field(min_length=1, max_length=30)
    text: str = Field(min_length=1, max_length=300)
    fromUserId: int | None = None
    postId: int | None = None


@app.get("/health")
def health():
    return {"status": "ok"}


@app.post("/internal/notifications", status_code=201)
def create_notification(body: NotificationIn, x_internal_key: str = Header(default=""),
                        db: Session = Depends(get_db)):
    if not INTERNAL_KEY or x_internal_key != INTERNAL_KEY:
        raise HTTPException(403, "Forbidden")
    if body.fromUserId is not None and body.fromUserId == body.userId:
        return {"status": "skipped"}
    n = Notification(user_id=body.userId, type=body.type, text=body.text,
                     from_user_id=body.fromUserId, post_id=body.postId)
    db.add(n)
    db.commit()
    db.refresh(n)
    return serialize(n)


@app.get("/notifications")
def list_notifications(unreadOnly: bool = False, limit: int = 30, offset: int = 0,
                       user: dict = Depends(current_user), db: Session = Depends(get_db)):
    q = db.query(Notification).filter(Notification.user_id == user["id"])
    if unreadOnly:
        q = q.filter(Notification.is_read == False)
    rows = (q.order_by(Notification.created_at.desc())
             .offset(max(offset, 0)).limit(min(max(limit, 1), 50)).all())
    return [serialize(n) for n in rows]


@app.get("/notifications/unread-count")
def unread_count(user: dict = Depends(current_user), db: Session = Depends(get_db)):
    c = db.query(func.count(Notification.id)).filter(
        Notification.user_id == user["id"], Notification.is_read == False).scalar()
    return {"unread": c}


@app.patch("/notifications/{nid}/read")
def mark_read(nid: int, user: dict = Depends(current_user), db: Session = Depends(get_db)):
    n = db.get(Notification, nid)
    if not n or n.user_id != user["id"]:
        raise HTTPException(404, "Notification not found")
    n.is_read = True
    db.commit()
    return serialize(n)


@app.post("/notifications/read-all")
def mark_all_read(user: dict = Depends(current_user), db: Session = Depends(get_db)):
    count = db.query(Notification).filter(
        Notification.user_id == user["id"], Notification.is_read == False
    ).update({"is_read": True})
    db.commit()
    return {"updated": count}