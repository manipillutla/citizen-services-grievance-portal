package com.civicportal.grievance.department.api;

import java.util.UUID;

public record DepartmentResponse(UUID id, String code, String name, String description, String contactEmail,
                                 boolean triage, boolean active) {
}
