package com.civicportal.grievance.catalogue.api;

import java.util.UUID;

public record PriorityPolicyResponse(UUID id, String code, String name, String defaultPriority) {
}
