package com.civicportal.grievance.department.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateDepartmentRequest(
    @NotBlank(message = "Please enter a code.")
    @Pattern(regexp = "^[A-Z][A-Z0-9_]{1,39}$",
        message = "Use 2 to 40 capital letters, digits or underscores, starting with a letter.")
    String code,

    @NotBlank(message = "Please enter a name.")
    @Size(max = 150, message = "The name is too long.")
    String name,

    @Size(max = 500, message = "The description is too long.")
    String description,

    @Email(message = "Please enter a valid email address.")
    @Size(max = 254, message = "The email address is too long.")
    String contactEmail) {
}
