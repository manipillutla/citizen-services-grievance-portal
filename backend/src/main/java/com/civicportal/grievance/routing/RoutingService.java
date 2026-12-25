package com.civicportal.grievance.routing;

import java.util.UUID;

import org.springframework.stereotype.Service;

/** Decides which department receives a new complaint (SRS FR-04C, FD-27). */
@Service
public class RoutingService {

    /** {@code ruleId} and {@code ruleVersion} are null when the complaint falls back to Central Triage. */
    public record RoutingResult(UUID departmentId, String departmentName, UUID ruleId, Integer ruleVersion, boolean triageFallback) {
    }

    private final RoutingRepository repository;

    public RoutingService(RoutingRepository repository) {
        this.repository = repository;
    }

    public RoutingResult resolve(UUID categoryId, UUID subcategoryId, UUID areaId) {
        return repository.findBestRule(categoryId, subcategoryId, areaId)
            .map(rule -> new RoutingResult(rule.departmentId(), rule.departmentName(), rule.ruleId(), rule.ruleVersion(), false))
            .orElseGet(() -> {
                RoutingRepository.TriageDepartment triage = repository.findTriageDepartment();
                return new RoutingResult(triage.id(), triage.name(), null, null, true);
            });
    }
}
