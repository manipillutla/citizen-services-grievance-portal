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

    public record TokenRow(UUID id, UUID userId, UUID familyId, Instant expiresAt, Instant revokedAt, long sessionVersion) {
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

    public void insert(UUID id, UUID userId, UUID familyId, String tokenHash, Instant expiresAt, long sessionVersion) {
        jdbc.sql("""
                insert into refresh_tokens (id, user_id, family_id, token_hash, expires_at, session_version)
                values (:id, :userId, :familyId, :hash, :expiresAt, :version)
                """)
            .param("id", id)
            .param("userId", userId)
            .param("familyId", familyId)
            .param("hash", tokenHash)
            .param("expiresAt", utc(expiresAt))
            .param("version", sessionVersion)
            .update();
    }

    /** Locks the row so two concurrent refreshes of the same token are serialised. */
    public Optional<TokenRow> findByHashForUpdate(String tokenHash) {
        return jdbc.sql("""
                select id, user_id, family_id, expires_at, revoked_at, session_version
                from refresh_tokens where token_hash = :hash for update
                """)
            .param("hash", tokenHash)
            .query((rs, rowNum) -> new TokenRow(
                rs.getObject("id", UUID.class),
                rs.getObject("user_id", UUID.class),
                rs.getObject("family_id", UUID.class),
                toInstant(rs.getObject("expires_at", OffsetDateTime.class)),
                toInstant(rs.getObject("revoked_at", OffsetDateTime.class)), rs.getLong("session_version")))
            .optional();
    }

    public Optional<TokenRow> findByHash(String tokenHash) {
        return jdbc.sql("""
                select id, user_id, family_id, expires_at, revoked_at, session_version
                from refresh_tokens where token_hash = :hash
                """)
            .param("hash", tokenHash)
            .query((rs, rowNum) -> new TokenRow(
                rs.getObject("id", UUID.class),
                rs.getObject("user_id", UUID.class),
                rs.getObject("family_id", UUID.class),
                toInstant(rs.getObject("expires_at", OffsetDateTime.class)),
                toInstant(rs.getObject("revoked_at", OffsetDateTime.class)), rs.getLong("session_version")))
            .optional();
    }

    public void markReplaced(UUID oldId, UUID newId, Instant now) {
        jdbc.sql("update refresh_tokens set revoked_at = :now, replaced_by = :newId where id = :oldId")
            .param("now", utc(now))
            .param("newId", newId)
            .param("oldId", oldId)
            .update();
    }

    public boolean familyRevoked(UUID familyId) {
        return jdbc.sql("select exists(select 1 from revoked_session_families where family_id=:family)")
            .param("family",familyId).query(Boolean.class).single();
    }
    public boolean activeFamily(UUID userId,UUID familyId,long version) {
        return jdbc.sql("""
          select exists(select 1 from refresh_tokens t where t.user_id=:user and t.family_id=:family
          and t.session_version=:version and t.revoked_at is null and t.expires_at>now()
          and not exists(select 1 from revoked_session_families r where r.family_id=t.family_id))
          """).param("user",userId).param("family",familyId).param("version",version).query(Boolean.class).single();
    }
    public void revokeFamily(UUID familyId, Instant now) {
        jdbc.sql("""
          insert into revoked_session_families(family_id,user_id,revoked_at)
          select family_id,user_id,:now from refresh_tokens where family_id=:familyId limit 1
          on conflict(family_id) do nothing
          """).param("now",utc(now)).param("familyId",familyId).update();
    }

    public void revokeAllForUser(UUID userId, Instant now) {
        jdbc.sql("update refresh_tokens set revoked_at = :now where user_id = :userId and revoked_at is null")
            .param("now", utc(now))
            .param("userId", userId)
            .update();
    }
}
