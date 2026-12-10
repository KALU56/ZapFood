"""
Auth Package — Firebase ID token verification and role-based access dependencies.
"""

from __future__ import annotations

import logging
from typing import Callable

from fastapi import Depends, HTTPException, status
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from firebase_admin import auth as firebase_auth

from app.services.firebase_client import get_document, initialize_firebase, is_firebase_connected

logger = logging.getLogger(__name__)

# auto_error=False lets us consistently return 401 (with WWW-Authenticate) when missing
security_scheme = HTTPBearer(auto_error=False)


async def verify_firebase_token(token: str) -> dict:
    """
    Verify a Firebase ID token and load the user's authoritative role from users/{uid}.
    Raises HTTP 401 if verification fails or uid is missing.
    """
    if not is_firebase_connected():
        initialize_firebase()

    try:
        decoded = firebase_auth.verify_id_token(token)
    except Exception as exc:
        logger.warning(f"Firebase ID token verification failed: {exc}")
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Invalid or expired authentication token",
            headers={"WWW-Authenticate": "Bearer"},
        )

    uid = decoded.get("uid") or decoded.get("user_id") or decoded.get("sub")
    if not uid:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Authentication token missing uid",
            headers={"WWW-Authenticate": "Bearer"},
        )

    user_doc = await get_document("users", uid)
    role = (user_doc or {}).get("role")
    return {
        "uid": uid,
        "role": role,
        "email": decoded.get("email"),
    }


async def require_auth(
    credentials: HTTPAuthorizationCredentials | None = Depends(security_scheme),
) -> dict:
    """
    FastAPI dependency requiring a valid Firebase ID Bearer token.
    Returns {"uid": ..., "role": ..., "email": ...}. Raises 401 if missing or invalid.
    """
    if (
        credentials is None
        or credentials.scheme.lower() != "bearer"
        or not credentials.credentials.strip()
    ):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Authentication required",
            headers={"WWW-Authenticate": "Bearer"},
        )

    return await verify_firebase_token(credentials.credentials.strip())


async def get_current_user(
    credentials: HTTPAuthorizationCredentials | None = Depends(security_scheme),
) -> dict:
    """
    Backwards-compatible alias that verifies the Bearer token when present
    and enforces authentication via require_auth.
    """
    return await require_auth(credentials)


def require_roles(*allowed_roles: str) -> Callable:
    """
    Build a FastAPI dependency that enforces one of [allowed_roles] from users/{uid}.
    Raises HTTP 403 if the authenticated user's role is not permitted.
    """
    async def _role_checker(user: dict = Depends(require_auth)) -> dict:
        role = user.get("role")
        if role not in allowed_roles:
            raise HTTPException(
                status_code=status.HTTP_403_FORBIDDEN,
                detail="Forbidden: insufficient role permissions",
            )
        return user

    return _role_checker


require_vendor = require_roles("VENDOR")
