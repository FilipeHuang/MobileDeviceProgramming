import os, re, uuid, datetime as dt
import jwt
import httpx
from fastapi import FastAPI, Depends, HTTPException, UploadFile, File, Header, BackgroundTasks
from fastapi.security import HTTPBearer, HTTPAuthorizationCredentials
from fastapi.responses import JSONResponse
from fastapi.exceptions import RequestValidationError
from fastapi.staticfiles import StaticFiles
from pydantic import BaseModel, Field
from sqlalchemy import (create_engine, Column, Integer, Float, String, DateTime,
                        ForeignKey, event, func)
from sqlalchemy import text as sql_text
from sqlalchemy.orm import declarative_base, sessionmaker, Session

SECRET = os.environ["JWT_SECRET"]
INTERNAL_KEY = os.getenv("INTERNAL_KEY", "")
SOCIAL_URL = os.getenv("SOCIAL_URL", "http://social:8000")
NOTIFICATIONS_URL = os.getenv("NOTIFICATIONS_URL", "http://notifications:8000")
UPLOAD_DIR = os.getenv("UPLOAD_DIR", "/data/uploads")
os.makedirs(UPLOAD_DIR, exist_ok=True)
CATEGORIES = ["Crops", "Livestock", "Tools", "Trading", "Tips", "General"]
MAX_FOLLOWER_NOTIFICATIONS = 200

engine = create_engine(os.getenv("DATABASE_URL", "sqlite:////data/content.db"),
                       connect_args={"check_same_thread": False})


@event.listens_for(engine, "connect")
def use_wal(conn, _):
    conn.execute("PRAGMA journal_mode=WAL")
    conn.execute("PRAGMA busy_timeout=5000")


SessionLocal = sessionmaker(bind=engine)
Base = declarative_base()


class Post(Base):
    __tablename__ = "posts"
    id = Column(Integer, primary_key=True)
    author_id = Column(Integer, nullable=False, index=True)
    author_username = Column(String, nullable=False)
    text = Column(String, nullable=False)
    category = Column(String, nullable=False, index=True)
    photo_url = Column(String, default="")
    views = Column(Integer, default=0)
    score = Column(Integer, default=0)
    likes = Column(Integer, default=0)
    comments = Column(Integer, default=0)
    rating_sum = Column(Integer, default=0)
    rating_count = Column(Integer, default=0)
    lat = Column(Float, nullable=True)
    lon = Column(Float, nullable=True)
    farm_event_id = Column(Integer, nullable=True)
    trade_id = Column(Integer, nullable=True)
    created_at = Column(DateTime, default=dt.datetime.utcnow, index=True)


class Tag(Base):
    __tablename__ = "tags"
    id = Column(Integer, primary_key=True)
    post_id = Column(Integer, ForeignKey("posts.id", ondelete="CASCADE"), index=True)
    name = Column(String, index=True)


Base.metadata.create_all(engine)

with engine.begin() as conn:
    existing = [row[1] for row in conn.execute(sql_text("PRAGMA table_info(posts)"))]
    for col in ("rating_sum", "rating_count"):
        if col not in existing:
            conn.execute(sql_text("ALTER TABLE posts ADD COLUMN " + col + " INTEGER DEFAULT 0"))

app = FastAPI(title="Content service")
app.mount("/uploads", StaticFiles(directory=UPLOAD_DIR), name="uploads")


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


def serialize(posts, db: Session) -> list[dict]:
    ids = [p.id for p in posts]
    tags = {}
    if ids:
        for t in db.query(Tag).filter(Tag.post_id.in_(ids)):
            tags.setdefault(t.post_id, []).append(t.name)
    return [{"id": p.id, "authorId": p.author_id, "authorUsername": p.author_username,
             "text": p.text, "category": p.category, "photoUrl": p.photo_url or "",
             "tags": tags.get(p.id, []), "views": p.views, "score": p.score,
             "likes": p.likes, "comments": p.comments,
             "ratingAvg": round((p.rating_sum or 0) / p.rating_count, 1) if p.rating_count else 0,
             "ratingCount": p.rating_count or 0,
             "lat": p.lat, "lon": p.lon,
             "farmEventId": p.farm_event_id, "tradeId": p.trade_id,
             "createdAt": p.created_at.isoformat() + "Z"} for p in posts]


