import itertools
import os
from uuid import uuid4

import pytest

# Configuração precisa existir antes de importar o pacote.
os.environ["DATABASE_URL"] = os.environ["TEST_DATABASE_URL"]
os.environ["APP_ENV"] = "production"

import psycopg
from fastapi.testclient import TestClient
from psycopg.rows import dict_row

from teajudo import admin
from teajudo.main import app

PASSWORD = "senha-bem-longa"


@pytest.fixture(scope="session")
def client():
    with TestClient(app) as c:
        yield c


@pytest.fixture(scope="session")
def owner():
    with psycopg.connect(os.environ["TEST_OWNER_DATABASE_URL"], autocommit=True, row_factory=dict_row) as conn:
        yield conn


@pytest.fixture(autouse=True)
def clean_db(owner):
    """Locais e grupos vêm das migrações e ficam; o resto é apagado."""
    for sql in ("DELETE FROM users", "DELETE FROM reports", "DELETE FROM audit_log", "DELETE FROM rate_events"):
        owner.execute(sql)


class User:
    def __init__(self, client, session, email):
        self.client, self.email = client, email
        self.id = session["user"]["id"]
        self.session = session
        self.headers = {"Authorization": f"Bearer {session['accessToken']}"}

    def request(self, method, path, expect=None, **kwargs):
        response = self.client.request(method, "/v1" + path, headers=self.headers, **kwargs)
        if expect:
            assert response.status_code == expect, (method, path, response.status_code, response.text)
        return response

    def get(self, path, expect=200):
        return self.request("GET", path, expect).json()

    def post(self, path, body, expect=201):
        response = self.request("POST", path, expect, json=body)
        return response.json() if response.content else None

    def put(self, path, expect=204, **kwargs):
        return self.request("PUT", path, expect, **kwargs)

    def delete(self, path, expect=204, **kwargs):
        return self.request("DELETE", path, expect, **kwargs)

    def publish(self, title="Título", body="Texto"):
        return self.post("/posts", {"title": title, "body": body})

    def say(self, chat, text="oi", expect=201):
        return self.post(f"/chats/{chat}/messages", {"clientId": str(uuid4()), "text": text}, expect)


def registration(address, role="family", /, **extra):
    base = {"name": address.split("@")[0], "email": address, "password": PASSWORD, "role": role}
    return base | {"consentVersion": "2026-12", "adult": True} | extra


@pytest.fixture
def make_user(client, owner):
    count = itertools.count(1)

    def make(name=None, role="family", verified=False, moderator=False):
        n = next(count)
        email = f"{name or 'pessoa'}{n}@exemplo.com"
        # cada teste cria várias contas; zera o limite de cadastro por IP
        owner.execute("DELETE FROM rate_events")
        response = client.post("/v1/auth/register", json=registration(email, "professional" if verified else role))
        assert response.status_code == 201, response.text
        user = User(client, response.json(), email)
        if verified:
            user.put("/me/professional", 200, json={"specialty": "Psicologia", "council": "CRP", "registry": "13/1"})
            admin.main(["verify", user.id])
        if moderator:
            admin.main(["promote", user.id])
        return user

    return make


@pytest.fixture
def group(owner):
    return str(owner.execute("SELECT id FROM chats WHERE name = 'Unidos pelo Amor'").fetchone()["id"])
