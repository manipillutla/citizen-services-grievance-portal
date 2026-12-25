package com.civicportal.grievance.routing;

/** Complaint priority levels in ascending order of urgency (SRS FD-31). */
public enum Priority {
    LOW, NORMAL, HIGH, URGENT;

    public static Priority fromCode(String code) {
        return Priority.valueOf(code);
    }

    /** Raises the level by {@code levels}, never beyond {@code cap}. */
    public Priority raise(int levels, Priority cap) {
        int target = Math.min(ordinal() + Math.max(levels, 0), Math.min(cap.ordinal(), values().length - 1));
        return values()[Math.max(target, ordinal())];
    }
}
