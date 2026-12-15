from conftest import PASSWORD


def walk(user, path, limit=2):
    ids, cursor = [], None
    while True:
        sep = "&" if "?" in path else "?"
        page = user.get(f"{path}{sep}limit={limit}" + (f"&cursor={cursor}" if cursor else ""))
        assert len(page["items"]) <= limit
        ids += [item["id"] for item in page["items"]]
        cursor = page.get("nextCursor")
        if not cursor:
            return ids


def test_pagination(make_user, group):
    pro = make_user(verified=True)
    posts = [pro.publish(f"p{i}")["id"] for i in range(5)]
    assert walk(pro, "/posts") == posts[::-1]
    assert walk(pro, "/posts", limit=5) == posts[::-1]
    for post in posts[:3]:
        pro.put(f"/posts/{post}/save")
    assert walk(pro, "/me/saved") == posts[2::-1]
    comments = [pro.post(f"/posts/{posts[0]}/comments", {"text": f"c{i}"})["id"] for i in range(5)]
    assert walk(pro, f"/posts/{posts[0]}/comments") == comments
    pro.put(f"/chats/{group}/membership")
    messages = [pro.say(group, f"m{i}")["id"] for i in range(5)]
    assert walk(pro, f"/chats/{group}/messages") == messages[::-1]
    chats = walk(pro, "/chats", limit=1)
    assert chats[0] == group and len(chats) == len(set(chats)) == 3
    assert len(walk(pro, "/places")) == 7
    assert walk(pro, "/professionals") == [pro.id]

    assert len(pro.get("/posts")["items"]) == 5 and "nextCursor" not in pro.get("/posts")
    for bad in ("limit=0", "limit=51", "cursor=%21%21", "cursor=YWJj", "cursor=LTE"):
        pro.get(f"/posts?{bad}", 422)


def test_search_ignores_accents_and_case(make_user):
    pro = make_user(name="Conceição", verified=True)
    post = pro.publish("Diagnóstico precoce", "Texto")
    for q in ("diagnostico", "PRECOCE", "conceicao"):
        assert [p["id"] for p in pro.get(f"/posts?q={q}")["items"]] == [post["id"]]
    assert pro.get("/posts?q=inexistente")["items"] == []
    assert pro.get("/posts?q=%25")["items"] == []
    pro.get("/posts?q=%00", 422)


def test_likes_saves_and_places(make_user):
    pro, family = make_user(verified=True), make_user()
    post = pro.publish()["id"]
    family.put(f"/posts/{post}/like")
    family.put(f"/posts/{post}/like")
    family.put(f"/posts/{post}/save")
    seen = family.get(f"/posts/{post}")
    assert (seen["likeCount"], seen["liked"], seen["saved"]) == (1, True, True)
    assert pro.get(f"/posts/{post}")["liked"] is False
    family.delete(f"/posts/{post}/like")
    family.delete(f"/posts/{post}/like")
    assert family.get(f"/posts/{post}")["likeCount"] == 0
    places = family.get("/places?limit=50")["items"]
    assert "phone" not in places[0] and {p["type"] for p in places} == {"ngo", "clinic", "school"}
    for bad in ("abc", "99999999999999999999999", "-1"):
        family.get(f"/posts/{bad}", 404)


