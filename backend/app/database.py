from collections.abc import AsyncGenerator
from uuid import uuid4

from sqlalchemy.engine import make_url
from sqlalchemy.ext.asyncio import AsyncSession, async_sessionmaker, create_async_engine

from app.config import settings


def build_engine_args(raw_url: str):
    """Приводить будь-який Postgres URL (Supabase/Neon/Render) до формату asyncpg."""
    url = make_url(raw_url)
    kwargs: dict = {}
    if url.drivername in ("postgres", "postgresql", "postgresql+asyncpg"):
        url = url.set(drivername="postgresql+asyncpg", query={})  # asyncpg не знає ?sslmode=
        kwargs["pool_pre_ping"] = True
        if url.host not in (None, "localhost", "127.0.0.1"):
            kwargs["connect_args"] = {
                "ssl": "require",
                # потрібно для PgBouncer / Supabase transaction pooler
                "statement_cache_size": 0,
                "prepared_statement_cache_size": 0,
                "prepared_statement_name_func": lambda: f"__asyncpg_{uuid4()}__",
            }
    return url, kwargs


_url, _kwargs = build_engine_args(settings.database_url)
engine = create_async_engine(_url, **_kwargs)
SessionLocal = async_sessionmaker(engine, expire_on_commit=False)


async def get_db() -> AsyncGenerator[AsyncSession, None]:
    async with SessionLocal() as session:
        yield session
