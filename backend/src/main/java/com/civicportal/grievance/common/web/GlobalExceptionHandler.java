package com.civicportal.grievance.common.web;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Maps every failure to the standard {@link ApiProblem} body. */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Object> handleApiException(ApiException ex) {
        return respond(ex.status(), ex.code(), ex.title(), ex.getMessage(), ex.fieldErrors(), null);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Object> handleAccessDenied(AccessDeniedException ex) {
        return respond(403, "ACCESS_DENIED", "Access denied", "You do not have permission to perform this action.",
            null, null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpected(Exception ex) {
        log.error("Unhandled exception", ex);
        return respond(500, "INTERNAL_ERROR", "Unexpected error",
            "Something went wrong. Please try again later and quote the trace id if the problem continues.",
            null, null);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
                                                                  HttpHeaders headers, HttpStatusCode status,
                                                                  WebRequest request) {
        List<ApiProblem.FieldProblem> errors = ex.getBindingResult().getFieldErrors().stream()
            .map(fe -> new ApiProblem.FieldProblem(fe.getField(), mapConstraint(fe.getCode()), fe.getDefaultMessage()))
            .toList();
        return respond(400, "VALIDATION_ERROR", "Request validation failed", "One or more fields are invalid.",
            errors, headers);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
                                                             HttpStatusCode statusCode, WebRequest request) {
        int value = statusCode.value();
        if (ex instanceof org.springframework.web.multipart.MaxUploadSizeExceededException) {
            return respond(413, "ATTACHMENT_TOO_LARGE", "File too large", "Files must be at most 5 MB.", null, headers);
        }
        String code;
        if (ex instanceof HttpMessageNotReadableException) {
            code = "MALFORMED_REQUEST";
        } else {
            code = switch (value) {
                case 400 -> "BAD_REQUEST";
                case 404 -> "NOT_FOUND";
                case 405 -> "METHOD_NOT_ALLOWED";
                case 406 -> "NOT_ACCEPTABLE";
                case 415 -> "UNSUPPORTED_MEDIA_TYPE";
                default -> value >= 500 ? "INTERNAL_ERROR" : "REQUEST_ERROR";
            };
        }
        HttpStatus resolved = HttpStatus.resolve(value);
        String title = resolved != null ? resolved.getReasonPhrase() : "Error";
        String detail = value >= 500 ? "Something went wrong." : "The request could not be processed.";
        return respond(value, code, title, detail, null, headers);
    }

    private ResponseEntity<Object> respond(int status, String code, String title, String detail,
                                           List<ApiProblem.FieldProblem> fieldErrors, HttpHeaders headers) {
        ApiProblem problem = ApiProblem.of(status, code, title, detail, MDC.get(TraceIdFilter.MDC_KEY), fieldErrors);
        ResponseEntity.BodyBuilder builder = ResponseEntity.status(status).contentType(MediaType.APPLICATION_PROBLEM_JSON);
        if (headers != null) {
            builder.headers(headers);
            builder.contentType(MediaType.APPLICATION_PROBLEM_JSON);
        }
        return builder.body(problem);
    }

    private static String mapConstraint(String constraintCode) {
        if (constraintCode == null) {
            return "INVALID";
        }
        return switch (constraintCode) {
            case "NotBlank", "NotNull", "NotEmpty" -> "REQUIRED";
            case "Email", "Pattern" -> "INVALID_FORMAT";
            case "Size", "Length" -> "INVALID_LENGTH";
            default -> "INVALID";
        };
    }
}
