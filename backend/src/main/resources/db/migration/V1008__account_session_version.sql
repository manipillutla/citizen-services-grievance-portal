-- Invalidating an account or changing credentials invalidates both JWTs and refresh tokens.
ALTER TABLE users ADD COLUMN session_version BIGINT NOT NULL DEFAULT 0 CHECK(session_version>=0);
ALTER TABLE refresh_tokens ADD COLUMN session_version BIGINT NOT NULL DEFAULT 0 CHECK(session_version>=0);
