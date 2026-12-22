-- V3: audit trail and authentication token tables
-- Source: SRS FR-14 (v0.3), FD-17, FD-16, BR-24

CREATE TABLE audit_events (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    occurred_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    actor_user_id  UUID REFERENCES users (id),
    actor_role     VARCHAR(30),
    event_type     VARCHAR(80)  NOT NULL,
    resource_type  VARCHAR(60),
    resource_id    VARCHAR(64),
    outcome        VARCHAR(10)  NOT NULL DEFAULT 'SUCCESS',
    reason         VARCHAR(500),
    correlation_id VARCHAR(64),
    details        JSONB,
    CONSTRAINT ck_audit_outcome CHECK (outcome IN ('SUCCESS', 'DENIED', 'FAILURE'))
);
CREATE INDEX ix_audit_occurred ON audit_events (occurred_at DESC);
CREATE INDEX ix_audit_actor ON audit_events (actor_user_id, occurred_at DESC);
CREATE INDEX ix_audit_resource ON audit_events (resource_type, resource_id, occurred_at DESC);

-- FR-14: audit rows are append-only
CREATE FUNCTION prevent_audit_mutation() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'audit_events is append-only (% is not allowed)', TG_OP;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_audit_events_no_update
    BEFORE UPDATE OR DELETE ON audit_events
    FOR EACH ROW EXECUTE FUNCTION prevent_audit_mutation();

CREATE TABLE refresh_tokens (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID        NOT NULL REFERENCES users (id),
    family_id   UUID        NOT NULL,                 -- rotation family; reuse of a revoked token revokes the family
    token_hash  CHAR(64)    NOT NULL UNIQUE,          -- SHA-256 hex of the opaque token; never store the token
    issued_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    expires_at  TIMESTAMPTZ NOT NULL,
    revoked_at  TIMESTAMPTZ,
    replaced_by UUID REFERENCES refresh_tokens (id),
    CONSTRAINT ck_refresh_expiry CHECK (expires_at > issued_at)
);
CREATE INDEX ix_refresh_user ON refresh_tokens (user_id) WHERE revoked_at IS NULL;
CREATE INDEX ix_refresh_family ON refresh_tokens (family_id);

CREATE TABLE password_reset_tokens (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    UUID        NOT NULL REFERENCES users (id),
    token_hash CHAR(64)    NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    expires_at TIMESTAMPTZ NOT NULL,                  -- 30 minutes after creation (FD-16)
    used_at    TIMESTAMPTZ,
    CONSTRAINT ck_reset_expiry CHECK (expires_at > created_at)
);
CREATE INDEX ix_reset_user ON password_reset_tokens (user_id) WHERE used_at IS NULL;
