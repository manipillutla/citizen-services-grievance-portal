package com.civicportal.grievance.audit;

import java.sql.Types;
import java.util.Map;
import java.util.UUID;

import com.civicportal.grievance.common.web.TraceIdFilter;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.MDC;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

/**
 * Writes append-only audit events (SRS FR-14). Joins the caller's transaction when one is active.
 * Never put passwords, tokens or complaint text into {@code details}.
 */
@Service
public class AuditService {

    public static final String SUCCESS = "SUCCESS";
    public static final String DENIED = "DENIED";
    public static final String FAILURE = "FAILURE";

    private final JdbcClient jdbc;
    private final ObjectMapper objectMapper;

    public AuditService(JdbcClient jdbc, ObjectMapper objectMapper) {
        this.jdbc = jdbc;
        this.objectMapper = objectMapper;
    }

    public void record(String eventType, UUID actorUserId, String actorRole, String resourceType,
                       String resourceId, String outcome, String reason, Map<String, Object> details) {
        jdbc.sql("""
                insert into audit_events
                  (actor_user_id, actor_role, event_type, resource_type, resource_id, outcome, reason,
                   correlation_id, details)
                values
                  (cast(:actor as uuid), :actorRole, :eventType, :resourceType, :resourceId, :outcome, :reason,
                   :correlationId, cast(:details as jsonb))
                """)
            .param("actor", actorUserId == null ? null : actorUserId.toString(), Types.VARCHAR)
            .param("actorRole", actorRole, Types.VARCHAR)
            .param("eventType", eventType)
            .param("resourceType", resourceType, Types.VARCHAR)
            .param("resourceId", resourceId, Types.VARCHAR)
            .param("outcome", outcome)
            .param("reason", reason, Types.VARCHAR)
            .param("correlationId", MDC.get(TraceIdFilter.MDC_KEY), Types.VARCHAR)
            .param("details", toJson(details), Types.VARCHAR)
            .update();
    }

    private String toJson(Map<String, Object> details) {
        try {
            return objectMapper.writeValueAsString(details == null ? Map.of() : details);
        } catch (JsonProcessingException e) {
            return "{}";
        }
    }
}
