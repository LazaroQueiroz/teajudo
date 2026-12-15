"""Grupos, conversas diretas e mensagens. Só participantes leem e escrevem."""

from uuid import UUID

from fastapi import APIRouter
from psycopg import Connection
from pydantic import BaseModel

from .db import DB, iso
from .errors import NOT_FOUND, Text, fail, parse_id
from .feed import AUTHOR_COLS, author_join, author_out
from .pagination import MAX_BIGINT, Paging
from .security import Me, blocked_between, not_blocked

router = APIRouter(prefix="/chats")

MESSAGES = (
    f"SELECT m.id, m.client_id, m.sender_id, m.text, m.created_at, {AUTHOR_COLS}"
    f" FROM messages m {author_join('m.sender_id')}"
)

# Visível para mim: não removida e de alguém que não bloqueei.
VISIBLE = f"m.removed_at IS NULL AND {not_blocked('m.sender_id')}"

# Todos os grupos e as minhas diretas, da atividade mais recente para a mais antiga.
CHATS = f"""
WITH mine AS (
    SELECT c.id, c.kind, c.name, me.user_id IS NOT NULL AS joined, me.last_read_id,
           o.name AS other_name,
           CASE WHEN pr.verified_at IS NOT NULL THEN o.id END AS professional_id
    FROM chats c
    LEFT JOIN chat_members me ON me.chat_id = c.id AND me.user_id = %(me)s
    LEFT JOIN users o ON o.id = CASE WHEN c.user_low = %(me)s THEN c.user_high ELSE c.user_low END
    LEFT JOIN professionals pr ON pr.user_id = o.id
    WHERE (c.kind = 'group' OR me.user_id IS NOT NULL) AND (%(chat)s::bigint IS NULL OR c.id = %(chat)s)
), ranked AS (
    SELECT mine.*,
           CASE WHEN joined THEN coalesce((SELECT max(m.id) FROM messages m
                WHERE m.chat_id = mine.id AND {VISIBLE}), 0) ELSE 0 END AS last_id
    FROM mine
)
SELECT r.*, (SELECT count(*) FROM messages m WHERE r.joined AND m.chat_id = r.id AND m.id > r.last_read_id
             AND m.sender_id <> %(me)s AND {VISIBLE}) AS unread
FROM ranked r
WHERE (r.last_id, r.id) < (%(last)s, %(id)s)
ORDER BY r.last_id DESC, r.id DESC LIMIT %(limit)s
"""


def message_out(row: dict, me: dict) -> dict:
    mine = row["sender_id"] == me["id"]
    out = {
        "id": str(row["id"]),
        "sender": author_out(row),
        "text": row["text"],
        "createdAt": iso(row["created_at"]),
        "mine": mine,
    }
    if mine:
        out["clientId"] = str(row["client_id"])
    return out


def _chats(conn: Connection, me: dict, limit: int, after=(MAX_BIGINT, MAX_BIGINT), chat=None) -> list[dict]:
    rows = conn.execute(CHATS, {"me": me["id"], "chat": chat, "last": after[0], "id": after[1], "limit": limit})
    rows = rows.fetchall()
    last = {
        m["id"]: message_out(m, me)
        for m in conn.execute(MESSAGES + " WHERE m.id = ANY(%s)", [[r["last_id"] for r in rows if r["last_id"]]])
    }
    for row in rows:
        row["last_message"] = last.get(row["last_id"])
    return rows


def chat_out(row: dict) -> dict:
    out = {
        "id": str(row["id"]),
        "kind": row["kind"],
        "name": row["name"] if row["kind"] == "group" else row["other_name"],
        "joined": row["joined"],
        "unreadCount": row["unread"],
    }
    if row["last_message"]:
        out["lastMessage"] = row["last_message"]
    if row["professional_id"]:
        out["professionalId"] = str(row["professional_id"])
    return out


def _chat(conn: Connection, me: dict, raw_id: str) -> dict:
    """Grupos são visíveis a todos; conversa direta alheia não existe (404)."""
    row = conn.execute(
        """SELECT c.id, c.kind, c.user_low, c.user_high, m.user_id IS NOT NULL AS joined
           FROM chats c LEFT JOIN chat_members m ON m.chat_id = c.id AND m.user_id = %s WHERE c.id = %s""",
        [me["id"], parse_id(raw_id)],
    ).fetchone()
    if not row or (row["kind"] == "direct" and not row["joined"]):
        fail(404, NOT_FOUND)
    return row


def _member_chat(conn: Connection, me: dict, raw_id: str) -> dict:
    chat = _chat(conn, me, raw_id)
    if not chat["joined"]:
        fail(403, "Entre no grupo para ver e enviar mensagens.")
    return chat


def _group(conn: Connection, me: dict, raw_id: str) -> dict:
    chat = _chat(conn, me, raw_id)
    if chat["kind"] != "group":
        fail(403, "Só é possível entrar ou sair de grupos.")
    return chat


