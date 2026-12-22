package com.civicportal.grievance.catalogue.api;

import java.util.UUID;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/**
 * Partial update: null means unchanged. {@code clearDefaultDepartment=true} removes the category's default
 * routing (complaints then fall back to Central Triage). The code never changes.
 */
public record UpdateCategoryRequest(
    @Size(max = 150, message = "The name is too long.")
    String name,

    @Size(max = 500, message = "The description is too long.")
    String description,

    @Min(value = 0, message = "The order must be 0 or more.")
    @Max(value = 100000, message = "The order is too large.")
    Integer sortOrder,

    Boolean active,

    UUID defaultDepartmentId,

    Boolean clearDefaultDepartment) {
}
