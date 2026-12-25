package com.civicportal.grievance.catalogue;

import java.sql.Types;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** SQL access for categories, subcategories, priority policies and category-level routing rules. */
@Repository
public class CatalogueRepository {

    public record CategoryRow(UUID id, String code, String name, String description, int sortOrder, boolean active) {
    }

    public record SubcategoryRow(UUID id, UUID categoryId, String code, String name, String description,
                                 String formGuidance, int sortOrder, UUID priorityPolicyId,
                                 boolean emergencyGuidanceRequired, boolean askSafetyRisk,
                                 boolean askMultipleLocations, boolean askFacilityOutage, boolean active) {
    }

    public record PriorityPolicyRow(UUID id, String code, String name, String defaultPriority) {
    }

    /** Everything the complaint module needs to know about a subcategory at submission time. */
    public record SubmissionContext(UUID categoryId, String categoryName, UUID subcategoryId, String subcategoryName,
                                    boolean askSafetyRisk, boolean askMultipleLocations, boolean askFacilityOutage,
                                    String policyName, String basePriority, int safetyRiskUplift,
                                    int multipleLocationsUplift, int facilityOutageUplift, String maxPriority) {
    }

    private static final RowMapper<CategoryRow> CATEGORY_MAPPER = (rs, rowNum) -> new CategoryRow(
        rs.getObject("id", UUID.class), rs.getString("code"), rs.getString("name"),
        rs.getString("description"), rs.getInt("sort_order"), rs.getBoolean("active"));

    private static final RowMapper<SubcategoryRow> SUBCATEGORY_MAPPER = (rs, rowNum) -> new SubcategoryRow(
        rs.getObject("id", UUID.class), rs.getObject("category_id", UUID.class), rs.getString("code"),
        rs.getString("name"), rs.getString("description"), rs.getString("form_guidance"),
        rs.getInt("sort_order"), rs.getObject("priority_policy_id", UUID.class),
        rs.getBoolean("emergency_guidance_required"), rs.getBoolean("ask_safety_risk"),
        rs.getBoolean("ask_multiple_locations"), rs.getBoolean("ask_facility_outage"), rs.getBoolean("active"));

    private static final String CATEGORY_SELECT =
        "select id, code, name, description, sort_order, active from categories ";

    private static final String SUBCATEGORY_SELECT = """
        select s.id, s.category_id, s.code, s.name, s.description, s.form_guidance, s.sort_order,
               s.priority_policy_id, s.emergency_guidance_required, s.ask_safety_risk,
               s.ask_multiple_locations, s.ask_facility_outage, s.active
        from subcategories s
        """;

    private final JdbcClient jdbc;

    public CatalogueRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    // ------------------------------------------------------------------ categories

    public List<CategoryRow> findAllCategories() {
        return jdbc.sql(CATEGORY_SELECT + "order by sort_order, name").query(CATEGORY_MAPPER).list();
    }

    public List<CategoryRow> findActiveCategories() {
        return jdbc.sql(CATEGORY_SELECT + "where active order by sort_order, name").query(CATEGORY_MAPPER).list();
    }

    public Optional<CategoryRow> findCategory(UUID id) {
        return jdbc.sql(CATEGORY_SELECT + "where id = :id").param("id", id).query(CATEGORY_MAPPER).optional();
    }

    public boolean categoryCodeExists(String code) {
        return jdbc.sql("select count(*) from categories where code = :code")
            .param("code", code).query(Long.class).single() > 0;
    }

    public UUID insertCategory(String code, String name, String description, int sortOrder) {
        return jdbc.sql("""
                insert into categories (code, name, description, sort_order)
                values (:code, :name, :description, :sortOrder)
                returning id
                """)
            .param("code", code)
            .param("name", name)
            .param("description", description, Types.VARCHAR)
            .param("sortOrder", sortOrder)
            .query(UUID.class)
            .single();
    }

