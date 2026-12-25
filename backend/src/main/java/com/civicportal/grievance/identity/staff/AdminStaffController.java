package com.civicportal.grievance.identity.staff;

import java.util.UUID;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/staff")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class AdminStaffController {
    private final StaffAdministration service;
    public AdminStaffController(StaffAdministration service) { this.service=service; }
    @GetMapping
    public StaffAdministration.StaffPage list(@AuthenticationPrincipal Jwt jwt,@RequestParam(defaultValue="0") int page,
        @RequestParam(defaultValue="20") int size) {
        return service.list(UUID.fromString(jwt.getSubject()),page,size);
    }
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StaffAdministration.Staff create(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody StaffAdministration.CreateStaff request) {
        return service.create(UUID.fromString(jwt.getSubject()),request);
    }
}
