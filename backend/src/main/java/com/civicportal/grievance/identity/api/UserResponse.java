package com.civicportal.grievance.identity.api;

import java.util.List;
import java.util.UUID;

/** Safe view of an account. Never contains password hashes or internal flags. */
public record UserResponse(UUID id, String email, String displayName, String phone,
                           List<String> roles, DepartmentRef department) {

    public record DepartmentRef(UUID id, String code, String name) {
    }
}
