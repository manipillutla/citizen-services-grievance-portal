package com.civicportal.grievance.catalogue.api;

import java.util.UUID;

public record SubcategoryAdminResponse(UUID id, UUID categoryId, String code, String name, String description,
                                       String formGuidance, int sortOrder, UUID priorityPolicyId,
                                       boolean emergencyGuidanceRequired, boolean askSafetyRisk,
                                       boolean askMultipleLocations, boolean askFacilityOutage, boolean active) {
}
