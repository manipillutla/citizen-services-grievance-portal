package com.civicportal.grievance.complaint;

import java.time.Clock;
import com.civicportal.grievance.notification.NotificationService;
import static com.civicportal.grievance.notification.NotificationService.Event.*;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

import com.civicportal.grievance.audit.AuditService;
import com.civicportal.grievance.catalogue.CatalogueRepository.SubmissionContext;
import com.civicportal.grievance.catalogue.CatalogueService;
import com.civicportal.grievance.common.web.ApiException;
import com.civicportal.grievance.common.web.ValidationSupport;
import com.civicportal.grievance.complaint.ComplaintRepository.NewComplaint;
import com.civicportal.grievance.complaint.ComplaintRepository.Summary;
import com.civicportal.grievance.complaint.api.ComplaintCreatedResponse;
import com.civicportal.grievance.complaint.api.CreateComplaintRequest;
import com.civicportal.grievance.complaint.domain.ReferenceNumberGenerator;
import com.civicportal.grievance.department.DepartmentService;
import com.civicportal.grievance.routing.Priority;
import com.civicportal.grievance.routing.PriorityCalculator;
import com.civicportal.grievance.routing.RoutingService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Complaint submission (SRS FR-04, FR-04.13, FD-18, FD-27, FD-31).
 *
 * <p>One transaction stores the complaint, its two history rows (SUBMITTED then the system transition T01 to
 * UNDER_REVIEW once routing is resolved) and the audit event. A repeated request with the same Idempotency-Key
 * returns the original complaint instead of creating another.
 */
@Service
public class ComplaintService {

    public record SubmissionResult(ComplaintCreatedResponse response, boolean created) {
    }

    private static final ZoneId PORTAL_ZONE = ZoneId.of("Asia/Kolkata");
    private static final Pattern KEY_FORMAT = Pattern.compile("^[A-Za-z0-9_-]{8,64}$");
    private static final Pattern POSTAL_FORMAT = Pattern.compile("^[A-Za-z0-9 -]{3,10}$");
    private static final int MAX_SUBMISSIONS_PER_HOUR = 10;
    private static final int MAX_ATTEMPTS = 3;

    private final ComplaintRepository complaints;
    private final CatalogueService catalogue;
    private final DepartmentService departments;
    private final RoutingService routing;
    private final ReferenceNumberGenerator referenceNumbers = new ReferenceNumberGenerator();
    private final AuditService audit;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final TransactionTemplate tx;
    private final NotificationService notifications;
    private final com.civicportal.grievance.sla.SlaService sla;

    public ComplaintService(ComplaintRepository complaints, CatalogueService catalogue, DepartmentService departments,
                            RoutingService routing, AuditService audit, ObjectMapper objectMapper, Clock clock,
                            TransactionTemplate tx, NotificationService notifications, com.civicportal.grievance.sla.SlaService sla) {
        this.complaints = complaints;
        this.catalogue = catalogue;
        this.departments = departments;
        this.routing = routing;
        this.audit = audit;
        this.objectMapper = objectMapper;
        this.clock = clock;
        this.tx = tx;
        this.notifications = notifications;
        this.sla = sla;
    }

