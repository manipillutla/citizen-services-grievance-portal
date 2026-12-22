package com.civicportal.grievance.catalogue.api;

import java.util.List;
import java.util.UUID;

import com.civicportal.grievance.catalogue.CatalogueService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The catalogue as offered to citizens: only active categories and subcategories (any signed-in user). */
@RestController
@RequestMapping("/api/v1/catalogue/categories")
public class CatalogueController {

    private final CatalogueService service;

    public CatalogueController(CatalogueService service) {
        this.service = service;
    }

    @GetMapping
    public List<CatalogueCategoryResponse> categories() {
        return service.offeredCatalogue();
    }

    @GetMapping("/{categoryId}/subcategories")
    public List<CatalogueSubcategoryResponse> subcategories(@PathVariable UUID categoryId) {
        return service.offeredSubcategories(categoryId);
    }
}
