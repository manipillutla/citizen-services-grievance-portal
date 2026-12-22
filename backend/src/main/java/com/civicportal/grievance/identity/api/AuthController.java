package com.civicportal.grievance.identity.api;

import java.time.Duration;

import com.civicportal.grievance.identity.security.CsrfGuard;
import com.civicportal.grievance.identity.security.SecuritySettings;
import com.civicportal.grievance.identity.service.AuthService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.WebUtils;

/** Public authentication endpoints. Refresh and logout use the HttpOnly cookie plus a CSRF header check. */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final CsrfGuard csrfGuard;
    private final SecuritySettings settings;

    public AuthController(AuthService authService, CsrfGuard csrfGuard, SecuritySettings settings) {
        this.authService = authService;
        this.csrfGuard = csrfGuard;
        this.settings = settings;
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthService.LoginResult result = authService.login(request.email(), request.password());
        return tokenResponse(result);
    }

    @PostMapping("/refresh")
    public ResponseEntity<TokenResponse> refresh(HttpServletRequest request) {
        csrfGuard.verify(request);
        AuthService.LoginResult result = authService.refresh(readRefreshCookie(request));
        return tokenResponse(result);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        csrfGuard.verify(request);
        authService.logout(readRefreshCookie(request));
        return ResponseEntity.noContent()
            .header(HttpHeaders.SET_COOKIE, refreshCookie("", Duration.ZERO).toString())
            .build();
    }

    private ResponseEntity<TokenResponse> tokenResponse(AuthService.LoginResult result) {
        TokenResponse body = new TokenResponse(result.accessToken().value(), "Bearer",
            result.accessToken().expiresInSeconds());
        return ResponseEntity.ok()
            .header(HttpHeaders.SET_COOKIE, refreshCookie(result.refreshToken(), settings.refresh().ttl()).toString())
            .header(HttpHeaders.CACHE_CONTROL, "no-store")
            .body(body);
    }

    private String readRefreshCookie(HttpServletRequest request) {
        Cookie cookie = WebUtils.getCookie(request, settings.refresh().cookieName());
        return cookie == null ? null : cookie.getValue();
    }

    private ResponseCookie refreshCookie(String value, Duration maxAge) {
        return ResponseCookie.from(settings.refresh().cookieName(), value)
            .httpOnly(true)
            .secure(settings.refresh().cookieSecure())
            .sameSite("Strict")
            .path(settings.refresh().cookiePath())
            .maxAge(maxAge)
            .build();
    }
}
