package com.civicportal.grievance.identity.security;

import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/** Issues the short-lived access token (15 minutes by default). Contains only the user id and role codes. */
@Service
public class JwtService {

    public record AccessToken(String value, long expiresInSeconds) {
    }

    private final JwtEncoder encoder;
    private final SecuritySettings settings;
    private final Clock clock;

    public JwtService(JwtEncoder encoder, SecuritySettings settings, Clock clock) {
        this.encoder = encoder;
        this.settings = settings;
        this.clock = clock;
    }

    public AccessToken issue(UUID userId, Collection<String> roleCodes, long sessionVersion, UUID familyId) {
        Instant now = clock.instant();
        Instant expiry = now.plus(settings.jwt().accessTokenTtl());
        JwtClaimsSet claims = JwtClaimsSet.builder()
            .issuer(settings.jwt().issuer())
            .issuedAt(now)
            .expiresAt(expiry)
            .subject(userId.toString())
            .id(UUID.randomUUID().toString())
            .claim("roles", List.copyOf(roleCodes))
            .claim("sv", sessionVersion)
            .claim("sid", familyId.toString())
            .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new AccessToken(token, settings.jwt().accessTokenTtl().toSeconds());
    }
}