def notify_followers(author_id: int, username: str, post_id: int, category: str):
    """Tell the author's followers that new content is available (best effort)."""
    try:
        r = httpx.get(f"{SOCIAL_URL}/users/{author_id}/followers", timeout=3.0)
        r.raise_for_status()
        follower_ids = r.json()[:MAX_FOLLOWER_NOTIFICATIONS]
    except (httpx.HTTPError, ValueError):
        return
    for fid in follower_ids:
        try:
            httpx.post(f"{NOTIFICATIONS_URL}/internal/notifications",
                       json={"userId": fid, "type": "new_post",
                             "text": f"{username} published a new {category} post",
                             "fromUserId": author_id, "postId": post_id},
                       headers={"X-Internal-Key": INTERNAL_KEY}, timeout=2.0)
        except httpx.HTTPError:
            pass


class PostCreate(BaseModel):
    text: str = Field(min_length=1, max_length=1000)
    category: str
    tags: list[str] = Field(default_factory=list, max_length=5)
    photoUrl: str | None = None
    lat: float | None = Field(default=None, ge=-90, le=90)
    lon: float | None = Field(default=None, ge=-180, le=180)
    farmEventId: int | None = None
    tradeId: int | None = None


class ScoreIn(BaseModel):
    likes: int = Field(ge=0)
    comments: int = Field(ge=0)
    ratingSum: int = Field(default=0, ge=0)
    ratingCount: int = Field(default=0, ge=0)


@app.get("/health")
def health():
    return {"status": "ok"}


@app.get("/categories")
def categories():
    return CATEGORIES


@app.post("/uploads", status_code=201)
async def upload(file: UploadFile = File(...), user: dict = Depends(current_user)):
    ext = {"image/jpeg": "jpg", "image/png": "png", "image/webp": "webp"}.get(file.content_type)
    if not ext:
        raise HTTPException(400, "Only JPEG, PNG or WebP images")
    data = await file.read()
    if len(data) > 5 * 1024 * 1024:
        raise HTTPException(400, "Image too large (max 5 MB)")
    name = f"{uuid.uuid4().hex}.{ext}"
    with open(os.path.join(UPLOAD_DIR, name), "wb") as f:
        f.write(data)
    return {"url": f"/uploads/{name}"}


@app.post("/posts", status_code=201)
def create_post(body: PostCreate, bg: BackgroundTasks, user: dict = Depends(current_user),
                db: Session = Depends(get_db)):
    if body.category not in CATEGORIES:
        raise HTTPException(400, "Unknown category")
    if body.photoUrl and not body.photoUrl.startswith("/uploads/"):
        raise HTTPException(400, "Invalid photo URL")
    names = []
    for t in body.tags:
        n = t.strip().lstrip("#").lower()
        if not re.fullmatch(r"[a-z0-9_]{1,30}", n):
            raise HTTPException(400, "Invalid tag")
        if n not in names:
            names.append(n)
    p = Post(author_id=user["id"], author_username=user["username"], text=body.text.strip(),
             category=body.category, photo_url=body.photoUrl or "",
             lat=body.lat, lon=body.lon,
             farm_event_id=body.farmEventId, trade_id=body.tradeId)
    db.add(p)
    db.flush()
    for n in names:
        db.add(Tag(post_id=p.id, name=n))
    db.commit()
    db.refresh(p)
    bg.add_task(notify_followers, user["id"], user["username"], p.id, p.category)
    return serialize([p], db)[0]


FOLLOWED_BONUS = 20
CATEGORY_BONUS = 10


def parse_ids(value: str) -> set[int]:
    return {int(x) for x in value.split(",") if x.strip().isdigit()}


