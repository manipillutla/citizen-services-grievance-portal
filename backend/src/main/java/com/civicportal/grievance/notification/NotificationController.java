package com.civicportal.grievance.notification;

import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {
    private final NotificationService service;
    public NotificationController(NotificationService service) { this.service=service; }
    @GetMapping("/unread-count") public java.util.Map<String,Long> unreadCount(@AuthenticationPrincipal Jwt jwt){
        return java.util.Map.of("unreadCount",service.unreadCount(UUID.fromString(jwt.getSubject())));
    }
    @GetMapping
    public NotificationService.Inbox inbox(@AuthenticationPrincipal Jwt jwt,@RequestParam(defaultValue="false") boolean unread,
        @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) {
        return service.inbox(UUID.fromString(jwt.getSubject()),unread,page,size);
    }
    @PostMapping("/{id}/read") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void read(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id) { service.read(UUID.fromString(jwt.getSubject()),id); }
    @PostMapping("/read-all") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void readAll(@AuthenticationPrincipal Jwt jwt) { service.readAll(UUID.fromString(jwt.getSubject())); }
}
