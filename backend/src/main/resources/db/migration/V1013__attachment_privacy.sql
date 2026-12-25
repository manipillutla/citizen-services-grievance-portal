ALTER TABLE complaint_attachments ADD COLUMN visibility VARCHAR(20) NOT NULL DEFAULT 'CITIZEN_VISIBLE' CHECK(visibility IN ('CITIZEN_VISIBLE','INTERNAL'));
ALTER TABLE complaint_attachments ADD COLUMN context VARCHAR(20) NOT NULL DEFAULT 'SUBMISSION' CHECK(context IN ('SUBMISSION','MESSAGE','RESOLUTION'));
ALTER TABLE complaint_attachments ADD COLUMN sha256 CHAR(64);
ALTER TABLE complaint_attachments ADD COLUMN scan_state VARCHAR(20) NOT NULL DEFAULT 'NOT_SCANNED' CHECK(scan_state IN ('NOT_SCANNED'));
UPDATE complaint_attachments a SET sha256=encode(sha256(p.contents),'hex'),context=case when uploader_role='OFFICER' then 'RESOLUTION' else 'SUBMISSION' end
FROM attachment_payloads p WHERE p.attachment_id=a.id;
ALTER TABLE complaint_attachments ALTER COLUMN sha256 SET NOT NULL;
