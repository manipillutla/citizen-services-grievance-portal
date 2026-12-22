package com.civicportal.grievance.common.web;

import java.io.IOException;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Component;

/** Writes problem+json for errors raised inside the security filter chain (before controllers run). */
@Component
public class ProblemResponseWriter {

    private final ObjectMapper objectMapper;

    public ProblemResponseWriter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public void unauthorized(HttpServletRequest request, HttpServletResponse response,
                             AuthenticationException exception) throws IOException {
        write(response, 401, "UNAUTHENTICATED", "Authentication required", "Please sign in to continue.");
    }

    public void forbidden(HttpServletRequest request, HttpServletResponse response,
                          AccessDeniedException exception) throws IOException {
        write(response, 403, "ACCESS_DENIED", "Access denied", "You do not have permission to perform this action.");
    }

    private void write(HttpServletResponse response, int status, String code, String title, String detail)
        throws IOException {
        ApiProblem problem = ApiProblem.of(status, code, title, detail, MDC.get(TraceIdFilter.MDC_KEY), null);
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getOutputStream(), problem);
    }
}
