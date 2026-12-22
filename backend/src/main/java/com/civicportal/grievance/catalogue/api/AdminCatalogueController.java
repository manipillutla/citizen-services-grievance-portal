package com.civicportal.grievance.catalogue.api;

import java.util.List;
import java.util.UUID;

import com.civicportal.grievance.catalogue.CatalogueService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Catalogue management. Super Admin only (SRS FD-26). Includes inactive items; nothing is deleted. */
@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class AdminCatalogueController {

    private final CatalogueService service;

    public AdminCatalogueController(CatalogueService service) {
        this.service = service;
    }

    @GetMapping("/catalogue/categories")
    public List<CategoryAdminResponse> categories() {
        return service.listCategories();
    }

    @PostMapping("/catalogue/categories")
    public ResponseEntity<CategoryAdminResponse> createCategory(@AuthenticationPrincipal Jwt jwt,
                                                                @Valid @RequestBody CreateCategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(service.createCategory(UUID.fromString(jwt.getSubject()), request));
    }

    @PatchMapping("/catalogue/categories/{id}")
    public CategoryAdminResponse updateCategory(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                                                @Valid @RequestBody UpdateCategoryRequest request) {
        return service.updateCategory(UUID.fromString(jwt.getSubject()), id, request);
    }

    @GetMapping("/catalogue/subcategories")
    public List<SubcategoryAdminResponse> subcategories(@RequestParam(required = false) UUID categoryId) {
        return service.listSubcategories(categoryId);
    }

    @PostMapping("/catalogue/subcategories")
    public ResponseEntity<SubcategoryAdminResponse> createSubcategory(
        @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateSubcategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(service.createSubcategory(UUID.fromString(jwt.getSubject()), request));
    }

    @PatchMapping("/catalogue/subcategories/{id}")
    public SubcategoryAdminResponse updateSubcategory(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                                                      @Valid @RequestBody UpdateSubcategoryRequest request) {
        return service.updateSubcategory(UUID.fromString(jwt.getSubject()), id, request);
    }

    @GetMapping("/priority-policies")
    public List<PriorityPolicyResponse> priorityPolicies() {
        return service.priorityPolicies();
    }
}
