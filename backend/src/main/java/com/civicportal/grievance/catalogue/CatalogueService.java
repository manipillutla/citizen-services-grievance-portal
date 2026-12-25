package com.civicportal.grievance.catalogue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.civicportal.grievance.audit.AuditService;
import com.civicportal.grievance.catalogue.CatalogueRepository.CategoryRow;
import com.civicportal.grievance.catalogue.CatalogueRepository.SubcategoryRow;
import com.civicportal.grievance.catalogue.api.CatalogueCategoryResponse;
import com.civicportal.grievance.catalogue.api.CatalogueSubcategoryResponse;
import com.civicportal.grievance.catalogue.api.CategoryAdminResponse;
import com.civicportal.grievance.catalogue.api.CreateCategoryRequest;
import com.civicportal.grievance.catalogue.api.CreateSubcategoryRequest;
import com.civicportal.grievance.catalogue.api.PriorityPolicyResponse;
import com.civicportal.grievance.catalogue.api.SubcategoryAdminResponse;
import com.civicportal.grievance.catalogue.api.UpdateCategoryRequest;
import com.civicportal.grievance.catalogue.api.UpdateSubcategoryRequest;
import com.civicportal.grievance.common.web.ApiException;
import com.civicportal.grievance.common.web.ValidationSupport;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Complaint catalogue: the read side for the complaint form and the Super Admin management side
 * (SRS FR-04A, FR-16). Nothing is ever deleted; items are deactivated, so existing complaints stay readable.
 * Every configuration change is audited.
 */
@Service
public class CatalogueService {

    private static final String ADMIN_ROLE = "SUPER_ADMIN";

    private final CatalogueRepository repository;
    private final AuditService audit;

    public CatalogueService(CatalogueRepository repository, AuditService audit) {
        this.repository = repository;
        this.audit = audit;
    }

    // ------------------------------------------------------------------ read side (any signed-in user)