@app.get("/posts")
def list_posts(category: str | None = None, sort: str = "recent", search: str = "",
               authorId: int | None = None, tag: str | None = None,
               followed: str = "", categories: str = "", userId: int | None = None,
               limit: int = 20, offset: int = 0, db: Session = Depends(get_db)):
    q = db.query(Post)
    if category:
        q = q.filter(Post.category == category)
    if authorId:
        q = q.filter(Post.author_id == authorId)
    if search:
        q = q.filter(Post.text.ilike(f"%{search}%"))
    if tag:
        q = q.filter(Post.id.in_(
            db.query(Tag.post_id).filter(Tag.name == tag.lstrip("#").lower())))
    start = max(offset, 0)
    size = min(max(limit, 1), 50)
    if sort == "foryou":
        followed_ids = parse_ids(followed)
        liked_cats = {c.strip() for c in categories.split(",") if c.strip() in CATEGORIES}
        candidates = q.order_by(Post.created_at.desc()).limit(300).all()

        def rank(p: Post):
            bonus = 0
            if p.author_id != userId:
                if p.author_id in followed_ids:
                    bonus += FOLLOWED_BONUS
                if p.category in liked_cats:
                    bonus += CATEGORY_BONUS
            return (-(p.score + bonus), -p.created_at.timestamp())

        candidates.sort(key=rank)
        return serialize(candidates[start:start + size], db)
    if sort == "popular":
        q = q.order_by(Post.score.desc(), Post.views.desc(), Post.created_at.desc())
    elif sort == "toprated":
        avg = (Post.rating_sum * 1.0) / func.nullif(Post.rating_count, 0)
        q = q.order_by(func.coalesce(avg, 0).desc(), Post.rating_count.desc(),
                       Post.created_at.desc())
    elif sort == "views":
        q = q.order_by(Post.views.desc(), Post.created_at.desc())
    else:
        q = q.order_by(Post.created_at.desc())
    posts = q.offset(start).limit(size).all()
    return serialize(posts, db)


@app.get("/posts/{post_id}/author")
def post_author(post_id: int, db: Session = Depends(get_db)):
    p = db.get(Post, post_id)
    if not p:
        raise HTTPException(404, "Post not found")
    return {"authorId": p.author_id}


@app.post("/posts/{post_id}/view")
def register_view(post_id: int, db: Session = Depends(get_db)):
    p = db.get(Post, post_id)
    if not p:
        raise HTTPException(404, "Post not found")
    p.views = (p.views or 0) + 1
    db.commit()
    return {"views": p.views}


@app.get("/posts/{post_id}")
def get_post(post_id: int, db: Session = Depends(get_db)):
    p = db.get(Post, post_id)
    if not p:
        raise HTTPException(404, "Post not found")
    p.views += 1
    db.commit()
    db.refresh(p)
    return serialize([p], db)[0]


@app.delete("/posts/{post_id}")
def delete_post(post_id: int, user: dict = Depends(current_user),
                db: Session = Depends(get_db)):
    p = db.get(Post, post_id)
    if not p:
        raise HTTPException(404, "Post not found")
    if p.author_id != user["id"]:
        raise HTTPException(403, "Not your post")
    db.query(Tag).filter(Tag.post_id == post_id).delete()
    db.delete(p)
    db.commit()
    return {"status": "deleted"}


@app.patch("/posts/{post_id}/score")
def update_score(post_id: int, body: ScoreIn, x_internal_key: str = Header(default=""),
                 db: Session = Depends(get_db)):
    if not INTERNAL_KEY or x_internal_key != INTERNAL_KEY:
        raise HTTPException(403, "Forbidden")
    p = db.get(Post, post_id)
    if not p:
        raise HTTPException(404, "Post not found")
    p.likes, p.comments = body.likes, body.comments
    p.rating_sum, p.rating_count = body.ratingSum, body.ratingCount
    p.score = body.likes * 2 + body.comments * 3 + body.ratingSum
    db.commit()
    return {"score": p.score}


@app.get("/users/{user_id}/stats")
def user_stats(user_id: int, db: Session = Depends(get_db)):
    n, views, likes, comments, r_sum, r_count = db.query(
        func.count(Post.id),
        func.coalesce(func.sum(Post.views), 0),
        func.coalesce(func.sum(Post.likes), 0),
        func.coalesce(func.sum(Post.comments), 0),
        func.coalesce(func.sum(Post.rating_sum), 0),
        func.coalesce(func.sum(Post.rating_count), 0),
    ).filter(Post.author_id == user_id).one()
    return {"posts": n, "views": views, "likes": likes, "comments": comments,
            "ratingAvg": round(r_sum / r_count, 1) if r_count else 0,
            "ratingCount": r_count}