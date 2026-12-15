from fastapi import APIRouter
from psycopg import Connection

from .db import DB
from .errors import NOT_FOUND, fail, parse_id
from .pagination import Paging
from .security import Me

router = APIRouter(prefix="/professionals")

VERIFIED = """SELECT u.id, u.name, p.specialty FROM professionals p JOIN users u ON u.id = p.user_id
WHERE p.verified_at IS NOT NULL AND u.suspended_at IS NULL AND u.role = 'professional'"""


def _with_products(conn: Connection, rows: list[dict]) -> list[dict]:
    products: dict[int, list] = {}
    for p in conn.execute(
        "SELECT id, professional_id, title, description, price_cents FROM products"
        " WHERE professional_id = ANY(%s) ORDER BY id",
        [[r["id"] for r in rows]],
    ):
        products.setdefault(p["professional_id"], []).append(
            {"id": str(p["id"]), "title": p["title"], "description": p["description"], "priceCents": p["price_cents"]}
        )
    for row in rows:
        row["products"] = products.get(row["id"], [])
    return rows


def professional_out(row: dict) -> dict:
    return {**row, "id": str(row["id"]), "verified": True}


@router.get("")
def list_professionals(me: Me, conn: DB, page: Paging):
    [after] = page.after(0)
    rows = conn.execute(VERIFIED + " AND u.id > %s ORDER BY u.id LIMIT %s", [after, page.limit + 1]).fetchall()
    return page.result(_with_products(conn, rows), professional_out)


@router.get("/{id}")
def show(id: str, me: Me, conn: DB):
    row = conn.execute(VERIFIED + " AND u.id = %s", [parse_id(id)]).fetchone()
    if not row:
        fail(404, NOT_FOUND)
    return professional_out(_with_products(conn, [row])[0])
