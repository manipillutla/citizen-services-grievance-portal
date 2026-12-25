-- Add communication, immutable per-cycle resolution records, feedback and in-app notifications.
ALTER TABLE complaints ADD COLUMN citizen_reopen_count INTEGER NOT NULL DEFAULT 0 CHECK (citizen_reopen_count >= 0);

CREATE TABLE complaint_messages (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    complaint_id UUID NOT NULL REFERENCES complaints(id),
    author_id UUID NOT NULL REFERENCES users(id),
    author_role VARCHAR(20) NOT NULL,
    kind VARCHAR(30) NOT NULL CHECK (kind IN ('CITIZEN_MESSAGE','PUBLIC_UPDATE','CLARIFICATION_REQUEST','CLARIFICATION_REPLY','CLARIFICATION_RESUMED')),
    body VARCHAR(2000) NOT NULL CHECK (length(trim(body)) > 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_messages_complaint ON complaint_messages(complaint_id, created_at DESC, id);
CREATE TABLE complaint_internal_notes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    complaint_id UUID NOT NULL REFERENCES complaints(id),
    author_id UUID NOT NULL REFERENCES users(id),
    author_role VARCHAR(20) NOT NULL,
    body VARCHAR(2000) NOT NULL CHECK (length(trim(body)) > 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_notes_complaint ON complaint_internal_notes(complaint_id, created_at DESC, id);
CREATE TABLE complaint_clarifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    complaint_id UUID NOT NULL REFERENCES complaints(id),
    question_id UUID NOT NULL REFERENCES complaint_messages(id),
    previous_status VARCHAR(30) NOT NULL CHECK (previous_status IN ('UNDER_REVIEW','ASSIGNED','IN_PROGRESS')),
    due_date DATE,
    requested_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at TIMESTAMPTZ,
    completion_kind VARCHAR(10) CHECK (completion_kind IN ('REPLIED','RESUMED')),
    response_id UUID REFERENCES complaint_messages(id),
    CHECK ((completed_at IS NULL AND completion_kind IS NULL AND response_id IS NULL)
        OR (completed_at IS NOT NULL AND completion_kind IS NOT NULL AND response_id IS NOT NULL))
);
CREATE UNIQUE INDEX ux_open_clarification ON complaint_clarifications(complaint_id) WHERE completed_at IS NULL;
CREATE TABLE complaint_resolution_cycles (
    complaint_id UUID NOT NULL REFERENCES complaints(id),
    cycle_no INTEGER NOT NULL CHECK (cycle_no > 0),
    summary VARCHAR(500) NOT NULL,
    action_taken VARCHAR(1000) NOT NULL,
    resolved_at TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (complaint_id, cycle_no)
);
INSERT INTO complaint_resolution_cycles(complaint_id,cycle_no,summary,action_taken,resolved_at)
    SELECT id,sla_cycle_no,resolution_summary,resolution_action,resolved_at FROM complaints
    WHERE resolved_at IS NOT NULL AND resolution_summary IS NOT NULL AND resolution_action IS NOT NULL;
CREATE TABLE complaint_feedback (
    complaint_id UUID NOT NULL REFERENCES complaints(id),
    cycle_no INTEGER NOT NULL CHECK (cycle_no > 0),
    citizen_id UUID NOT NULL REFERENCES users(id),
    rating SMALLINT NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment VARCHAR(1000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (complaint_id, cycle_no),
    FOREIGN KEY (complaint_id, cycle_no) REFERENCES complaint_resolution_cycles(complaint_id, cycle_no)
);
CREATE TABLE notifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    recipient_id UUID NOT NULL REFERENCES users(id),
    complaint_id UUID NOT NULL REFERENCES complaints(id),
    event_type VARCHAR(40) NOT NULL,
    preview VARCHAR(180) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    read_at TIMESTAMPTZ
);
CREATE INDEX ix_notifications_recipient ON notifications(recipient_id, created_at DESC, id);
CREATE INDEX ix_notifications_unread ON notifications(recipient_id, created_at DESC) WHERE read_at IS NULL;
