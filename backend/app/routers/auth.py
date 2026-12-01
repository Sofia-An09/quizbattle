from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy import or_, select
from sqlalchemy.ext.asyncio import AsyncSession

from app.database import get_db
from app.models import User
from app.schemas import AuthOut, LoginIn, RefreshIn, RegisterIn
from app.security import create_token, decode_token, hash_password, verify_password
from app.utils import user_out

router = APIRouter(prefix="/auth", tags=["auth"])


async def _auth_response(db: AsyncSession, user: User) -> AuthOut:
    return AuthOut(
        access_token=create_token(user.id, "access"),
        refresh_token=create_token(user.id, "refresh"),
        user=await user_out(db, user),
    )


@router.post("/register", response_model=AuthOut, status_code=status.HTTP_201_CREATED)
async def register(body: RegisterIn, db: AsyncSession = Depends(get_db)):
    email = body.email.lower()
    exists = await db.scalar(
        select(User.id).where(or_(User.username == body.username, User.email == email))
    )
    if exists:
        raise HTTPException(status.HTTP_409_CONFLICT, "Користувач з таким логіном або email вже існує")
    user = User(username=body.username, email=email, password_hash=await hash_password(body.password), role="user")
    db.add(user)
    await db.commit()
    await db.refresh(user)
    return await _auth_response(db, user)


@router.post("/login", response_model=AuthOut)
async def login(body: LoginIn, db: AsyncSession = Depends(get_db)):
    ident = body.login.strip()
    user = await db.scalar(select(User).where(or_(User.username == ident, User.email == ident.lower())))
    if user is None or not await verify_password(body.password, user.password_hash):
        raise HTTPException(status.HTTP_401_UNAUTHORIZED, "Невірний логін або пароль")
    return await _auth_response(db, user)


@router.post("/refresh", response_model=AuthOut)
async def refresh(body: RefreshIn, db: AsyncSession = Depends(get_db)):
    user_id = decode_token(body.refresh_token, "refresh")
    user = await db.get(User, user_id) if user_id else None
    if user is None:
        raise HTTPException(status.HTTP_401_UNAUTHORIZED, "Refresh-токен недійсний, увійдіть знову")
    return await _auth_response(db, user)
