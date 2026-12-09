import os, datetime as dt
import jwt
import httpx
from fastapi import FastAPI, Depends, HTTPException, BackgroundTasks
from fastapi.security import HTTPBearer, HTTPAuthorizationCredentials
from fastapi.responses import JSONResponse
from fastapi.exceptions import RequestValidationError
from pydantic import BaseModel, Field
from sqlalchemy import (create_engine, Column, Integer, String, DateTime,
                        UniqueConstraint, event, func)
from sqlalchemy.orm import declarative_base, sessionmaker, Session


SECRET = os.environ["JWT_SECRET"]
INTERNAL_KEY = os.getenv("INTERNAL_KEY", "")
CONTENT_URL = os.getenv("CONTENT_URL", "http://content:8000")
NOTIFICATIONS_URL = os.getenv("NOTIFICATIONS_URL", "http://notifications:8000")


engine = create_engine(os.getenv("DATABASE_URL", "sqlite:////data/social.db"),
                       connect_args={"check_same_thread": False})


@event.listens_for(engine, "connect")
def use_wal(conn, _):
    conn.execute("PRAGMA journal_mode=WAL")
    conn.execute("PRAGMA busy_timeout=5000")


SessionLocal = sessionmaker(bind=engine)
Base = declarative_base()
now = dt.datetime.utcnow


class Follow(Base):
    __tablename__ = "follows"
    id = Column(Integer, primary_key=True)
    follower_id = Column(Integer, index=True, nullable=False)
    followed_id = Column(Integer, index=True, nullable=False)
    __table_args__ = (UniqueConstraint("follower_id", "followed_id"),)


class Like(Base):
    __tablename__ = "likes"
    id = Column(Integer, primary_key=True)
    user_id = Column(Integer, nullable=False)
    post_id = Column(Integer, index=True, nullable=False)
    __table_args__ = (UniqueConstraint("user_id", "post_id"),)


class Rating(Base):
    __tablename__ = "ratings"
    id = Column(Integer, primary_key=True)
    user_id = Column(Integer, nullable=False)
    post_id = Column(Integer, index=True, nullable=False)
    stars = Column(Integer, nullable=False)
    __table_args__ = (UniqueConstraint("user_id", "post_id"),)


class Comment(Base):
    __tablename__ = "comments"
    id = Column(Integer, primary_key=True)
    post_id = Column(Integer, index=True, nullable=False)
    user_id = Column(Integer, nullable=False)
    username = Column(String, nullable=False)
    text = Column(String, nullable=False)
    created_at = Column(DateTime, default=now)


class FavList(Base):
    __tablename__ = "fav_lists"
    id = Column(Integer, primary_key=True)
    user_id = Column(Integer, index=True, nullable=False)
    name = Column(String, nullable=False)
    __table_args__ = (UniqueConstraint("user_id", "name"),)


class FavItem(Base):
    __tablename__ = "fav_items"
    id = Column(Integer, primary_key=True)
    list_id = Column(Integer, index=True, nullable=False)
    post_id = Column(Integer, nullable=False)
    __table_args__ = (UniqueConstraint("list_id", "post_id"),)


class Share(Base):
    __tablename__ = "shares"
    id = Column(Integer, primary_key=True)
    post_id = Column(Integer, nullable=False)
    from_user_id = Column(Integer, nullable=False)
    from_username = Column(String, nullable=False)
    to_user_id = Column(Integer, index=True, nullable=False)
    created_at = Column(DateTime, default=now)


Base.metadata.create_all(engine)
app = FastAPI(title="Social service")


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


def decode(creds):
    d = jwt.decode(creds.credentials, SECRET, algorithms=["HS256"])
    return {"id": int(d["sub"]), "username": d["username"]}


def current_user(creds: HTTPAuthorizationCredentials | None = Depends(bearer)) -> dict:
    if creds is None:
        raise HTTPException(401, "Login required")
    try:
        return decode(creds)
    except jwt.PyJWTError:
        raise HTTPException(401, "Invalid or expired token")


def optional_user(creds: HTTPAuthorizationCredentials | None = Depends(bearer)):
    if creds is None:
        return None
    try:
        return decode(creds)
    except jwt.PyJWTError:
        return None


def count(db, model, *conds) -> int:
    return db.query(func.count(model.id)).filter(*conds).scalar() or 0


