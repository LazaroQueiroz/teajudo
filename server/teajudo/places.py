from fastapi import APIRouter

from .db import DB
from .pagination import Paging
from .security import Me

router = APIRouter()


def place_out(row: dict) -> dict:
    return {k: v for k, v in {**row, "id": str(row["id"])}.items() if v is not None}


@router.get("/places")
def list_places(me: Me, conn: DB, page: Paging):
    [after] = page.after(0)
    rows = conn.execute(
        "SELECT id, name, type, description, address, phone, lat, lng FROM places WHERE id > %s ORDER BY id LIMIT %s",
        [after, page.limit + 1],
    ).fetchall()
    return page.result(rows, place_out)
