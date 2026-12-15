"""Denúncias, bloqueios e as ações de moderação usadas pela CLI."""

from typing import Literal

from fastapi import APIRouter
from psycopg import Connection
from pydantic import BaseModel

from .db import DB, audit
from .errors import NOT_FOUND, Text, fail, parse_id
from .feed import visible_post
from .security import Me, not_blocked, throttle

router = APIRouter()

CONTENT = {"post": "posts", "comment": "comments", "message": "messages"}


class Report(BaseModel):
    targetType: Literal["post", "comment", "message", "user"]
    targetId: Text(1, 20)
    reason: Text(1, 500)


def _check_target(conn: Connection, me: dict, kind: str, target: int) -> None:
    """Só se denuncia o que se consegue ver; o resto é 404."""
    params = {"id": target, "me": me["id"]}
    if kind == "post":
        return visible_post(conn, me, target)
    if kind == "comment":
        row = conn.execute(
            f"SELECT post_id FROM comments c WHERE id = %(id)s AND removed_at IS NULL AND {not_blocked('c.author_id')}",
            params,
        ).fetchone()
        if row:
            return visible_post(conn, me, row["post_id"])
    elif kind == "message":
        if conn.execute(
            f"""SELECT 1 FROM messages m JOIN chat_members cm ON cm.chat_id = m.chat_id AND cm.user_id = %(me)s
                WHERE m.id = %(id)s AND m.removed_at IS NULL AND {not_blocked("m.sender_id")}""",
            params,
        ).fetchone():
            return
    elif conn.execute("SELECT 1 FROM users WHERE id = %(id)s AND id <> %(me)s", params).fetchone():
        return
    fail(404, NOT_FOUND)


@router.post("/reports", status_code=201)
def report(data: Report, me: Me, conn: DB):
    target = parse_id(data.targetId)
    _check_target(conn, me, data.targetType, target)
    throttle(conn, [(f"report:{me['id']}", 30)], minutes=60)
    conn.execute(
        "INSERT INTO reports (reporter_id, target_type, target_id, reason) VALUES (%s, %s, %s, %s)",
        [me["id"], data.targetType, target, data.reason],
    )


@router.put("/users/{id}/block", status_code=204)
def block(id: str, me: Me, conn: DB):
    other = parse_id(id)
    if other == me["id"]:
        fail(422, "Não é possível bloquear a si mesmo.")
    if not conn.execute("SELECT 1 FROM users WHERE id = %s FOR SHARE", [other]).fetchone():
        fail(404, NOT_FOUND)
    conn.execute(
        "INSERT INTO blocks (blocker_id, blocked_id) VALUES (%s, %s) ON CONFLICT DO NOTHING", [me["id"], other]
    )


@router.delete("/users/{id}/block", status_code=204)
def unblock(id: str, me: Me, conn: DB):
    conn.execute("DELETE FROM blocks WHERE blocker_id = %s AND blocked_id = %s", [me["id"], parse_id(id)])


# ---- ações administrativas: devolvem False quando o alvo não existe ----

ADMIN = "admin-cli"


def resolve_report(conn: Connection, report_id: int, note: str) -> bool:
    done = conn.execute(
        "UPDATE reports SET resolved_at = now(), note = %s WHERE id = %s AND resolved_at IS NULL", [note, report_id]
    ).rowcount
    if done:
        audit(conn, ADMIN, "report.resolve", "report", report_id)
    return bool(done)


def remove_content(conn: Connection, kind: str, target: int) -> bool:
    done = conn.execute(
        f"UPDATE {CONTENT[kind]} SET removed_at = now() WHERE id = %s AND removed_at IS NULL", [target]
    ).rowcount
    if done:
        audit(conn, ADMIN, "content.remove", kind, target)
    return bool(done)


def set_suspended(conn: Connection, user_id: int, suspended: bool) -> bool:
    done = conn.execute(
        "UPDATE users SET suspended_at = CASE WHEN %s THEN now() END WHERE id = %s", [suspended, user_id]
    ).rowcount
    if done:
        if suspended:
            conn.execute("DELETE FROM sessions WHERE user_id = %s", [user_id])
        audit(conn, ADMIN, "user.suspend" if suspended else "user.unsuspend", "user", user_id)
    return bool(done)


def verify_professional(conn: Connection, user_id: int) -> bool:
    done = conn.execute("UPDATE professionals SET verified_at = now() WHERE user_id = %s", [user_id]).rowcount
    if done:
        audit(conn, ADMIN, "professional.verify", "user", user_id)
    return bool(done)


def promote_moderator(conn: Connection, user_id: int) -> bool:
    done = conn.execute("UPDATE users SET is_moderator = true WHERE id = %s", [user_id]).rowcount
    if done:
        audit(conn, ADMIN, "user.promote", "user", user_id)
    return bool(done)
