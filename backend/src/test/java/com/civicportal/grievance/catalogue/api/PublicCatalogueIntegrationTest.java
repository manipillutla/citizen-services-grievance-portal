package com.civicportal.grievance.catalogue.api;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** The public website reads the catalogue without signing in. Enable with RUN_DB_TESTS=true. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@EnabledIfEnvironmentVariable(named = "RUN_DB_TESTS", matches = "true")
class PublicCatalogueIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void anyoneCanReadTheOfferedCatalogue() throws Exception {
        String body = mvc.perform(get("/api/v1/public/catalogue/categories"))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertTrue(body.contains("Public street lighting"));
        assertTrue(body.contains("Streetlight not working"));
        // only what a citizen may choose: no internal fields such as routing or priority policy
        assertFalse(body.contains("priorityPolicyId"));
        assertFalse(body.contains("defaultDepartmentId"));
    }

    @Test
    void theSignedInCatalogueAndAdminCatalogueStayProtected() throws Exception {
        mvc.perform(get("/api/v1/catalogue/categories")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/admin/catalogue/categories")).andExpect(status().isUnauthorized());
    }
    @Test
    void spaDeepLinksServeOnlyTheShellAndPrivateApiRemainsProtected() throws Exception {
        for (String path : new String[] {
            "/about", "/services", "/categories", "/how-it-works", "/contact", "/faq", "/privacy", "/terms",
            "/login", "/register", "/complaints", "/complaints/new", "/complaints/sample",
            "/officer/complaints", "/officer/complaints/sample", "/manager/complaints",
            "/manager/complaints/sample", "/admin/staff", "/admin/catalogue/categories"
        }) {
            mvc.perform(get(path)).andExpect(status().isOk()).andExpect(forwardedUrl("/index.html"));
        }
        for (String path : new String[] {
            "/api/v1/complaints/mine", "/api/v1/work-queue/mine", "/api/v1/admin/staff",
            "/api/v1/public/not-a-public-endpoint"
        }) {
            mvc.perform(get(path)).andExpect(status().isUnauthorized());
        }
        mvc.perform(post("/api/v1/public/catalogue/categories")).andExpect(status().isUnauthorized());
    }

}
