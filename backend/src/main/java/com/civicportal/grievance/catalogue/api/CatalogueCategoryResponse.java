package com.civicportal.grievance.catalogue.api;

import java.util.List;
import java.util.UUID;

/** What a citizen may choose from: an active category with its active subcategories. */
public record CatalogueCategoryResponse(UUID id, String code, String name, String description,
                                        List<CatalogueSubcategoryResponse> subcategories) {
}
