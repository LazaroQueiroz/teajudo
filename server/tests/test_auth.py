from conftest import PASSWORD, registration

from teajudo.security import digest


def login(client, email, password=PASSWORD):
    return client.post("/v1/auth/login", json={"email": email, "password": password})


def refresh(client, token):
    return client.post("/v1/auth/refresh", json={"refreshToken": token})


def test_register_validates_consent_and_age(client):
    def status(**extra):
        return client.post("/v1/auth/register", json=registration("a@exemplo.com", **extra)).status_code

    assert status(adult=False) == 422
    assert status(consentVersion="2020-01") == 422
    assert status(password="curta") == 422
    assert status(email="sem-arroba") == 422
    assert status(name="   ") == 422
    assert status(name="a\u0000b") == 422
    assert status(role="admin") == 422
    assert status() == 201
    assert status(email="A@Exemplo.com") == 409


def test_passwords_and_tokens_are_not_stored_in_clear(make_user, owner):
    user = make_user()
    stored = owner.execute("SELECT password_hash, consent_version, consented_at FROM users").fetchone()
    assert stored["password_hash"].startswith("$argon2id$")
    assert stored["consent_version"] == "2026-12" and stored["consented_at"]
    assert bytes(owner.execute("SELECT access_hash FROM sessions").fetchone()["access_hash"]) == digest(
        user.session["accessToken"]
    )
    assert user.session["expiresIn"] == 900


def test_login_does_not_reveal_which_emails_exist(client, make_user):
    user = make_user()
    wrong = login(client, user.email, "errada")
    unknown = login(client, "ninguem@exemplo.com", "errada")
    assert wrong.status_code == unknown.status_code == 401
    assert wrong.json() == unknown.json()
    assert wrong.headers["content-type"] == "application/problem+json"
    assert login(client, user.email.upper()).status_code == 200


def test_login_rate_limit_is_persisted(client, make_user, owner):
    user = make_user()
    owner.execute("DELETE FROM rate_events")
    assert [login(client, user.email, "errada").status_code for _ in range(6)] == [401] * 5 + [429]
    blocked = login(client, user.email)  # nem a senha certa passa
    assert blocked.status_code == 429 and blocked.headers["retry-after"]
    assert owner.execute("SELECT count(*) AS n FROM rate_events").fetchone()["n"] > 0
    owner.execute("UPDATE rate_events SET at = at - interval '16 minutes'")
    assert login(client, user.email).status_code == 200


def test_successful_logins_do_not_count(client, make_user):
    user = make_user()
    assert {login(client, user.email).status_code for _ in range(12)} == {200}


def test_refresh_rotates_and_reuse_revokes_the_family(client, make_user, owner):
    user = make_user()
    first = user.session
    second = refresh(client, first["refreshToken"]).json()
    assert second["refreshToken"] != first["refreshToken"]
    user.get("/me", 401)  # o access antigo morre na rotação
    user.headers = {"Authorization": f"Bearer {second['accessToken']}"}
    user.get("/me")

    assert refresh(client, first["refreshToken"]).status_code == 401  # reuso
    user.get("/me", 401)
    assert refresh(client, second["refreshToken"]).status_code == 401
    assert owner.execute("SELECT action FROM audit_log").fetchone()["action"] == "session.reuse_revoked"


def test_reuse_only_revokes_that_family(client, make_user):
    user = make_user()
    other = login(client, user.email).json()
    refresh(client, user.session["refreshToken"])
    refresh(client, user.session["refreshToken"])
    assert refresh(client, other["refreshToken"]).status_code == 200


def test_expiry_and_logout(client, make_user, owner):
    user = make_user()
    owner.execute("UPDATE sessions SET access_expires_at = now() - interval '1 second'")
    user.get("/me", 401)
    owner.execute("UPDATE refresh_tokens SET expires_at = now() - interval '1 second'")
    assert refresh(client, user.session["refreshToken"]).status_code == 401

    other = make_user()
    body = {"refreshToken": other.session["refreshToken"]}
    assert client.post("/v1/auth/logout", json=body).status_code == 204
    assert client.post("/v1/auth/logout", json=body).status_code == 204
    other.get("/me", 401)
