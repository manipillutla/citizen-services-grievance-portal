package com.civicportal.grievance.department.api;

import java.util.List;
import java.util.UUID;

import com.civicportal.grievance.department.DepartmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Super Admin only (SRS FD-26). */
@RestController
@RequestMapping("/api/v1/admin/departments")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class AdminDepartmentController {

    private final DepartmentService service;

    public AdminDepartmentController(DepartmentService service) {
        this.service = service;
    }

    @GetMapping
    public List<DepartmentResponse> list() {
        return service.list();
    }

    @PostMapping
    public ResponseEntity<DepartmentResponse> create(@AuthenticationPrincipal Jwt jwt,
                                                     @Valid @RequestBody CreateDepartmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(service.create(UUID.fromString(jwt.getSubject()), request));
    }

    @PatchMapping("/{id}")
    public DepartmentResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                                     @Valid @RequestBody UpdateDepartmentRequest request) {
        return service.update(UUID.fromString(jwt.getSubject()), id, request);
    }
}
