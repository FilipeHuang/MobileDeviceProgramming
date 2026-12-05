import os, datetime as dt
import jwt
import httpx
from fastapi import FastAPI, Depends, HTTPException, BackgroundTasks
from fastapi.security import HTTPBearer, HTTPAuthorizationCredentials
from fastapi.responses import JSONResponse
from fastapi.exceptions import RequestValidationError
from pydantic import BaseModel, Field
from sqlalchemy import (create_engine, Column, Integer, String, DateTime,
                        Boolean, or_, and_, event, func)
from sqlalchemy.orm import declarative_base, sessionmaker, Session

SECRET = os.environ["JWT_SECRET"]
INTERNAL_KEY = os.getenv("INTERNAL_KEY", "")
NOTIFICATIONS_URL = os.getenv("NOTIFICATIONS_URL", "http://notifications:8000")

engine = create_engine(os.getenv("DATABASE_URL", "sqlite:////data/messaging.db"),
                       connect_args={"check_same_thread": False})


@event.listens_for(engine, "connect")
def use_wal(conn, _):
    conn.execute("PRAGMA journal_mode=WAL")
    conn.execute("PRAGMA busy_timeout=5000")


SessionLocal = sessionmaker(bind=engine)
Base = declarative_base()


class Message(Base):
    __tablename__ = "messages"
    id = Column(Integer, primary_key=True)
    sender_id = Column(Integer, nullable=False, index=True)
    sender_username = Column(String, nullable=False)
    recipient_id = Column(Integer, nullable=False, index=True)
    text = Column(String, nullable=False)
    is_read = Column(Boolean, default=False, index=True)
    created_at = Column(DateTime, default=dt.datetime.utcnow, index=True)


Base.metadata.create_all(engine)
app = FastAPI(title="Messaging service")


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


def message_out(m: Message) -> dict:
    return {"id": m.id, "senderId": m.sender_id, "senderUsername": m.sender_username,
            "recipientId": m.recipient_id, "text": m.text, "read": m.is_read,
            "createdAt": m.created_at.isoformat() + "Z"}


def notify(user_id: int, text: str, from_id: int):
    try:
        httpx.post(f"{NOTIFICATIONS_URL}/internal/notifications",
                   json={"userId": user_id, "type": "message", "text": text,
                         "fromUserId": from_id},
                   headers={"X-Internal-Key": INTERNAL_KEY}, timeout=2.0)
    except httpx.HTTPError:
        pass


class MessageIn(BaseModel):
    toUserId: int
    text: str = Field(min_length=1, max_length=1000)


@app.get("/health")
def health():
    return {"status": "ok"}


@app.post("/messages", status_code=201)
def send_message(body: MessageIn, bg: BackgroundTasks,
                 me: dict = Depends(current_user), db: Session = Depends(get_db)):
    if body.toUserId == me["id"]:
        raise HTTPException(400, "You cannot message yourself")
    m = Message(sender_id=me["id"], sender_username=me["username"],
                recipient_id=body.toUserId, text=body.text.strip())
    db.add(m)
    db.commit()
    db.refresh(m)
    bg.add_task(notify, body.toUserId, f"{me['username']} sent you a message", me["id"])
    return message_out(m)


@app.get("/conversations")
def conversations(me: dict = Depends(current_user), db: Session = Depends(get_db)):
    rows = (db.query(Message)
              .filter(or_(Message.sender_id == me["id"], Message.recipient_id == me["id"]))
              .order_by(Message.created_at.desc()).all())
    result = {}
    for m in rows:
        other = m.recipient_id if m.sender_id == me["id"] else m.sender_id
        c = result.setdefault(other, {"userId": other, "lastMessage": message_out(m),
                                      "unread": 0})
        if m.recipient_id == me["id"] and not m.is_read:
            c["unread"] += 1
    return list(result.values())


@app.get("/messages/unread-count")
def unread_count(me: dict = Depends(current_user), db: Session = Depends(get_db)):
    c = db.query(func.count(Message.id)).filter(
        Message.recipient_id == me["id"], Message.is_read == False).scalar()
    return {"unread": c}


@app.get("/messages/with/{user_id}")
def thread(user_id: int, limit: int = 50, me: dict = Depends(current_user),
           db: Session = Depends(get_db)):
    pair = or_(and_(Message.sender_id == me["id"], Message.recipient_id == user_id),
               and_(Message.sender_id == user_id, Message.recipient_id == me["id"]))
    db.query(Message).filter(Message.sender_id == user_id,
                             Message.recipient_id == me["id"],
                             Message.is_read == False).update({"is_read": True})
    db.commit()
    rows = (db.query(Message).filter(pair).order_by(Message.created_at.desc())
              .limit(min(max(limit, 1), 100)).all())
    return [message_out(m) for m in reversed(rows)]