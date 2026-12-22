package com.civicportal.grievance.common.web;

import java.util.List;
import java.util.Locale;

/**
 * Standard error body (Blueprint 5.5), served as {@code application/problem+json}.
 * Never carries stack traces, SQL messages, file paths or secrets.
 */
public record ApiProblem(String type, String title, int status, String code, String detail,
                         String traceId, List<FieldProblem> fieldErrors) {

    public record FieldProblem(String field, String code, String message) {
    }

    public static ApiProblem of(int status, String code, String title, String detail, String traceId,
                                List<FieldProblem> fieldErrors) {
        String type = "https://example.invalid/problems/" + code.toLowerCase(Locale.ROOT).replace('_', '-');
        List<FieldProblem> errors = (fieldErrors == null || fieldErrors.isEmpty()) ? null : fieldErrors;
        return new ApiProblem(type, title, status, code, detail, traceId, errors);
    }
}
