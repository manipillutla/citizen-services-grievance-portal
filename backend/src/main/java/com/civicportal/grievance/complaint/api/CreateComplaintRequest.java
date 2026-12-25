package com.civicportal.grievance.complaint.api;

import java.time.LocalDate;
import java.util.UUID;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * A new complaint (frames CIT-002 to CIT-006). Length rules for title and description are checked after trimming in
 * the service; the limits here only protect the server from oversized bodies. The three intake answers are only used
 * when the chosen subcategory asks that question; {@code null} means "don't know" or not answered.
 */
public record CreateComplaintRequest(
    @NotNull(message = "Please choose a category.")
    UUID categoryId,

    @NotNull(message = "Please choose a subcategory.")
    UUID subcategoryId,

    @Size(max = 300, message = "The title is too long.")
    String title,

    @Size(max = 3000, message = "The description is too long.")
    String description,

    LocalDate incidentDate,

    UUID areaId,

    @Size(max = 120, message = "The locality is too long.")
    String locality,

    @Size(max = 200, message = "The street or landmark is too long.")
    String streetOrLandmark,

    @Size(max = 10, message = "The postal code is too long.")
    String postalCode,

    Boolean safetyRisk,
    Boolean multipleLocations,
    Boolean facilityOutage) {
}