def test_blocks(make_user, group):
    me, pro = make_user(), make_user(verified=True)
    post = pro.publish()["id"]
    mine_pro = make_user(verified=True).publish()["id"]
    comment = pro.post(f"/posts/{mine_pro}/comments", {"text": "dele"})["id"]
    for user in (me, pro):
        user.put(f"/chats/{group}/membership")
    direct = me.post("/chats", {"professionalId": pro.id}, 200)["id"]
    pro.say(group, "no grupo")
    pro.say(direct, "direto")

    me.put(f"/users/{pro.id}/block")
    me.put(f"/users/{pro.id}/block")
    me.put(f"/users/{me.id}/block", 422)
    me.put("/users/999999/block", 404)
    assert [p["id"] for p in me.get("/posts")["items"]] == [mine_pro]
    me.get(f"/posts/{post}", 404)
    me.put(f"/posts/{post}/like", 404)
    assert me.get(f"/posts/{mine_pro}/comments")["items"] == []
    assert me.get(f"/posts/{mine_pro}")["commentCount"] == 0
    me.delete(f"/comments/{comment}", 404)
    assert me.get(f"/chats/{group}/messages")["items"] == []
    assert me.get(f"/chats/{direct}/messages")["items"] == []
    for chat in me.get("/chats")["items"]:
        assert chat["unreadCount"] == 0 and "lastMessage" not in chat
    # a conversa direta fica impedida nos dois sentidos
    me.say(direct, expect=403)
    pro.say(direct, expect=403)
    pro.post("/chats", {"professionalId": pro.id}, 422)
    me.post("/chats", {"professionalId": pro.id}, 403)

    me.delete(f"/users/{pro.id}/block")
    me.delete(f"/users/{pro.id}/block")
    assert len(me.get(f"/chats/{direct}/messages")["items"]) == 1
    me.say(direct)


def test_export_and_account_deletion(make_user, group, owner, client):
    me, pro = make_user(), make_user(verified=True)
    post = pro.publish()["id"]
    me.put(f"/posts/{post}/like")
    me.post(f"/posts/{post}/comments", {"text": "meu comentário"})
    me.put(f"/chats/{group}/membership")
    me.say(group, "minha mensagem")
    direct = me.post("/chats", {"professionalId": pro.id}, 200)["id"]
    me.say(direct, "segredo")
    pro.put(f"/chats/{group}/membership")
    pro.say(direct, "resposta")
    pro.say(group, "fica")
    me.post("/reports", {"targetType": "user", "targetId": pro.id, "reason": "r"})

    export = me.get("/me/export")
    assert export["account"][0]["email"] == me.email and export["account"][0]["consentVersion"] == "2026-12"
    assert [m["text"] for m in export["messages"]] == ["minha mensagem", "segredo"]
    assert export["comments"][0]["postId"] == post
    assert "password" not in str(export).lower() and "resposta" not in str(export)

    me.delete("/me", 403, json={"password": "errada"})
    me.delete("/me", json={"password": PASSWORD})
    me.get("/me", 401)
    login = client.post("/v1/auth/login", json={"email": me.email, "password": PASSWORD})
    assert login.status_code == 401
    assert client.post("/v1/auth/refresh", json={"refreshToken": me.session["refreshToken"]}).status_code == 401
    for table, column in [("comments", "author_id"), ("messages", "sender_id"), ("likes", "user_id")]:
        n = owner.execute(f"SELECT count(*) AS n FROM {table} WHERE {column} = %s", [me.id]).fetchone()["n"]
        assert n == 0, table
    assert direct not in [c["id"] for c in pro.get("/chats")["items"]]
    assert [m["text"] for m in pro.get(f"/chats/{group}/messages")["items"]] == ["fica"]
    assert owner.execute("SELECT reporter_id FROM reports").fetchone()["reporter_id"] is None
    assert owner.execute("SELECT 1 FROM audit_log WHERE action = 'account.delete'").fetchone()


def test_patch_me(make_user):
    user = make_user()
    updated = user.request("PATCH", "/me", 200, json={"occupation": "Mãe", "notifications": False}).json()
    assert updated["occupation"] == "Mãe" and updated["notifications"] is False and updated["name"]
    user.request("PATCH", "/me", 422, json={"name": ""})


def test_renaming_drops_the_verified_badge(make_user):
    pro = make_user(verified=True)
    name = pro.get("/me")["name"]
    for body in ({"occupation": "Psicóloga"}, {"name": name}, {"name": f"  {name}  "}):
        assert pro.request("PATCH", "/me", 200, json=body).json()["professionalStatus"] == "verified"
    assert pro.request("PATCH", "/me", 200, json={"name": "Outro Nome"}).json()["professionalStatus"] == "pending"
    pro.post("/posts", {"title": "t", "body": "b"}, 403)
