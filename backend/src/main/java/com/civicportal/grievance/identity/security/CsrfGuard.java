package com.civicportal.grievance.identity.security;

import com.civicportal.grievance.common.web.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

/**
 * CSRF defence for the cookie-authenticated endpoints (/auth/refresh, /auth/logout), per FD-17.
 * Requires a custom request header (which a cross-site form cannot send) and, when the browser sends an
 * Origin header, that it is one of the configured origins.
 */
@Component
public class CsrfGuard {

    public static final String HEADER = "X-Requested-With";
    public static final String HEADER_VALUE = "XMLHttpRequest";

    private final SecuritySettings settings;

    public CsrfGuard(SecuritySettings settings) {
        this.settings = settings;
    }

    public void verify(HttpServletRequest request) {
        if (!HEADER_VALUE.equals(request.getHeader(HEADER))) {
            throw denied();
        }
        String origin = request.getHeader("Origin");
        if (origin != null && !settings.allowedOrigins().contains(origin)) {
            throw denied();
        }
    }

    private static ApiException denied() {
        return ApiException.forbidden("CSRF_CHECK_FAILED", "The request could not be verified.");
    }
}
