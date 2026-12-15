"""Paginação por cursor (keyset). O cursor é opaco para o cliente."""

from base64 import urlsafe_b64decode, urlsafe_b64encode
from typing import Annotated

from fastapi import Depends, Query

from .errors import fail

MAX_BIGINT = 2**63 - 1


class Page:
    def __init__(
        self,
        cursor: Annotated[str | None, Query(max_length=100)] = None,
        limit: Annotated[int, Query(ge=1, le=50)] = 20,
    ):
        self.cursor, self.limit = cursor, limit

    def after(self, *default: int) -> list[int]:
        """Chave do último item já entregue; `default` quando é a primeira página."""
        if not self.cursor:
            return list(default)
        try:
            raw = urlsafe_b64decode(self.cursor + "=" * (-len(self.cursor) % 4)).decode("ascii")
            values = [int(v) for v in raw.split(".")]
        except ValueError:
            values = []
        if len(values) != len(default) or not all(0 <= v <= MAX_BIGINT for v in values):
            fail(422, "Cursor inválido.")
        return values

    def result(self, rows: list, render, key=lambda row: [row["id"]]) -> dict:
        """`rows` vem de uma consulta com LIMIT limit + 1."""
        out = {"items": [render(row) for row in rows[: self.limit]]}
        if len(rows) > self.limit:
            raw = ".".join(str(v) for v in key(rows[self.limit - 1]))
            out["nextCursor"] = urlsafe_b64encode(raw.encode()).decode().rstrip("=")
        return out


Paging = Annotated[Page, Depends()]