    public SubmissionResult submit(UUID citizenId, String idempotencyKey, CreateComplaintRequest request) {
        String key = requireKey(idempotencyKey);

        var existing = complaints.findSummaryByIdempotencyKey(citizenId, key);
        if (existing.isPresent()) {
            return new SubmissionResult(toResponse(existing.get(), "This complaint was already submitted."), false);
        }
        if (complaints.countSubmittedSince(citizenId, clock.instant().minus(Duration.ofHours(1))) >= MAX_SUBMISSIONS_PER_HOUR) {
            throw ApiException.tooManyRequests("TOO_MANY_SUBMISSIONS",
                "You have submitted several complaints in the last hour. Please try again later.");
        }

        ValidationSupport.Collector problems = new ValidationSupport.Collector();
        String title = request.title() == null ? "" : request.title().trim();
        String description = request.description() == null ? "" : request.description().trim();
        String locality = ValidationSupport.trimToNull(request.locality());
        String street = ValidationSupport.trimToNull(request.streetOrLandmark());
        String postal = ValidationSupport.trimToNull(request.postalCode());

        if (title.length() < 5 || title.length() > 100) {
            problems.add("title", title.isEmpty() ? "REQUIRED" : "INVALID_LENGTH", "Please enter a title of 5 to 100 characters.");
        }
        if (description.length() < 20 || description.length() > 1000) {
            problems.add("description", description.isEmpty() ? "REQUIRED" : "INVALID_LENGTH",
                "Please describe the problem in 20 to 1000 characters.");
        }
        if (locality == null) problems.add("locality", "REQUIRED", "Please enter the area or locality.");
        if (street == null) problems.add("streetOrLandmark", "REQUIRED", "Please enter a street or landmark.");
        if (postal != null && !POSTAL_FORMAT.matcher(postal).matches()) {
            problems.add("postalCode", "INVALID_FORMAT", "Please enter a valid postal code, or leave it empty.");
        }
        LocalDate today = LocalDate.now(clock.withZone(PORTAL_ZONE));
        if (request.incidentDate() != null && request.incidentDate().isAfter(today)) {
            problems.add("incidentDate", "IN_FUTURE", "The incident date cannot be in the future.");
        }

        SubmissionContext context = catalogue.submissionContext(request.subcategoryId()).orElse(null);
        if (context == null) {
            problems.add("subcategoryId", "NOT_AVAILABLE", "This subcategory is not available. Please choose another.");
        } else if (!context.categoryId().equals(request.categoryId())) {
            problems.add("categoryId", "MISMATCH", "The subcategory does not belong to the chosen category.");
        }
        String areaName = null;
        if (request.areaId() != null) {
            var area = departments.findActiveArea(request.areaId());
            if (area.isEmpty()) {
                problems.add("areaId", "NOT_AVAILABLE", "This ward is not available. Please choose another.");
            } else {
                areaName = area.get().name();
            }
        }
        problems.throwIfAny();

        // Only answers to questions this subcategory actually asks can influence the priority.
        Boolean safety = context.askSafetyRisk() ? request.safetyRisk() : null;
        Boolean multiple = context.askMultipleLocations() ? request.multipleLocations() : null;
        Boolean outage = context.askFacilityOutage() ? request.facilityOutage() : null;
        PriorityCalculator.Result priority = PriorityCalculator.calculate(
            new PriorityCalculator.Policy(context.policyName(), Priority.fromCode(context.basePriority()),
                context.safetyRiskUplift(), context.multipleLocationsUplift(), context.facilityOutageUplift(),
                Priority.fromCode(context.maxPriority())),
            new PriorityCalculator.Answers(Boolean.TRUE.equals(safety), Boolean.TRUE.equals(multiple), Boolean.TRUE.equals(outage)));

        RoutingService.RoutingResult route = routing.resolve(context.categoryId(), context.subcategoryId(), request.areaId());
        String snapshot = routingSnapshot(context, request.areaId(), route);
        String serviceLocation = (areaName == null ? "" : areaName + " · ") + locality + ", " + street;
        if (serviceLocation.length() > 300) {
            serviceLocation = serviceLocation.substring(0, 300);
        }

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            String reference = referenceNumbers.next();
            NewComplaint row = new NewComplaint(reference, citizenId, context.categoryId(), context.subcategoryId(), title,
                description, request.incidentDate(), request.areaId(), locality, street, postal, serviceLocation,
                "UNDER_REVIEW", priority.priority().name(), priority.reason(), safety, multiple, outage,
                route.departmentId(), route.ruleId(), snapshot, key);
            try {
                UUID id = tx.execute(status -> store(citizenId, row, route));
                return new SubmissionResult(toResponse(complaints.findSummary(id).orElseThrow(), "Complaint submitted successfully."), true);
            } catch (DuplicateKeyException e) {
                String detail = String.valueOf(e.getMostSpecificCause().getMessage());
                if (detail.contains("ux_complaints_idempotency")) {
                    // Two identical requests raced; the other one won, so return its complaint.
                    Summary winner = complaints.findSummaryByIdempotencyKey(citizenId, key).orElseThrow();
                    return new SubmissionResult(toResponse(winner, "This complaint was already submitted."), false);
                }
                if (!detail.contains("ux_complaints_reference") || attempt == MAX_ATTEMPTS) {
                    throw e;
                }
                // A reference collision is astronomically unlikely; try again with a new reference.
            }
        }
        throw new IllegalStateException("unreachable");
    }

    private UUID store(UUID citizenId, NewComplaint row, RoutingService.RoutingResult route) {
        UUID id = complaints.insert(row);
        sla.start(id,false);
        complaints.insertHistory(id, null, "SUBMITTED", "SUBMITTED_BY_CITIZEN", citizenId);
        complaints.insertHistory(id, "SUBMITTED", "UNDER_REVIEW", route.triageFallback() ? "ROUTED_TO_TRIAGE" : "ROUTED_BY_RULE", null);
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("referenceNumber", row.referenceNumber());
        details.put("departmentId", route.departmentId().toString());
        details.put("triageFallback", route.triageFallback());
        details.put("priority", row.priority());
        audit.record("COMPLAINT_SUBMITTED", citizenId, "CITIZEN", "COMPLAINT", id.toString(), AuditService.SUCCESS, null, details);
        notifications.record(id,COMPLAINT_SUBMITTED,null);
        if(route.triageFallback()) notifications.record(id,ROUTED_TO_TRIAGE,null);
        return id;
    }

    private String routingSnapshot(SubmissionContext context, UUID areaId, RoutingService.RoutingResult route) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("categoryId", context.categoryId().toString());
        snapshot.put("subcategoryId", context.subcategoryId().toString());
        snapshot.put("areaId", areaId == null ? null : areaId.toString());
        snapshot.put("departmentId", route.departmentId().toString());
        snapshot.put("departmentName", route.departmentName());
        snapshot.put("ruleId", route.ruleId() == null ? null : route.ruleId().toString());
        snapshot.put("ruleVersion", route.ruleVersion());
        snapshot.put("reason", route.triageFallback() ? "NO_MATCHING_RULE_TRIAGE_FALLBACK" : "RULE_MATCH");
        try {
            return objectMapper.writeValueAsString(snapshot);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not serialise the routing snapshot", e);
        }
    }

    private static String requireKey(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new ApiException(400, "IDEMPOTENCY_KEY_REQUIRED", "Missing idempotency key",
                "Send an Idempotency-Key header (a unique value per submission) so a retry cannot create a duplicate.", null);
        }
        String key = raw.trim();
        if (!KEY_FORMAT.matcher(key).matches()) {
            throw new ApiException(400, "IDEMPOTENCY_KEY_INVALID", "Invalid idempotency key",
                "The Idempotency-Key must be 8 to 64 letters, digits, hyphens or underscores.", null);
        }
        return key;
    }

    private static ComplaintCreatedResponse toResponse(Summary s, String message) {
        return new ComplaintCreatedResponse(s.id(), s.referenceNumber(), s.status(), s.priority(), s.submittedAt(),
            s.categoryName(), s.subcategoryName(), s.departmentName(), message);
    }
}