def rating_totals(db, post_id: int, exclude_user: int | None = None):
    conds = [Rating.post_id == post_id]
    if exclude_user is not None:
        conds.append(Rating.user_id != exclude_user)
    r_count = count(db, Rating, *conds)
    r_sum = db.query(func.coalesce(func.sum(Rating.stars), 0)).filter(*conds).scalar() or 0
    return int(r_sum), r_count


def get_author_id(post_id: int) -> int | None:
    try:
        r = httpx.get(f"{CONTENT_URL}/posts/{post_id}/author", timeout=2.0)
        if r.status_code != 200:
            return None
        return int(r.json()["authorId"])
    except (httpx.HTTPError, ValueError, KeyError):
        return None


def push_score(post_id: int):
    author_id = get_author_id(post_id)
    if author_id is None:
        return
    db = SessionLocal()
    try:
        likes = count(db, Like, Like.post_id == post_id, Like.user_id != author_id)
        comments = count(db, Comment, Comment.post_id == post_id,
                         Comment.user_id != author_id)
        r_sum, r_count = rating_totals(db, post_id, exclude_user=author_id)
    finally:
        db.close()
    try:
        httpx.patch(f"{CONTENT_URL}/posts/{post_id}/score",
                    json={"likes": likes, "comments": comments,
                          "ratingSum": r_sum, "ratingCount": r_count},
                    headers={"X-Internal-Key": INTERNAL_KEY}, timeout=2.0)
    except httpx.HTTPError:
        pass


def notify(user_id: int, type_: str, text: str, from_id: int | None = None,
           post_id: int | None = None):
    try:
        httpx.post(f"{NOTIFICATIONS_URL}/internal/notifications",
                   json={"userId": user_id, "type": type_, "text": text,
                         "fromUserId": from_id, "postId": post_id},
                   headers={"X-Internal-Key": INTERNAL_KEY}, timeout=2.0)
    except httpx.HTTPError:
        pass


def notify_post_author(post_id: int, type_: str, text: str, from_id: int):
    try:
        r = httpx.get(f"{CONTENT_URL}/posts/{post_id}/author", timeout=2.0)
        if r.status_code != 200:
            return
        author_id = r.json()["authorId"]
    except (httpx.HTTPError, ValueError, KeyError):
        return
    notify(author_id, type_, text, from_id, post_id)


@app.get("/health")
def health():
    return {"status": "ok"}


# ---------- follows ----------
@app.post("/follows/{user_id}", status_code=201)
def follow(user_id: int, bg: BackgroundTasks, me: dict = Depends(current_user),
           db: Session = Depends(get_db)):
    if user_id == me["id"]:
        raise HTTPException(400, "You cannot follow yourself")
    if not db.query(Follow).filter_by(follower_id=me["id"], followed_id=user_id).first():
        db.add(Follow(follower_id=me["id"], followed_id=user_id))
        db.commit()
        bg.add_task(notify, user_id, "follow",
                    f"{me['username']} started following you", me["id"])
    return {"following": True}


@app.delete("/follows/{user_id}")
def unfollow(user_id: int, me: dict = Depends(current_user), db: Session = Depends(get_db)):
    db.query(Follow).filter_by(follower_id=me["id"], followed_id=user_id).delete()
    db.commit()
    return {"following": False}


@app.get("/users/{user_id}/social")
def user_social(user_id: int, me: dict | None = Depends(optional_user),
                db: Session = Depends(get_db)):
    is_following = bool(me and db.query(Follow).filter_by(
        follower_id=me["id"], followed_id=user_id).first())
    return {"followers": count(db, Follow, Follow.followed_id == user_id),
            "following": count(db, Follow, Follow.follower_id == user_id),
            "isFollowing": is_following}


@app.get("/users/{user_id}/following")
def following_ids(user_id: int, db: Session = Depends(get_db)):
    return [f.followed_id for f in db.query(Follow).filter_by(follower_id=user_id)]


@app.get("/users/{user_id}/followers")
def follower_ids(user_id: int, db: Session = Depends(get_db)):
    return [f.follower_id for f in db.query(Follow).filter_by(followed_id=user_id)]


# ---------- likes ----------
@app.put("/posts/{post_id}/like")
def like(post_id: int, bg: BackgroundTasks, me: dict = Depends(current_user),
         db: Session = Depends(get_db)):
    if not db.query(Like).filter_by(user_id=me["id"], post_id=post_id).first():
        db.add(Like(user_id=me["id"], post_id=post_id))
        db.commit()
        bg.add_task(push_score, post_id)
        bg.add_task(notify_post_author, post_id, "like",
                    f"{me['username']} liked your post", me["id"])
    return {"liked": True, "likes": count(db, Like, Like.post_id == post_id)}


