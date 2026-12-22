package com.civicportal.grievance.common.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Forwards known React Router paths to the single-page application entry point. */
@Controller
public class FrontendRouteController {

    @GetMapping({
        "/login",
        "/register",
        "/register/success",
        "/signed-out",
        "/admin",
        "/admin/departments",
        "/admin/catalogue",
        "/admin/catalogue/categories",
        "/admin/catalogue/subcategories"
    })
    public String forwardFrontendRoutes() {
        return "forward:/index.html";
    }
}
