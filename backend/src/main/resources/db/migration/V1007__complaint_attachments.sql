-- Private evidence; metadata and the storage port's database payload commit together.
CREATE TABLE complaint_attachments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    complaint_id UUID NOT NULL REFERENCES complaints(id),
    uploader_id UUID NOT NULL REFERENCES users(id),
    uploader_role VARCHAR(30) NOT NULL CHECK (uploader_role IN ('CITIZEN','OFFICER')),
    cycle_no INTEGER NOT NULL CHECK (cycle_no>0),
    filename VARCHAR(160) NOT NULL,
    media_type VARCHAR(40) NOT NULL CHECK (media_type IN ('image/jpeg','image/png','application/pdf')),
    file_size INTEGER NOT NULL CHECK (file_size BETWEEN 1 AND 5242880),
    upload_key UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE(complaint_id,uploader_id,upload_key)
);
CREATE INDEX ix_complaint_attachments_complaint ON complaint_attachments(complaint_id,created_at);
CREATE INDEX ix_complaint_attachments_rate ON complaint_attachments(uploader_id,created_at);
CREATE TABLE attachment_payloads (
    attachment_id UUID PRIMARY KEY REFERENCES complaint_attachments(id),
    contents BYTEA NOT NULL CHECK (octet_length(contents) BETWEEN 1 AND 5242880)
);
