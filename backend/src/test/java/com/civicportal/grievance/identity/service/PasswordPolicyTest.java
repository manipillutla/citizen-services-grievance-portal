package com.civicportal.grievance.identity.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import com.civicportal.grievance.common.web.ApiProblem.FieldProblem;
import org.junit.jupiter.api.Test;

class PasswordPolicyTest {

    private final PasswordPolicy policy = new PasswordPolicy();

    private List<String> codes(String password, String email) {
        return policy.validate(password, email).stream().map(FieldProblem::code).toList();
    }

    @Test
    void acceptsAStrongPassword() {
        assertTrue(policy.validate("Correct-Horse-9-Battery", "user@example.test").isEmpty());
    }

    @Test
    void rejectsShortPasswords() {
        assertTrue(codes("Short#1", "user@example.test").contains("TOO_SHORT"));
    }

    @Test
    void rejectsPasswordsLongerThanBcryptLimit() {
        assertTrue(codes("a1".repeat(40), "user@example.test").contains("TOO_LONG"));
    }

    @Test
    void rejectsCommonPasswordsIgnoringCase() {
        assertTrue(codes("PassWord123", "user@example.test").contains("COMMON_PASSWORD"));
    }

    @Test
    void rejectsPasswordEqualToEmail() {
        assertTrue(codes("someone@example.test", "SomeOne@Example.test").contains("SAME_AS_EMAIL"));
    }

    @Test
    void rejectsRepeatedCharacter() {
        assertTrue(codes("aaaaaaaaaaaa", "user@example.test").contains("REPEATED_CHARACTER"));
    }

    @Test
    void reportsRequiredWhenEmpty() {
        assertEquals(List.of("REQUIRED"), codes("", "user@example.test"));
    }
}
