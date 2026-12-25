-- Durable family revocation: a parallel refresh cannot resurrect a revoked session.
CREATE TABLE revoked_session_families (
    family_id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id),
    revoked_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_active_session_family ON refresh_tokens(user_id,family_id,session_version) WHERE revoked_at IS NULL;
