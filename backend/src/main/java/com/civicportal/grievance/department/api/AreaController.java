package com.civicportal.grievance.department.api;

import java.util.List;

import com.civicportal.grievance.department.DepartmentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Active wards/zones for the complaint form (any signed-in user). */
@RestController
@RequestMapping("/api/v1/catalogue/areas")
public class AreaController {

    private final DepartmentService service;

    public AreaController(DepartmentService service) {
        this.service = service;
    }

    @GetMapping
    public List<AreaResponse> areas() {
        return service.activeAreas();
    }
}
