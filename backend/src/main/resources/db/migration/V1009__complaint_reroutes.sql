CREATE TABLE complaint_reroutes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    complaint_id UUID NOT NULL REFERENCES complaints(id),
    previous_department_id UUID NOT NULL REFERENCES departments(id),
    new_department_id UUID NOT NULL REFERENCES departments(id),
    actor_id UUID NOT NULL REFERENCES users(id),
    reason VARCHAR(500) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK(previous_department_id<>new_department_id)
);
CREATE INDEX ix_complaint_reroutes_complaint ON complaint_reroutes(complaint_id,created_at);
