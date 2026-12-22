package com.civicportal.grievance.identity.service;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.civicportal.grievance.common.web.ApiProblem.FieldProblem;
import org.springframework.stereotype.Component;

/**
 * Password rules (SRS FR-01 clarifications): at least 10 characters, at most 72 bytes (the BCrypt limit),
 * not a common password, not the account email, and not a single repeated character.
 */
@Component
public class PasswordPolicy {

    public static final int MIN_LENGTH = 10;
    public static final int MAX_BYTES = 72;

    private static final Set<String> COMMON = Set.copyOf(List.of(
        "password12", "password123", "password1234", "password12345", "password#123", "passw0rd123",
        "1234567890", "12345678901", "123456789012", "0123456789", "1111111111", "0000000000",
        "qwertyuiop", "qwerty1234", "qwerty12345", "1q2w3e4r5t", "1qaz2wsx3edc", "asdfghjkl1",
        "iloveyou12", "iloveyou123", "letmein123", "letmein1234", "welcome123", "welcome1234",
        "admin12345", "admin123456", "administrator", "changeme123", "changeme1234", "abcdefghij",
        "abcd123456", "abc1234567", "trustno1234", "monkey12345", "dragon12345", "football123",
        "baseball123", "superman123", "princess123", "sunshine123", "whatever123", "internet123"));

    public List<FieldProblem> validate(String password, String email) {
        List<FieldProblem> problems = new ArrayList<>();
        if (password == null || password.isEmpty()) {
            problems.add(new FieldProblem("password", "REQUIRED", "Please enter a password."));
            return problems;
        }
        if (password.codePointCount(0, password.length()) < MIN_LENGTH) {
            problems.add(new FieldProblem("password", "TOO_SHORT",
                "Use at least " + MIN_LENGTH + " characters."));
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            problems.add(new FieldProblem("password", "TOO_LONG",
                "Use at most " + MAX_BYTES + " bytes (about 72 ordinary characters)."));
        }
        String lower = password.toLowerCase(Locale.ROOT);
        if (COMMON.contains(lower)) {
            problems.add(new FieldProblem("password", "COMMON_PASSWORD",
                "This password is too common. Choose something less predictable."));
        }
        if (email != null && lower.equals(email.toLowerCase(Locale.ROOT))) {
            problems.add(new FieldProblem("password", "SAME_AS_EMAIL", "The password must not be your email address."));
        }
        if (password.chars().distinct().count() == 1) {
            problems.add(new FieldProblem("password", "REPEATED_CHARACTER",
                "The password must not be a single repeated character."));
        }
        return problems;
    }
}
