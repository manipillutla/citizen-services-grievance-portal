package com.civicportal.grievance.common.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Forwards React Router paths to the SPA entry point when opened directly in a browser. */
@Controller
public class FrontendRouteController {

    @GetMapping({
        "/forgot-password", "/reset-password", "/admin/demo-mail", "/admin/notification-settings", "/admin/support", "/sessions", "/login",
        "/register",
        "/register/success",
        "/signed-out",
        "/notifications", "/profile",
        "/officer/history", "/manager/reports", "/admin/reports", "/officer/sla", "/manager/sla", "/manager/escalations", "/admin/sla", "/admin/sla-monitor",
        "/about", "/services", "/categories", "/how-it-works", "/contact", "/faq", "/privacy", "/terms",
        "/complaints/new",
        "/complaints", "/complaints/{id}",
        "/officer/complaints", "/officer/complaints/{id}",
        "/manager/complaints", "/manager/complaints/{id}",
        "/admin",
        "/admin/departments",
        "/admin/staff", "/admin/accounts",
        "/admin/audit",
        "/admin/complaints", "/admin/complaints/{id}",
        "/admin/catalogue",
        "/admin/catalogue/categories",
        "/admin/catalogue/subcategories", "/admin/catalogue/routing", "/admin/priority"
    })
    public String forwardFrontendRoutes() {
        return "forward:/index.html";
    }
}
