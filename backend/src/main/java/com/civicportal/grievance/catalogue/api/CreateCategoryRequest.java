package com.civicportal.grievance.catalogue.api;

import java.util.UUID;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateCategoryRequest(
    @NotBlank(message = "Please enter a code.")
    @Pattern(regexp = "^[A-Z][A-Z0-9_]{1,39}$",
        message = "Use 2 to 40 capital letters, digits or underscores, starting with a letter.")
    String code,

    @NotBlank(message = "Please enter a name.")
    @Size(max = 150, message = "The name is too long.")
    String name,

    @Size(max = 500, message = "The description is too long.")
    String description,

    @Min(value = 0, message = "The order must be 0 or more.")
    @Max(value = 100000, message = "The order is too large.")
    Integer sortOrder,

    UUID defaultDepartmentId) {
}
