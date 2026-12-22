package com.civicportal.grievance.department.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

/** Partial update: a null field is left unchanged; an empty description or email clears it. The code never changes. */
public record UpdateDepartmentRequest(
    @Size(max = 150, message = "The name is too long.")
    String name,

    @Size(max = 500, message = "The description is too long.")
    String description,

    @Email(message = "Please enter a valid email address.")
    @Size(max = 254, message = "The email address is too long.")
    String contactEmail,

    Boolean active) {
}
