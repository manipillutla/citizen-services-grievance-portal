package com.civicportal.grievance.identity.reset;

import java.time.*;
import java.util.*;
import com.civicportal.grievance.audit.AuditService;
import com.civicportal.grievance.common.web.ApiException;
import com.civicportal.grievance.identity.service.*;
import com.civicportal.grievance.identity.repository.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class PasswordResetController {
    public record Request(@NotBlank @Email @Size(max=254) String email){}
    public record Reset(@NotBlank @Pattern(regexp="[A-Za-z0-9_-]{43}") String token,
                        @NotBlank @Size(max=72) String password){
        @Override public String toString(){return "Reset[REDACTED]";}
    }
    private record Account(UUID id,String email,long sessionVersion){}
    private record ResetToken(UUID id,UUID userId,long sessionVersion,Instant expires,Instant used){}
    public record DemoMail(UUID id,String recipient,String link,Instant createdAt,Instant expiresAt){}
    private final JdbcClient jdbc;private final EmailSender email;private final PasswordPolicy policy;private final PasswordEncoder encoder;
    private final AuditService audit;private final Clock clock;private final boolean enabled;private final UserRepository users;
    public PasswordResetController(JdbcClient jdbc,EmailSender email,PasswordPolicy policy,PasswordEncoder encoder,AuditService audit,
                                  Clock clock,UserRepository users,Environment env,@Value("${app.security.demo-password-reset:false}") boolean flag){
        this.jdbc=jdbc;this.email=email;this.policy=policy;this.encoder=encoder;this.audit=audit;this.clock=clock;this.users=users;
        this.enabled=flag&&env.acceptsProfiles(Profiles.of("dev","test"));
    }
    private void available(){
        if(!enabled)throw new ApiException(503,"RESET_UNAVAILABLE","Password reset unavailable","Email delivery is not configured. Contact the portal administrator.",null);
    }
    private static ApiException invalid(){return new ApiException(400,"INVALID_RESET_TOKEN","Invalid reset link","This password reset link is invalid, expired or already used.",null);}
    private static Instant instant(OffsetDateTime t){return t==null?null:t.toInstant();}
    @GetMapping("/auth/password-reset/status")
    public Map<String,Boolean> status(){return Map.of("enabled",enabled);}
    @PostMapping("/auth/password-reset/request")
    @Transactional
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void request(@Valid @RequestBody Request request){
        available();
        String normalized=request.email().trim().toLowerCase(Locale.ROOT);
        // Generic accepted response for existing, unknown, disabled and rate-limited accounts.
        Optional<Account> account=jdbc.sql("select id,email,session_version from users where email=:email and account_status='ACTIVE' for update")
            .param("email",normalized).query((rs,n)->new Account(rs.getObject("id",UUID.class),rs.getString("email"),rs.getLong("session_version"))).optional();
        if(account.isEmpty())return;
        Account a=account.get();
        if(jdbc.sql("select count(*) from password_reset_tokens where user_id=:id and created_at>now()-interval '30 minutes'")
            .param("id",a.id()).query(Long.class).single()>=3)return;
        jdbc.sql("update password_reset_tokens set used_at=now() where user_id=:id and used_at is null").param("id",a.id()).update();
        String raw=TokenCodec.newOpaqueToken();Instant expiry=clock.instant().plus(Duration.ofMinutes(30));
        jdbc.sql("insert into password_reset_tokens(user_id,token_hash,expires_at,session_version) values(:id,:hash,:expires,:version)")
            .param("id",a.id()).param("hash",TokenCodec.sha256Hex(raw)).param("expires",OffsetDateTime.ofInstant(expiry,ZoneOffset.UTC)).param("version",a.sessionVersion()).update();
        email.passwordReset(a.id(),a.email(),raw,expiry);
        audit.record("PASSWORD_RESET_REQUESTED",a.id(),null,"USER",a.id().toString(),AuditService.SUCCESS,null,Map.of("delivery","LOCAL_DEMO"));
    }
    @PostMapping("/auth/password-reset/confirm")
    @Transactional
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reset(@Valid @RequestBody Reset request){
        available();
        String hash=TokenCodec.sha256Hex(request.token());
        UUID user=jdbc.sql("select user_id from password_reset_tokens where token_hash=:hash").param("hash",hash).query(UUID.class).optional().orElseThrow(PasswordResetController::invalid);
        Account a=jdbc.sql("select id,email,session_version from users where id=:id and account_status='ACTIVE' for update")
            .param("id",user).query((rs,n)->new Account(rs.getObject("id",UUID.class),rs.getString("email"),rs.getLong("session_version"))).optional().orElseThrow(PasswordResetController::invalid);
        ResetToken t=jdbc.sql("select * from password_reset_tokens where token_hash=:hash for update").param("hash",hash)
            .query((rs,n)->new ResetToken(rs.getObject("id",UUID.class),rs.getObject("user_id",UUID.class),rs.getLong("session_version"),
                instant(rs.getObject("expires_at",OffsetDateTime.class)),instant(rs.getObject("used_at",OffsetDateTime.class)))).optional().orElseThrow(PasswordResetController::invalid);
        if(t.used()!=null||!t.expires().isAfter(clock.instant())||t.sessionVersion()!=a.sessionVersion())throw invalid();
        var problems=policy.validate(request.password(),a.email());
        if(!problems.isEmpty())throw ApiException.validation(problems);
        jdbc.sql("update users set password_hash=:hash,session_version=session_version+1,version=version+1,failed_login_count=0,locked_until=null,updated_at=now() where id=:id")
            .param("hash",encoder.encode(request.password())).param("id",user).update();
        jdbc.sql("update password_reset_tokens set used_at=now() where user_id=:id and used_at is null").param("id",user).update();
        jdbc.sql("delete from notification_outbox where user_id=:id and kind='PASSWORD_RESET'").param("id",user).update();
        audit.record("PASSWORD_RESET_COMPLETED",user,null,"USER",user.toString(),AuditService.SUCCESS,null,Map.of());
    }
    @GetMapping("/admin/demo-mail")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Transactional(readOnly=true)
    public ResponseEntity<List<DemoMail>> mail(@AuthenticationPrincipal Jwt jwt){
        available();
        UUID actor=UUID.fromString(jwt.getSubject());
        if(users.activeSession(actor).filter(s->s.roles().contains("SUPER_ADMIN")).isEmpty())throw ApiException.forbidden("ACCESS_DENIED","Active Super Admin account required.");
        List<DemoMail> mail=jdbc.sql("select id,recipient,body,created_at,expires_at from notification_outbox where kind='PASSWORD_RESET' and expires_at>now() order by created_at desc limit 50")
            .query((rs,n)->new DemoMail(rs.getObject("id",UUID.class),rs.getString("recipient"),rs.getString("body"),instant(rs.getObject("created_at",OffsetDateTime.class)),instant(rs.getObject("expires_at",OffsetDateTime.class)))).list();
        return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL,"no-store").body(mail);
    }
}
