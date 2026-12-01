from datetime import datetime
from typing import Generic, Literal, TypeVar

from pydantic import BaseModel, ConfigDict, EmailStr, Field

T = TypeVar("T")
Difficulty = Literal["easy", "medium", "hard"]


class ORM(BaseModel):
    model_config = ConfigDict(from_attributes=True)


# ---------- auth / users ----------
class RegisterIn(BaseModel):
    username: str = Field(min_length=3, max_length=50)
    email: EmailStr
    password: str = Field(min_length=6, max_length=72)


class LoginIn(BaseModel):
    login: str = Field(min_length=1)  # username або email
    password: str = Field(min_length=1, max_length=72)


class RefreshIn(BaseModel):
    refresh_token: str


class UserOut(ORM):
    id: int
    username: str
    email: str
    role: str
    total_score: int
    rank: int | None = None


class AuthOut(BaseModel):
    access_token: str
    refresh_token: str
    token_type: str = "bearer"
    user: UserOut


class HistoryOut(BaseModel):
    id: int
    quiz_id: int
    quiz_title: str
    score_earned: int
    completed_at: datetime


# ---------- quizzes / questions ----------
class QuestionIn(BaseModel):
    question_text: str = Field(min_length=1)
    option_a: str = Field(min_length=1, max_length=300)
    option_b: str = Field(min_length=1, max_length=300)
    option_c: str = Field(min_length=1, max_length=300)
    option_d: str = Field(min_length=1, max_length=300)
    correct_option: int = Field(ge=0, le=3)
    points: int = Field(default=10, ge=1, le=1000)


class QuestionOut(ORM):
    id: int
    quiz_id: int
    question_text: str
    option_a: str
    option_b: str
    option_c: str
    option_d: str
    correct_option: int | None = None  # None для звичайних гравців
    points: int


class QuizIn(BaseModel):
    title: str = Field(min_length=1, max_length=200)
    description: str = ""
    category: str = Field(min_length=1, max_length=50)
    difficulty: Difficulty


class QuizCreate(QuizIn):
    questions: list[QuestionIn] = []


class QuizOut(BaseModel):
    id: int
    title: str
    description: str
    category: str
    difficulty: str
    questions_count: int
    plays_count: int
    created_at: datetime


class QuizDetail(QuizOut):
    questions: list[QuestionOut]


class Page(BaseModel, Generic[T]):
    items: list[T]
    page: int
    limit: int
    total: int
    has_next: bool


# ---------- gameplay ----------
class AnswerIn(BaseModel):
    question_id: int
    selected_option: int = Field(ge=-1, le=3)  # -1 = час вийшов


class SubmitIn(BaseModel):
    answers: list[AnswerIn]


class SubmitOut(BaseModel):
    score_earned: int
    correct_count: int
    total_questions: int
    total_score: int
    rank: int


class CheckIn(BaseModel):
    selected_option: int = Field(ge=-1, le=3)


class CheckOut(BaseModel):
    correct: bool
    correct_option: int
    points_earned: int


class LeaderboardEntry(BaseModel):
    rank: int
    user_id: int
    username: str
    total_score: int
