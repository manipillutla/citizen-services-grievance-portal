package com.civicportal.grievance.common.web;

import java.util.List;

/** A business or request error that is safe to show to the client. Mapped to {@link ApiProblem}. */
public class ApiException extends RuntimeException {

    private final int status;
    private final String code;
    private final String title;
    private final List<ApiProblem.FieldProblem> fieldErrors;

    public ApiException(int status, String code, String title, String detail,
                        List<ApiProblem.FieldProblem> fieldErrors) {
        super(detail);
        this.status = status;
        this.code = code;
        this.title = title;
        this.fieldErrors = fieldErrors;
    }

    public int status() {
        return status;
    }

    public String code() {
        return code;
    }

    public String title() {
        return title;
    }

    public List<ApiProblem.FieldProblem> fieldErrors() {
        return fieldErrors;
    }

    public static ApiException validation(List<ApiProblem.FieldProblem> fieldErrors) {
        return new ApiException(400, "VALIDATION_ERROR", "Request validation failed",
            "One or more fields are invalid.", fieldErrors);
    }

    public static ApiException unauthorized(String code, String detail) {
        return new ApiException(401, code, "Authentication failed", detail, null);
    }

    public static ApiException forbidden(String code, String detail) {
        return new ApiException(403, code, "Access denied", detail, null);
    }

    public static ApiException conflict(String code, String detail) {
        return new ApiException(409, code, "Conflict", detail, null);
    }

    public static ApiException tooManyRequests(String code, String detail) {
        return new ApiException(429, code, "Too many requests", detail, null);
    }
}
