package com.civicportal.grievance.identity.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
    @NotBlank(message = "Please enter your email address.")
    @Email(message = "Please enter a valid email address.")
    @Size(max = 254, message = "The email address is too long.")
    String email,

    @NotBlank(message = "Please enter a password.")
    @Size(max = 72, message = "The password is too long.")
    String password,

    @NotBlank(message = "Please enter your name.")
    @Size(max = 120, message = "The name is too long.")
    String displayName,

    @Pattern(regexp = "^\\+?[0-9][0-9 ()\\-]{5,18}$", message = "Please enter a valid phone number.")
    String phone) {
}
