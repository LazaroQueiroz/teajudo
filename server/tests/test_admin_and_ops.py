import os

import psycopg
import pytest
from conftest import PASSWORD
from fastapi.testclient import TestClient

from teajudo import admin, config
from teajudo.db import DB
from teajudo.main import app


def run(capsys, *args):
    admin.main(list(args))
    return capsys.readouterr().out


def test_moderation_cli(make_user, group, client, capsys, owner):
    reporter, pro = make_user(), make_user(verified=True)
    post = pro.publish("Ruim", "Conteúdo ruim")["id"]
    comment = pro.post(f"/posts/{post}/comments", {"text": "c"})["id"]
    pro.put(f"/chats/{group}/membership")
    reporter.put(f"/chats/{group}/membership")
    message = pro.say(group, "spam")["id"]
    for kind, target in [("post", post), ("comment", comment), ("message", message), ("user", pro.id)]:
        reporter.post("/reports", {"targetType": kind, "targetId": target, "reason": f"motivo {kind}"})
    capsys.readouterr()

    listing = run(capsys, "reports")
    assert "Conteúdo ruim" in listing and "spam" in listing and "motivo user" in listing
    first = owner.execute("SELECT min(id) AS id FROM reports").fetchone()["id"]
    run(capsys, "resolve", str(first), "--note", "ok")
    assert "motivo post" not in run(capsys, "reports")
    assert "resolvida: ok" in run(capsys, "reports", "--all")
    with pytest.raises(SystemExit):
        admin.main(["resolve", str(first)])

    run(capsys, "remove", "message", message)
    run(capsys, "remove", "comment", comment)
    run(capsys, "remove", "post", post)
    assert reporter.get(f"/chats/{group}/messages")["items"] == []
    reporter.get(f"/posts/{post}", 404)

    run(capsys, "suspend", pro.email)
    pro.get("/me", 401)
    refresh = client.post("/v1/auth/refresh", json={"refreshToken": pro.session["refreshToken"]})
    assert refresh.status_code == 401
    assert client.post("/v1/auth/login", json={"email": pro.email, "password": PASSWORD}).status_code == 403
    assert reporter.get("/professionals")["items"] == []
    run(capsys, "unsuspend", pro.id)
    assert client.post("/v1/auth/login", json={"email": pro.email, "password": PASSWORD}).status_code == 200

    pending = make_user(role="professional")
    pending.put("/me/professional", 200, json={"specialty": "Fono", "council": "CRFa", "registry": "9"})
    capsys.readouterr()
    assert "CRFa" in run(capsys, "pending")
    run(capsys, "verify", pending.id)
    assert pending.get("/me")["professionalStatus"] == "verified"
    run(capsys, "promote", reporter.id)
    actions = {r["action"] for r in owner.execute("SELECT action FROM audit_log")}
    assert {"report.resolve", "content.remove", "user.suspend", "user.promote", "professional.verify"} <= actions


def test_demo_seed(client, capsys, monkeypatch):
    with pytest.raises(SystemExit, match="production"):
        admin.main(["seed-demo"])
    monkeypatch.setattr(config, "PRODUCTION", False)
    run(capsys, "seed-demo")
    assert "já existem" in run(capsys, "seed-demo")
    session = client.post("/v1/auth/login", json={"email": "demo@teajudo.app", "password": "teajudo123"}).json()
    headers = {"Authorization": f"Bearer {session['accessToken']}"}
    assert len(client.get("/v1/posts", headers=headers).json()["items"]) == 6
    assert len(client.get("/v1/chats", headers=headers).json()["items"]) == 6
    professionals = client.get("/v1/professionals", headers=headers).json()["items"]
    assert [len(p["products"]) for p in professionals] == [2, 1, 0]


def test_app_role_has_only_dml(owner):
    with psycopg.connect(os.environ["TEST_DATABASE_URL"], autocommit=True) as conn:
        for sql in (
            "CREATE TABLE x (i int)",
            "DROP TABLE users",
            "TRUNCATE users",
            "UPDATE audit_log SET actor = 'x'",
            "DELETE FROM audit_log",
            "SELECT * FROM schema_migrations",
        ):
            with pytest.raises(psycopg.errors.InsufficientPrivilege):
                conn.execute(sql)
    assert not owner.execute("SELECT rolsuper FROM pg_roles WHERE rolname = current_user").fetchone()["rolsuper"]


def test_http_hardening(client, make_user, capsys, caplog):
    user = make_user()
    assert client.get("/health").json() == {"status": "ok"}
    for path in ("/docs", "/openapi.json", "/redoc"):
        assert client.get(path).status_code == 404
    big = client.post("/v1/auth/login", content=b"x" * (config.MAX_BODY + 1))
    assert big.status_code == 413
    assert client.post("/v1/auth/login", content=b"{").status_code == 422
    assert client.get("/nada").json()["detail"] == "Não encontrado."
    first = user.request("GET", "/places")
    assert first.headers["cache-control"] == "private, no-cache" and first.headers["content-encoding"] == "gzip"
    again = client.get("/v1/places", headers=user.headers | {"If-None-Match": first.headers["etag"]})
    assert again.status_code == 304 and not again.content
    assert user.request("GET", "/me/export").headers["x-content-type-options"] == "nosniff"


def test_logs_have_no_query_or_exception_message(make_user, monkeypatch):
    lines = []
    monkeypatch.setattr("teajudo.main.log.info", lines.append)
    user = make_user()
    user.get("/posts?q=termo-privado")

    def boom(conn: DB):
        raise RuntimeError("-".join(["mensagem", "privada"]))

    app.add_api_route("/quebra", boom)
    try:
        response = TestClient(app).get("/quebra")
    finally:
        app.router.routes.pop()
    assert response.status_code == 500 and "Algo deu errado" in response.json()["detail"]
    text = "\n".join(lines)
    assert "/v1/posts" in text and "RuntimeError" in text
    assert "termo-privado" not in text and "mensagem-privada" not in text
