package com.civicportal.grievance;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Entry point of the modular monolith. Portfolio/demo project: synthetic data only.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
@org.springframework.scheduling.annotation.EnableScheduling
public class GrievancePortalApplication {

    public static void main(String[] args) {
        SpringApplication.run(GrievancePortalApplication.class, args);
    }
}
