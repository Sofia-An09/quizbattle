from sqlalchemy import and_, func, or_, select
from sqlalchemy.ext.asyncio import AsyncSession

from app.models import Question, Quiz, User
from app.schemas import QuestionOut, QuizDetail, QuizOut, UserOut


async def get_rank(db: AsyncSession, user: User) -> int:
    """Місце в рейтингу: сортування total_score DESC, id ASC (однаково з /leaderboard)."""
    ahead = await db.scalar(
        select(func.count(User.id)).where(
            or_(User.total_score > user.total_score, and_(User.total_score == user.total_score, User.id < user.id))
        )
    )
    return int(ahead or 0) + 1


async def user_out(db: AsyncSession, user: User) -> UserOut:
    out = UserOut.model_validate(user)
    out.rank = await get_rank(db, user)
    return out


def quiz_out(quiz: Quiz, questions_count: int) -> QuizOut:
    return QuizOut(
        id=quiz.id, title=quiz.title, description=quiz.description, category=quiz.category,
        difficulty=quiz.difficulty, questions_count=questions_count,
        plays_count=quiz.plays_count, created_at=quiz.created_at,
    )


def question_out(q: Question, reveal_answer: bool) -> QuestionOut:
    out = QuestionOut.model_validate(q)
    if not reveal_answer:
        out.correct_option = None
    return out


def quiz_detail(quiz: Quiz, questions: list[Question], reveal_answer: bool) -> QuizDetail:
    base = quiz_out(quiz, len(questions))
    return QuizDetail(**base.model_dump(), questions=[question_out(q, reveal_answer) for q in questions])
