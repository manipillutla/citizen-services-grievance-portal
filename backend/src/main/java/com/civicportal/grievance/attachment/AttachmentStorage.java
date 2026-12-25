package com.civicportal.grievance.attachment;

import java.util.UUID;

/** Private storage port. Payload IDs are random; callers must authorize before reading. */
public interface AttachmentStorage {
    void put(UUID id,byte[] bytes);
    byte[] read(UUID id);
}
