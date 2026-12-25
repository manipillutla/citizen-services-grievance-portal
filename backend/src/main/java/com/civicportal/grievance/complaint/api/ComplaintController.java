package com.civicportal.grievance.complaint.api;

import java.util.UUID;

import com.civicportal.grievance.complaint.ComplaintService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Complaint submission. Citizens only: staff cannot submit complaints (SRS role matrix). */
@RestController
@RequestMapping("/api/v1/complaints")
@PreAuthorize("hasRole('CITIZEN')")
public class ComplaintController {

    private final ComplaintService service;

    public ComplaintController(ComplaintService service) {
        this.service = service;
    }

    /** 201 for a new complaint, 200 when the same Idempotency-Key was already used (the original is returned). */
    @PostMapping
    public ResponseEntity<ComplaintCreatedResponse> create(@AuthenticationPrincipal Jwt jwt,
                                                           @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
                                                           @Valid @RequestBody CreateComplaintRequest request) {
        ComplaintService.SubmissionResult result = service.submit(UUID.fromString(jwt.getSubject()), idempotencyKey, request);
        return ResponseEntity.status(result.created() ? HttpStatus.CREATED : HttpStatus.OK).body(result.response());
    }
}
