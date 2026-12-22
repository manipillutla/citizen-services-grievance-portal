package com.civicportal.grievance.common.web;

import java.time.Instant;
import java.util.List;

import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Public, non-sensitive information used by the frontend to confirm the API is reachable. */
@RestController
@RequestMapping("/api/v1/system")
public class SystemInfoController {

    private final Environment environment;

    public SystemInfoController(Environment environment) {
        this.environment = environment;
    }

    @GetMapping("/info")
    public SystemInfo info() {
        return new SystemInfo(
            "Citizen Services & Grievance Management Portal",
            "0.1.0-SNAPSHOT",
            List.of(environment.getActiveProfiles()),
            "Portfolio/demo project. Synthetic data only. Not an official government application.",
            Instant.now());
    }

    public record SystemInfo(String name, String version, List<String> profiles, String notice, Instant serverTime) {
    }
}
