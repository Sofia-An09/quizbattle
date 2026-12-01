"""Наповнення БД тестовими даними: 520 квізів (~3000 питань) та 520 гравців.

Запуск (з папки backend):
    python seed.py            # додає дані, якщо БД порожня
    python seed.py --reset    # повністю перестворює таблиці
"""
import asyncio
import random
import sys

from sqlalchemy import func, select

from app.database import SessionLocal, engine
from app.models import Base, Question, Quiz, User
from app.security import hash_password

QUIZ_COUNT = 520
PLAYER_COUNT = 520

CATEGORIES = {
    "IT": ["Python", "Kotlin", "SQL", "Мережі", "Git", "Алгоритми", "Linux", "Docker"],
    "Історія": ["Історія України", "Середньовіччя", "Друга світова", "Козаччина", "Давній Рим"],
    "Наука": ["Фізика", "Хімія", "Біологія", "Астрономія", "Математика"],
    "Географія": ["Столиці", "Річки та гори", "Країни Європи", "Океани"],
    "Спорт": ["Футбол", "Олімпіади", "Теніс", "Баскетбол"],
    "Кіно": ["Класика кіно", "Мультфільми", "Серіали", "Режисери"],
}
DIFFICULTIES = ["easy", "medium", "hard"]
FIRST = ["Андрій", "Олена", "Марко", "Ірина", "Тарас", "Соломія", "Богдан", "Оксана", "Назар", "Дарина"]
LAST = ["Коваль", "Шевчук", "Бойко", "Мельник", "Ткач", "Кравчук", "Гринь", "Лисенко", "Попов", "Савчук"]


def make_question(topic: str, difficulty: str) -> Question:
    hi = {"easy": 10, "medium": 30, "hard": 90}[difficulty]
    a, b = random.randint(2, hi), random.randint(2, hi)
    op = random.choice(["+", "-", "×"])
    answer = {"+": a + b, "-": a - b, "×": a * b}[op]
    wrong: set[int] = set()
    while len(wrong) < 3:
        cand = answer + random.choice([-1, 1]) * random.randint(1, max(3, abs(answer) // 4 + 2))
        if cand != answer:
            wrong.add(cand)
    options = [answer, *wrong]
    random.shuffle(options)
    return Question(
        question_text=f"[{topic}] Тестове питання: скільки буде {a} {op} {b}?",
        option_a=str(options[0]), option_b=str(options[1]), option_c=str(options[2]), option_d=str(options[3]),
        correct_option=options.index(answer),
        points=random.choice([5, 10, 15, 20]),
    )


async def main(reset: bool) -> None:
    async with engine.begin() as conn:
        if reset:
            await conn.run_sync(Base.metadata.drop_all)
        await conn.run_sync(Base.metadata.create_all)

    async with SessionLocal() as db:
        if (await db.scalar(select(func.count(User.id)))) and not reset:
            print("БД вже містить дані. Використайте --reset, щоб перестворити.")
            return

        print("Хешування паролів...")
        admin_hash = await hash_password("Admin12345")
        player_hash = await hash_password("Player12345")

        admin = User(username="admin", email="admin@quizbattle.app", password_hash=admin_hash, role="admin")
        db.add(admin)
        db.add(User(username="demo", email="demo@quizbattle.app", password_hash=player_hash, total_score=0))
        for i in range(1, PLAYER_COUNT + 1):
            db.add(User(
                username=f"{random.choice(FIRST)}_{random.choice(LAST)}_{i:03d}",
                email=f"player{i:03d}@example.com",
                password_hash=player_hash,
                total_score=random.randint(0, 25000),
            ))
        await db.flush()

        print("Генерація квізів та питань...")
        for n in range(1, QUIZ_COUNT + 1):
            category = random.choice(list(CATEGORIES))
            topic = random.choice(CATEGORIES[category])
            difficulty = random.choice(DIFFICULTIES)
            quiz = Quiz(
                title=f"{topic}: набір №{n}",
                description=f"Тестовий квіз з теми «{topic}» ({category}).",
                category=category,
                difficulty=difficulty,
                created_by=admin.id,
                plays_count=random.randint(0, 5000),
            )
            quiz.questions = [make_question(topic, difficulty) for _ in range(random.randint(5, 8))]
            db.add(quiz)
            if n % 100 == 0:
                await db.flush()
        await db.commit()

        quizzes = await db.scalar(select(func.count(Quiz.id)))
        questions = await db.scalar(select(func.count(Question.id)))
        users = await db.scalar(select(func.count(User.id)))
        print(f"Готово: {users} користувачів, {quizzes} квізів, {questions} питань.")
        print("Адмін: admin / Admin12345   |   Гравець: demo / Player12345")
    await engine.dispose()


if __name__ == "__main__":
    asyncio.run(main("--reset" in sys.argv))
