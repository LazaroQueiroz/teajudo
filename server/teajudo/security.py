"""Senhas, tokens opacos, usuário atual, limite de tentativas e bloqueios."""

import hashlib
import secrets
import threading
from typing import Annotated

from argon2 import PasswordHasher
from argon2.exceptions import VerificationError
from fastapi import Depends
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from psycopg import Connection

from .db import DB
from .errors import fail

_hasher = PasswordHasher()  # argon2id
# Cada hash usa 64 MiB; limita o pico de memória sob rajadas.
_slots = threading.Semaphore(4)


def hash_password(password: str) -> str:
    with _slots:
        return _hasher.hash(password)


_DUMMY = _hasher.hash(secrets.token_urlsafe())


def check_password(stored: str | None, password: str) -> bool:
    """Com `stored=None` gasta o mesmo tempo, para não revelar se o e-mail existe."""
    with _slots:
        try:
            _hasher.verify(stored or _DUMMY, password)
        except VerificationError:
            return False
    return stored is not None


def new_token() -> str:
    return secrets.token_urlsafe(32)


def digest(value: str) -> bytes:
    return hashlib.sha256(value.encode()).digest()


USER_SQL = """
SELECT u.id, u.name, u.occupation, u.email, u.role, u.notifications, u.is_moderator,
       CASE WHEN u.role <> 'professional' OR p.user_id IS NULL THEN 'none'
            WHEN p.verified_at IS NULL THEN 'pending' ELSE 'verified' END AS professional_status
FROM users u LEFT JOIN professionals p ON p.user_id = u.id
"""

_bearer = HTTPBearer(auto_error=False)


def _current_user(conn: DB, credentials: Annotated[HTTPAuthorizationCredentials | None, Depends(_bearer)]) -> dict:
    user = None
    if credentials:
        user = conn.execute(
            USER_SQL
            + """JOIN sessions s ON s.user_id = u.id
            WHERE s.access_hash = %s AND s.access_expires_at > now() AND u.suspended_at IS NULL""",
            [digest(credentials.credentials)],
        ).fetchone()
    if not user:
        fail(401, "Sessão expirada. Entre novamente.", {"WWW-Authenticate": "Bearer"})
    return user


Me = Annotated[dict, Depends(_current_user)]


def not_blocked(column: str) -> str:
    """Condição SQL: o autor em `column` não foi bloqueado por %(me)s."""
    return f"NOT EXISTS (SELECT 1 FROM blocks b WHERE b.blocker_id = %(me)s AND b.blocked_id = {column})"


def blocked_between(conn: Connection, a: int, b: int) -> bool:
    return bool(
        conn.execute(
            "SELECT 1 FROM blocks WHERE (blocker_id, blocked_id) IN ((%(a)s, %(b)s), (%(b)s, %(a)s))",
            {"a": a, "b": b},
        ).fetchone()
    )


def throttle(conn: Connection, limits: list[tuple[str, int]], minutes: int = 15) -> list[int]:
    """Registra uma tentativa por chave (no banco, sobrevive a reinícios) e barra quem passou do limite.

    Faz commit antes de contar, para que rajadas concorrentes se enxerguem.
    """
    conn.execute("DELETE FROM rate_events WHERE at < now() - interval '1 day'")
    keys = [(digest(key), limit) for key, limit in limits]
    ids = [
        conn.execute("INSERT INTO rate_events (key) VALUES (%s) RETURNING id", [k]).fetchone()["id"] for k, _ in keys
    ]
    conn.commit()
    for key, limit in keys:
        count = conn.execute(
            "SELECT count(*) AS n FROM rate_events WHERE key = %s AND at > now() - make_interval(mins => %s)",
            [key, minutes],
        ).fetchone()["n"]
        if count > limit:
            conn.execute("DELETE FROM rate_events WHERE id = ANY(%s)", [ids])
            conn.commit()
            fail(429, "Muitas tentativas. Aguarde alguns minutos.", {"Retry-After": str(minutes * 60)})
    return ids
