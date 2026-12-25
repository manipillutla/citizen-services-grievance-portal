package com.civicportal.grievance.identity.profile;
import java.util.*;
import com.civicportal.grievance.audit.AuditService;
import com.civicportal.grievance.common.web.ApiException;
import com.civicportal.grievance.identity.service.PasswordPolicy;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/me/password")
public class PasswordChangeController {
    public record Change(@NotBlank @Size(max=72) String currentPassword,@NotBlank @Size(max=72) String newPassword){
        @Override public String toString(){return "Change[REDACTED]";}
    }
    private record Credentials(String email,String hash){}
    private final JdbcClient jdbc;private final PasswordEncoder encoder;private final PasswordPolicy policy;
    private final AuditService audit;
    public PasswordChangeController(JdbcClient jdbc,PasswordEncoder encoder,PasswordPolicy policy,AuditService audit){
        this.jdbc=jdbc;this.encoder=encoder;this.policy=policy;this.audit=audit;
    }
    @PostMapping
    @Transactional(noRollbackFor=ApiException.class)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void change(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody Change request){
        UUID id=UUID.fromString(jwt.getSubject());
        Credentials c=jdbc.sql("select email,password_hash from users where id=:id and account_status='ACTIVE' for update").param("id",id)
            .query((rs,n)->new Credentials(rs.getString("email"),rs.getString("password_hash"))).optional()
            .orElseThrow(()->ApiException.forbidden("ACCESS_DENIED","An active account is required."));
        if(jdbc.sql("select count(*) from audit_events where actor_user_id=:id and event_type='PASSWORD_CHANGE_FAILED' and occurred_at>now()-interval '15 minutes'").param("id",id).query(Long.class).single()>=5)
            throw ApiException.tooManyRequests("PASSWORD_CHANGE_RATE_LIMIT","Too many attempts. Try again in 15 minutes.");
        if(!encoder.matches(request.currentPassword(),c.hash())){
            audit.record("PASSWORD_CHANGE_FAILED",id,null,"USER",id.toString(),AuditService.FAILURE,"BAD_PASSWORD",Map.of());
            throw new ApiException(400,"INCORRECT_PASSWORD","Incorrect password","The current password is incorrect.",null);
        }
        var problems=policy.validate(request.newPassword(),c.email());
        if(!problems.isEmpty())throw ApiException.validation(problems);
        if(request.currentPassword().equals(request.newPassword()))throw new ApiException(400,"SAME_PASSWORD","Choose a new password","The new password must be different.",null);
        jdbc.sql("update users set password_hash=:hash,session_version=session_version+1,version=version+1,failed_login_count=0,locked_until=null,updated_at=now() where id=:id")
            .param("hash",encoder.encode(request.newPassword())).param("id",id).update();
        audit.record("PASSWORD_CHANGED",id,null,"USER",id.toString(),AuditService.SUCCESS,null,Map.of());
    }
}
