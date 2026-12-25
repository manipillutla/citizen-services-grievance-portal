package com.civicportal.grievance.identity.profile;

import java.sql.Types;
import java.util.*;
import com.civicportal.grievance.audit.AuditService;
import com.civicportal.grievance.common.web.ApiException;
import com.civicportal.grievance.identity.service.AuthService;
import com.civicportal.grievance.identity.api.UserResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

/** Self-service profile only; no role, department, login-email or account-status changes. */
@RestController
@RequestMapping("/api/v1/me/profile")
public class ProfileController {
    public record Profile(UserResponse account,String address,String preferredLanguage,long version){}
    public record Edit(@NotNull @PositiveOrZero Long version,@NotBlank @Size(max=120) String displayName,
                       @Pattern(regexp="^\\+?[0-9][0-9 ()\\-]{5,18}$") String phone,
                       @Size(max=300) String address,@Size(max=20) String preferredLanguage){}
    private final JdbcClient jdbc;
    private final AuthService auth;
    private final AuditService audit;
    public ProfileController(JdbcClient jdbc,AuthService auth,AuditService audit){this.jdbc=jdbc;this.auth=auth;this.audit=audit;}
    private static UUID id(Jwt jwt){return UUID.fromString(jwt.getSubject());}
    private static String trim(String s){return s==null||s.isBlank()?null:s.trim();}
    private static ApiException denied(){return ApiException.forbidden("ACCESS_DENIED","An active account is required.");}
    private Profile load(UUID id) {
        return jdbc.sql("""
            select u.version,p.address_text,p.preferred_language from users u
            left join citizen_profiles p on p.user_id=u.id where u.id=:id and u.account_status='ACTIVE'
            """).param("id",id).query((rs,n)->new Profile(auth.currentUser(id),rs.getString("address_text"),
            rs.getString("preferred_language"),rs.getLong("version"))).optional().orElseThrow(ProfileController::denied);
    }
    @GetMapping
    @Transactional(readOnly=true)
    public Profile get(@AuthenticationPrincipal Jwt jwt){return load(id(jwt));}

    @PutMapping
    @Transactional
    public Profile edit(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody Edit edit){
        UUID id=id(jwt);
        Long version=jdbc.sql("select version from users where id=:id and account_status='ACTIVE' for update")
            .param("id",id).query(Long.class).optional().orElseThrow(ProfileController::denied);
        if(!version.equals(edit.version())) throw ApiException.conflict("VERSION_CONFLICT","Profile changed. Refresh it and retry.");
        Profile existing=load(id);
        boolean citizen=existing.account().roles().contains("CITIZEN");
        if(!citizen&&(trim(edit.address())!=null||trim(edit.preferredLanguage())!=null))
            throw new ApiException(400,"INVALID_PROFILE","Invalid profile","Address and preferred language are citizen fields.",null);
        jdbc.sql("update users set phone=:phone,version=version+1,updated_at=now() where id=:id")
            .param("phone",trim(edit.phone()),Types.VARCHAR).param("id",id).update();
        if(citizen) jdbc.sql("""
            insert into citizen_profiles(user_id,display_name,address_text,preferred_language) values(:id,:name,:address,:language)
            on conflict(user_id) do update set display_name=excluded.display_name,address_text=excluded.address_text,
                preferred_language=excluded.preferred_language,updated_at=now()
            """).param("id",id).param("name",edit.displayName().trim()).param("address",trim(edit.address()),Types.VARCHAR)
            .param("language",trim(edit.preferredLanguage()),Types.VARCHAR).update();
        else jdbc.sql("""
            insert into staff_profiles(user_id,display_name) values(:id,:name)
            on conflict(user_id) do update set display_name=excluded.display_name,updated_at=now()
            """).param("id",id).param("name",edit.displayName().trim()).update();
        audit.record("PROFILE_UPDATED",id,existing.account().roles().stream().findFirst().orElse(null),"USER",id.toString(),
            AuditService.SUCCESS,null,Map.of());
        return load(id);
    }
}
