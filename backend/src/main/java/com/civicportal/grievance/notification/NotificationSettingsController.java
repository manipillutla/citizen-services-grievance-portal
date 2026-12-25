package com.civicportal.grievance.notification;
import java.util.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import com.civicportal.grievance.audit.AuditService;
import com.civicportal.grievance.common.web.ApiException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/v1/admin/notification-settings")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class NotificationSettingsController {
    public record Template(String eventType,String label,long version){}
    public record Edit(@NotBlank @Size(max=100) String label,@NotNull @PositiveOrZero Long version){}
    public record ClosureEdit(@NotNull Boolean enabled,@Min(1) @Max(29) int reminderDays,@Min(2) @Max(30) int closureDays,@NotNull @PositiveOrZero Long version){}
    public record Config(List<Template> templates,ClosureService.Settings closure){}
    private final JdbcClient jdbc;private final ClosureService closure;private final AuditService audit;
    public NotificationSettingsController(JdbcClient jdbc,ClosureService closure,AuditService audit){this.jdbc=jdbc;this.closure=closure;this.audit=audit;}
    @GetMapping public Config get(){return new Config(jdbc.sql("select * from notification_templates order by event_type")
        .query((r,n)->new Template(r.getString("event_type"),r.getString("label"),r.getLong("version"))).list(),closure.settings());}
    @PutMapping("/templates/{event}") @Transactional
    public Config update(@AuthenticationPrincipal Jwt jwt,@PathVariable String event,@Valid @RequestBody Edit edit){
        if(edit.label().chars().anyMatch(Character::isISOControl))throw new ApiException(400,"INVALID_TEMPLATE","Invalid template","Use a single line of plain text.",null);
        int n=jdbc.sql("update notification_templates set label=:label,version=version+1 where event_type=:event and version=:version")
            .param("label",edit.label().trim()).param("event",event).param("version",edit.version()).update();
        if(n!=1)throw ApiException.conflict("VERSION_CONFLICT","Template changed or is unavailable. Refresh.");
        audit.record("NOTIFICATION_TEMPLATE_CHANGED",UUID.fromString(jwt.getSubject()),"SUPER_ADMIN","NOTIFICATION_TEMPLATE",event,AuditService.SUCCESS,null,Map.of("version",edit.version()+1));
        return get();
    }
    @PutMapping("/closure") @Transactional
    public Config updateClosure(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody ClosureEdit edit){
        if(edit.reminderDays()>=edit.closureDays())throw new ApiException(400,"INVALID_CLOSURE","Invalid closure policy","Reminder must precede automatic closure.",null);
        int n=jdbc.sql("update closure_settings set enabled=:enabled,reminder_days=:reminder,closure_days=:close,version=version+1 where singleton and version=:version")
            .param("enabled",edit.enabled()).param("reminder",edit.reminderDays()).param("close",edit.closureDays()).param("version",edit.version()).update();
        if(n!=1)throw ApiException.conflict("VERSION_CONFLICT","Closure policy changed. Refresh.");
        audit.record("CLOSURE_SETTINGS_CHANGED",UUID.fromString(jwt.getSubject()),"SUPER_ADMIN","CLOSURE_SETTINGS","default",AuditService.SUCCESS,null,Map.of("enabled",edit.enabled(),"reminderDays",edit.reminderDays(),"closureDays",edit.closureDays()));
        return get();
    }
}
