"""Publicações, curtidas, salvos e comentários."""

from typing import Annotated

from fastapi import APIRouter, Query
from psycopg import Connection
from pydantic import AfterValidator, BaseModel

from .db import DB, audit, iso
from .errors import NOT_FOUND, Text, clean, fail, parse_id
from .pagination import MAX_BIGINT, Page, Paging
from .security import Me, not_blocked

router = APIRouter()

# Autor de publicação, comentário ou mensagem: `u` é users e `pr` é professionals.
AUTHOR_COLS = (
    "u.id AS author_id, u.name AS author_name, u.occupation AS author_occupation,"
    " pr.verified_at IS NOT NULL AS author_verified"
)


def author_join(column: str) -> str:
    return f"JOIN users u ON u.id = {column} LEFT JOIN professionals pr ON pr.user_id = u.id"


def author_out(row: dict) -> dict:
    return {
        "id": str(row["author_id"]),
        "name": row["author_name"],
        "occupation": row["author_occupation"],
        "verified": row["author_verified"],
    }


def post_out(row: dict) -> dict:
    return {
        "id": str(row["id"]),
        "author": author_out(row),
        "title": row["title"],
        "body": row["body"],
        "createdAt": iso(row["created_at"]),
        "likeCount": row["like_count"],
        "commentCount": row["comment_count"],
        "liked": row["liked"],
        "saved": row["saved"],
    }


def comment_out(row: dict) -> dict:
    return {"id": str(row["id"]), "author": author_out(row), "text": row["text"], "createdAt": iso(row["created_at"])}


def _post_query(where: str) -> str:
    return f"""
    SELECT p.id, p.title, p.body, p.created_at, {AUTHOR_COLS},
           (SELECT count(*) FROM likes l WHERE l.post_id = p.id) AS like_count,
           (SELECT count(*) FROM comments c WHERE c.post_id = p.id AND c.removed_at IS NULL
                AND {not_blocked("c.author_id")}) AS comment_count,
           EXISTS (SELECT 1 FROM likes l WHERE l.post_id = p.id AND l.user_id = %(me)s) AS liked,
           EXISTS (SELECT 1 FROM saves s WHERE s.post_id = p.id AND s.user_id = %(me)s) AS saved
    FROM posts p {author_join("p.author_id")}
    WHERE p.removed_at IS NULL AND {not_blocked("p.author_id")} AND {where}
    ORDER BY p.id DESC LIMIT %(limit)s"""


def select_posts(conn: Connection, me: dict, page: Page, where: str, params: dict) -> dict:
    rows = conn.execute(_post_query(where), {**params, "me": me["id"], "limit": page.limit + 1}).fetchall()
    return page.result(rows, post_out)


def _one_post(conn: Connection, me: dict, post_id: int) -> dict:
    row = conn.execute(_post_query("p.id = %(id)s"), {"id": post_id, "me": me["id"], "limit": 1}).fetchone()
    if not row:
        fail(404, NOT_FOUND)
    return row


def visible_post(conn: Connection, me: dict, post_id: int) -> None:
    """404 se não existe, foi removida ou é de alguém bloqueado. Trava a linha até o fim da transação."""
    if not conn.execute(
        f"""SELECT 1 FROM posts p WHERE p.id = %(id)s AND p.removed_at IS NULL
            AND {not_blocked("p.author_id")} FOR SHARE""",
        {"id": post_id, "me": me["id"]},
    ).fetchone():
        fail(404, NOT_FOUND)


class NewPost(BaseModel):
    title: Text(1, 120)
    body: Text(1, 5000)


class NewComment(BaseModel):
    text: Text(1, 500)


@router.get("/posts")
def list_posts(me: Me, conn: DB, page: Paging, q: Annotated[str, Query(max_length=100), AfterValidator(clean)] = ""):
    [before] = page.after(MAX_BIGINT)
    # shortcut: varredura sequencial; criar índice pg_trgm se passar de alguns milhares de publicações.
    where = "p.id < %(before)s"
    if q.strip():
        where += " AND strpos(lower(unaccent(concat_ws(' ', p.title, p.body, u.name))), lower(unaccent(%(q)s))) > 0"
    return select_posts(conn, me, page, where, {"before": before, "q": q.strip()})


