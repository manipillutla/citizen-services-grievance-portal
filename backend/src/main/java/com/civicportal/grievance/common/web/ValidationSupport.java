package com.civicportal.grievance.common.web;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Small helpers for rules that bean-validation annotations cannot express (for example partial updates). */
public final class ValidationSupport {

    private ValidationSupport() {
    }

    /** Collects field problems and throws a single VALIDATION_ERROR when any were added. */
    public static final class Collector {
        private final List<ApiProblem.FieldProblem> problems = new ArrayList<>();

        public Collector add(String field, String code, String message) {
            problems.add(new ApiProblem.FieldProblem(field, code, message));
            return this;
        }

        public Collector requirePattern(String field, String value, Pattern pattern, String message) {
            if (value == null || !pattern.matcher(value).matches()) {
                add(field, "INVALID_FORMAT", message);
            }
            return this;
        }

        public ApiException toException() {
            return ApiException.validation(problems);
        }

        public void throwIfAny() {
            if (!problems.isEmpty()) {
                throw ApiException.validation(problems);
            }
        }
    }

    /** Returns the trimmed text, or null when null/blank. Use for optional text fields. */
    public static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public static ApiException notFound(String code, String detail) {
        return new ApiException(404, code, "Not found", detail, null);
    }

    public static ApiException conflict(String code, String detail) {
        return ApiException.conflict(code, detail);
    }
}
