from typing import Literal

from fastapi import APIRouter, Depends, HTTPException, Query, Response, status
from sqlalchemy import func, select
from sqlalchemy.ext.asyncio import AsyncSession

from app.database import get_db
from app.deps import get_current_user, require_admin
from app.models import GameSession, Question, Quiz, User
from app.schemas import (
    CheckIn, CheckOut, Difficulty, Page, QuestionIn, QuestionOut, QuizCreate, QuizDetail, QuizIn,
    QuizOut, SubmitIn, SubmitOut,
)
from app.utils import get_rank, question_out, quiz_detail, quiz_out

router = APIRouter(tags=["quizzes"])


async def _get_quiz_or_404(db: AsyncSession, quiz_id: int) -> Quiz:
    quiz = await db.get(Quiz, quiz_id)
    if quiz is None:
        raise HTTPException(status.HTTP_404_NOT_FOUND, "Квіз не знайдено")
    return quiz


async def _count_questions(db: AsyncSession, quiz_id: int) -> int:
    return int(await db.scalar(select(func.count(Question.id)).where(Question.quiz_id == quiz_id)) or 0)


# ---------------- READ (пагінація + фільтри на стороні SQL) ----------------
@router.get("/quizzes", response_model=Page[QuizOut])
async def list_quizzes(
    page: int = Query(1, ge=1),
    limit: int = Query(20, ge=1, le=100),
    search: str | None = None,
    category: str | None = None,
    difficulty: Difficulty | None = None,
    sort_by: Literal["newest", "popularity"] = "newest",
    db: AsyncSession = Depends(get_db),
    _: User = Depends(get_current_user),
):
    filters = []
    if search and search.strip():
        filters.append(Quiz.title.icontains(search.strip(), autoescape=True))
    if category:
        filters.append(Quiz.category == category)
    if difficulty:
        filters.append(Quiz.difficulty == difficulty)

    total = int(await db.scalar(select(func.count(Quiz.id)).where(*filters)) or 0)

    q_count = (
        select(func.count(Question.id)).where(Question.quiz_id == Quiz.id).correlate(Quiz).scalar_subquery()
    )
    order = (
        (Quiz.plays_count.desc(), Quiz.id.desc())
        if sort_by == "popularity"
        else (Quiz.created_at.desc(), Quiz.id.desc())
    )
    rows = await db.execute(
        select(Quiz, q_count).where(*filters).order_by(*order).offset((page - 1) * limit).limit(limit)
    )
    items = [quiz_out(quiz, int(cnt or 0)) for quiz, cnt in rows.all()]
    return Page[QuizOut](items=items, page=page, limit=limit, total=total, has_next=page * limit < total)


@router.get("/quizzes/categories", response_model=list[str])
async def categories(db: AsyncSession = Depends(get_db), _: User = Depends(get_current_user)):
    rows = await db.scalars(select(Quiz.category).distinct().order_by(Quiz.category))
    return list(rows.all())


@router.get("/quizzes/{quiz_id}", response_model=QuizDetail)
async def get_quiz(quiz_id: int, db: AsyncSession = Depends(get_db), user: User = Depends(get_current_user)):
    quiz = await _get_quiz_or_404(db, quiz_id)
    questions = (await db.scalars(select(Question).where(Question.quiz_id == quiz_id).order_by(Question.id))).all()
    return quiz_detail(quiz, list(questions), reveal_answer=user.role == "admin")


# ---------------- CREATE / UPDATE / DELETE (тільки admin) ----------------
@router.post("/quizzes", response_model=QuizOut, status_code=status.HTTP_201_CREATED)
async def create_quiz(body: QuizCreate, db: AsyncSession = Depends(get_db), admin: User = Depends(require_admin)):
    quiz = Quiz(title=body.title, description=body.description, category=body.category,
                difficulty=body.difficulty, created_by=admin.id)
    quiz.questions = [Question(**q.model_dump()) for q in body.questions]
    db.add(quiz)
    await db.commit()
    await db.refresh(quiz)
    return quiz_out(quiz, len(body.questions))


