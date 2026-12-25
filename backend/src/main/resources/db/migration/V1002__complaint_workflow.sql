-- Add assignment history and resolution details without modifying applied migrations.
CREATE TABLE complaint_assignments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    complaint_id UUID NOT NULL REFERENCES complaints(id),
    officer_id UUID NOT NULL REFERENCES users(id),
    assigned_by UUID NOT NULL REFERENCES users(id),
    reason VARCHAR(500),
    assigned_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ended_at TIMESTAMPTZ,
    CONSTRAINT ck_assignment_dates CHECK (ended_at IS NULL OR ended_at >= assigned_at)
);
CREATE UNIQUE INDEX ux_assignment_active ON complaint_assignments(complaint_id) WHERE ended_at IS NULL;
CREATE INDEX ix_assignment_officer ON complaint_assignments(officer_id, assigned_at DESC);
CREATE INDEX ix_assignment_complaint ON complaint_assignments(complaint_id, assigned_at);

ALTER TABLE complaints ADD COLUMN resolution_summary VARCHAR(500);
ALTER TABLE complaints ADD COLUMN resolution_action VARCHAR(1000);
