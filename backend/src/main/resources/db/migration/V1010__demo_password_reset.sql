ALTER TABLE password_reset_tokens ADD COLUMN session_version BIGINT NOT NULL DEFAULT 0 CHECK(session_version>=0);
-- Local demo only: a stand-in for email delivery. Never enable this outbox on a public production service.
CREATE TABLE notification_outbox (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id),
    recipient VARCHAR(254) NOT NULL,
    kind VARCHAR(40) NOT NULL,
    body TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    expires_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX ix_demo_outbox_expiry ON notification_outbox(expires_at);
