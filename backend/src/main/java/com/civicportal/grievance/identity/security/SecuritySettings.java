package com.civicportal.grievance.identity.security;

import java.time.Duration;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Typed settings under {@code app.security} (SRS FD-17). */
@ConfigurationProperties(prefix = "app.security")
public record SecuritySettings(
    @DefaultValue Jwt jwt,
    @DefaultValue Refresh refresh,
    @DefaultValue Login login,
    @DefaultValue({"http://localhost:5173", "http://localhost:8080"}) List<String> allowedOrigins) {

    /** Access token (JWT) settings. The secret must be at least 32 bytes and is never committed. */
    public record Jwt(
        String secret,
        @DefaultValue("citizen-services-portal") String issuer,
        @DefaultValue("15m") Duration accessTokenTtl) {
    }

    /** Refresh-token cookie settings. {@code cookieSecure} may be false only for local http development. */
    public record Refresh(
        @DefaultValue("7d") Duration ttl,
        @DefaultValue("refresh_token") String cookieName,
        @DefaultValue("true") boolean cookieSecure,
        @DefaultValue("/api/v1/auth") String cookiePath) {
    }

    /** Account lock policy (5 consecutive failures lock the account for 15 minutes). */
    public record Login(
        @DefaultValue("5") int maxFailedAttempts,
        @DefaultValue("15m") Duration lockDuration) {
    }
}
