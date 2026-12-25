package com.civicportal.grievance.complaint.api;

import static org.hamcrest.Matchers.hasItems;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.LinkedHashMap;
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

/** Complaint submission against a real PostgreSQL database. Enable with RUN_DB_TESTS=true. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@EnabledIfEnvironmentVariable(named = "RUN_DB_TESTS", matches = "true")
class ComplaintSubmissionIntegrationTest {

    private static final String PASSWORD = "Correct-Horse-9-Battery";
    private static final String ADMIN_PASSWORD = "Admin-Test-Pass-9876";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper json;
    @Autowired
    private JdbcClient jdbc;
    @Autowired
    private PasswordEncoder passwordEncoder;

    // ------------------------------------------------------------------ helpers

    private String login(String email, String password) throws Exception {
        String response = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("email", email, "password", password))))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.accessToken");
    }

    private Citizen newCitizen() throws Exception {
        String email = "citizen-" + UUID.randomUUID() + "@test.example";
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("email", email, "password", PASSWORD, "displayName", "Test Citizen"))))
            .andExpect(status().isCreated());
        return new Citizen(email, login(email, PASSWORD));
    }

    private record Citizen(String email, String token) {
    }

    private String adminToken() throws Exception {
        String email = "admin-" + UUID.randomUUID() + "@test.example";
        UUID userId = jdbc.sql("insert into users (email, password_hash) values (:e, :h) returning id")
            .param("e", email).param("h", passwordEncoder.encode(ADMIN_PASSWORD)).query(UUID.class).single();
        jdbc.sql("insert into user_role_assignments (user_id, role_id) select :u, id from roles where code = 'SUPER_ADMIN'")
            .param("u", userId).update();
        return login(email, ADMIN_PASSWORD);
    }

    private String catalogueId(String token, String jsonPath) throws Exception {
        String body = mvc.perform(get("/api/v1/catalogue/categories").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        List<String> ids = JsonPath.read(body, jsonPath);
        assertEquals(1, ids.size(), jsonPath);
        return ids.get(0);
    }

    private String subcategoryId(String token, String code) throws Exception {
        return catalogueId(token, "$[*].subcategories[?(@.code == '" + code + "')].id");
    }

    private String categoryId(String token, String code) throws Exception {
        return catalogueId(token, "$[?(@.code == '" + code + "')].id");
    }

    private Map<String, Object> complaint(String categoryId, String subcategoryId) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("categoryId", categoryId);
        body.put("subcategoryId", subcategoryId);
        body.put("title", "Streetlight not working near the park");
        body.put("description", "The streetlight at the park entrance has not worked for three days and the area is dark.");
        body.put("locality", "Community Park");
        body.put("streetOrLandmark", "Park entrance, opposite the bus stop");
        return body;
    }

    private ResultActions submit(String token, String key, Map<String, Object> body) throws Exception {
        var request = post("/api/v1/complaints").header("Authorization", "Bearer " + token)
            .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        if (key != null) {
            request = request.header("Idempotency-Key", key);
        }
        return mvc.perform(request);
    }

    private static String newKey() {
        return UUID.randomUUID().toString();
    }

    // ------------------------------------------------------------------ tests

    @Test
    void aValidComplaintIsStoredRoutedAndPrioritised() throws Exception {
        Citizen citizen = newCitizen();
        String category = categoryId(citizen.token(), "LIGHT");
        String subcategory = subcategoryId(citizen.token(), "LIGHT_NOT_WORKING");

        String response = submit(citizen.token(), newKey(), complaint(category, subcategory))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("UNDER_REVIEW"))
            .andExpect(jsonPath("$.priority").value("NORMAL"))
            .andExpect(jsonPath("$.departmentName").value("Electrical / Street Lighting"))
            .andExpect(jsonPath("$.categoryName").value("Public street lighting"))
            .andReturn().getResponse().getContentAsString();

        String reference = JsonPath.read(response, "$.referenceNumber");
        assertTrue(reference.matches("^CSP-\\d{4}-[2-9A-HJ-KM-NP-Z]{8}$"), reference);
        String id = JsonPath.read(response, "$.id");

        List<String> history = jdbc.sql("select from_status || '>' || to_status from complaint_status_history where complaint_id = cast(:id as uuid) order by created_at, to_status desc")
            .param("id", id).query(String.class).list();
        assertEquals(2, history.size());
        String reason = jdbc.sql("select routing_snapshot ->> 'reason' from complaints where id = cast(:id as uuid)")
            .param("id", id).query(String.class).single();
        assertEquals("RULE_MATCH", reason);
        long audited = jdbc.sql("select count(*) from audit_events where event_type = 'COMPLAINT_SUBMITTED' and resource_id = :id")
            .param("id", id).query(Long.class).single();
        assertEquals(1, audited);
    }

    @Test
    void aReportedSafetyRiskOnlyCountsWhenTheSubcategoryAsksTheQuestion() throws Exception {
        Citizen citizen = newCitizen();
        String roads = categoryId(citizen.token(), "ROAD");
        String lighting = categoryId(citizen.token(), "LIGHT");

        Map<String, Object> pothole = complaint(roads, subcategoryId(citizen.token(), "ROAD_POTHOLE"));
        pothole.put("safetyRisk", true);
        submit(citizen.token(), newKey(), pothole).andExpect(status().isCreated()).andExpect(jsonPath("$.priority").value("URGENT"));

        pothole.put("safetyRisk", false);
        submit(citizen.token(), newKey(), pothole).andExpect(status().isCreated()).andExpect(jsonPath("$.priority").value("NORMAL"));

        pothole.remove("safetyRisk"); // "don't know" adds nothing
        submit(citizen.token(), newKey(), pothole).andExpect(status().isCreated()).andExpect(jsonPath("$.priority").value("NORMAL"));

        Map<String, Object> notAsked = complaint(lighting, subcategoryId(citizen.token(), "LIGHT_NOT_WORKING"));
        notAsked.put("safetyRisk", true);
        submit(citizen.token(), newKey(), notAsked).andExpect(status().isCreated()).andExpect(jsonPath("$.priority").value("NORMAL"));
    }

    @Test
    void theSameIdempotencyKeyReturnsTheOriginalComplaint() throws Exception {
        Citizen citizen = newCitizen();
        Map<String, Object> body = complaint(categoryId(citizen.token(), "LIGHT"), subcategoryId(citizen.token(), "LIGHT_NOT_WORKING"));
        String key = newKey();

        String first = submit(citizen.token(), key, body).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String second = submit(citizen.token(), key, body).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        assertEquals((String) JsonPath.read(first, "$.id"), JsonPath.read(second, "$.id"));
        assertEquals((String) JsonPath.read(first, "$.referenceNumber"), JsonPath.read(second, "$.referenceNumber"));
        long rows = jdbc.sql("select count(*) from complaints c join users u on u.id = c.citizen_id where u.email = :email")
            .param("email", citizen.email()).query(Long.class).single();
        assertEquals(1, rows);
    }

    @Test
    void aMissingOrMalformedIdempotencyKeyIsRejected() throws Exception {
        Citizen citizen = newCitizen();
        Map<String, Object> body = complaint(categoryId(citizen.token(), "LIGHT"), subcategoryId(citizen.token(), "LIGHT_NOT_WORKING"));
        submit(citizen.token(), null, body).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_REQUIRED"));
        submit(citizen.token(), "short", body).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_INVALID"));
    }

    @Test
    void validationProblemsAreReportedPerField() throws Exception {
        Citizen citizen = newCitizen();
        Map<String, Object> body = complaint(categoryId(citizen.token(), "LIGHT"), subcategoryId(citizen.token(), "LIGHT_NOT_WORKING"));
        body.put("title", "abc");
        body.put("description", "too short");
        body.put("incidentDate", LocalDate.now().plusDays(3).toString());
        body.put("areaId", UUID.randomUUID().toString());
        body.put("locality", "  ");
        body.remove("streetOrLandmark");

        submit(citizen.token(), newKey(), body).andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.fieldErrors[*].field").value(hasItems("title", "description", "incidentDate", "areaId", "locality", "streetOrLandmark")));
        long stored = jdbc.sql("select count(*) from complaints c join users u on u.id = c.citizen_id where u.email = :email")
            .param("email", citizen.email()).query(Long.class).single();
        assertEquals(0, stored);
    }

    @Test
    void aSubcategoryFromAnotherCategoryIsRejected() throws Exception {
        Citizen citizen = newCitizen();
        Map<String, Object> body = complaint(categoryId(citizen.token(), "LIGHT"), subcategoryId(citizen.token(), "ROAD_POTHOLE"));
        submit(citizen.token(), newKey(), body).andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors[0].field").value("categoryId"));
    }

    @Test
    void staffAndAnonymousUsersCannotSubmit() throws Exception {
        Citizen citizen = newCitizen();
        Map<String, Object> body = complaint(categoryId(citizen.token(), "LIGHT"), subcategoryId(citizen.token(), "LIGHT_NOT_WORKING"));
        submit(adminToken(), newKey(), body).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
        mvc.perform(post("/api/v1/complaints").header("Idempotency-Key", newKey()).contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(body))).andExpect(status().isUnauthorized());
    }

    @Test
    void aCategoryWithoutADefaultDepartmentGoesToCentralTriage() throws Exception {
        String admin = adminToken();
        String code = "T" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
        String categoryId = JsonPath.read(mvc.perform(post("/api/v1/admin/catalogue/categories").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("code", code, "name", "Unrouted category"))))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
        String policyId = JsonPath.read(mvc.perform(get("/api/v1/admin/priority-policies").header("Authorization", "Bearer " + admin))
            .andReturn().getResponse().getContentAsString(), "$[0].id");
        String subcategoryId = JsonPath.read(mvc.perform(post("/api/v1/admin/catalogue/subcategories").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("categoryId", categoryId, "code", code + "_SUB",
                    "name", "Unrouted subcategory", "priorityPolicyId", policyId))))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");

        Citizen citizen = newCitizen();
        String response = submit(citizen.token(), newKey(), complaint(categoryId, subcategoryId))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.departmentName").value("Central Triage"))
            .andExpect(jsonPath("$.status").value("UNDER_REVIEW")).andReturn().getResponse().getContentAsString();

        String id = JsonPath.read(response, "$.id");
        long triaged = jdbc.sql("select count(*) from complaint_status_history where complaint_id = cast(:id as uuid) and reason_code = 'ROUTED_TO_TRIAGE'")
            .param("id", id).query(Long.class).single();
        assertEquals(1, triaged);
    }

    @Test
    void theEleventhSubmissionWithinAnHourIsRefused() throws Exception {
        Citizen citizen = newCitizen();
        Map<String, Object> body = complaint(categoryId(citizen.token(), "LIGHT"), subcategoryId(citizen.token(), "LIGHT_NOT_WORKING"));
        for (int i = 0; i < 10; i++) {
            submit(citizen.token(), newKey(), body).andExpect(status().isCreated());
        }
        submit(citizen.token(), newKey(), body).andExpect(status().isTooManyRequests())
            .andExpect(jsonPath("$.code").value("TOO_MANY_SUBMISSIONS"));
    }
}
