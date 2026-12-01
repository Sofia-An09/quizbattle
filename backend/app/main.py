from contextlib import asynccontextmanager

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from app.database import engine
from app.models import Base
from app.routers import auth, leaderboard, quizzes, users


@asynccontextmanager
async def lifespan(_: FastAPI):
    async with engine.begin() as conn:
        await conn.run_sync(Base.metadata.create_all)  # створює таблиці, якщо їх ще немає
    yield
    await engine.dispose()


app = FastAPI(title="QuizBattle API", version="1.0.0", lifespan=lifespan)
app.add_middleware(CORSMiddleware, allow_origins=["*"], allow_methods=["*"], allow_headers=["*"])

app.include_router(auth.router)
app.include_router(users.router)
app.include_router(quizzes.router)
app.include_router(leaderboard.router)


@app.get("/")
@app.get("/health")
async def health():
    return {"status": "ok", "service": "QuizBattle API"}