    public void updateCategory(UUID id, String name, String description, int sortOrder, boolean active) {
        jdbc.sql("""
                update categories
                set name = :name, description = :description, sort_order = :sortOrder,
                    active = :active, updated_at = now()
                where id = :id
                """)
            .param("id", id)
            .param("name", name)
            .param("description", description, Types.VARCHAR)
            .param("sortOrder", sortOrder)
            .param("active", active)
            .update();
    }

    // ------------------------------------------------------------------ category-level routing rule

    /** The default department of each category: its active, area-independent, category-level routing rule. */
    public Map<UUID, UUID> findDefaultDepartments() {
        Map<UUID, UUID> result = new HashMap<>();
        jdbc.sql("""
                select distinct on (category_id) category_id, department_id
                from routing_rules
                where subcategory_id is null and area_id is null and active
                order by category_id, rule_order, created_at
                """)
            .query((rs, rowNum) -> {
                result.put(rs.getObject("category_id", UUID.class), rs.getObject("department_id", UUID.class));
                return Boolean.TRUE;
            })
            .list();
        return result;
    }

    public Optional<UUID> findDefaultDepartment(UUID categoryId) {
        return jdbc.sql("""
                select department_id from routing_rules
                where category_id = :categoryId and subcategory_id is null and area_id is null and active
                order by rule_order, created_at limit 1
                """)
            .param("categoryId", categoryId)
            .query(UUID.class)
            .optional();
    }

    public void setDefaultDepartment(UUID categoryId, UUID departmentId) {
        int updated = jdbc.sql("""
                update routing_rules
                set department_id = :departmentId, rule_version = rule_version + 1, updated_at = now()
                where category_id = :categoryId and subcategory_id is null and area_id is null and active
                """)
            .param("categoryId", categoryId)
            .param("departmentId", departmentId)
            .update();
        if (updated == 0) {
            jdbc.sql("""
                    insert into routing_rules (category_id, department_id, rule_order)
                    values (:categoryId, :departmentId, 100)
                    """)
                .param("categoryId", categoryId)
                .param("departmentId", departmentId)
                .update();
        }
    }

    public void clearDefaultDepartment(UUID categoryId) {
        jdbc.sql("""
                update routing_rules set active = false, updated_at = now()
                where category_id = :categoryId and subcategory_id is null and area_id is null and active
                """)
            .param("categoryId", categoryId)
            .update();
    }

    // ------------------------------------------------------------------ subcategories

    public List<SubcategoryRow> findSubcategories(UUID categoryId) {
        if (categoryId == null) {
            return jdbc.sql(SUBCATEGORY_SELECT + "order by s.sort_order, s.name").query(SUBCATEGORY_MAPPER).list();
        }
        return jdbc.sql(SUBCATEGORY_SELECT + "where s.category_id = :categoryId order by s.sort_order, s.name")
            .param("categoryId", categoryId).query(SUBCATEGORY_MAPPER).list();
    }

    /** Active subcategories that belong to an active category (what a citizen may choose). */
    public List<SubcategoryRow> findOfferedSubcategories(UUID categoryId) {
        String where = "join categories c on c.id = s.category_id where s.active and c.active ";
        if (categoryId == null) {
            return jdbc.sql(SUBCATEGORY_SELECT + where + "order by s.sort_order, s.name")
                .query(SUBCATEGORY_MAPPER).list();
        }
        return jdbc.sql(SUBCATEGORY_SELECT + where + "and s.category_id = :categoryId order by s.sort_order, s.name")
            .param("categoryId", categoryId).query(SUBCATEGORY_MAPPER).list();
    }

    public Optional<SubcategoryRow> findSubcategory(UUID id) {
        return jdbc.sql(SUBCATEGORY_SELECT + "where s.id = :id").param("id", id)
            .query(SUBCATEGORY_MAPPER).optional();
    }

    public boolean subcategoryCodeExists(String code) {
        return jdbc.sql("select count(*) from subcategories where code = :code")
            .param("code", code).query(Long.class).single() > 0;
    }