@router.post("/posts", status_code=201)
def create_post(data: NewPost, me: Me, conn: DB):
    if me["professional_status"] != "verified":
        fail(403, "Só profissionais verificados podem publicar.")
    row = conn.execute(
        "INSERT INTO posts (author_id, title, body) VALUES (%s, %s, %s) RETURNING id", [me["id"], data.title, data.body]
    ).fetchone()
    return post_out(_one_post(conn, me, row["id"]))


@router.get("/posts/{id}")
def show_post(id: str, me: Me, conn: DB):
    return post_out(_one_post(conn, me, parse_id(id)))


def _delete_content(conn: Connection, me: dict, table: str, kind: str, row_id: int, author_id: int) -> None:
    """Autor apaga de vez; moderador só esconde, preservando a evidência. `table` é fixo no código."""
    if author_id == me["id"]:
        conn.execute(f"DELETE FROM {table} WHERE id = %s", [row_id])
    elif me["is_moderator"]:
        conn.execute(f"UPDATE {table} SET removed_at = now() WHERE id = %s", [row_id])
        audit(conn, f"user:{me['id']}", "content.remove", kind, row_id)
    else:
        fail(403, "Você não pode apagar este conteúdo.")


@router.delete("/posts/{id}", status_code=204)
def delete_post(id: str, me: Me, conn: DB):
    row = _one_post(conn, me, parse_id(id))
    _delete_content(conn, me, "posts", "post", row["id"], row["author_id"])


def _mark(conn: Connection, me: dict, table: str, raw_id: str, on: bool) -> None:
    post_id = parse_id(raw_id)
    visible_post(conn, me, post_id)
    sql = (
        f"INSERT INTO {table} (post_id, user_id) VALUES (%s, %s) ON CONFLICT DO NOTHING"
        if on
        else f"DELETE FROM {table} WHERE post_id = %s AND user_id = %s"
    )
    conn.execute(sql, [post_id, me["id"]])


@router.put("/posts/{id}/like", status_code=204)
def like(id: str, me: Me, conn: DB):
    _mark(conn, me, "likes", id, True)


@router.delete("/posts/{id}/like", status_code=204)
def unlike(id: str, me: Me, conn: DB):
    _mark(conn, me, "likes", id, False)


@router.put("/posts/{id}/save", status_code=204)
def save(id: str, me: Me, conn: DB):
    _mark(conn, me, "saves", id, True)


@router.delete("/posts/{id}/save", status_code=204)
def unsave(id: str, me: Me, conn: DB):
    _mark(conn, me, "saves", id, False)


COMMENTS = f"SELECT c.id, c.text, c.created_at, {AUTHOR_COLS} FROM comments c {author_join('c.author_id')}"


@router.get("/posts/{id}/comments")
def list_comments(id: str, me: Me, conn: DB, page: Paging):
    post_id = parse_id(id)
    visible_post(conn, me, post_id)
    [after] = page.after(0)
    rows = conn.execute(
        COMMENTS
        + f""" WHERE c.post_id = %(post)s AND c.id > %(after)s AND c.removed_at IS NULL
               AND {not_blocked("c.author_id")} ORDER BY c.id LIMIT %(limit)s""",
        {"post": post_id, "after": after, "me": me["id"], "limit": page.limit + 1},
    ).fetchall()
    return page.result(rows, comment_out)


@router.post("/posts/{id}/comments", status_code=201)
def create_comment(id: str, data: NewComment, me: Me, conn: DB):
    post_id = parse_id(id)
    visible_post(conn, me, post_id)
    row = conn.execute(
        "INSERT INTO comments (post_id, author_id, text) VALUES (%s, %s, %s) RETURNING id",
        [post_id, me["id"], data.text],
    ).fetchone()
    return comment_out(conn.execute(COMMENTS + " WHERE c.id = %s", [row["id"]]).fetchone())


@router.delete("/comments/{id}", status_code=204)
def delete_comment(id: str, me: Me, conn: DB):
    row = conn.execute(
        f"""SELECT c.id, c.author_id, c.post_id FROM comments c
            WHERE c.id = %(id)s AND c.removed_at IS NULL AND {not_blocked("c.author_id")}""",
        {"id": parse_id(id), "me": me["id"]},
    ).fetchone()
    if not row:
        fail(404, NOT_FOUND)
    visible_post(conn, me, row["post_id"])
    _delete_content(conn, me, "comments", "comment", row["id"], row["author_id"])
