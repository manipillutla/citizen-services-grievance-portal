package com.civicportal.grievance.routing;

/**
 * Calculates a complaint's starting priority (SRS FD-31).
 *
 * <p>The base comes from the subcategory's priority policy. Answers the citizen gave to the intake questions
 * can raise it: reported immediate safety risk, several locations or many people affected, an essential public
 * facility out of service. Unanswered and "don't know" answers add nothing, so missing information never
 * creates a more urgent classification. The result never exceeds the policy's maximum.
 */
public final class PriorityCalculator {

    /** Values copied from the priority policy at the time of the calculation. */
    public record Policy(String name, Priority base, int safetyRiskUplift, int multipleLocationsUplift,
                         int facilityOutageUplift, Priority max) {
    }

    /** True only when the question was asked for this subcategory and the citizen answered yes. */
    public record Answers(boolean safetyRisk, boolean multipleLocations, boolean facilityOutage) {
        public static final Answers NONE = new Answers(false, false, false);
    }

    public record Result(Priority priority, String reason) {
    }

    private PriorityCalculator() {
    }

    public static Result calculate(Policy policy, Answers answers) {
        int uplift = 0;
        StringBuilder reason = new StringBuilder("Base " + policy.base() + " (" + policy.name() + ")");
        if (answers.safetyRisk() && policy.safetyRiskUplift() > 0) {
            uplift += policy.safetyRiskUplift();
            reason.append("; +").append(policy.safetyRiskUplift()).append(" immediate safety risk reported");
        }
        if (answers.multipleLocations() && policy.multipleLocationsUplift() > 0) {
            uplift += policy.multipleLocationsUplift();
            reason.append("; +").append(policy.multipleLocationsUplift()).append(" several locations or many people affected");
        }
        if (answers.facilityOutage() && policy.facilityOutageUplift() > 0) {
            uplift += policy.facilityOutageUplift();
            reason.append("; +").append(policy.facilityOutageUplift()).append(" essential public facility out of service");
        }
        Priority result = policy.base().raise(uplift, policy.max());
        if (uplift > 0) {
            reason.append(" → ").append(result);
            if (result.ordinal() < Math.min(policy.base().ordinal() + uplift, Priority.URGENT.ordinal())) {
                reason.append(" (capped at ").append(policy.max()).append(')');
            }
        }
        return new Result(result, reason.toString());
    }
}
