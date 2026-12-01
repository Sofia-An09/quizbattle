from fastapi import APIRouter, Depends
from sqlalchemy import select
from sqlalchemy.ext.asyncio import AsyncSession

from app.database import get_db
from app.deps import get_current_user
from app.models import GameSession, Quiz, User
from app.schemas import HistoryOut, UserOut
from app.utils import user_out

router = APIRouter(prefix="/users", tags=["users"])


@router.get("/me", response_model=UserOut)
async def me(user: User = Depends(get_current_user), db: AsyncSession = Depends(get_db)):
    return await user_out(db, user)


@router.get("/me/history", response_model=list[HistoryOut])
async def history(user: User = Depends(get_current_user), db: AsyncSession = Depends(get_db)):
    rows = await db.execute(
        select(GameSession, Quiz.title)
        .join(Quiz, Quiz.id == GameSession.quiz_id)
        .where(GameSession.user_id == user.id)
        .order_by(GameSession.completed_at.desc(), GameSession.id.desc())
        .limit(50)
    )
    return [
        HistoryOut(id=s.id, quiz_id=s.quiz_id, quiz_title=title, score_earned=s.score_earned, completed_at=s.completed_at)
        for s, title in rows.all()
    ]
