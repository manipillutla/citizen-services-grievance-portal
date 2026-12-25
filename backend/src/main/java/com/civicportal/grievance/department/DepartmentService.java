package com.civicportal.grievance.department;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.civicportal.grievance.audit.AuditService;
import com.civicportal.grievance.common.web.ApiException;
import com.civicportal.grievance.common.web.ValidationSupport;
import com.civicportal.grievance.department.DepartmentRepository.DepartmentRow;
import com.civicportal.grievance.department.api.AreaResponse;
import com.civicportal.grievance.department.api.CreateDepartmentRequest;
import com.civicportal.grievance.department.api.DepartmentResponse;
import com.civicportal.grievance.department.api.UpdateDepartmentRequest;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Department master data (SRS FR-16). Departments are never deleted, only deactivated. */
@Service
public class DepartmentService {

    private static final String ADMIN_ROLE = "SUPER_ADMIN";

    private final DepartmentRepository departments;
    private final AuditService audit;

    public DepartmentService(DepartmentRepository departments, AuditService audit) {
        this.departments = departments;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<DepartmentResponse> list() {
        return departments.findAll().stream().map(DepartmentService::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<AreaResponse> activeAreas() {
        return departments.findActiveAreas().stream()
            .map(a -> new AreaResponse(a.id(), a.code(), a.name())).toList();
    }

    @Transactional(readOnly = true)
    public java.util.Optional<AreaResponse> findActiveArea(UUID id) {
        return departments.findActiveArea(id).map(a -> new AreaResponse(a.id(), a.code(), a.name()));
    }

    @Transactional
    public DepartmentResponse create(UUID actorId, CreateDepartmentRequest request) {
        String code = request.code().trim();
        String name = request.name().trim();
        if (name.isEmpty()) {
            throw new ValidationSupport.Collector().add("name", "REQUIRED", "Please enter a name.")
                .toException();
        }
        if (departments.codeExists(code)) {
            throw codeTaken();
        }
        UUID id;
        try {
            id = departments.insert(code, name, ValidationSupport.trimToNull(request.description()),
                ValidationSupport.trimToNull(request.contactEmail()));
        } catch (DuplicateKeyException e) {
            throw codeTaken();
        }
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("code", code);
        details.put("name", name);
        audit.record("DEPARTMENT_CREATED", actorId, ADMIN_ROLE, "DEPARTMENT", id.toString(),
            AuditService.SUCCESS, null, details);
        return toResponse(departments.findById(id).orElseThrow());
    }

    @Transactional
    public DepartmentResponse update(UUID actorId, UUID id, UpdateDepartmentRequest request) {
        DepartmentRow current = departments.findById(id)
            .orElseThrow(() -> ValidationSupport.notFound("DEPARTMENT_NOT_FOUND", "The department was not found."));

        String name = current.name();
        if (request.name() != null) {
            name = request.name().trim();
            if (name.isEmpty()) {
                throw new ValidationSupport.Collector().add("name", "REQUIRED", "Please enter a name.").toException();
            }
        }
        String description = request.description() != null
            ? ValidationSupport.trimToNull(request.description()) : current.description();
        String contactEmail = request.contactEmail() != null
            ? ValidationSupport.trimToNull(request.contactEmail()) : current.contactEmail();
        boolean active = request.active() != null ? request.active() : current.active();

        if (current.active() && !active) {
            guardDeactivation(current);
        }

        departments.update(id, name, description, contactEmail, active);

        Map<String, Object> changes = new LinkedHashMap<>();
        if (!name.equals(current.name())) changes.put("name", name);
        if (active != current.active()) changes.put("active", active);
        if (!java.util.Objects.equals(description, current.description())) changes.put("descriptionChanged", true);
        if (!java.util.Objects.equals(contactEmail, current.contactEmail())) changes.put("contactEmailChanged", true);
        audit.record(active != current.active() && !active ? "DEPARTMENT_DEACTIVATED" : "DEPARTMENT_UPDATED",
            actorId, ADMIN_ROLE, "DEPARTMENT", id.toString(), AuditService.SUCCESS, null, changes);
        return toResponse(departments.findById(id).orElseThrow());
    }

    private void guardDeactivation(DepartmentRow department) {
        if (department.triage()) {
            throw ApiException.conflict("TRIAGE_DEPARTMENT_REQUIRED",
                "The Central Triage department is required by the system and cannot be deactivated.");
        }
        long rules = departments.countActiveRoutingRules(department.id());
        if (rules > 0) {
            throw ApiException.conflict("DEPARTMENT_IN_USE",
                "This department is still the routing target of " + rules
                    + " active rule(s). Point those categories to another department first.");
        }
        long members = departments.countActiveMembers(department.id());
        if (members > 0) {
            throw ApiException.conflict("DEPARTMENT_HAS_STAFF",
                "This department still has " + members + " active staff member(s). Move them first.");
        }
    }

    private static ApiException codeTaken() {
        return ApiException.conflict("CODE_ALREADY_EXISTS", "A department with this code already exists.");
    }

    private static DepartmentResponse toResponse(DepartmentRow row) {
        return new DepartmentResponse(row.id(), row.code(), row.name(), row.description(), row.contactEmail(),
            row.triage(), row.active());
    }
}
