package com.civicportal.grievance.identity.profile;

import java.time.*;
import java.util.*;
import com.civicportal.grievance.audit.AuditService;
import com.civicportal.grievance.identity.repository.RefreshTokenRepository;
import com.civicportal.grievance.common.web.ApiException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api/v1/me/sessions")
public class SessionController {
    public record Session(UUID id,Instant startedAt,Instant lastRenewedAt,Instant expiresAt,boolean current){}
    private final JdbcClient jdbc;private final RefreshTokenRepository tokens;private final AuditService audit;private final Clock clock;
    public SessionController(JdbcClient jdbc,RefreshTokenRepository tokens,AuditService audit,Clock clock){this.jdbc=jdbc;this.tokens=tokens;this.audit=audit;this.clock=clock;}
    private UUID id(Jwt jwt){return UUID.fromString(jwt.getSubject());}
    private UUID current(Jwt jwt){return UUID.fromString(jwt.getClaimAsString("sid"));}
    @GetMapping @Transactional(readOnly=true)
    public List<Session> list(@AuthenticationPrincipal Jwt jwt){
        return jdbc.sql("""
          select t.family_id,min(t.issued_at) as started,max(t.issued_at) as renewed,
          max(t.expires_at) filter(where t.revoked_at is null) as expiry
          from refresh_tokens t join users u on u.id=t.user_id and t.session_version=u.session_version
          where t.user_id=:user and not exists(select 1 from revoked_session_families r where r.family_id=t.family_id)
          group by t.family_id having max(t.expires_at) filter(where t.revoked_at is null)>now()
          order by renewed desc limit 100
          """).param("user",id(jwt)).query((r,n)->new Session(r.getObject("family_id",UUID.class),r.getObject("started",OffsetDateTime.class).toInstant(),
              r.getObject("renewed",OffsetDateTime.class).toInstant(),r.getObject("expiry",OffsetDateTime.class).toInstant(),current(jwt).equals(r.getObject("family_id",UUID.class)))).list();
    }
    @DeleteMapping("/{family}") @ResponseStatus(HttpStatus.NO_CONTENT) @Transactional
    public void revoke(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID family){
        if(!jdbc.sql("select exists(select 1 from refresh_tokens where user_id=:user and family_id=:family)").param("user",id(jwt)).param("family",family).query(Boolean.class).single())
            throw new ApiException(404,"SESSION_NOT_FOUND","Not found","Session unavailable.",null);
        tokens.revokeFamily(family,clock.instant());
        audit.record("SESSION_REVOKED",id(jwt),null,"SESSION",family.toString(),AuditService.SUCCESS,null,Map.of());
    }
    @PostMapping("/sign-out-all") @ResponseStatus(HttpStatus.NO_CONTENT) @Transactional
    public void revokeAll(@AuthenticationPrincipal Jwt jwt){
        jdbc.sql("update users set session_version=session_version+1,version=version+1,updated_at=now() where id=:user").param("user",id(jwt)).update();
        audit.record("ALL_SESSIONS_REVOKED",id(jwt),null,"USER",id(jwt).toString(),AuditService.SUCCESS,null,Map.of());
    }
}
