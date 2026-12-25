package com.civicportal.grievance.complaint.api;

import java.time.Instant;
import java.util.UUID;

/** Returned after a successful submission (frame CIT-007). Contains no internal staff information. */
public record ComplaintCreatedResponse(UUID id, String referenceNumber, String status, String priority, Instant submittedAt,
                                       String categoryName, String subcategoryName, String departmentName, String message) {
}