class OpenChat(BaseModel):
    professionalId: Text(1, 20)


class NewMessage(BaseModel):
    clientId: UUID
    text: Text(1, 2000)


class ReadUpTo(BaseModel):
    messageId: Text(1, 20)


@router.get("")
def list_chats(me: Me, conn: DB, page: Paging):
    after = page.after(MAX_BIGINT, MAX_BIGINT)
    rows = _chats(conn, me, page.limit + 1, after)
    return page.result(rows, chat_out, key=lambda r: [r["last_id"], r["id"]])


@router.post("")
def open_direct(data: OpenChat, me: Me, conn: DB):
    other = parse_id(data.professionalId)
    if other == me["id"]:
        fail(422, "Não é possível conversar consigo mesmo.")
    if not conn.execute(
        """SELECT 1 FROM professionals p JOIN users u ON u.id = p.user_id
           WHERE p.user_id = %s AND p.verified_at IS NOT NULL AND u.suspended_at IS NULL""",
        [other],
    ).fetchone():
        fail(404, "Profissional não encontrado.")
    if blocked_between(conn, me["id"], other):
        fail(403, "Não é possível conversar com esta pessoa.")
    pair = sorted([me["id"], other])
    chat = conn.execute(
        """INSERT INTO chats (kind, user_low, user_high) VALUES ('direct', %s, %s)
           ON CONFLICT (user_low, user_high) DO UPDATE SET kind = 'direct' RETURNING id""",
        pair,
    ).fetchone()["id"]
    conn.execute(
        "INSERT INTO chat_members (chat_id, user_id) VALUES (%s, %s), (%s, %s) ON CONFLICT DO NOTHING",
        [chat, pair[0], chat, pair[1]],
    )
    return chat_out(_chats(conn, me, 1, chat=chat)[0])


@router.put("/{id}/membership", status_code=204)
def join(id: str, me: Me, conn: DB):
    chat = _group(conn, me, id)
    # Quem entra não recebe o histórico inteiro como não lido.
    conn.execute(
        """INSERT INTO chat_members (chat_id, user_id, last_read_id)
           SELECT %(chat)s, %(me)s, coalesce(max(id), 0) FROM messages WHERE chat_id = %(chat)s
           ON CONFLICT DO NOTHING""",
        {"chat": chat["id"], "me": me["id"]},
    )


@router.delete("/{id}/membership", status_code=204)
def leave(id: str, me: Me, conn: DB):
    chat = _group(conn, me, id)
    conn.execute("DELETE FROM chat_members WHERE chat_id = %s AND user_id = %s", [chat["id"], me["id"]])


@router.get("/{id}/messages")
def list_messages(id: str, me: Me, conn: DB, page: Paging):
    chat = _member_chat(conn, me, id)
    [before] = page.after(MAX_BIGINT)
    rows = conn.execute(
        MESSAGES
        + f" WHERE m.chat_id = %(chat)s AND m.id < %(before)s AND {VISIBLE} ORDER BY m.id DESC LIMIT %(limit)s",
        {"chat": chat["id"], "before": before, "me": me["id"], "limit": page.limit + 1},
    ).fetchall()
    return page.result(rows, lambda r: message_out(r, me))


@router.post("/{id}/messages", status_code=201)
def send(id: str, data: NewMessage, me: Me, conn: DB):
    chat = _member_chat(conn, me, id)
    if chat["kind"] == "direct":
        other = chat["user_high"] if chat["user_low"] == me["id"] else chat["user_low"]
        if blocked_between(conn, me["id"], other):
            fail(403, "Não é possível conversar com esta pessoa.")
    conn.execute(
        """INSERT INTO messages (chat_id, sender_id, client_id, text) VALUES (%s, %s, %s, %s)
           ON CONFLICT (sender_id, client_id) DO NOTHING""",
        [chat["id"], me["id"], data.clientId, data.text],
    )
    row = conn.execute(
        MESSAGES + " WHERE m.sender_id = %s AND m.client_id = %s AND m.chat_id = %s",
        [me["id"], data.clientId, chat["id"]],
    ).fetchone()
    if not row:
        fail(409, "Este identificador de mensagem já foi usado em outra conversa.")
    return message_out(row, me)


@router.put("/{id}/read", status_code=204)
def mark_read(id: str, data: ReadUpTo, me: Me, conn: DB):
    chat = _member_chat(conn, me, id)
    message = parse_id(data.messageId)
    if not conn.execute("SELECT 1 FROM messages WHERE id = %s AND chat_id = %s", [message, chat["id"]]).fetchone():
        fail(404, NOT_FOUND)
    conn.execute(
        "UPDATE chat_members SET last_read_id = greatest(last_read_id, %s) WHERE chat_id = %s AND user_id = %s",
        [message, chat["id"], me["id"]],
    )
