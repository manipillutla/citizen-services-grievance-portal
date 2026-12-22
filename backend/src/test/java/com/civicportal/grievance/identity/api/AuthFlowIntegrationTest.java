package com.civicportal.grievance.identity.api;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

/**
 * End-to-end authentication tests against a real PostgreSQL database (Flyway migrations are applied).
 * Enable with RUN_DB_TESTS=true and a database named grievance_portal_test (see database/README.md).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@EnabledIfEnvironmentVariable(named = "RUN_DB_TESTS", matches = "true")
class AuthFlowIntegrationTest {

    private static final String PASSWORD = "Correct-Horse-9-Battery";
    private static final Pattern REFRESH = Pattern.compile("refresh_token=([^;]*)");

    @Autowired
    private MockMvc mvc;

    private static String newEmail() {
        return "it-" + UUID.randomUUID() + "@test.example";
    }

    private static String registerJson(String email, String password) {
        return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\",\"displayName\":\"Test User\"}";
    }

    private static String loginJson(String email, String password) {
        return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
    }

    private ResultActions register(String email, String password) throws Exception {
        return mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
            .content(registerJson(email, password)));
    }

    private ResultActions login(String email, String password) throws Exception {
        return mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content(loginJson(email, password)));
    }

    private ResultActions refresh(String refreshToken) throws Exception {
        return mvc.perform(post("/api/v1/auth/refresh")
            .header("X-Requested-With", "XMLHttpRequest")
            .cookie(new Cookie("refresh_token", refreshToken)));
    }

    private static String refreshTokenFrom(MvcResult result) {
        String header = result.getResponse().getHeader("Set-Cookie");
        assertNotNull(header, "Set-Cookie header missing");
        Matcher matcher = REFRESH.matcher(header);
        assertTrue(matcher.find(), header);
        return matcher.group(1);
    }

    private static String accessTokenFrom(MvcResult result) throws Exception {
        return JsonPath.read(result.getResponse().getContentAsString(), "$.accessToken");
    }

    @Test
    void registerLoginAndReadOwnProfile() throws Exception {
        String email = newEmail();
        register(email, PASSWORD).andExpect(status().isCreated())
            .andExpect(jsonPath("$.email").value(email))
            .andExpect(jsonPath("$.roles[0]").value("CITIZEN"));

        MvcResult login = login(email, PASSWORD).andExpect(status().isOk())
            .andExpect(jsonPath("$.tokenType").value("Bearer"))
            .andReturn();
        String setCookie = login.getResponse().getHeader("Set-Cookie");
        assertNotNull(setCookie);
        assertTrue(setCookie.contains("HttpOnly"), setCookie);
        assertTrue(setCookie.contains("SameSite=Strict"), setCookie);
        assertTrue(setCookie.contains("Path=/api/v1/auth"), setCookie);

        mvc.perform(get("/api/v1/me").header("Authorization", "Bearer " + accessTokenFrom(login)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value(email))
            .andExpect(jsonPath("$.displayName").value("Test User"))
            .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void emailIsCaseInsensitiveAndDuplicatesAreRejected() throws Exception {
        String email = newEmail();
        register(email, PASSWORD).andExpect(status().isCreated());
        register(email.toUpperCase(), PASSWORD).andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("EMAIL_ALREADY_REGISTERED"));
        login(email.toUpperCase(), PASSWORD).andExpect(status().isOk());
    }

    @Test
    void weakPasswordIsRejectedWithFieldErrors() throws Exception {
        register(newEmail(), "short").andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.fieldErrors[0].field").value("password"))
            .andExpect(jsonPath("$.traceId").isNotEmpty());
    }

    @Test
    void invalidCredentialsGiveTheSameGenericError() throws Exception {
        String email = newEmail();
        register(email, PASSWORD).andExpect(status().isCreated());
        login(email, "Wrong-Password-1234").andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
        login(newEmail(), PASSWORD).andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void accountLocksAfterFiveFailuresEvenForTheCorrectPassword() throws Exception {
        String email = newEmail();
        register(email, PASSWORD).andExpect(status().isCreated());
        for (int i = 0; i < 5; i++) {
            login(email, "Wrong-Password-1234").andExpect(status().isUnauthorized());
        }
        login(email, PASSWORD).andExpect(status().isTooManyRequests())
            .andExpect(jsonPath("$.code").value("TOO_MANY_ATTEMPTS"));
    }

    @Test
    void refreshRotatesTheTokenAndDetectsReuse() throws Exception {
        String email = newEmail();
        register(email, PASSWORD).andExpect(status().isCreated());
        MvcResult login = login(email, PASSWORD).andExpect(status().isOk()).andReturn();
        String first = refreshTokenFrom(login);

        MvcResult rotated = refresh(first).andExpect(status().isOk()).andReturn();
        String second = refreshTokenFrom(rotated);
        assertNotEquals(first, second);

        // Presenting the old token again is treated as theft: it fails and revokes the whole family.
        refresh(first).andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
        refresh(second).andExpect(status().isUnauthorized());
    }

    @Test
    void refreshWithoutTheCsrfHeaderIsRejected() throws Exception {
        String email = newEmail();
        register(email, PASSWORD).andExpect(status().isCreated());
        String token = refreshTokenFrom(login(email, PASSWORD).andReturn());
        mvc.perform(post("/api/v1/auth/refresh").cookie(new Cookie("refresh_token", token)))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.code").value("CSRF_CHECK_FAILED"));
        mvc.perform(post("/api/v1/auth/refresh")
                .header("X-Requested-With", "XMLHttpRequest")
                .header("Origin", "https://evil.example")
                .cookie(new Cookie("refresh_token", token)))
            .andExpect(status().isForbidden());
    }

    @Test
    void logoutRevokesTheRefreshToken() throws Exception {
        String email = newEmail();
        register(email, PASSWORD).andExpect(status().isCreated());
        String token = refreshTokenFrom(login(email, PASSWORD).andReturn());
        mvc.perform(post("/api/v1/auth/logout")
                .header("X-Requested-With", "XMLHttpRequest")
                .cookie(new Cookie("refresh_token", token)))
            .andExpect(status().isNoContent());
        refresh(token).andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpointsRequireAuthentication() throws Exception {
        mvc.perform(get("/api/v1/me")).andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
        mvc.perform(get("/api/v1/me").header("Authorization", "Bearer not-a-real-token"))
            .andExpect(status().isUnauthorized());
    }
}
