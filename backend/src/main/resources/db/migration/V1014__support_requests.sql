CREATE TABLE support_requests (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    requester_id UUID NOT NULL REFERENCES users(id),
    subject VARCHAR(100) NOT NULL CHECK(length(trim(subject)) BETWEEN 5 AND 100),
    body VARCHAR(1000) NOT NULL CHECK(length(trim(body)) BETWEEN 10 AND 1000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    response VARCHAR(1000),
    resolved_at TIMESTAMPTZ,
    resolved_by UUID REFERENCES users(id),
    version BIGINT NOT NULL DEFAULT 0,
    CHECK((resolved_at IS NULL AND response IS NULL AND resolved_by IS NULL) OR (resolved_at IS NOT NULL AND response IS NOT NULL AND resolved_by IS NOT NULL))
);
CREATE INDEX ix_support_requester ON support_requests(requester_id,created_at DESC);
CREATE INDEX ix_support_open ON support_requests(created_at) WHERE resolved_at IS NULL;
