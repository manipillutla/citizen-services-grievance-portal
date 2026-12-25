package com.civicportal.grievance.audit;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import com.civicportal.grievance.common.web.ApiException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/audit")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class AuditController {
    private final JdbcClient jdbc;
    public AuditController(JdbcClient jdbc) { this.jdbc=jdbc; }
    public record Entry(UUID id,Instant occurredAt,UUID actorId,String actorRole,String eventType,String resourceType,
                        String resourceId,String outcome,String correlationId) {}
    public record Page(List<Entry> items,int page,boolean hasNext) {}
    @GetMapping
    @Transactional(readOnly=true)
    public Page list(@AuthenticationPrincipal Jwt jwt,@RequestParam(required=false) String event,
                     @RequestParam(required=false) String outcome,@RequestParam(required=false) String resourceId,
                     @RequestParam(defaultValue="0") int page) {
        UUID user=UUID.fromString(jwt.getSubject());
        if(!jdbc.sql("""
            select exists(select 1 from users u join user_role_assignments a on a.user_id=u.id join roles r on r.id=a.role_id
            where u.id=:id and u.account_status='ACTIVE' and r.code='SUPER_ADMIN')
            """).param("id",user).query(Boolean.class).single()) throw ApiException.forbidden("ACCESS_DENIED","Active Super Admin access required.");
        if(page<0||page>10000||(event!=null&&event.length()>80)||(resourceId!=null&&resourceId.length()>64)||
            (outcome!=null&&!List.of("SUCCESS","FAILURE","DENIED").contains(outcome)))
            throw new ApiException(400,"INVALID_REQUEST","Invalid request","Invalid audit filter.",null);
        List<String> filters=new ArrayList<>();
        Map<String,Object> params=new LinkedHashMap<>();
        if(event!=null&&!event.isBlank()) { filters.add("event_type=:event"); params.put("event",event.trim()); }
        if(outcome!=null) { filters.add("outcome=:outcome"); params.put("outcome",outcome); }
        if(resourceId!=null&&!resourceId.isBlank()) { filters.add("resource_id=:resource"); params.put("resource",resourceId.trim()); }
        params.put("offset",page*30L);
        List<Entry> rows=jdbc.sql("""
            select id,occurred_at,actor_user_id,actor_role,event_type,resource_type,resource_id,outcome,correlation_id
            from audit_events
            """+(filters.isEmpty()?"":" where "+String.join(" and ",filters))+" order by occurred_at desc,id limit 31 offset :offset")
            .params(params).query((rs,n)->new Entry(rs.getObject("id",UUID.class),rs.getObject("occurred_at",OffsetDateTime.class).toInstant(),
                rs.getObject("actor_user_id",UUID.class),rs.getString("actor_role"),rs.getString("event_type"),rs.getString("resource_type"),
                rs.getString("resource_id"),rs.getString("outcome"),rs.getString("correlation_id"))).list();
        // Do not return arbitrary audit details, reasons, tokens, or complaint text.
        return new Page(List.copyOf(rows.subList(0,Math.min(30,rows.size()))),page,rows.size()>30);
    }
}
