package com.civicportal.grievance.identity.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
    @NotBlank(message = "Please enter your email address.")
    @Size(max = 254, message = "The email address is too long.")
    String email,

    @NotBlank(message = "Please enter your password.")
    @Size(max = 200, message = "The password is too long.")
    String password) {
}
