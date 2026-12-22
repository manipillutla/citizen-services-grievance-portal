package com.civicportal.grievance.identity.repository;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Stores only the SHA-256 hash of each refresh token (never the token itself). */
@Repository
public class RefreshTokenRepository {

    public record TokenRow(UUID id, UUID userId, UUID familyId, Instant expiresAt, Instant revokedAt) {
    }

    private final JdbcClient jdbc;

    public RefreshTokenRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    private static OffsetDateTime utc(Instant instant) {
        return OffsetDateTime.ofInstant(instant, ZoneOffset.UTC);
    }

    private static Instant toInstant(OffsetDateTime value) {
        return value == null ? null : value.toInstant();
    }

    public void insert(UUID id, UUID userId, UUID familyId, String tokenHash, Instant expiresAt) {
        jdbc.sql("""
                insert into refresh_tokens (id, user_id, family_id, token_hash, expires_at)
                values (:id, :userId, :familyId, :hash, :expiresAt)
                """)
            .param("id", id)
            .param("userId", userId)
            .param("familyId", familyId)
            .param("hash", tokenHash)
            .param("expiresAt", utc(expiresAt))
            .update();
    }

    /** Locks the row so two concurrent refreshes of the same token are serialised. */
    public Optional<TokenRow> findByHashForUpdate(String tokenHash) {
        return jdbc.sql("""
                select id, user_id, family_id, expires_at, revoked_at
                from refresh_tokens where token_hash = :hash for update
                """)
            .param("hash", tokenHash)
            .query((rs, rowNum) -> new TokenRow(
                rs.getObject("id", UUID.class),
                rs.getObject("user_id", UUID.class),
                rs.getObject("family_id", UUID.class),
                toInstant(rs.getObject("expires_at", OffsetDateTime.class)),
                toInstant(rs.getObject("revoked_at", OffsetDateTime.class))))
            .optional();
    }

    public Optional<TokenRow> findByHash(String tokenHash) {
        return jdbc.sql("""
                select id, user_id, family_id, expires_at, revoked_at
                from refresh_tokens where token_hash = :hash
                """)
            .param("hash", tokenHash)
            .query((rs, rowNum) -> new TokenRow(
                rs.getObject("id", UUID.class),
                rs.getObject("user_id", UUID.class),
                rs.getObject("family_id", UUID.class),
                toInstant(rs.getObject("expires_at", OffsetDateTime.class)),
                toInstant(rs.getObject("revoked_at", OffsetDateTime.class))))
            .optional();
    }

    public void markReplaced(UUID oldId, UUID newId, Instant now) {
        jdbc.sql("update refresh_tokens set revoked_at = :now, replaced_by = :newId where id = :oldId")
            .param("now", utc(now))
            .param("newId", newId)
            .param("oldId", oldId)
            .update();
    }

    public void revokeFamily(UUID familyId, Instant now) {
        jdbc.sql("update refresh_tokens set revoked_at = :now where family_id = :familyId and revoked_at is null")
            .param("now", utc(now))
            .param("familyId", familyId)
            .update();
    }

    public void revokeAllForUser(UUID userId, Instant now) {
        jdbc.sql("update refresh_tokens set revoked_at = :now where user_id = :userId and revoked_at is null")
            .param("now", utc(now))
            .param("userId", userId)
            .update();
    }
}
