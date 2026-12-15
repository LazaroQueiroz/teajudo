-- migrate:up
-- Roda como teajudo_owner. A API (teajudo_app) só tem DML.
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO teajudo_app;

CREATE EXTENSION IF NOT EXISTS unaccent;

CREATE TABLE users (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name text NOT NULL,
    occupation text NOT NULL DEFAULT '',
    email text NOT NULL UNIQUE,
    password_hash text NOT NULL,
    role text NOT NULL CHECK (role IN ('family', 'professional')),
    is_moderator boolean NOT NULL DEFAULT false,
    notifications boolean NOT NULL DEFAULT true,
    -- registro do consentimento (LGPD); o cadastro exige maioridade
    consent_version text NOT NULL,
    consented_at timestamptz NOT NULL DEFAULT now(),
    suspended_at timestamptz,
    created_at timestamptz NOT NULL DEFAULT now()
);

-- Uma sessão é a família de tokens: apagá-la revoga tudo.
CREATE TABLE sessions (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id bigint NOT NULL REFERENCES users ON DELETE CASCADE,
    access_hash bytea NOT NULL UNIQUE,
    access_expires_at timestamptz NOT NULL
);
CREATE INDEX ON sessions (user_id);

CREATE TABLE refresh_tokens (
    token_hash bytea PRIMARY KEY,
    session_id bigint NOT NULL REFERENCES sessions ON DELETE CASCADE,
    expires_at timestamptz NOT NULL,
    used_at timestamptz
);
CREATE INDEX ON refresh_tokens (session_id);

CREATE TABLE rate_events (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    key bytea NOT NULL,
    at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX ON rate_events (key, at);
CREATE INDEX ON rate_events (at);

CREATE TABLE professionals (
    user_id bigint PRIMARY KEY REFERENCES users ON DELETE CASCADE,
    specialty text NOT NULL,
    council text NOT NULL,
    registry text NOT NULL,
    verified_at timestamptz
);

CREATE TABLE products (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    professional_id bigint NOT NULL REFERENCES professionals ON DELETE CASCADE,
    title text NOT NULL,
    description text NOT NULL,
    price_cents integer NOT NULL CHECK (price_cents >= 0)
);
CREATE INDEX ON products (professional_id);

CREATE TABLE posts (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    author_id bigint NOT NULL REFERENCES users ON DELETE CASCADE,
    title text NOT NULL,
    body text NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    removed_at timestamptz
);
CREATE INDEX ON posts (author_id);

CREATE TABLE likes (
    post_id bigint NOT NULL REFERENCES posts ON DELETE CASCADE,
    user_id bigint NOT NULL REFERENCES users ON DELETE CASCADE,
    PRIMARY KEY (post_id, user_id)
);
CREATE INDEX ON likes (user_id);

CREATE TABLE saves (
    post_id bigint NOT NULL REFERENCES posts ON DELETE CASCADE,
    user_id bigint NOT NULL REFERENCES users ON DELETE CASCADE,
    PRIMARY KEY (post_id, user_id)
);
CREATE INDEX ON saves (user_id);

CREATE TABLE comments (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    post_id bigint NOT NULL REFERENCES posts ON DELETE CASCADE,
    author_id bigint NOT NULL REFERENCES users ON DELETE CASCADE,
    text text NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    removed_at timestamptz
);
CREATE INDEX ON comments (post_id, id);
CREATE INDEX ON comments (author_id);

CREATE TABLE chats (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    kind text NOT NULL CHECK (kind IN ('group', 'direct')),
    name text,
    -- par ordenado da conversa direta; o UNIQUE impede duplicatas
    user_low bigint REFERENCES users ON DELETE CASCADE,
    user_high bigint REFERENCES users ON DELETE CASCADE,
    UNIQUE (user_low, user_high),
    CHECK (CASE WHEN kind = 'group' THEN name IS NOT NULL AND user_low IS NULL AND user_high IS NULL
                ELSE user_low IS NOT NULL AND user_high IS NOT NULL AND user_low < user_high END)
);
CREATE INDEX ON chats (user_high);

CREATE TABLE chat_members (
    chat_id bigint NOT NULL REFERENCES chats ON DELETE CASCADE,
    user_id bigint NOT NULL REFERENCES users ON DELETE CASCADE,
    last_read_id bigint NOT NULL DEFAULT 0,
    PRIMARY KEY (chat_id, user_id)
);
CREATE INDEX ON chat_members (user_id);

CREATE TABLE messages (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    chat_id bigint NOT NULL REFERENCES chats ON DELETE CASCADE,
    sender_id bigint NOT NULL REFERENCES users ON DELETE CASCADE,
    client_id uuid NOT NULL,
    text text NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    removed_at timestamptz,
    UNIQUE (sender_id, client_id)
);
CREATE INDEX ON messages (chat_id, id);

CREATE TABLE places (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name text NOT NULL,
    type text NOT NULL CHECK (type IN ('ngo', 'clinic', 'school')),
    description text NOT NULL,
    address text NOT NULL,
    phone text,
    lat double precision NOT NULL,
    lng double precision NOT NULL
);

CREATE TABLE blocks (
    blocker_id bigint NOT NULL REFERENCES users ON DELETE CASCADE,
    blocked_id bigint NOT NULL REFERENCES users ON DELETE CASCADE,
    PRIMARY KEY (blocker_id, blocked_id),
    CHECK (blocker_id <> blocked_id)
);
CREATE INDEX ON blocks (blocked_id);

CREATE TABLE reports (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    reporter_id bigint REFERENCES users ON DELETE SET NULL,
    target_type text NOT NULL CHECK (target_type IN ('post', 'comment', 'message', 'user')),
    target_id bigint NOT NULL,
    reason text NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    resolved_at timestamptz,
    note text
);
CREATE INDEX ON reports (reporter_id);

-- Só inclusão para a API. Guarda ids, nunca dados pessoais.
CREATE TABLE audit_log (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    at timestamptz NOT NULL DEFAULT now(),
    actor text NOT NULL,
    action text NOT NULL,
    target_type text NOT NULL,
    target_id bigint NOT NULL
);
REVOKE UPDATE, DELETE ON audit_log FROM teajudo_app;

-- migrate:down
-- Só para frente: corrija com uma nova migração.
