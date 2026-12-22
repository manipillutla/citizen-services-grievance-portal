package com.civicportal.grievance.catalogue.api;

import java.util.UUID;

/** Drives the dynamic complaint form: guidance text and which intake questions to ask. */
public record CatalogueSubcategoryResponse(UUID id, String code, String name, String description,
                                           String formGuidance, boolean emergencyGuidanceRequired,
                                           boolean askSafetyRisk, boolean askMultipleLocations,
                                           boolean askFacilityOutage) {
}
