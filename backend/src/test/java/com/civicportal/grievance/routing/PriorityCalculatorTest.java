package com.civicportal.grievance.routing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.civicportal.grievance.routing.PriorityCalculator.Answers;
import com.civicportal.grievance.routing.PriorityCalculator.Policy;

class PriorityCalculatorTest {

    private static Policy policy(Priority base, Priority max) {
        return new Policy("Test base priority", base, 2, 1, 1, max);
    }

    @Test
    void noAnswersKeepTheBasePriority() {
        var result = PriorityCalculator.calculate(policy(Priority.NORMAL, Priority.URGENT), Answers.NONE);
        assertEquals(Priority.NORMAL, result.priority());
        assertEquals("Base NORMAL (Test base priority)", result.reason());
    }

    @Test
    void reportedSafetyRiskRaisesTwoLevels() {
        var result = PriorityCalculator.calculate(policy(Priority.NORMAL, Priority.URGENT), new Answers(true, false, false));
        assertEquals(Priority.URGENT, result.priority());
        assertTrue(result.reason().contains("+2 immediate safety risk reported"));
        assertTrue(result.reason().endsWith("→ URGENT"));
    }

    @Test
    void multipleLocationsAndFacilityOutageEachRaiseOneLevel() {
        assertEquals(Priority.NORMAL, PriorityCalculator.calculate(policy(Priority.LOW, Priority.URGENT), new Answers(false, true, false)).priority());
        assertEquals(Priority.HIGH, PriorityCalculator.calculate(policy(Priority.LOW, Priority.URGENT), new Answers(false, true, true)).priority());
    }

    @Test
    void neverExceedsUrgent() {
        var result = PriorityCalculator.calculate(policy(Priority.HIGH, Priority.URGENT), new Answers(true, true, true));
        assertEquals(Priority.URGENT, result.priority());
        assertFalse(result.reason().contains("capped"));
    }

    @Test
    void respectsThePolicyMaximum() {
        var result = PriorityCalculator.calculate(policy(Priority.NORMAL, Priority.HIGH), new Answers(true, false, false));
        assertEquals(Priority.HIGH, result.priority());
        assertTrue(result.reason().contains("capped at HIGH"));
    }

    @Test
    void zeroUpliftPoliciesIgnoreAnswers() {
        var flat = new Policy("Flat", Priority.LOW, 0, 0, 0, Priority.URGENT);
        assertEquals(Priority.LOW, PriorityCalculator.calculate(flat, new Answers(true, true, true)).priority());
    }

    @Test
    void raisingNeverLowersAPriority() {
        assertEquals(Priority.HIGH, Priority.HIGH.raise(1, Priority.NORMAL));
        assertEquals(Priority.HIGH, Priority.HIGH.raise(-3, Priority.URGENT));
    }
}
