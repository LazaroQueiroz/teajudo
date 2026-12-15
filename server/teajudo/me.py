from fastapi import APIRouter
from pydantic import BaseModel

from .db import DB, audit, iso
from .errors import Text, fail
from .feed import select_posts
from .pagination import MAX_BIGINT, Paging
from .security import USER_SQL, Me, check_password, throttle

router = APIRouter(prefix="/me")


def user_out(row: dict) -> dict:
    return {
        "id": str(row["id"]),
        "name": row["name"],
        "occupation": row["occupation"],
        "email": row["email"],
        "role": row["role"],
        "professionalStatus": row["professional_status"],
        "notifications": row["notifications"],
    }


class Profile(BaseModel):
    name: Text(1, 80) | None = None
    occupation: Text(0, 80) | None = None
    notifications: bool | None = None


class Password(BaseModel):
    password: Text(0, 128, strip=False)


class Credentials(BaseModel):
    specialty: Text(1, 80)
    council: Text(1, 20)
    registry: Text(1, 30)


@router.get("")
def show(me: Me):
    return user_out(me)


@router.patch("")
def update(data: Profile, me: Me, conn: DB):
    # O selo vale para o nome conferido: nome novo volta para "pending".
    conn.execute(
        """UPDATE professionals p SET verified_at = NULL FROM users u
           WHERE u.id = p.user_id AND u.id = %s AND u.name <> %s""",
        [me["id"], data.name],
    )
    conn.execute(
        """UPDATE users SET name = coalesce(%s, name), occupation = coalesce(%s, occupation),
           notifications = coalesce(%s, notifications) WHERE id = %s""",
        [data.name, data.occupation, data.notifications, me["id"]],
    )
    return user_out(conn.execute(USER_SQL + "WHERE u.id = %s", [me["id"]]).fetchone())


@router.delete("", status_code=204)
def delete_account(data: Password, me: Me, conn: DB):
    throttle(conn, [(f"delete:{me['id']}", 5)])
    stored = conn.execute("SELECT password_hash FROM users WHERE id = %s", [me["id"]]).fetchone()
    if not check_password(stored["password_hash"], data.password):
        fail(403, "Senha incorreta.")  # 403 e não 401: o token é válido, o app não deve renovar
    audit(conn, f"user:{me['id']}", "account.delete", "user", me["id"])
    conn.execute("DELETE FROM users WHERE id = %s", [me["id"]])  # o resto sai em cascata


EXPORT = {
    "account": "SELECT id, name, occupation, email, role, notifications, consent_version, consented_at, created_at"
    " FROM users WHERE id = %(me)s",
    "professional": "SELECT specialty, council, registry, verified_at FROM professionals WHERE user_id = %(me)s",
    "posts": "SELECT id, title, body, created_at, removed_at FROM posts WHERE author_id = %(me)s ORDER BY id",
    "comments": "SELECT id, post_id, text, created_at, removed_at FROM comments WHERE author_id = %(me)s ORDER BY id",
    "messages": "SELECT id, chat_id, text, created_at, removed_at FROM messages WHERE sender_id = %(me)s ORDER BY id",
    "chats": "SELECT chat_id, last_read_id FROM chat_members WHERE user_id = %(me)s ORDER BY chat_id",
    "likes": "SELECT post_id FROM likes WHERE user_id = %(me)s ORDER BY post_id",
    "saved": "SELECT post_id FROM saves WHERE user_id = %(me)s ORDER BY post_id",
    "blocks": "SELECT blocked_id FROM blocks WHERE blocker_id = %(me)s ORDER BY blocked_id",
    "reports": "SELECT target_type, target_id, reason, created_at, resolved_at FROM reports"
    " WHERE reporter_id = %(me)s ORDER BY id",
}


def _plain(row: dict) -> dict:
    out = {}
    for key, value in row.items():
        if value is None:
            continue
        head, *tail = key.split("_")
        if hasattr(value, "isoformat"):
            value = iso(value)
        elif key == "id" or key.endswith("_id"):
            value = str(value)
        out[head + "".join(t.title() for t in tail)] = value
    return out


@router.get("/export")
def export(me: Me, conn: DB):
    return {name: [_plain(r) for r in conn.execute(sql, {"me": me["id"]})] for name, sql in EXPORT.items()}


@router.get("/saved")
def saved(me: Me, conn: DB, page: Paging):
    [before] = page.after(MAX_BIGINT)
    where = "p.id < %(before)s AND EXISTS (SELECT 1 FROM saves s WHERE s.post_id = p.id AND s.user_id = %(me)s)"
    return select_posts(conn, me, page, where, {"before": before})


@router.put("/professional")
def professional(data: Credentials, me: Me, conn: DB):
    if me["role"] != "professional":
        fail(403, "Só contas profissionais podem enviar registro.")
    conn.execute(
        """INSERT INTO professionals (user_id, specialty, council, registry) VALUES (%s, %s, %s, %s)
           ON CONFLICT (user_id) DO UPDATE SET specialty = excluded.specialty, council = excluded.council,
           registry = excluded.registry, verified_at = NULL""",
        [me["id"], data.specialty, data.council, data.registry],
    )
    return user_out(conn.execute(USER_SQL + "WHERE u.id = %s", [me["id"]]).fetchone())
