package com.civicportal.grievance.identity.repository;

import java.sql.Types;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** SQL access for users, roles and memberships. Explicit SQL keeps the schema owned by Flyway. */
@Repository
public class UserRepository {

    public record ProfileRow(UUID id, String email, String phone, String displayName) {
    }

    public record DepartmentRow(UUID id, String code, String name) {
    }

    private static final RowMapper<UserAccount> ACCOUNT_MAPPER = (rs, rowNum) -> {
        OffsetDateTime lockedUntil = rs.getObject("locked_until", OffsetDateTime.class);
        return new UserAccount(
            rs.getObject("id", UUID.class),
            rs.getString("email"),
            rs.getString("password_hash"),
            rs.getString("account_status"),
            rs.getInt("failed_login_count"),
            lockedUntil == null ? null : lockedUntil.toInstant(), rs.getLong("session_version"));
    };

    private static final String ACCOUNT_COLUMNS =
        "select id, email, password_hash, account_status, failed_login_count, locked_until, session_version from users ";

    private final JdbcClient jdbc;

    public UserRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public record ActiveSession(long version,List<String> roles) {}
    public Optional<ActiveSession> activeSession(UUID id) {
        return jdbc.sql("""
            select u.session_version,
                array(select r.code from user_role_assignments a join roles r on r.id=a.role_id where a.user_id=u.id order by r.code) roles
            from users u where u.id=:id and u.account_status='ACTIVE'
            """).param("id",id).query((rs,n)->new ActiveSession(rs.getLong("session_version"),
            java.util.Arrays.stream((Object[])rs.getArray("roles").getArray()).map(String::valueOf).toList())).optional();
    }

    public Optional<UserAccount> findByEmail(String normalisedEmail) {
        return jdbc.sql(ACCOUNT_COLUMNS + "where email = :email")
            .param("email", normalisedEmail)
            .query(ACCOUNT_MAPPER)
            .optional();
    }

    public Optional<UserAccount> findById(UUID id) {
        return jdbc.sql(ACCOUNT_COLUMNS + "where id = :id")
            .param("id", id)
            .query(ACCOUNT_MAPPER)
            .optional();
    }

    public UUID insertUser(String email, String phone, String passwordHash) {
        return jdbc.sql("""
                insert into users (email, phone, password_hash)
                values (:email, :phone, :hash)
                returning id
                """)
            .param("email", email)
            .param("phone", phone, Types.VARCHAR)
            .param("hash", passwordHash)
            .query(UUID.class)
            .single();
    }

    public void insertCitizenProfile(UUID userId, String displayName) {
        jdbc.sql("insert into citizen_profiles (user_id, display_name) values (:userId, :name)")
            .param("userId", userId)
            .param("name", displayName)
            .update();
    }

    public void assignRole(UUID userId, String roleCode) {
        jdbc.sql("""
                insert into user_role_assignments (user_id, role_id)
                select :userId, id from roles where code = :role
                """)
            .param("userId", userId)
            .param("role", roleCode)
            .update();
    }

    public List<String> findRoleCodes(UUID userId) {
        return jdbc.sql("""
                select r.code from user_role_assignments ura
                join roles r on r.id = ura.role_id
                where ura.user_id = :userId
                order by r.code
                """)
            .param("userId", userId)
            .query(String.class)
            .list();
    }

    public Optional<DepartmentRow> findActiveDepartment(UUID userId) {
        return jdbc.sql("""
                select d.id, d.code, d.name
                from department_memberships m
                join departments d on d.id = m.department_id
                where m.user_id = :userId and m.active
                """)
            .param("userId", userId)
            .query((rs, rowNum) -> new DepartmentRow(
                rs.getObject("id", UUID.class), rs.getString("code"), rs.getString("name")))
            .optional();
    }

    public Optional<ProfileRow> findProfile(UUID userId) {
        return jdbc.sql("""
                select u.id, u.email, u.phone, coalesce(cp.display_name,sp.display_name) as display_name
                from users u
                left join citizen_profiles cp on cp.user_id = u.id
                left join staff_profiles sp on sp.user_id = u.id
                where u.id = :userId
                """)
            .param("userId", userId)
            .query((rs, rowNum) -> new ProfileRow(
                rs.getObject("id", UUID.class), rs.getString("email"),
                rs.getString("phone"), rs.getString("display_name")))
            .optional();
    }

    public void recordFailedLogin(UUID userId, int maxAttempts, Instant lockUntil) {
        jdbc.sql("""
                update users
                set failed_login_count = failed_login_count + 1,
                    locked_until = case when failed_login_count + 1 >= :max
                                        then cast(:lockUntil as timestamptz) else locked_until end,
                    updated_at = now()
                where id = :id
                """)
            .param("max", maxAttempts)
            .param("lockUntil", OffsetDateTime.ofInstant(lockUntil, ZoneOffset.UTC))
            .param("id", userId)
            .update();
    }

    public void resetFailedLogins(UUID userId) {
        jdbc.sql("""
                update users set failed_login_count = 0, locked_until = null, updated_at = now()
                where id = :id and (failed_login_count <> 0 or locked_until is not null)
                """)
            .param("id", userId)
            .update();
    }
}
