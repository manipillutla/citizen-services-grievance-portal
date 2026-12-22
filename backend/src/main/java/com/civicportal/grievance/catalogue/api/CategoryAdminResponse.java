package com.civicportal.grievance.catalogue.api;

import java.util.UUID;

public record CategoryAdminResponse(UUID id, String code, String name, String description, int sortOrder,
                                    boolean active, UUID defaultDepartmentId) {
}
