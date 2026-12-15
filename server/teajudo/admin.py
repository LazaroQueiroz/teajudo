"""CLI de moderação: docker compose exec api python -m teajudo.admin --help"""

import argparse
import sys

import psycopg
from psycopg.rows import dict_row

from . import config, demo, moderation

TARGETS = {
    "post": "SELECT author_id, title || ' | ' || body AS text FROM posts WHERE id = %s",
    "comment": "SELECT author_id, text FROM comments WHERE id = %s",
    "message": "SELECT sender_id AS author_id, text FROM messages WHERE id = %s",
    "user": "SELECT id AS author_id, name AS text FROM users WHERE id = %s",
}


def _user_id(conn, value: str) -> int:
    if value.isascii() and value.isdigit():
        return int(value)
    row = conn.execute("SELECT id FROM users WHERE email = %s", [value.lower()]).fetchone()
    if not row:
        sys.exit("Usuário não encontrado.")
    return row["id"]


def _reports(conn, args):
    rows = conn.execute("SELECT * FROM reports WHERE %s OR resolved_at IS NULL ORDER BY id", [args.all]).fetchall()
    for r in rows:
        target = conn.execute(TARGETS[r["target_type"]], [r["target_id"]]).fetchone()
        state = f"resolvida: {r['note']}" if r["resolved_at"] else "aberta"
        print(f"#{r['id']} [{state}] {r['target_type']} {r['target_id']} em {r['created_at']:%d/%m/%Y %H:%M}")
        print(f"  motivo: {r['reason']!r}")
        print(f"  autor {target['author_id']}: {target['text']!r}" if target else "  (conteúdo apagado)")
    if not rows:
        print("Nenhuma denúncia.")


def _pending(conn, args):
    rows = conn.execute(
        """SELECT u.id, u.name, u.email, p.specialty, p.council, p.registry
           FROM professionals p JOIN users u ON u.id = p.user_id WHERE p.verified_at IS NULL ORDER BY u.id"""
    ).fetchall()
    for r in rows:
        print(f"{r['id']}: {r['name']!r} {r['email']!r} {r['specialty']!r} {r['council']!r} {r['registry']!r}")
    if not rows:
        print("Nenhum profissional aguardando verificação.")


def _check(done: bool):
    if not done:
        sys.exit("Nada a fazer: alvo não encontrado ou já tratado.")
    print("Feito.")


def main(argv: list[str] | None = None) -> None:
    parser = argparse.ArgumentParser(prog="python -m teajudo.admin")
    sub = parser.add_subparsers(required=True, metavar="comando")

    def command(name, help, run):
        p = sub.add_parser(name, help=help)
        p.set_defaults(run=run)
        return p

    command("reports", "lista denúncias abertas", _reports).add_argument("--all", action="store_true")
    p = command("resolve", "encerra uma denúncia", lambda c, a: _check(moderation.resolve_report(c, a.id, a.note)))
    p.add_argument("id", type=int)
    p.add_argument("--note", default="")
    p = command("remove", "esconde um conteúdo", lambda c, a: _check(moderation.remove_content(c, a.kind, a.id)))
    p.add_argument("kind", choices=moderation.CONTENT)
    p.add_argument("id", type=int)
    command("pending", "profissionais aguardando verificação", _pending)
    for name, help, action in (
        ("suspend", "suspende e derruba as sessões", lambda c, i: moderation.set_suspended(c, i, True)),
        ("unsuspend", "reativa a conta", lambda c, i: moderation.set_suspended(c, i, False)),
        ("verify", "confirma o registro profissional", moderation.verify_professional),
        ("promote", "torna moderador", moderation.promote_moderator),
    ):
        p = command(name, help, lambda c, a, action=action: _check(action(c, _user_id(c, a.user))))
        p.add_argument("user", help="id ou e-mail")
    command("seed-demo", "dados fictícios (nunca em produção)", lambda c, a: demo.seed(c))

    args = parser.parse_args(argv)
    with psycopg.connect(config.DATABASE_URL, row_factory=dict_row) as conn:
        args.run(conn, args)


if __name__ == "__main__":
    main()