@app.delete("/posts/{post_id}/like")
def unlike(post_id: int, bg: BackgroundTasks, me: dict = Depends(current_user),
           db: Session = Depends(get_db)):
    db.query(Like).filter_by(user_id=me["id"], post_id=post_id).delete()
    db.commit()
    bg.add_task(push_score, post_id)
    return {"liked": False, "likes": count(db, Like, Like.post_id == post_id)}


@app.get("/posts/{post_id}/stats")
def post_stats(post_id: int, me: dict | None = Depends(optional_user),
               db: Session = Depends(get_db)):
    liked = bool(me and db.query(Like).filter_by(user_id=me["id"], post_id=post_id).first())
    mine = None
    if me:
        r = db.query(Rating).filter_by(user_id=me["id"], post_id=post_id).first()
        mine = r.stars if r else None
    r_sum, r_count = rating_totals(db, post_id)
    return {"likes": count(db, Like, Like.post_id == post_id),
            "comments": count(db, Comment, Comment.post_id == post_id),
            "likedByMe": liked,
            "myRating": mine,
            "ratingAvg": round(r_sum / r_count, 1) if r_count else 0,
            "ratingCount": r_count}


# ---------- ratings ----------
class RatingIn(BaseModel):
    stars: int = Field(ge=1, le=5)


@app.put("/posts/{post_id}/rating")
def rate_post(post_id: int, body: RatingIn, bg: BackgroundTasks,
              me: dict = Depends(current_user), db: Session = Depends(get_db)):
    r = db.query(Rating).filter_by(user_id=me["id"], post_id=post_id).first()
    if r:
        r.stars = body.stars
    else:
        db.add(Rating(user_id=me["id"], post_id=post_id, stars=body.stars))
    db.commit()
    bg.add_task(push_score, post_id)
    r_sum, r_count = rating_totals(db, post_id)
    return {"myRating": body.stars,
            "ratingAvg": round(r_sum / r_count, 1) if r_count else 0,
            "ratingCount": r_count}


@app.delete("/posts/{post_id}/rating")
def remove_rating(post_id: int, bg: BackgroundTasks, me: dict = Depends(current_user),
                  db: Session = Depends(get_db)):
    db.query(Rating).filter_by(user_id=me["id"], post_id=post_id).delete()
    db.commit()
    bg.add_task(push_score, post_id)
    return {"myRating": None}


@app.get("/users/{user_id}/ratings")
def user_rating_histogram(user_id: int, db: Session = Depends(get_db)):
    try:
        r = httpx.get(f"{CONTENT_URL}/posts",
                      params={"authorId": user_id, "limit": 50}, timeout=3.0)
        r.raise_for_status()
        ids = [p["id"] for p in r.json()]
    except (httpx.HTTPError, ValueError):
        raise HTTPException(503, "Content service unavailable")
    hist = {str(i): 0 for i in range(1, 6)}
    if ids:
        rows = db.query(Rating.stars, func.count(Rating.id)).filter(
            Rating.post_id.in_(ids)).group_by(Rating.stars).all()
        for stars, n in rows:
            hist[str(stars)] = n
    total = sum(hist.values())
    avg = sum(int(k) * v for k, v in hist.items()) / total if total else 0
    return {"histogram": hist, "count": total, "average": round(avg, 1)}


# ---------- comments ----------
class CommentIn(BaseModel):
    text: str = Field(min_length=1, max_length=500)


def comment_out(c: Comment) -> dict:
    return {"id": c.id, "postId": c.post_id, "userId": c.user_id, "username": c.username,
            "text": c.text, "createdAt": c.created_at.isoformat() + "Z"}


@app.post("/posts/{post_id}/comments", status_code=201)
def add_comment(post_id: int, body: CommentIn, bg: BackgroundTasks,
                me: dict = Depends(current_user), db: Session = Depends(get_db)):
    c = Comment(post_id=post_id, user_id=me["id"], username=me["username"],
                text=body.text.strip())
    db.add(c)
    db.commit()
    db.refresh(c)
    bg.add_task(push_score, post_id)
    bg.add_task(notify_post_author, post_id, "comment",
                f"{me['username']} commented on your post", me["id"])
    return comment_out(c)