    @Transactional(readOnly = true)
    public List<CatalogueCategoryResponse> offeredCatalogue() {
        Map<UUID, List<CatalogueSubcategoryResponse>> byCategory = new LinkedHashMap<>();
        for (SubcategoryRow s : repository.findOfferedSubcategories(null)) {
            byCategory.computeIfAbsent(s.categoryId(), k -> new ArrayList<>()).add(toOffered(s));
        }
        List<CatalogueCategoryResponse> result = new ArrayList<>();
        for (CategoryRow c : repository.findActiveCategories()) {
            result.add(new CatalogueCategoryResponse(c.id(), c.code(), c.name(), c.description(),
                byCategory.getOrDefault(c.id(), List.of())));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<CatalogueSubcategoryResponse> offeredSubcategories(UUID categoryId) {
        CategoryRow category = repository.findCategory(categoryId)
            .filter(CategoryRow::active)
            .orElseThrow(() -> ValidationSupport.notFound("CATEGORY_NOT_FOUND", "The category was not found."));
        return repository.findOfferedSubcategories(category.id()).stream().map(CatalogueService::toOffered).toList();
    }

    /** Used by the complaint module: the chosen subcategory with its question flags and priority policy. */
    @Transactional(readOnly = true)
    public java.util.Optional<CatalogueRepository.SubmissionContext> submissionContext(UUID subcategoryId) {
        return repository.findSubmissionContext(subcategoryId);
    }

    // ------------------------------------------------------------------ admin: categories

    @Transactional(readOnly = true)
    public List<CategoryAdminResponse> listCategories() {
        Map<UUID, UUID> defaults = repository.findDefaultDepartments();
        return repository.findAllCategories().stream()
            .map(c -> toAdmin(c, defaults.get(c.id()))).toList();
    }

    @Transactional
    public CategoryAdminResponse createCategory(UUID actorId, CreateCategoryRequest request) {
        String code = request.code().trim();
        String name = requireName(request.name());
        if (repository.categoryCodeExists(code)) {
            throw codeTaken("category");
        }
        validateDefaultDepartment(request.defaultDepartmentId());
        UUID id;
        try {
            id = repository.insertCategory(code, name, ValidationSupport.trimToNull(request.description()),
                request.sortOrder() == null ? 0 : request.sortOrder());
        } catch (DuplicateKeyException e) {
            throw codeTaken("category");
        }
        if (request.defaultDepartmentId() != null) {
            repository.setDefaultDepartment(id, request.defaultDepartmentId());
        }
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("code", code);
        details.put("name", name);
        details.put("defaultDepartmentId", request.defaultDepartmentId() == null ? null
            : request.defaultDepartmentId().toString());
        audit.record("CATEGORY_CREATED", actorId, ADMIN_ROLE, "CATEGORY", id.toString(),
            AuditService.SUCCESS, null, details);
        return categoryResponse(id);
    }

    @Transactional
    public CategoryAdminResponse updateCategory(UUID actorId, UUID id, UpdateCategoryRequest request) {
        CategoryRow current = repository.findCategory(id)
            .orElseThrow(() -> ValidationSupport.notFound("CATEGORY_NOT_FOUND", "The category was not found."));

        String name = request.name() != null ? requireName(request.name()) : current.name();
        String description = request.description() != null
            ? ValidationSupport.trimToNull(request.description()) : current.description();
        int sortOrder = request.sortOrder() != null ? request.sortOrder() : current.sortOrder();
        boolean active = request.active() != null ? request.active() : current.active();

        boolean clear = Boolean.TRUE.equals(request.clearDefaultDepartment());
        if (clear && request.defaultDepartmentId() != null) {
            throw new ValidationSupport.Collector().add("defaultDepartmentId", "CONFLICTING_OPTIONS",
                "Choose a department or clear it, not both.").toException();
        }
        validateDefaultDepartment(request.defaultDepartmentId());

        repository.updateCategory(id, name, description, sortOrder, active);

        Map<String, Object> changes = new LinkedHashMap<>();
        if (!name.equals(current.name())) changes.put("name", name);
        if (active != current.active()) changes.put("active", active);
        if (sortOrder != current.sortOrder()) changes.put("sortOrder", sortOrder);
        if (!Objects.equals(description, current.description())) changes.put("descriptionChanged", true);
        if (request.defaultDepartmentId() != null) {
            repository.setDefaultDepartment(id, request.defaultDepartmentId());
            changes.put("defaultDepartmentId", request.defaultDepartmentId().toString());
        } else if (clear) {
            repository.clearDefaultDepartment(id);
            changes.put("defaultDepartmentId", null);
        }
        audit.record(active != current.active() && !active ? "CATEGORY_DEACTIVATED" : "CATEGORY_UPDATED",
            actorId, ADMIN_ROLE, "CATEGORY", id.toString(), AuditService.SUCCESS, null, changes);
        return categoryResponse(id);
    }

    // ------------------------------------------------------------------ admin: subcategories

    @Transactional(readOnly = true)
    public List<SubcategoryAdminResponse> listSubcategories(UUID categoryId) {
        return repository.findSubcategories(categoryId).stream().map(CatalogueService::toAdmin).toList();
    }

    @Transactional(readOnly = true)
    public List<PriorityPolicyResponse> priorityPolicies() {
        return repository.findActivePriorityPolicies().stream()
            .map(p -> new PriorityPolicyResponse(p.id(), p.code(), p.name(), p.defaultPriority())).toList();
    }

    @Transactional
    public SubcategoryAdminResponse createSubcategory(UUID actorId, CreateSubcategoryRequest request) {
        String code = request.code().trim();
        String name = requireName(request.name());
        repository.findCategory(request.categoryId()).orElseThrow(() -> new ValidationSupport.Collector()
            .add("categoryId", "NOT_FOUND", "The chosen category does not exist.").toException());
        requirePriorityPolicy(request.priorityPolicyId());
        if (repository.subcategoryCodeExists(code)) {
            throw codeTaken("subcategory");
        }
        SubcategoryRow toInsert = new SubcategoryRow(null, request.categoryId(), code, name,
            ValidationSupport.trimToNull(request.description()),
            ValidationSupport.trimToNull(request.formGuidance()),
            request.sortOrder() == null ? 0 : request.sortOrder(), request.priorityPolicyId(),
            Boolean.TRUE.equals(request.emergencyGuidanceRequired()), Boolean.TRUE.equals(request.askSafetyRisk()),
            Boolean.TRUE.equals(request.askMultipleLocations()), Boolean.TRUE.equals(request.askFacilityOutage()),
            true);
        UUID id;
        try {
            id = repository.insertSubcategory(toInsert);
        } catch (DuplicateKeyException e) {
            throw codeTaken("subcategory");
        }
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("code", code);
        details.put("name", name);
        details.put("categoryId", request.categoryId().toString());
        audit.record("SUBCATEGORY_CREATED", actorId, ADMIN_ROLE, "SUBCATEGORY", id.toString(),
            AuditService.SUCCESS, null, details);
        return toAdmin(repository.findSubcategory(id).orElseThrow());
    }

    @Transactional
    public SubcategoryAdminResponse updateSubcategory(UUID actorId, UUID id, UpdateSubcategoryRequest request) {
        SubcategoryRow current = repository.findSubcategory(id)
            .orElseThrow(() -> ValidationSupport.notFound("SUBCATEGORY_NOT_FOUND", "The subcategory was not found."));

        UUID policyId = request.priorityPolicyId() != null ? request.priorityPolicyId() : current.priorityPolicyId();
        if (request.priorityPolicyId() != null) {
            requirePriorityPolicy(policyId);
        }
        SubcategoryRow updated = new SubcategoryRow(id, current.categoryId(), current.code(),
            request.name() != null ? requireName(request.name()) : current.name(),
            request.description() != null ? ValidationSupport.trimToNull(request.description()) : current.description(),
            request.formGuidance() != null ? ValidationSupport.trimToNull(request.formGuidance()) : current.formGuidance(),
            request.sortOrder() != null ? request.sortOrder() : current.sortOrder(),
            policyId,
            request.emergencyGuidanceRequired() != null ? request.emergencyGuidanceRequired() : current.emergencyGuidanceRequired(),
            request.askSafetyRisk() != null ? request.askSafetyRisk() : current.askSafetyRisk(),
            request.askMultipleLocations() != null ? request.askMultipleLocations() : current.askMultipleLocations(),
            request.askFacilityOutage() != null ? request.askFacilityOutage() : current.askFacilityOutage(),
            request.active() != null ? request.active() : current.active());
        repository.updateSubcategory(updated);

        Map<String, Object> changes = new LinkedHashMap<>();
        if (!updated.name().equals(current.name())) changes.put("name", updated.name());
        if (updated.active() != current.active()) changes.put("active", updated.active());
        if (!updated.priorityPolicyId().equals(current.priorityPolicyId())) {
            changes.put("priorityPolicyId", updated.priorityPolicyId().toString());
        }
        if (updated.emergencyGuidanceRequired() != current.emergencyGuidanceRequired()) {
            changes.put("emergencyGuidanceRequired", updated.emergencyGuidanceRequired());
        }
        if (updated.askSafetyRisk() != current.askSafetyRisk()) changes.put("askSafetyRisk", updated.askSafetyRisk());
        if (updated.askMultipleLocations() != current.askMultipleLocations()) {
            changes.put("askMultipleLocations", updated.askMultipleLocations());
        }
        if (updated.askFacilityOutage() != current.askFacilityOutage()) {
            changes.put("askFacilityOutage", updated.askFacilityOutage());
        }
        if (updated.sortOrder() != current.sortOrder()) changes.put("sortOrder", updated.sortOrder());
        if (!Objects.equals(updated.description(), current.description())
            || !Objects.equals(updated.formGuidance(), current.formGuidance())) {
            changes.put("textChanged", true);
        }
        audit.record(current.active() && !updated.active() ? "SUBCATEGORY_DEACTIVATED" : "SUBCATEGORY_UPDATED",
            actorId, ADMIN_ROLE, "SUBCATEGORY", id.toString(), AuditService.SUCCESS, null, changes);
        return toAdmin(repository.findSubcategory(id).orElseThrow());
    }

    // ------------------------------------------------------------------ helpers

    private CategoryAdminResponse categoryResponse(UUID id) {
        CategoryRow row = repository.findCategory(id).orElseThrow();
        return toAdmin(row, repository.findDefaultDepartment(id).orElse(null));
    }

    private void validateDefaultDepartment(UUID departmentId) {
        if (departmentId != null && !repository.activeNonTriageDepartmentExists(departmentId)) {
            throw new ValidationSupport.Collector().add("defaultDepartmentId", "INVALID_DEPARTMENT",
                "Choose an active department (not Central Triage).").toException();
        }
    }

    private void requirePriorityPolicy(UUID policyId) {
        if (!repository.activePriorityPolicyExists(policyId)) {
            throw new ValidationSupport.Collector().add("priorityPolicyId", "NOT_FOUND",
                "The chosen base priority does not exist or is inactive.").toException();
        }
    }

    private static String requireName(String raw) {
        String name = raw == null ? "" : raw.trim();
        if (name.isEmpty()) {
            throw new ValidationSupport.Collector().add("name", "REQUIRED", "Please enter a name.").toException();
        }
        return name;
    }

    private static ApiException codeTaken(String what) {
        return ApiException.conflict("CODE_ALREADY_EXISTS", "A " + what + " with this code already exists.");
    }

    private static CatalogueSubcategoryResponse toOffered(SubcategoryRow s) {
        return new CatalogueSubcategoryResponse(s.id(), s.code(), s.name(), s.description(), s.formGuidance(),
            s.emergencyGuidanceRequired(), s.askSafetyRisk(), s.askMultipleLocations(), s.askFacilityOutage());
    }

    private static CategoryAdminResponse toAdmin(CategoryRow c, UUID defaultDepartmentId) {
        return new CategoryAdminResponse(c.id(), c.code(), c.name(), c.description(), c.sortOrder(), c.active(),
            defaultDepartmentId);
    }

    private static SubcategoryAdminResponse toAdmin(SubcategoryRow s) {
        return new SubcategoryAdminResponse(s.id(), s.categoryId(), s.code(), s.name(), s.description(),
            s.formGuidance(), s.sortOrder(), s.priorityPolicyId(), s.emergencyGuidanceRequired(),
            s.askSafetyRisk(), s.askMultipleLocations(), s.askFacilityOutage(), s.active());
    }
}
