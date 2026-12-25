package com.civicportal.grievance.identity.service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.civicportal.grievance.audit.AuditService;
import com.civicportal.grievance.common.web.ApiException;
import com.civicportal.grievance.common.web.ApiProblem.FieldProblem;
import com.civicportal.grievance.identity.api.RegisterRequest;
import com.civicportal.grievance.identity.api.UserResponse;
import com.civicportal.grievance.identity.repository.RefreshTokenRepository;
import com.civicportal.grievance.identity.repository.UserAccount;
import com.civicportal.grievance.identity.repository.UserRepository;
import com.civicportal.grievance.identity.security.JwtService;
import com.civicportal.grievance.identity.security.SecuritySettings;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Registration, login, refresh-token rotation and logout (SRS FR-01, FR-02, FD-14 to FD-17).
 *
 * <p>Failure paths that must still persist state (failed-login counters, token-family revocation, audit rows)
 * are not thrown from inside a transaction, because a thrown exception would roll that state back.
 */
@Service
public class AuthService {

    public record LoginResult(JwtService.AccessToken accessToken, String refreshToken) {
    }

    private static final String INVALID_CREDENTIALS = "INVALID_CREDENTIALS";
    private static final String INVALID_REFRESH = "INVALID_REFRESH_TOKEN";

    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final PasswordPolicy passwordPolicy;
    private final JwtService jwtService;
    private final AuditService audit;
    private final SecuritySettings settings;
    private final Clock clock;
    private final TransactionTemplate tx;
    private final String dummyHash;