@router.put("/quizzes/{quiz_id}", response_model=QuizOut)
async def update_quiz(quiz_id: int, body: QuizIn, db: AsyncSession = Depends(get_db), _: User = Depends(require_admin)):
    quiz = await _get_quiz_or_404(db, quiz_id)
    quiz.title, quiz.description = body.title, body.description
    quiz.category, quiz.difficulty = body.category, body.difficulty
    await db.commit()
    return quiz_out(quiz, await _count_questions(db, quiz_id))


@router.delete("/quizzes/{quiz_id}", status_code=status.HTTP_204_NO_CONTENT)
async def delete_quiz(quiz_id: int, db: AsyncSession = Depends(get_db), _: User = Depends(require_admin)):
    quiz = await _get_quiz_or_404(db, quiz_id)
    await db.delete(quiz)  # питання та game_sessions видаляються каскадом у БД
    await db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)


@router.post("/quizzes/{quiz_id}/questions", response_model=QuestionOut, status_code=status.HTTP_201_CREATED)
async def add_question(quiz_id: int, body: QuestionIn, db: AsyncSession = Depends(get_db), _: User = Depends(require_admin)):
    await _get_quiz_or_404(db, quiz_id)
    question = Question(quiz_id=quiz_id, **body.model_dump())
    db.add(question)
    await db.commit()
    await db.refresh(question)
    return question_out(question, True)


@router.put("/questions/{question_id}", response_model=QuestionOut)
async def update_question(question_id: int, body: QuestionIn, db: AsyncSession = Depends(get_db), _: User = Depends(require_admin)):
    question = await db.get(Question, question_id)
    if question is None:
        raise HTTPException(status.HTTP_404_NOT_FOUND, "Питання не знайдено")
    for field, value in body.model_dump().items():
        setattr(question, field, value)
    await db.commit()
    return question_out(question, True)


@router.delete("/questions/{question_id}", status_code=status.HTTP_204_NO_CONTENT)
async def delete_question(question_id: int, db: AsyncSession = Depends(get_db), _: User = Depends(require_admin)):
    question = await db.get(Question, question_id)
    if question is None:
        raise HTTPException(status.HTTP_404_NOT_FOUND, "Питання не знайдено")
    await db.delete(question)
    await db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)


# ---------------- Геймплей ----------------
@router.post("/questions/{question_id}/check", response_model=CheckOut)
async def check_answer(question_id: int, body: CheckIn, db: AsyncSession = Depends(get_db), _: User = Depends(get_current_user)):
    """Миттєва перевірка однієї відповіді (для підсвітки у грі). Бали нараховує лише /submit."""
    question = await db.get(Question, question_id)
    if question is None:
        raise HTTPException(status.HTTP_404_NOT_FOUND, "Питання не знайдено")
    ok = body.selected_option == question.correct_option
    return CheckOut(correct=ok, correct_option=question.correct_option, points_earned=question.points if ok else 0)


@router.post("/quizzes/{quiz_id}/submit", response_model=SubmitOut)
async def submit_quiz(quiz_id: int, body: SubmitIn, db: AsyncSession = Depends(get_db), user: User = Depends(get_current_user)):
    quiz = await _get_quiz_or_404(db, quiz_id)
    questions = {q.id: q for q in (await db.scalars(select(Question).where(Question.quiz_id == quiz_id))).all()}
    if not questions:
        raise HTTPException(status.HTTP_400_BAD_REQUEST, "У квізі немає питань")

    chosen: dict[int, int] = {}
    for a in body.answers:
        if a.question_id in questions and a.question_id not in chosen:
            chosen[a.question_id] = a.selected_option

    correct_count = score = 0
    for qid, selected in chosen.items():  # бали перераховуються на сервері
        if selected == questions[qid].correct_option:
            correct_count += 1
            score += questions[qid].points

    db.add(GameSession(user_id=user.id, quiz_id=quiz_id, score_earned=score))
    quiz.plays_count = Quiz.plays_count + 1
    user.total_score = User.total_score + score
    await db.commit()
    await db.refresh(user)
    return SubmitOut(
        score_earned=score, correct_count=correct_count, total_questions=len(questions),
        total_score=user.total_score, rank=await get_rank(db, user),
    )
