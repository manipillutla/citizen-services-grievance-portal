package com.civicportal.grievance.catalogue.api;

import java.util.List;

import com.civicportal.grievance.catalogue.CatalogueService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The same active categories and subcategories a citizen can choose from, readable without signing in so the public
 * website (frames PUB-001, PUB-003, PUB-004) always matches what can be reported. Read-only and contains no personal
 * or internal data.
 */
@RestController
@RequestMapping("/api/v1/public/catalogue")
public class PublicCatalogueController {

    private final CatalogueService service;

    public PublicCatalogueController(CatalogueService service) {
        this.service = service;
    }

    @GetMapping("/categories")
    public List<CatalogueCategoryResponse> categories() {
        return service.offeredCatalogue();
    }
}
