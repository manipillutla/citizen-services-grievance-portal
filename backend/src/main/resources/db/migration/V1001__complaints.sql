-- V5: complaints and their status history
-- Source: Blueprint 4.3 (v1.1), SRS FR-04 (v0.3), FD-18 (reference), FD-27 (triage), FD-31 (priority), FR-04.13 (idempotency)

CREATE TABLE complaints (
    id                         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    reference_number           VARCHAR(30)  NOT NULL,
    citizen_id                 UUID         NOT NULL REFERENCES users (id),
    category_id                UUID         NOT NULL REFERENCES categories (id),
    subcategory_id             UUID         NOT NULL REFERENCES subcategories (id),
    title                      VARCHAR(180) NOT NULL,
    description                TEXT         NOT NULL,
    incident_date              DATE,
    area_id                    UUID REFERENCES areas (id),
    locality                   VARCHAR(120),
    street_or_landmark         VARCHAR(200),
    postal_code                VARCHAR(10),
    service_location           VARCHAR(300) NOT NULL,
    latitude                   NUMERIC(9, 6),
    longitude                  NUMERIC(9, 6),
    status                     VARCHAR(30)  NOT NULL,
    initial_priority           VARCHAR(10)  NOT NULL,
    priority                   VARCHAR(10)  NOT NULL,
    priority_reason            VARCHAR(400),
    answer_safety_risk         BOOLEAN,     -- null = not asked or "don't know"
    answer_multiple_locations  BOOLEAN,
    answer_facility_outage     BOOLEAN,
    assigned_department_id     UUID         NOT NULL REFERENCES departments (id),  -- never null: Central Triage is a department (FD-27)
    current_assignee_id        UUID REFERENCES users (id),
    routing_rule_id            UUID REFERENCES routing_rules (id),
    routing_snapshot           JSONB        NOT NULL,
    escalation_level           SMALLINT     NOT NULL DEFAULT 0,
    sla_cycle_no               INTEGER      NOT NULL DEFAULT 1,
    reopen_count               SMALLINT     NOT NULL DEFAULT 0,
    closed_reason              VARCHAR(40),
    idempotency_key            VARCHAR(64)  NOT NULL,
    submitted_at               TIMESTAMPTZ  NOT NULL DEFAULT now(),
    resolved_at                TIMESTAMPTZ,
    closed_at                  TIMESTAMPTZ,
    created_at                 TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at                 TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version                    BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT ck_complaints_status CHECK (status IN ('SUBMITTED', 'UNDER_REVIEW', 'ASSIGNED', 'IN_PROGRESS',
        'WAITING_FOR_CITIZEN', 'RESOLVED', 'CLOSED', 'REJECTED', 'REOPENED')),
    CONSTRAINT ck_complaints_priority CHECK (priority IN ('LOW', 'NORMAL', 'HIGH', 'URGENT')),
    CONSTRAINT ck_complaints_initial_priority CHECK (initial_priority IN ('LOW', 'NORMAL', 'HIGH', 'URGENT')),
    CONSTRAINT ck_complaints_escalation CHECK (escalation_level BETWEEN 0 AND 2),
    CONSTRAINT ck_complaints_dates CHECK ((resolved_at IS NULL OR resolved_at >= submitted_at)
        AND (closed_at IS NULL OR closed_at >= submitted_at))
);
-- FD-18: the reference is a lookup key and must be unique
CREATE UNIQUE INDEX ux_complaints_reference ON complaints (reference_number);
-- FR-04.13: a repeated submission with the same key returns the original complaint
CREATE UNIQUE INDEX ux_complaints_idempotency ON complaints (citizen_id, idempotency_key);
CREATE INDEX ix_complaints_citizen ON complaints (citizen_id, submitted_at DESC);
CREATE INDEX ix_complaints_department_status ON complaints (assigned_department_id, status);
CREATE INDEX ix_complaints_assignee ON complaints (current_assignee_id) WHERE current_assignee_id IS NOT NULL;

CREATE TABLE complaint_status_history (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    complaint_id  UUID        NOT NULL REFERENCES complaints (id),
    from_status   VARCHAR(30),
    to_status     VARCHAR(30) NOT NULL,
    reason_code   VARCHAR(40),
    public_note   VARCHAR(500),
    actor_user_id UUID REFERENCES users (id),   -- null = the system
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_history_to_status CHECK (to_status IN ('SUBMITTED', 'UNDER_REVIEW', 'ASSIGNED', 'IN_PROGRESS',
        'WAITING_FOR_CITIZEN', 'RESOLVED', 'CLOSED', 'REJECTED', 'REOPENED'))
);
CREATE INDEX ix_history_complaint ON complaint_status_history (complaint_id, created_at);

-- Status history is immutable (Blueprint 3.1)
CREATE FUNCTION prevent_history_mutation() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'complaint_status_history is append-only (% is not allowed)', TG_OP;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_complaint_history_immutable
    BEFORE UPDATE OR DELETE ON complaint_status_history
    FOR EACH ROW EXECUTE FUNCTION prevent_history_mutation();
