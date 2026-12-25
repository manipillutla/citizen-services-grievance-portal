-- New automatic closure schedules are created when a complaint is resolved; do not retroactively close legacy cases.
CREATE TABLE closure_settings (
    singleton BOOLEAN PRIMARY KEY DEFAULT TRUE CHECK(singleton),
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    reminder_days INTEGER NOT NULL DEFAULT 5 CHECK(reminder_days BETWEEN 1 AND 29),
    closure_days INTEGER NOT NULL DEFAULT 7 CHECK(closure_days BETWEEN 2 AND 30),
    version BIGINT NOT NULL DEFAULT 0,
    CHECK(reminder_days < closure_days)
);
INSERT INTO closure_settings(singleton) VALUES(TRUE);
CREATE TABLE complaint_closure_schedule (
    complaint_id UUID NOT NULL REFERENCES complaints(id),
    cycle_no INTEGER NOT NULL,
    reminder_at TIMESTAMPTZ NOT NULL,
    close_at TIMESTAMPTZ NOT NULL,
    reminded_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    PRIMARY KEY(complaint_id,cycle_no),
    CHECK(reminder_at < close_at)
);
CREATE INDEX ix_closure_pending ON complaint_closure_schedule(reminder_at,close_at) WHERE completed_at IS NULL;
CREATE TABLE notification_templates (
    event_type VARCHAR(40) PRIMARY KEY,
    label VARCHAR(100) NOT NULL CHECK(length(trim(label)) BETWEEN 1 AND 100),
    version BIGINT NOT NULL DEFAULT 0
);
INSERT INTO notification_templates(event_type,label) VALUES
('COMPLAINT_SUBMITTED','Complaint submitted'),('STATUS_CHANGED_PUBLIC','Complaint status changed'),
('CLARIFICATION_REQUESTED','Clarification requested'),('CLARIFICATION_RECEIVED','Clarification received'),
('ASSIGNED','Complaint assigned'),('REASSIGNED','Complaint reassigned'),('DEPARTMENT_REROUTED','Complaint transferred to another department'),
('ROUTED_TO_TRIAGE','Complaint routed to central triage'),('RESOLVED','Complaint resolved'),('REOPENED','Complaint reopened'),
('PUBLIC_UPDATE','New complaint update'),('CITIZEN_MESSAGE','New citizen message'),('SLA_WARNING','SLA warning'),
('SLA_BREACHED','SLA breached'),('SLA_ESCALATED_L1','SLA escalated'),('SLA_ESCALATED_L2','SLA escalated'),
('AUTO_CLOSE_REMINDER','Review your resolution before automatic closure'),('AUTO_CLOSED','Complaint automatically closed');
