from fastapi import APIRouter, Depends, Query
from sqlalchemy import func, select
from sqlalchemy.ext.asyncio import AsyncSession

from app.database import get_db
from app.deps import get_current_user
from app.models import User
from app.schemas import LeaderboardEntry, Page

router = APIRouter(prefix="/leaderboard", tags=["leaderboard"])


@router.get("", response_model=Page[LeaderboardEntry])
async def leaderboard(
    page: int = Query(1, ge=1),
    limit: int = Query(20, ge=1, le=100),
    db: AsyncSession = Depends(get_db),
    _: User = Depends(get_current_user),
):
    total = int(await db.scalar(select(func.count(User.id))) or 0)
    offset = (page - 1) * limit
    rows = await db.execute(
        select(User.id, User.username, User.total_score)
        .order_by(User.total_score.desc(), User.id.asc())
        .offset(offset)
        .limit(limit)
    )
    items = [
        LeaderboardEntry(rank=offset + i + 1, user_id=r.id, username=r.username, total_score=r.total_score)
        for i, r in enumerate(rows.all())
    ]
    return Page[LeaderboardEntry](items=items, page=page, limit=limit, total=total, has_next=page * limit < total)