@app.get("/posts/{post_id}/comments")
def list_comments(post_id: int, db: Session = Depends(get_db)):
    q = db.query(Comment).filter_by(post_id=post_id).order_by(Comment.created_at.asc())
    return [comment_out(c) for c in q]


@app.delete("/comments/{comment_id}")
def delete_comment(comment_id: int, bg: BackgroundTasks, me: dict = Depends(current_user),
                   db: Session = Depends(get_db)):
    c = db.get(Comment, comment_id)
    if not c:
        raise HTTPException(404, "Comment not found")
    if c.user_id != me["id"]:
        raise HTTPException(403, "Not your comment")
    pid = c.post_id
    db.delete(c)
    db.commit()
    bg.add_task(push_score, pid)
    return {"status": "deleted"}


# ---------- favorite lists ----------
class ListIn(BaseModel):
    name: str = Field(min_length=1, max_length=40)


class ItemIn(BaseModel):
    postId: int


def own_list(db, list_id, me) -> FavList:
    fl = db.get(FavList, list_id)
    if not fl or fl.user_id != me["id"]:
        raise HTTPException(404, "List not found")
    return fl


def list_out(db, fl: FavList) -> dict:
    ids = [i.post_id for i in db.query(FavItem).filter_by(list_id=fl.id)]
    return {"id": fl.id, "name": fl.name, "postIds": ids}


@app.post("/lists", status_code=201)
def create_list(body: ListIn, me: dict = Depends(current_user), db: Session = Depends(get_db)):
    name = body.name.strip()
    if db.query(FavList).filter_by(user_id=me["id"], name=name).first():
        raise HTTPException(409, "You already have a list with this name")
    fl = FavList(user_id=me["id"], name=name)
    db.add(fl)
    db.commit()
    db.refresh(fl)
    return list_out(db, fl)


@app.get("/lists")
def my_lists(me: dict = Depends(current_user), db: Session = Depends(get_db)):
    return [list_out(db, fl) for fl in db.query(FavList).filter_by(user_id=me["id"])]


@app.delete("/lists/{list_id}")
def delete_list(list_id: int, me: dict = Depends(current_user), db: Session = Depends(get_db)):
    fl = own_list(db, list_id, me)
    db.query(FavItem).filter_by(list_id=fl.id).delete()
    db.delete(fl)
    db.commit()
    return {"status": "deleted"}


@app.post("/lists/{list_id}/items", status_code=201)
def add_item(list_id: int, body: ItemIn, me: dict = Depends(current_user),
             db: Session = Depends(get_db)):
    fl = own_list(db, list_id, me)
    if not db.query(FavItem).filter_by(list_id=fl.id, post_id=body.postId).first():
        db.add(FavItem(list_id=fl.id, post_id=body.postId))
        db.commit()
    return list_out(db, fl)


@app.delete("/lists/{list_id}/items/{post_id}")
def remove_item(list_id: int, post_id: int, me: dict = Depends(current_user),
                db: Session = Depends(get_db)):
    fl = own_list(db, list_id, me)
    db.query(FavItem).filter_by(list_id=fl.id, post_id=post_id).delete()
    db.commit()
    return list_out(db, fl)


# ---------- direct post sharing ----------
class ShareIn(BaseModel):
    postId: int
    toUserId: int


def share_out(s: Share) -> dict:
    return {"id": s.id, "postId": s.post_id, "fromUserId": s.from_user_id,
            "fromUsername": s.from_username, "toUserId": s.to_user_id,
            "createdAt": s.created_at.isoformat() + "Z"}


@app.post("/shares", status_code=201)
def share_post(body: ShareIn, bg: BackgroundTasks, me: dict = Depends(current_user),
               db: Session = Depends(get_db)):
    if body.toUserId == me["id"]:
        raise HTTPException(400, "You cannot share with yourself")
    s = Share(post_id=body.postId, from_user_id=me["id"], from_username=me["username"],
              to_user_id=body.toUserId)
    db.add(s)
    db.commit()
    db.refresh(s)
    bg.add_task(notify, body.toUserId, "share",
                f"{me['username']} shared a post with you", me["id"], body.postId)
    return share_out(s)


@app.get("/shares/received")
def shares_received(me: dict = Depends(current_user), db: Session = Depends(get_db)):
    q = db.query(Share).filter_by(to_user_id=me["id"]).order_by(Share.created_at.desc())
    return [share_out(s) for s in q]