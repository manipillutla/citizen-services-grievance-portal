package com.civicportal.grievance.identity.api;

/** Access token returned in the body (kept in memory by the client). The refresh token is only in a cookie. */
public record TokenResponse(String accessToken, String tokenType, long expiresInSeconds) {
}