    public UUID insertSubcategory(SubcategoryRow s) {
        return jdbc.sql("""
                insert into subcategories
                  (category_id, code, name, description, form_guidance, sort_order, priority_policy_id,
                   emergency_guidance_required, ask_safety_risk, ask_multiple_locations, ask_facility_outage)
                values
                  (:categoryId, :code, :name, :description, :formGuidance, :sortOrder, :policyId,
                   :emergency, :safety, :multiple, :outage)
                returning id
                """)
            .param("categoryId", s.categoryId())
            .param("code", s.code())
            .param("name", s.name())
            .param("description", s.description(), Types.VARCHAR)
            .param("formGuidance", s.formGuidance(), Types.VARCHAR)
            .param("sortOrder", s.sortOrder())
            .param("policyId", s.priorityPolicyId())
            .param("emergency", s.emergencyGuidanceRequired())
            .param("safety", s.askSafetyRisk())
            .param("multiple", s.askMultipleLocations())
            .param("outage", s.askFacilityOutage())
            .query(UUID.class)
            .single();
    }

    public void updateSubcategory(SubcategoryRow s) {
        jdbc.sql("""
                update subcategories
                set name = :name, description = :description, form_guidance = :formGuidance,
                    sort_order = :sortOrder, priority_policy_id = :policyId,
                    emergency_guidance_required = :emergency, ask_safety_risk = :safety,
                    ask_multiple_locations = :multiple, ask_facility_outage = :outage,
                    active = :active, updated_at = now()
                where id = :id
                """)
            .param("id", s.id())
            .param("name", s.name())
            .param("description", s.description(), Types.VARCHAR)
            .param("formGuidance", s.formGuidance(), Types.VARCHAR)
            .param("sortOrder", s.sortOrder())
            .param("policyId", s.priorityPolicyId())
            .param("emergency", s.emergencyGuidanceRequired())
            .param("safety", s.askSafetyRisk())
            .param("multiple", s.askMultipleLocations())
            .param("outage", s.askFacilityOutage())
            .param("active", s.active())
            .update();
    }

    /** An active subcategory of an active category with an active priority policy, or empty. */
    public Optional<SubmissionContext> findSubmissionContext(UUID subcategoryId) {
        return jdbc.sql("""
                select c.id as category_id, c.name as category_name, s.id as subcategory_id, s.name as subcategory_name,
                       s.ask_safety_risk, s.ask_multiple_locations, s.ask_facility_outage,
                       p.name as policy_name, p.default_priority, p.safety_risk_uplift,
                       p.multiple_locations_uplift, p.facility_outage_uplift, p.max_priority
                from subcategories s
                join categories c on c.id = s.category_id and c.active
                join priority_policies p on p.id = s.priority_policy_id and p.active
                where s.id = :id and s.active
                """)
            .param("id", subcategoryId)
            .query((rs, rowNum) -> new SubmissionContext(
                rs.getObject("category_id", UUID.class), rs.getString("category_name"),
                rs.getObject("subcategory_id", UUID.class), rs.getString("subcategory_name"),
                rs.getBoolean("ask_safety_risk"), rs.getBoolean("ask_multiple_locations"), rs.getBoolean("ask_facility_outage"),
                rs.getString("policy_name"), rs.getString("default_priority"), rs.getInt("safety_risk_uplift"),
                rs.getInt("multiple_locations_uplift"), rs.getInt("facility_outage_uplift"), rs.getString("max_priority")))
            .optional();
    }

    // ------------------------------------------------------------------ priority policies (read only)

    public List<PriorityPolicyRow> findActivePriorityPolicies() {
        return jdbc.sql("select id, code, name, default_priority from priority_policies where active order by name")
            .query((rs, rowNum) -> new PriorityPolicyRow(
                rs.getObject("id", UUID.class), rs.getString("code"), rs.getString("name"),
                rs.getString("default_priority")))
            .list();
    }

    public boolean activePriorityPolicyExists(UUID id) {
        return jdbc.sql("select count(*) from priority_policies where id = :id and active")
            .param("id", id).query(Long.class).single() > 0;
    }

    public boolean activeNonTriageDepartmentExists(UUID id) {
        return jdbc.sql("select count(*) from departments where id = :id and active and not is_triage")
            .param("id", id).query(Long.class).single() > 0;
    }
}
