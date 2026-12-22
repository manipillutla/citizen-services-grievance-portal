package com.civicportal.grievance.catalogue.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Admin catalogue API against a real PostgreSQL database. Enable with RUN_DB_TESTS=true.
 * Every test uses unique codes and e-mail addresses, so no database reset is needed between runs.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@EnabledIfEnvironmentVariable(named = "RUN_DB_TESTS", matches = "true")
class AdminCatalogueIntegrationTest {

    private static final String ADMIN_PASSWORD = "Admin-Test-Pass-9876";
    private static final String CITIZEN_PASSWORD = "Correct-Horse-9-Battery";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper json;
    @Autowired
    private JdbcClient jdbc;
    @Autowired
    private PasswordEncoder passwordEncoder;

    // ------------------------------------------------------------------ helpers

    private static String uniqueCode() {
        return "T" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
    }

    private String body(Map<String, ?> values) throws Exception {
        return json.writeValueAsString(values);
    }

    private String login(String email, String password) throws Exception {
        String response = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(body(Map.of("email", email, "password", password))))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.accessToken");
    }

    private String adminToken() throws Exception {
        String email = "admin-" + UUID.randomUUID() + "@test.example";
        UUID userId = jdbc.sql("insert into users (email, password_hash) values (:e, :h) returning id")
            .param("e", email).param("h", passwordEncoder.encode(ADMIN_PASSWORD))
            .query(UUID.class).single();
        jdbc.sql("insert into user_role_assignments (user_id, role_id) select :u, id from roles where code = 'SUPER_ADMIN'")
            .param("u", userId).update();
        return login(email, ADMIN_PASSWORD);
    }

    private String citizenToken() throws Exception {
        String email = "citizen-" + UUID.randomUUID() + "@test.example";
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(body(Map.of("email", email, "password", CITIZEN_PASSWORD, "displayName", "Test Citizen"))))
            .andExpect(status().isCreated());
        return login(email, CITIZEN_PASSWORD);
    }

    private ResultActions postJson(String token, String url, Map<String, ?> payload) throws Exception {
        return mvc.perform(post(url).header("Authorization", "Bearer " + token)
            .contentType(MediaType.APPLICATION_JSON).content(body(payload)));
    }

    private ResultActions patchJson(String token, String url, Map<String, ?> payload) throws Exception {
        return mvc.perform(patch(url).header("Authorization", "Bearer " + token)
            .contentType(MediaType.APPLICATION_JSON).content(body(payload)));
    }

    private String getBody(String token, String url) throws Exception {
        return mvc.perform(get(url).header("Authorization", "Bearer " + token))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    private static String idOf(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
    }

    private String newDepartment(String token) throws Exception {
        return idOf(postJson(token, "/api/v1/admin/departments",
            Map.of("code", uniqueCode(), "name", "Test department")).andExpect(status().isCreated()));
    }

    private String triageDepartmentId(String token) throws Exception {
        List<String> ids = JsonPath.read(getBody(token, "/api/v1/admin/departments"), "$[?(@.triage == true)].id");
        assertEquals(1, ids.size(), "exactly one triage department is expected");
        return ids.get(0);
    }

    private String anyPriorityPolicyId(String token) throws Exception {
        return JsonPath.read(getBody(token, "/api/v1/admin/priority-policies"), "$[0].id");
    }

    // ------------------------------------------------------------------ tests

    @Test
    void onlySuperAdminsCanUseTheAdminApi() throws Exception {
        mvc.perform(get("/api/v1/admin/departments")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/admin/departments").header("Authorization", "Bearer " + citizenToken()))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
        mvc.perform(get("/api/v1/admin/catalogue/categories").header("Authorization", "Bearer " + citizenToken()))
            .andExpect(status().isForbidden());
    }

    @Test
    void departmentsCanBeCreatedUpdatedAndValidated() throws Exception {
        String token = adminToken();
        String code = uniqueCode();
        String id = idOf(postJson(token, "/api/v1/admin/departments",
            Map.of("code", code, "name", "  Test Dept  ", "contactEmail", "dept@test.example"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.name").value("Test Dept"))
            .andExpect(jsonPath("$.triage").value(false))
            .andExpect(jsonPath("$.active").value(true)));

        postJson(token, "/api/v1/admin/departments", Map.of("code", code, "name", "Again"))
            .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CODE_ALREADY_EXISTS"));
        postJson(token, "/api/v1/admin/departments", Map.of("code", "lower-case", "name", "Bad"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors[0].field").value("code"));

        patchJson(token, "/api/v1/admin/departments/" + id, Map.of("name", "Renamed"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Renamed"))
            .andExpect(jsonPath("$.code").value(code));
        patchJson(token, "/api/v1/admin/departments/" + id, Map.of("name", "   "))
            .andExpect(status().isBadRequest());
        patchJson(token, "/api/v1/admin/departments/" + id, Map.of("active", false))
            .andExpect(status().isOk()).andExpect(jsonPath("$.active").value(false));
        patchJson(token, "/api/v1/admin/departments/" + UUID.randomUUID(), Map.of("name", "x"))
            .andExpect(status().isNotFound());
    }

    @Test
    void theTriageDepartmentCannotBeDeactivated() throws Exception {
        String token = adminToken();
        String triageId = triageDepartmentId(token);
        patchJson(token, "/api/v1/admin/departments/" + triageId, Map.of("active", false))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("TRIAGE_DEPARTMENT_REQUIRED"));
    }

    @Test
    void aDepartmentUsedByRoutingCannotBeDeactivatedUntilRoutingIsChanged() throws Exception {
        String token = adminToken();
        String departmentId = newDepartment(token);
        String categoryId = idOf(postJson(token, "/api/v1/admin/catalogue/categories",
            Map.of("code", uniqueCode(), "name", "Routed category", "defaultDepartmentId", departmentId))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.defaultDepartmentId").value(departmentId)));

        patchJson(token, "/api/v1/admin/departments/" + departmentId, Map.of("active", false))
            .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("DEPARTMENT_IN_USE"));

        patchJson(token, "/api/v1/admin/catalogue/categories/" + categoryId, Map.of("clearDefaultDepartment", true))
            .andExpect(status().isOk()).andExpect(jsonPath("$.defaultDepartmentId").doesNotExist());
        patchJson(token, "/api/v1/admin/departments/" + departmentId, Map.of("active", false))
            .andExpect(status().isOk());
    }

    @Test
    void deactivatedItemsDisappearFromTheCitizenCatalogueButStayInTheAdminLists() throws Exception {
        String admin = adminToken();
        String citizen = citizenToken();
        String departmentId = newDepartment(admin);
        String categoryId = idOf(postJson(admin, "/api/v1/admin/catalogue/categories",
            Map.of("code", uniqueCode(), "name", "Lifecycle category", "defaultDepartmentId", departmentId))
            .andExpect(status().isCreated()));
        String subcategoryId = idOf(postJson(admin, "/api/v1/admin/catalogue/subcategories",
            Map.of("categoryId", categoryId, "code", uniqueCode(), "name", "Lifecycle subcategory",
                "priorityPolicyId", anyPriorityPolicyId(admin), "askSafetyRisk", true,
                "formGuidance", "Describe the problem."))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.askSafetyRisk").value(true)));

        String offered = getBody(citizen, "/api/v1/catalogue/categories");
        assertEquals(List.of("Lifecycle subcategory"),
            JsonPath.<List<String>>read(offered, "$[?(@.id == '" + categoryId + "')].subcategories[*].name"));

        patchJson(admin, "/api/v1/admin/catalogue/subcategories/" + subcategoryId, Map.of("active", false))
            .andExpect(status().isOk()).andExpect(jsonPath("$.active").value(false));
        offered = getBody(citizen, "/api/v1/catalogue/categories");
        assertTrue(JsonPath.<List<String>>read(offered,
            "$[?(@.id == '" + categoryId + "')].subcategories[*].name").isEmpty());

        patchJson(admin, "/api/v1/admin/catalogue/categories/" + categoryId, Map.of("active", false))
            .andExpect(status().isOk());
        offered = getBody(citizen, "/api/v1/catalogue/categories");
        assertTrue(JsonPath.<List<String>>read(offered, "$[?(@.id == '" + categoryId + "')].id").isEmpty());

        // Admin lists still include the inactive items, so nothing is lost and history stays readable.
        assertTrue(getBody(admin, "/api/v1/admin/catalogue/categories").contains(categoryId));
        assertTrue(getBody(admin, "/api/v1/admin/catalogue/subcategories?categoryId=" + categoryId)
            .contains(subcategoryId));
        mvc.perform(get("/api/v1/catalogue/categories/" + categoryId + "/subcategories")
                .header("Authorization", "Bearer " + citizen))
            .andExpect(status().isNotFound());
    }

    @Test
    void invalidReferencesAreRejectedWithFieldErrors() throws Exception {
        String token = adminToken();
        String triageId = triageDepartmentId(token);
        postJson(token, "/api/v1/admin/catalogue/categories",
            Map.of("code", uniqueCode(), "name", "To triage", "defaultDepartmentId", triageId))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors[0].field").value("defaultDepartmentId"));

        String categoryId = idOf(postJson(token, "/api/v1/admin/catalogue/categories",
            Map.of("code", uniqueCode(), "name", "Valid category")).andExpect(status().isCreated()));
        postJson(token, "/api/v1/admin/catalogue/subcategories",
            Map.of("categoryId", UUID.randomUUID().toString(), "code", uniqueCode(), "name", "No such category",
                "priorityPolicyId", anyPriorityPolicyId(token)))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors[0].field").value("categoryId"));
        postJson(token, "/api/v1/admin/catalogue/subcategories",
            Map.of("categoryId", categoryId, "code", uniqueCode(), "name", "No such policy",
                "priorityPolicyId", UUID.randomUUID().toString()))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors[0].field").value("priorityPolicyId"));
    }

    @Test
    void configurationChangesAreAudited() throws Exception {
        String token = adminToken();
        String categoryId = idOf(postJson(token, "/api/v1/admin/catalogue/categories",
            Map.of("code", uniqueCode(), "name", "Audited category")).andExpect(status().isCreated()));
        patchJson(token, "/api/v1/admin/catalogue/categories/" + categoryId, Map.of("active", false))
            .andExpect(status().isOk());

        long created = jdbc.sql("select count(*) from audit_events where event_type = 'CATEGORY_CREATED' and resource_id = :id")
            .param("id", categoryId).query(Long.class).single();
        long deactivated = jdbc.sql("select count(*) from audit_events where event_type = 'CATEGORY_DEACTIVATED' and resource_id = :id")
            .param("id", categoryId).query(Long.class).single();
        assertEquals(1, created);
        assertEquals(1, deactivated);
    }
}
