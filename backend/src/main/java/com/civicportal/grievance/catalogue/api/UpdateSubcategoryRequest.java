package com.civicportal.grievance.catalogue.api;

import java.util.UUID;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/** Partial update: null means unchanged; empty description or guidance text clears it. Code and category never change. */
public record UpdateSubcategoryRequest(
    @Size(max = 150, message = "The name is too long.")
    String name,

    @Size(max = 500, message = "The description is too long.")
    String description,

    @Size(max = 1000, message = "The guidance text is too long.")
    String formGuidance,

    @Min(value = 0, message = "The order must be 0 or more.")
    @Max(value = 100000, message = "The order is too large.")
    Integer sortOrder,

    UUID priorityPolicyId,
    Boolean emergencyGuidanceRequired,
    Boolean askSafetyRisk,
    Boolean askMultipleLocations,
    Boolean askFacilityOutage,
    Boolean active) {
}
