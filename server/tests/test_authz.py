"""Matriz de autorização: anônimo, família, profissional pendente e verificado, dono, moderador, participante."""

import re
from pathlib import Path
from uuid import uuid4

import pytest
import yaml

from teajudo.main import app

CONTRACT = Path(__file__).parents[2] / "contract" / "openapi.yaml"


def contract_operations():
    paths = yaml.safe_load(CONTRACT.read_text())["paths"]
    return [(m.upper(), path, op.get("security") == []) for path, ops in paths.items() for m, op in ops.items()]


def test_routes_match_the_contract():
    implemented = {
        (method.upper(), path.removeprefix("/v1"))
        for path, ops in app.openapi()["paths"].items()
        for method in ops
        if path != "/health"
    }
    assert implemented == {(m, p) for m, p, _ in contract_operations()}


@pytest.mark.parametrize("method,path,public", contract_operations())
def test_everything_but_auth_needs_a_token(client, method, path, public):
    if public:
        return
    url = "/v1" + re.sub(r"\{\w+\}", "1", path)
    assert client.request(method, url).status_code == 401
    assert client.request(method, url, headers={"Authorization": "Bearer falso"}).status_code == 401


def test_only_verified_professionals_publish(make_user):
    post = {"title": "t", "body": "b"}
    make_user().post("/posts", post, 403)
    pending = make_user(role="professional")
    pending.post("/posts", post, 403)
    pending.put("/me/professional", 200, json={"specialty": "x", "council": "y", "registry": "z"})
    assert pending.get("/me")["professionalStatus"] == "pending"
    pending.post("/posts", post, 403)
    pro = make_user(verified=True)
    assert pro.publish()["author"]["verified"] is True
    # trocar o registro volta para pendente
    pro.put("/me/professional", 200, json={"specialty": "x", "council": "y", "registry": "z"})
    pro.post("/posts", post, 403)


def test_family_cannot_send_credentials(make_user):
    make_user().put("/me/professional", 403, json={"specialty": "x", "council": "y", "registry": "z"})


def test_only_author_or_moderator_deletes(make_user):
    pro, other, moderator = make_user(verified=True), make_user(), make_user(moderator=True)
    first, second = pro.publish(), pro.publish()
    comment = other.post(f"/posts/{first['id']}/comments", {"text": "c"})
    pro.delete(f"/comments/{comment['id']}", 403)
    other.delete(f"/posts/{first['id']}", 403)
    other.delete(f"/comments/{comment['id']}")
    comment = other.post(f"/posts/{first['id']}/comments", {"text": "c"})
    moderator.delete(f"/comments/{comment['id']}")
    moderator.delete(f"/posts/{first['id']}")
    other.get(f"/posts/{first['id']}", 404)
    other.put(f"/posts/{first['id']}/like", 404)
    other.post(f"/posts/{first['id']}/comments", {"text": "c"}, 404)
    pro.delete(f"/posts/{second['id']}")
    other.get(f"/posts/{second['id']}", 404)


def test_group_membership(make_user, group):
    member, outsider = make_user(), make_user()
    member.put(f"/chats/{group}/membership")
    message = member.say(group)
    outsider.get(f"/chats/{group}/messages", 403)
    outsider.say(group, expect=403)
    outsider.put(f"/chats/{group}/read", 403, json={"messageId": message["id"]})
    outsider.post("/reports", {"targetType": "message", "targetId": message["id"], "reason": "r"}, 404)
    listed = next(c for c in outsider.get("/chats")["items"] if c["id"] == group)
    assert listed["joined"] is False and listed["unreadCount"] == 0 and "lastMessage" not in listed

    outsider.put(f"/chats/{group}/membership")
    listed = next(c for c in outsider.get("/chats")["items"] if c["id"] == group)
    assert listed["unreadCount"] == 0 and listed["lastMessage"]["text"] == "oi"
    outsider.delete(f"/chats/{group}/membership")
    outsider.get(f"/chats/{group}/messages", 403)


def test_direct_chats_are_private(make_user, group):
    family, pro, intruder = make_user(), make_user(verified=True), make_user(moderator=True)
    pending = make_user(role="professional")
    family.post("/chats", {"professionalId": pending.id}, 404)
    pro.post("/chats", {"professionalId": pro.id}, 422)
    chat = family.post("/chats", {"professionalId": pro.id}, 200)
    assert family.post("/chats", {"professionalId": pro.id}, 200)["id"] == chat["id"]
    assert chat["professionalId"] == pro.id and chat["name"].startswith("pessoa") and chat["joined"]

    message = family.say(chat["id"])
    seen = pro.get("/chats")["items"][0]
    assert seen["id"] == chat["id"] and seen["unreadCount"] == 1 and "professionalId" not in seen
    assert "clientId" not in seen["lastMessage"]
    pro.put(f"/chats/{chat['id']}/read", json={"messageId": message["id"]})
    assert pro.get("/chats")["items"][0]["unreadCount"] == 0

    assert chat["id"] not in [c["id"] for c in intruder.get("/chats")["items"]]
    intruder.get(f"/chats/{chat['id']}/messages", 404)
    intruder.say(chat["id"], expect=404)
    intruder.put(f"/chats/{chat['id']}/membership", 404)
    intruder.put(f"/chats/{chat['id']}/read", 404, json={"messageId": message["id"]})
    intruder.post("/reports", {"targetType": "message", "targetId": message["id"], "reason": "r"}, 404)
    family.delete(f"/chats/{chat['id']}/membership", 403)

    # mensagem de outra conversa não serve como marcador
    family.put(f"/chats/{group}/membership")
    other = family.say(group)
    pro.put(f"/chats/{chat['id']}/read", 404, json={"messageId": other["id"]})


def test_sending_is_idempotent(make_user, group, owner):
    user = make_user()
    user.put(f"/chats/{group}/membership")
    body = {"clientId": str(uuid4()), "text": "uma vez"}
    assert user.post(f"/chats/{group}/messages", body) == user.post(f"/chats/{group}/messages", body)
    assert owner.execute("SELECT count(*) AS n FROM messages").fetchone()["n"] == 1
    another = owner.execute("SELECT id FROM chats WHERE name = 'Pais de Campina Grande'").fetchone()["id"]
    user.put(f"/chats/{another}/membership")
    user.post(f"/chats/{another}/messages", body, 409)
