from typing import Annotated

from fastapi import Depends
from psycopg import Connection
from psycopg.rows import dict_row
from psycopg_pool import ConnectionPool

from . import config

pool = ConnectionPool(
    config.DATABASE_URL,
    min_size=1,
    max_size=10,
    timeout=10,
    open=False,
    check=ConnectionPool.check_connection,
    kwargs={"row_factory": dict_row, "options": "-c timezone=UTC -c statement_timeout=5000"},
)


def _connection():
    with pool.connection() as conn:  # commit no sucesso, rollback em exceção
        yield conn


# scope="function": o commit acontece antes de a resposta sair.
DB = Annotated[Connection, Depends(_connection, scope="function")]


def audit(conn: Connection, actor: str, action: str, target_type: str, target_id: int) -> None:
    conn.execute(
        "INSERT INTO audit_log (actor, action, target_type, target_id) VALUES (%s, %s, %s, %s)",
        [actor, action, target_type, target_id],
    )


def iso(value):
    return value.isoformat().replace("+00:00", "Z")
