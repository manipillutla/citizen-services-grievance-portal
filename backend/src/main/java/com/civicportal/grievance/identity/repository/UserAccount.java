package com.civicportal.grievance.identity.repository;

import java.time.Instant;
import java.util.UUID;

/** Row view of {@code users} used for authentication. */
public record UserAccount(UUID id, String email, String passwordHash, String status,
                          int failedLoginCount, Instant lockedUntil, long sessionVersion) {

    public boolean isActive() {
        return "ACTIVE".equals(status);
    }

    public UserAccount withLockCleared() {
        return new UserAccount(id, email, passwordHash, status, 0, null, sessionVersion);
    }
}
