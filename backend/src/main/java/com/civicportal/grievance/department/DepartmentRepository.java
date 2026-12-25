package com.civicportal.grievance.department;

import java.sql.Types;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class DepartmentRepository {

    public record DepartmentRow(UUID id, String code, String name, String description, String contactEmail,
                                boolean triage, boolean active) {
    }

    public record AreaRow(UUID id, String code, String name) {
    }

    private static final RowMapper<DepartmentRow> MAPPER = (rs, rowNum) -> new DepartmentRow(
        rs.getObject("id", UUID.class), rs.getString("code"), rs.getString("name"),
        rs.getString("description"), rs.getString("contact_email"),
        rs.getBoolean("is_triage"), rs.getBoolean("active"));

    private static final String SELECT =
        "select id, code, name, description, contact_email, is_triage, active from departments ";

    private final JdbcClient jdbc;

    public DepartmentRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<DepartmentRow> findAll() {
        return jdbc.sql(SELECT + "order by is_triage, name").query(MAPPER).list();
    }

    public Optional<DepartmentRow> findById(UUID id) {
        return jdbc.sql(SELECT + "where id = :id").param("id", id).query(MAPPER).optional();
    }

    public boolean codeExists(String code) {
        return jdbc.sql("select count(*) from departments where code = :code")
            .param("code", code).query(Long.class).single() > 0;
    }

    public UUID insert(String code, String name, String description, String contactEmail) {
        return jdbc.sql("""
                insert into departments (code, name, description, contact_email)
                values (:code, :name, :description, :contactEmail)
                returning id
                """)
            .param("code", code)
            .param("name", name)
            .param("description", description, Types.VARCHAR)
            .param("contactEmail", contactEmail, Types.VARCHAR)
            .query(UUID.class)
            .single();
    }

    public void update(UUID id, String name, String description, String contactEmail, boolean active) {
        jdbc.sql("""
                update departments
                set name = :name, description = :description, contact_email = :contactEmail,
                    active = :active, updated_at = now()
                where id = :id
                """)
            .param("id", id)
            .param("name", name)
            .param("description", description, Types.VARCHAR)
            .param("contactEmail", contactEmail, Types.VARCHAR)
            .param("active", active)
            .update();
    }

    public long countActiveRoutingRules(UUID departmentId) {
        return jdbc.sql("select count(*) from routing_rules where department_id = :id and active")
            .param("id", departmentId).query(Long.class).single();
    }

    public long countActiveMembers(UUID departmentId) {
        return jdbc.sql("select count(*) from department_memberships where department_id = :id and active")
            .param("id", departmentId).query(Long.class).single();
    }

    public Optional<AreaRow> findActiveArea(UUID id) {
        return jdbc.sql("select id, code, name from areas where id = :id and active")
            .param("id", id)
            .query((rs, rowNum) -> new AreaRow(rs.getObject("id", UUID.class), rs.getString("code"), rs.getString("name")))
            .optional();
    }

    public List<AreaRow> findActiveAreas() {
        return jdbc.sql("select id, code, name from areas where active order by sort_order, name")
            .query((rs, rowNum) -> new AreaRow(
                rs.getObject("id", UUID.class), rs.getString("code"), rs.getString("name")))
            .list();
    }
}
