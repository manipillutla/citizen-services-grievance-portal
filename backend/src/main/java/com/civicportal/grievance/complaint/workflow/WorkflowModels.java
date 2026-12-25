package com.civicportal.grievance.complaint.workflow;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import java.util.List;
import java.util.UUID;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public final class WorkflowModels {
    private WorkflowModels() {}

    public enum Role { CITIZEN, OFFICER, MANAGER, SUPER_ADMIN }
    public enum Status { SUBMITTED, UNDER_REVIEW, ASSIGNED, IN_PROGRESS, WAITING_FOR_CITIZEN, RESOLVED, CLOSED, REJECTED, REOPENED }
    public record Actor(UUID id, Role role) {}
    public record Scope(Actor actor, UUID departmentId) {}
    public record Filter(String q, Status status, String priority, UUID categoryId, Boolean unassigned, int page, int size) {}
    public record QueueItem(UUID id, String referenceNumber, String title, String status, String priority,
                            UUID categoryId, String categoryName, String departmentName, Instant submittedAt,
                            Instant updatedAt, UUID assigneeId, String assigneeEmail, Instant assignedAt, long version, UUID departmentId) {}
    public record QueuePage(List<QueueItem> items, int page, int size, boolean hasNext) {}
    public record Detail(QueueItem complaint, String description, String serviceLocation, String subcategoryName,
                         String priorityReason, String resolutionSummary, String resolutionAction, Instant resolvedAt, int resolutionCycle, int citizenReopenCount, Instant closedAt) {}
    public record HistoryItem(String fromStatus, String toStatus, String publicNote, Instant createdAt) {}
    public record Officer(UUID id, String email) {}
    public record AssignmentRequest(@NotNull UUID officerId, @NotNull @PositiveOrZero Long version,
                                    @Size(max=500) String reason) {}
    public record RerouteRequest(@NotNull UUID departmentId,@NotNull @PositiveOrZero Long version,@NotBlank @Size(max=500) String reason) {}
    public record TransitionRequest(@NotNull Status status, @NotNull @PositiveOrZero Long version,
                                    @Size(max=500) String publicNote) {}
    public record ResolutionRequest(@NotNull @PositiveOrZero Long version,
                                    @NotBlank @Size(max=500) String summary,
                                    @NotBlank @Size(max=1000) String actionTaken) {}
    public record Message(UUID id, String authorRole, String kind, String body, Instant createdAt) {}
    public record MessagePage(List<Message> items, boolean hasNext) {}
    public record Clarification(UUID id, Status previousStatus, LocalDate dueDate, String question, Instant requestedAt) {}
    public record Conversation(MessagePage messages, Clarification clarification) {}
    public record MessageRequest(@NotBlank @Size(max=2000) String body) {}
    public record ClarificationRequest(@NotNull @PositiveOrZero Long version, @NotBlank @Size(max=2000) String body, LocalDate dueDate) {}
    public record ReasonRequest(@NotNull @PositiveOrZero Long version, @NotBlank @Size(max=500) String reason) {}
    public record RejectionRequest(@NotNull @PositiveOrZero Long version, @NotBlank @Size(max=40) String reasonCode,
                                   @NotBlank @Size(max=500) String explanation) {}
    public record ReplyRequest(@NotNull @PositiveOrZero Long version, @NotBlank @Size(max=2000) String body) {}
    public record FeedbackRequest(@NotNull @Min(1) @Max(5) Integer rating, @Size(max=1000) String comment,
                                  @NotNull @PositiveOrZero Long version) {}
    public record Feedback(int cycle, int rating, String comment, Instant submittedAt) {}
    public record FeedbackState(int cycle, boolean canSubmit, Feedback feedback) {}
    public record ResolutionCycle(int cycle, String summary, String actionTaken, Instant resolvedAt) {}
    public record Dashboard(Map<String,Long> statusCounts, List<QueueItem> recent, List<Workload> workload, long unassigned, Long activeAccounts, Map<String,Long> byDepartment, Map<String,Long> byCategory) {}
    public record Workload(String officerEmail, long activeComplaints) {}
    public record Locked(UUID id, UUID departmentId, UUID assigneeId, Status status, long version) {}
}
