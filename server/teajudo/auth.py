from typing import Literal

from fastapi import APIRouter, Request
from psycopg import Connection
from pydantic import BaseModel

from . import config
from .db import DB, audit
from .errors import Text, fail
from .me import user_out
from .security import USER_SQL, check_password, digest, hash_password, new_token, throttle

router = APIRouter(prefix="/auth")

BAD_SESSION = "Sessão expirada. Entre novamente."


class Register(BaseModel):
    name: Text(1, 80)
    occupation: Text(0, 80) = ""
    email: Text(3, 254)
    password: Text(8, 128, strip=False)
    role: Literal["family", "professional"]
    consentVersion: Text(1, 20)
    adult: Literal[True]


class Login(BaseModel):
    email: Text(0, 254)
    password: Text(0, 128, strip=False)


class Refresh(BaseModel):
    refreshToken: Text(1, 200)


def _issue(conn: Connection, session_id: int, user_id: int, access: str) -> dict:
    refresh = new_token()
    conn.execute(
        "INSERT INTO refresh_tokens (token_hash, session_id, expires_at)"
        " VALUES (%s, %s, now() + make_interval(days => %s))",
        [digest(refresh), session_id, config.REFRESH_TTL_DAYS],
    )
    user = conn.execute(USER_SQL + "WHERE u.id = %s", [user_id]).fetchone()
    return {"accessToken": access, "refreshToken": refresh, "expiresIn": config.ACCESS_TTL, "user": user_out(user)}


def _new_session(conn: Connection, user_id: int) -> dict:
    # Limpa sessões mortas do próprio usuário.
    conn.execute(
        """DELETE FROM sessions s WHERE user_id = %s AND NOT EXISTS (
               SELECT 1 FROM refresh_tokens r
               WHERE r.session_id = s.id AND r.used_at IS NULL AND r.expires_at > now())""",
        [user_id],
    )
    access = new_token()
    session = conn.execute(
        """INSERT INTO sessions (user_id, access_hash, access_expires_at)
           VALUES (%s, %s, now() + make_interval(secs => %s)) RETURNING id""",
        [user_id, digest(access), config.ACCESS_TTL],
    ).fetchone()
    return _issue(conn, session["id"], user_id, access)


@router.post("/register", status_code=201)
def register(data: Register, request: Request, conn: DB):
    email = data.email.lower()
    local, _, domain = email.partition("@")
    if not local or "." not in domain or any(c.isspace() for c in email):
        fail(422, "E-mail inválido.")
    if data.consentVersion != config.CONSENT_VERSION:
        fail(422, "Atualize o aplicativo para aceitar os termos atuais.")
    throttle(conn, [(f"register:{request.client.host}", 20)], minutes=60)
    user = conn.execute(
        """INSERT INTO users (name, occupation, email, password_hash, role, consent_version)
           VALUES (%s, %s, %s, %s, %s, %s) ON CONFLICT (email) DO NOTHING RETURNING id""",
        [data.name, data.occupation, email, hash_password(data.password), data.role, data.consentVersion],
    ).fetchone()
    if not user:
        fail(409, "Já existe uma conta com esse e-mail.")
    return _new_session(conn, user["id"])


@router.post("/login")
def login(data: Login, request: Request, conn: DB):
    email, ip = data.email.lower(), request.client.host
    attempt = throttle(conn, [(f"login:{email}|{ip}", 5), (f"login-email:{email}", 50), (f"login-ip:{ip}", 30)])
    user = conn.execute("SELECT id, password_hash, suspended_at FROM users WHERE email = %s", [email]).fetchone()
    if not check_password(user and user["password_hash"], data.password):
        fail(401, "E-mail ou senha incorretos.")
    conn.execute(
        "DELETE FROM rate_events WHERE id = ANY(%s) OR key IN (%s, %s)",
        [attempt, digest(f"login:{email}|{ip}"), digest(f"login-email:{email}")],
    )
    if user["suspended_at"]:
        fail(403, "Conta suspensa pela moderação.")
    return _new_session(conn, user["id"])


@router.post("/refresh")
def refresh(data: Refresh, conn: DB):
    token = conn.execute(
        """SELECT r.session_id, r.used_at, r.expires_at > now() AS alive, s.user_id, u.suspended_at
           FROM refresh_tokens r JOIN sessions s ON s.id = r.session_id JOIN users u ON u.id = s.user_id
           WHERE r.token_hash = %s FOR UPDATE OF r""",
        [digest(data.refreshToken)],
    ).fetchone()
    if token and token["used_at"]:  # reuso: alguém copiou o token; derruba a família inteira
        conn.execute("DELETE FROM sessions WHERE id = %s", [token["session_id"]])
        audit(conn, "sistema", "session.reuse_revoked", "user", token["user_id"])
        conn.commit()
    if not token or token["used_at"] or not token["alive"] or token["suspended_at"]:
        fail(401, BAD_SESSION)
    conn.execute("UPDATE refresh_tokens SET used_at = now() WHERE token_hash = %s", [digest(data.refreshToken)])
    conn.execute("DELETE FROM refresh_tokens WHERE session_id = %s AND expires_at < now()", [token["session_id"]])
    access = new_token()
    conn.execute(
        "UPDATE sessions SET access_hash = %s, access_expires_at = now() + make_interval(secs => %s) WHERE id = %s",
        [digest(access), config.ACCESS_TTL, token["session_id"]],
    )
    return _issue(conn, token["session_id"], token["user_id"], access)


@router.post("/logout", status_code=204)
def logout(data: Refresh, conn: DB):
    conn.execute(
        "DELETE FROM sessions WHERE id IN (SELECT session_id FROM refresh_tokens WHERE token_hash = %s)",
        [digest(data.refreshToken)],
    )
