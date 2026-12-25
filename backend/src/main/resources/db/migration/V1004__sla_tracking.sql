-- New SLA module. Previously completed complaints have no fabricated historical SLA outcomes.
-- Existing active complaints start a clearly labelled measurement baseline at this upgrade.
ALTER TABLE complaints ADD COLUMN sla_tracking_from TIMESTAMPTZ NOT NULL DEFAULT now();
ALTER TABLE complaints ADD COLUMN sla_legacy_baseline BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE complaints ALTER COLUMN sla_legacy_baseline SET DEFAULT FALSE;
ALTER TABLE sla_calendars ADD COLUMN calendar_version INTEGER NOT NULL DEFAULT 1 CHECK (calendar_version > 0);

-- Freeze each priority's policy and its calendar/holidays, including any matching subcategory override.
CREATE TABLE complaint_sla_snapshots (
    complaint_id UUID NOT NULL REFERENCES complaints(id),
    priority VARCHAR(10) NOT NULL CHECK (priority IN ('LOW','NORMAL','HIGH','URGENT')),
    snapshot JSONB NOT NULL,
    PRIMARY KEY (complaint_id,priority)
);
CREATE TABLE sla_cycles (
    complaint_id UUID NOT NULL REFERENCES complaints(id),
    cycle_no INTEGER NOT NULL CHECK (cycle_no > 0),
    started_at TIMESTAMPTZ NOT NULL,
    priority VARCHAR(10) NOT NULL CHECK (priority IN ('LOW','NORMAL','HIGH','URGENT')),
    legacy_baseline BOOLEAN NOT NULL DEFAULT FALSE,
    first_response_at TIMESTAMPTZ,
    stopped_at TIMESTAMPTZ,
    stop_status VARCHAR(30),
    response_due_at TIMESTAMPTZ NOT NULL,
    response_warning_at TIMESTAMPTZ,
    resolution_warning_at TIMESTAMPTZ,
    resolution_due_at TIMESTAMPTZ,
    next_check_at TIMESTAMPTZ,
    PRIMARY KEY (complaint_id,cycle_no),
    CHECK (first_response_at IS NULL OR first_response_at >= started_at),
    CHECK (stopped_at IS NULL OR stopped_at >= started_at),
    CHECK ((stopped_at IS NULL AND stop_status IS NULL) OR (stopped_at IS NOT NULL AND stop_status IN ('RESOLVED','REJECTED','CLOSED')))
);
CREATE UNIQUE INDEX ux_sla_open_cycle ON sla_cycles(complaint_id) WHERE stopped_at IS NULL;
CREATE INDEX ix_sla_due ON sla_cycles(next_check_at,complaint_id) WHERE stopped_at IS NULL AND next_check_at IS NOT NULL;

CREATE TABLE sla_pause_intervals (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    complaint_id UUID NOT NULL,
    cycle_no INTEGER NOT NULL,
    started_at TIMESTAMPTZ NOT NULL,
    ended_at TIMESTAMPTZ,
    reason VARCHAR(60) NOT NULL,
    FOREIGN KEY (complaint_id,cycle_no) REFERENCES sla_cycles(complaint_id,cycle_no),
    CHECK (ended_at IS NULL OR ended_at >= started_at)
);
CREATE UNIQUE INDEX ux_sla_open_pause ON sla_pause_intervals(complaint_id,cycle_no) WHERE ended_at IS NULL;
CREATE INDEX ix_sla_pause_cycle ON sla_pause_intervals(complaint_id,cycle_no,started_at);

CREATE TABLE sla_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    complaint_id UUID NOT NULL,
    cycle_no INTEGER NOT NULL,
    event_type VARCHAR(40) NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    FOREIGN KEY (complaint_id,cycle_no) REFERENCES sla_cycles(complaint_id,cycle_no),
    UNIQUE (complaint_id,cycle_no,event_type)
);
CREATE TABLE sla_escalations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    complaint_id UUID NOT NULL,
    cycle_no INTEGER NOT NULL,
    level SMALLINT NOT NULL CHECK (level BETWEEN 1 AND 2),
    trigger_type VARCHAR(30) NOT NULL CHECK (trigger_type IN ('AUTOMATIC','MANUAL')),
    reason VARCHAR(500) NOT NULL,
    actor_id UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    FOREIGN KEY (complaint_id,cycle_no) REFERENCES sla_cycles(complaint_id,cycle_no),
    UNIQUE (complaint_id,cycle_no,level)
);
CREATE TABLE complaint_priority_changes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    complaint_id UUID NOT NULL REFERENCES complaints(id),
    previous_priority VARCHAR(10) NOT NULL,
    new_priority VARCHAR(10) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    actor_id UUID NOT NULL REFERENCES users(id),
    changed_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
