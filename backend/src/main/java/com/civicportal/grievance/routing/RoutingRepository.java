package com.civicportal.grievance.routing;

import java.sql.Types;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class RoutingRepository {

    public record RuleMatch(UUID ruleId, int ruleVersion, UUID departmentId, String departmentName) {
    }

    public record TriageDepartment(UUID id, String name) {
    }

    private final JdbcClient jdbc;

    public RoutingRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Best matching active rule that points to an active, non-triage department. A rule for the subcategory beats a
     * category-level rule, a rule for the ward beats an all-wards rule, then the lowest rule_order wins.
     */
    public Optional<RuleMatch> findBestRule(UUID categoryId, UUID subcategoryId, UUID areaId) {
        return jdbc.sql("""
                select r.id, r.rule_version, d.id as department_id, d.name as department_name
                from routing_rules r
                join departments d on d.id = r.department_id and d.active and not d.is_triage
                where r.active
                  and r.category_id = :categoryId
                  and (r.subcategory_id is null or r.subcategory_id = :subcategoryId)
                  and (r.area_id is null or r.area_id = cast(:areaId as uuid))
                  and r.valid_from <= current_date
                  and (r.valid_to is null or r.valid_to >= current_date)
                order by (r.subcategory_id is not null) desc, (r.area_id is not null) desc, r.rule_order, r.created_at
                limit 1
                """)
            .param("categoryId", categoryId)
            .param("subcategoryId", subcategoryId)
            .param("areaId", areaId == null ? null : areaId.toString(), Types.VARCHAR)
            .query((rs, rowNum) -> new RuleMatch(rs.getObject("id", UUID.class), rs.getInt("rule_version"),
                rs.getObject("department_id", UUID.class), rs.getString("department_name")))
            .optional();
    }

    public TriageDepartment findTriageDepartment() {
        return jdbc.sql("select id, name from departments where is_triage and active")
            .query((rs, rowNum) -> new TriageDepartment(rs.getObject("id", UUID.class), rs.getString("name")))
            .single();
    }
}