    public AuthService(UserRepository users, RefreshTokenRepository refreshTokens, PasswordEncoder passwordEncoder,
                       PasswordPolicy passwordPolicy, JwtService jwtService, AuditService audit,
                       SecuritySettings settings, Clock clock, TransactionTemplate tx) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
        this.passwordPolicy = passwordPolicy;
        this.jwtService = jwtService;
        this.audit = audit;
        this.settings = settings;
        this.clock = clock;
        this.tx = tx;
        // Used to spend the same hashing time for unknown accounts, so response time does not reveal them.
        this.dummyHash = passwordEncoder.encode("not-a-real-password-" + UUID.randomUUID());
    }

    // ------------------------------------------------------------------ registration

    public UserResponse register(RegisterRequest request) {
        String email = normaliseEmail(request.email());
        List<FieldProblem> problems = passwordPolicy.validate(request.password(), email);
        if (!problems.isEmpty()) {
            throw ApiException.validation(problems);
        }
        String displayName = request.displayName().trim();
        String phone = (request.phone() == null || request.phone().isBlank()) ? null : request.phone().trim();
        String hash = passwordEncoder.encode(request.password());
        try {
            UUID userId = tx.execute(status -> {
                UUID id = users.insertUser(email, phone, hash);
                users.insertCitizenProfile(id, displayName);
                users.assignRole(id, "CITIZEN");
                audit.record("USER_REGISTERED", id, "CITIZEN", "USER", id.toString(),
                    AuditService.SUCCESS, null, Map.of());
                return id;
            });
            return new UserResponse(userId, email, displayName, phone, List.of("CITIZEN"), null);
        } catch (DuplicateKeyException e) {
            throw ApiException.conflict("EMAIL_ALREADY_REGISTERED",
                "An account with this email address already exists. Try signing in instead.");
        }
    }

    // ------------------------------------------------------------------ login

    public LoginResult login(String rawEmail, String password) {
        String email = normaliseEmail(rawEmail);
        Optional<UserAccount> found = users.findByEmail(email);
        if (found.isEmpty()) {
            passwordEncoder.matches(password, dummyHash);
            audit.record("LOGIN_FAILED", null, null, "USER", null, AuditService.FAILURE, "UNKNOWN_ACCOUNT", Map.of());
            throw invalidCredentials();
        }
        UserAccount user = found.get();
        Instant now = clock.instant();

        if (user.lockedUntil() != null && !user.lockedUntil().isAfter(now)) {
            users.resetFailedLogins(user.id());
            user = user.withLockCleared();
        }
        if (user.lockedUntil() != null) {
            audit.record("LOGIN_BLOCKED", user.id(), null, "USER", user.id().toString(),
                AuditService.DENIED, "ACCOUNT_TEMPORARILY_LOCKED", Map.of());
            throw tooManyAttempts();
        }
        if (!user.isActive()) {
            passwordEncoder.matches(password, dummyHash);
            audit.record("LOGIN_FAILED", user.id(), null, "USER", user.id().toString(),
                AuditService.FAILURE, "ACCOUNT_NOT_ACTIVE", Map.of());
            throw invalidCredentials();
        }
        if (!passwordEncoder.matches(password, user.passwordHash())) {
            int max = settings.login().maxFailedAttempts();
            users.recordFailedLogin(user.id(), max, now.plus(settings.login().lockDuration()));
            boolean nowLocked = user.failedLoginCount() + 1 >= max;
            audit.record(nowLocked ? "ACCOUNT_LOCKED_TEMPORARILY" : "LOGIN_FAILED", user.id(), null, "USER",
                user.id().toString(), AuditService.FAILURE, "BAD_PASSWORD", Map.of());
            throw invalidCredentials();
        }

        users.resetFailedLogins(user.id());
        List<String> roles = users.findRoleCodes(user.id());
        String refreshToken = TokenCodec.newOpaqueToken();
        UUID tokenId = UUID.randomUUID(), familyId=UUID.randomUUID();
        refreshTokens.insert(tokenId, user.id(), familyId, TokenCodec.sha256Hex(refreshToken),
            now.plus(settings.refresh().ttl()), user.sessionVersion());
        audit.record("LOGIN_SUCCESS", user.id(), primaryRole(roles), "USER", user.id().toString(),
            AuditService.SUCCESS, null, Map.of());
        return new LoginResult(jwtService.issue(user.id(), roles, user.sessionVersion(),familyId), refreshToken);
    }

    // ------------------------------------------------------------------ refresh (rotation + reuse detection)

    private record RefreshOutcome(LoginResult result, boolean failed) {
    }

    public LoginResult refresh(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw invalidRefresh();
        }
        String hash = TokenCodec.sha256Hex(rawRefreshToken);
        RefreshOutcome outcome = tx.execute(status -> rotate(hash));
        if (outcome == null || outcome.failed()) {
            throw invalidRefresh();
        }
        return outcome.result();
    }

    private RefreshOutcome rotate(String hash) {
        Instant now = clock.instant();
        Optional<RefreshTokenRepository.TokenRow> found = refreshTokens.findByHashForUpdate(hash);
        if (found.isEmpty()) {
            return new RefreshOutcome(null, true);
        }
        RefreshTokenRepository.TokenRow row = found.get();
        if (row.revokedAt() != null) {
            // A revoked token is being presented again: treat the whole family as compromised.
            refreshTokens.revokeFamily(row.familyId(), now);
            audit.record("REFRESH_TOKEN_REUSE_DETECTED", row.userId(), null, "USER", row.userId().toString(),
                AuditService.DENIED, "REVOKED_TOKEN_PRESENTED", Map.of());
            return new RefreshOutcome(null, true);
        }
        if (!row.expiresAt().isAfter(now) || refreshTokens.familyRevoked(row.familyId())) {
            return new RefreshOutcome(null, true);
        }
        Optional<UserAccount> user = users.findById(row.userId());
        if (user.isEmpty() || !user.get().isActive() || row.sessionVersion()!=user.get().sessionVersion()) {
            refreshTokens.revokeFamily(row.familyId(), now);
            return new RefreshOutcome(null, true);
        }
        List<String> roles = users.findRoleCodes(row.userId());
        String newToken = TokenCodec.newOpaqueToken();
        UUID newId = UUID.randomUUID();
        refreshTokens.insert(newId, row.userId(), row.familyId(), TokenCodec.sha256Hex(newToken),
            now.plus(settings.refresh().ttl()), user.get().sessionVersion());
        refreshTokens.markReplaced(row.id(), newId, now);
        return new RefreshOutcome(new LoginResult(jwtService.issue(row.userId(), roles, user.get().sessionVersion(),row.familyId()), newToken), false);
    }

    // ------------------------------------------------------------------ logout

    public void logout(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }
        refreshTokens.findByHash(TokenCodec.sha256Hex(rawRefreshToken)).ifPresent(row -> {
            refreshTokens.revokeFamily(row.familyId(), clock.instant());
            audit.record("LOGOUT", row.userId(), null, "USER", row.userId().toString(),
                AuditService.SUCCESS, null, Map.of());
        });
    }

    // ------------------------------------------------------------------ current user

    public UserResponse currentUser(UUID userId) {
        var profile = users.findProfile(userId)
            .orElseThrow(() -> ApiException.unauthorized("UNAUTHENTICATED", "Please sign in to continue."));
        List<String> roles = users.findRoleCodes(userId);
        UserResponse.DepartmentRef department = users.findActiveDepartment(userId)
            .map(d -> new UserResponse.DepartmentRef(d.id(), d.code(), d.name()))
            .orElse(null);
        return new UserResponse(profile.id(), profile.email(), profile.displayName(), profile.phone(), roles, department);
    }

    // ------------------------------------------------------------------ helpers

    static String normaliseEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private static String primaryRole(List<String> roles) {
        return roles.isEmpty() ? null : roles.get(0);
    }

    private static ApiException invalidCredentials() {
        return ApiException.unauthorized(INVALID_CREDENTIALS, "The email address or password is incorrect.");
    }

    private static ApiException tooManyAttempts() {
        return ApiException.tooManyRequests("TOO_MANY_ATTEMPTS",
            "Too many failed sign-in attempts. Please try again in a few minutes.");
    }

    private static ApiException invalidRefresh() {
        return ApiException.unauthorized(INVALID_REFRESH, "Your session has ended. Please sign in again.");
    }
}
