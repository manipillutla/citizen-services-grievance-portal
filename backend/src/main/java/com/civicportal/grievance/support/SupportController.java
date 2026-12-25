package com.civicportal.grievance.support;
import java.time.*;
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
import org.springframework.http.HttpStatus;
@RestController
@RequestMapping("/api/v1")
public class SupportController {
    public record Request(@NotBlank @Size(min=5,max=100) String subject,@NotBlank @Size(min=10,max=1000) String body){}
    public record Reply(@NotBlank @Size(max=1000) String response,@NotNull @PositiveOrZero Long version){}
    public record Ticket(UUID id,String subject,String body,Instant createdAt,String response,Instant resolvedAt,long version){}
    public record Page(List<Ticket> items,boolean hasNext){}
    private final JdbcClient jdbc;private final AuditService audit;
    public SupportController(JdbcClient jdbc,AuditService audit){this.jdbc=jdbc;this.audit=audit;}
    private UUID id(Jwt jwt){return UUID.fromString(jwt.getSubject());}
    private Ticket map(java.sql.ResultSet r,int n)throws java.sql.SQLException{return new Ticket(r.getObject("id",UUID.class),r.getString("subject"),r.getString("body"),r.getObject("created_at",OffsetDateTime.class).toInstant(),r.getString("response"),r.getObject("resolved_at",OffsetDateTime.class)==null?null:r.getObject("resolved_at",OffsetDateTime.class).toInstant(),r.getLong("version"));}
    @PostMapping("/support") @ResponseStatus(HttpStatus.CREATED) @Transactional
    public Ticket create(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody Request request){
        UUID user=id(jwt);
        if(request.subject().trim().length()<5||request.body().trim().length()<10)throw new ApiException(400,"INVALID_SUPPORT_REQUEST","Invalid request","Enter a subject and message.",null);
        jdbc.sql("select id from users where id=:id for update").param("id",user).query(UUID.class).single();
        long recent=jdbc.sql("select count(*) from support_requests where requester_id=:id and created_at>now()-interval '1 day'").param("id",user).query(Long.class).single();
        if(recent>=3)throw ApiException.tooManyRequests("SUPPORT_RATE_LIMIT","At most three support messages per day. Try tomorrow.");
        Ticket ticket=jdbc.sql("insert into support_requests(requester_id,subject,body) values(:id,:subject,:body) returning *")
            .param("id",user).param("subject",request.subject().trim()).param("body",request.body().trim()).query(this::map).single();
        audit.record("SUPPORT_REQUEST_CREATED",user,null,"SUPPORT_REQUEST",ticket.id().toString(),AuditService.SUCCESS,null,Map.of());return ticket;
    }
    private Page page(List<Ticket> rows){return new Page(rows.subList(0,Math.min(20,rows.size())),rows.size()>20);}
    private void checkPage(int page){if(page<0||page>10000)throw new ApiException(400,"INVALID_PAGE","Invalid page","Choose a valid page.",null);}
    @GetMapping("/support") @Transactional(readOnly=true)
    public Page mine(@AuthenticationPrincipal Jwt jwt,@RequestParam(defaultValue="0") int page){checkPage(page);
        return page(jdbc.sql("select * from support_requests where requester_id=:id order by created_at desc,id limit 21 offset :offset").param("id",id(jwt)).param("offset",page*20).query(this::map).list());
    }
    @GetMapping("/admin/support") @PreAuthorize("hasRole('SUPER_ADMIN')") @Transactional
    public Page admin(@AuthenticationPrincipal Jwt jwt,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="true") boolean open){checkPage(page);
        audit.record("SUPPORT_INBOX_VIEWED",id(jwt),"SUPER_ADMIN","SUPPORT_REQUEST",null,AuditService.SUCCESS,null,Map.of("page",page,"open",open));
        return page(jdbc.sql("select * from support_requests "+(open?"where resolved_at is null ":"")+"order by created_at desc,id limit 21 offset :offset").param("offset",page*20).query(this::map).list());
    }
    @PostMapping("/admin/support/{ticket}/reply") @PreAuthorize("hasRole('SUPER_ADMIN')") @Transactional
    public Ticket reply(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID ticket,@Valid @RequestBody Reply reply){
        Ticket item=jdbc.sql("update support_requests set response=:response,resolved_at=now(),resolved_by=:admin,version=version+1 where id=:id and version=:version and resolved_at is null returning *")
            .param("response",reply.response().trim()).param("admin",id(jwt)).param("id",ticket).param("version",reply.version()).query(this::map).optional().orElseThrow(()->ApiException.conflict("SUPPORT_CONFLICT","Request is unavailable or already answered. Refresh."));
        audit.record("SUPPORT_REQUEST_ANSWERED",id(jwt),"SUPER_ADMIN","SUPPORT_REQUEST",ticket.toString(),AuditService.SUCCESS,null,Map.of());return item;
    }
}
