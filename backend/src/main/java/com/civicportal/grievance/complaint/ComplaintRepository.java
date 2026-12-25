package com.civicportal.grievance.complaint;

import java.sql.Types;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class ComplaintRepository {

    /** Values for a new complaint row. */
    public record NewComplaint(String referenceNumber, UUID citizenId, UUID categoryId, UUID subcategoryId, String title,
                               String description, LocalDate incidentDate, UUID areaId, String locality,
                               String streetOrLandmark, String postalCode, String serviceLocation, String status,
                               String priority, String priorityReason, Boolean answerSafetyRisk,
                               Boolean answerMultipleLocations, Boolean answerFacilityOutage, UUID departmentId,
                               UUID routingRuleId, String routingSnapshotJson, String idempotencyKey) {
    }

    public record Summary(UUID id, String referenceNumber, String status, String priority, Instant submittedAt,
                          String categoryName, String subcategoryName, String departmentName) {
    }

    private static final String SUMMARY_SELECT = """
        select c.id, c.reference_number, c.status, c.priority, c.submitted_at,
               cat.name as category_name, sub.name as subcategory_name, d.name as department_name
        from complaints c
        join categories cat on cat.id = c.category_id
        join subcategories sub on sub.id = c.subcategory_id
        join departments d on d.id = c.assigned_department_id
        """;

    private static final RowMapper<Summary> SUMMARY_MAPPER = (rs, rowNum) -> new Summary(
        rs.getObject("id", UUID.class), rs.getString("reference_number"), rs.getString("status"),
        rs.getString("priority"), rs.getObject("submitted_at", OffsetDateTime.class).toInstant(),
        rs.getString("category_name"), rs.getString("subcategory_name"), rs.getString("department_name"));

    private final JdbcClient jdbc;

    public ComplaintRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Summary> findSummary(UUID id) {
        return jdbc.sql(SUMMARY_SELECT + "where c.id = :id").param("id", id).query(SUMMARY_MAPPER).optional();
    }

    public Optional<Summary> findSummaryByIdempotencyKey(UUID citizenId, String key) {
        return jdbc.sql(SUMMARY_SELECT + "where c.citizen_id = :citizenId and c.idempotency_key = :key")
            .param("citizenId", citizenId).param("key", key).query(SUMMARY_MAPPER).optional();
    }

    public long countSubmittedSince(UUID citizenId, Instant since) {
        return jdbc.sql("select count(*) from complaints where citizen_id = :citizenId and submitted_at > :since")
            .param("citizenId", citizenId)
            .param("since", OffsetDateTime.ofInstant(since, ZoneOffset.UTC))
            .query(Long.class).single();
    }

    public UUID insert(NewComplaint c) {
        return jdbc.sql("""
                insert into complaints
                  (reference_number, citizen_id, category_id, subcategory_id, title, description, incident_date, area_id,
                   locality, street_or_landmark, postal_code, service_location, status, initial_priority, priority,
                   priority_reason, answer_safety_risk, answer_multiple_locations, answer_facility_outage,
                   assigned_department_id, routing_rule_id, routing_snapshot, idempotency_key)
                values
                  (:reference, :citizenId, :categoryId, :subcategoryId, :title, :description, :incidentDate, cast(:areaId as uuid),
                   :locality, :street, :postalCode, :serviceLocation, :status, :priority, :priority,
                   :priorityReason, :safety, :multiple, :outage,
                   :departmentId, cast(:ruleId as uuid), cast(:snapshot as jsonb), :key)
                returning id
                """)
            .param("reference", c.referenceNumber())
            .param("citizenId", c.citizenId())
            .param("categoryId", c.categoryId())
            .param("subcategoryId", c.subcategoryId())
            .param("title", c.title())
            .param("description", c.description())
            .param("incidentDate", c.incidentDate(), Types.DATE)
            .param("areaId", c.areaId() == null ? null : c.areaId().toString(), Types.VARCHAR)
            .param("locality", c.locality(), Types.VARCHAR)
            .param("street", c.streetOrLandmark(), Types.VARCHAR)
            .param("postalCode", c.postalCode(), Types.VARCHAR)
            .param("serviceLocation", c.serviceLocation())
            .param("status", c.status())
            .param("priority", c.priority())
            .param("priorityReason", c.priorityReason(), Types.VARCHAR)
            .param("safety", c.answerSafetyRisk(), Types.BOOLEAN)
            .param("multiple", c.answerMultipleLocations(), Types.BOOLEAN)
            .param("outage", c.answerFacilityOutage(), Types.BOOLEAN)
            .param("departmentId", c.departmentId())
            .param("ruleId", c.routingRuleId() == null ? null : c.routingRuleId().toString(), Types.VARCHAR)
            .param("snapshot", c.routingSnapshotJson())
            .param("key", c.idempotencyKey())
            .query(UUID.class)
            .single();
    }

    public void insertHistory(UUID complaintId, String fromStatus, String toStatus, String reasonCode, UUID actorUserId) {
        jdbc.sql("""
                insert into complaint_status_history (complaint_id, from_status, to_status, reason_code, actor_user_id)
                values (:complaintId, :from, :to, :reason, cast(:actor as uuid))
                """)
            .param("complaintId", complaintId)
            .param("from", fromStatus, Types.VARCHAR)
            .param("to", toStatus)
            .param("reason", reasonCode, Types.VARCHAR)
            .param("actor", actorUserId == null ? null : actorUserId.toString(), Types.VARCHAR)
            .update();
    }
}
