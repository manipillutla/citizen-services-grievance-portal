package com.civicportal.grievance.identity.staff;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import com.civicportal.grievance.audit.AuditService;
import com.civicportal.grievance.common.web.ApiException;
import com.civicportal.grievance.identity.service.PasswordPolicy;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StaffAdministration {
    public enum StaffRole { OFFICER, MANAGER }
    public record CreateStaff(@NotBlank @Email @Size(max=254) String email,
                              @NotBlank @Size(max=72) String password,
                              @NotNull StaffRole role,
                              @NotNull UUID departmentId) {
        @Override public String toString() { return "CreateStaff[role="+role+", password=REDACTED]"; }
    }
    public record Staff(UUID id,String email,String role,UUID departmentId,String departmentName,String accountStatus) {}
    public record StaffPage(List<Staff> items,int page,int size,boolean hasNext) {}
    private final JdbcClient jdbc;
    private final PasswordEncoder encoder;
    private final PasswordPolicy policy;
    private final AuditService audit;
    public StaffAdministration(JdbcClient jdbc,PasswordEncoder encoder,PasswordPolicy policy,AuditService audit) {
        this.jdbc=jdbc; this.encoder=encoder; this.policy=policy; this.audit=audit;
    }

    private void requireActiveAdmin(UUID actor) {
        boolean authorized=jdbc.sql("""
            select exists(select 1 from users u join user_role_assignments ura on ura.user_id=u.id
                join roles r on r.id=ura.role_id
                where u.id=:actor and u.account_status='ACTIVE' and r.code='SUPER_ADMIN')
            """).param("actor",actor).query(Boolean.class).single();
        if(!authorized) throw ApiException.forbidden("ACCESS_DENIED","An active Super Admin account is required.");
    }

    @Transactional(readOnly=true)
    public StaffPage list(UUID actor,int page,int size) {
        requireActiveAdmin(actor);
        if(page<0||page>10000||size<1||size>100)
            throw new ApiException(400,"INVALID_PAGE","Invalid page","Page must be 0–10000 and size must be 1–100.",null);
        List<Staff> rows=jdbc.sql("""
            select u.id,u.email,r.code,d.id as department_id,d.name as department_name,u.account_status
            from users u join user_role_assignments ura on ura.user_id=u.id
            join roles r on r.id=ura.role_id
            left join departments d on d.id=ura.department_id
            where r.code in ('OFFICER','MANAGER')
            order by u.email,r.code limit :limit offset :offset
            """).param("limit",size+1).param("offset",(long)page*size)
            .query((rs,n)->new Staff(rs.getObject("id",UUID.class),rs.getString("email"),rs.getString("code"),
                rs.getObject("department_id",UUID.class),rs.getString("department_name"),rs.getString("account_status"))).list();
        boolean next=rows.size()>size;
        return new StaffPage(List.copyOf(rows.subList(0,Math.min(size,rows.size()))),page,size,next);
    }
    @Transactional
    public Staff create(UUID actor,CreateStaff request) {
        requireActiveAdmin(actor);
        String email=request.email().trim().toLowerCase(Locale.ROOT);
        var problems=policy.validate(request.password(),email);
        if(!problems.isEmpty()) throw ApiException.validation(problems);
        String department=jdbc.sql("select name from departments where id=:id and active for share")
            .param("id",request.departmentId()).query(String.class).optional().orElseThrow(
                ()->new ApiException(400,"INVALID_DEPARTMENT","Invalid department","Choose an active department.",null));
        UUID id;
        try {
            id=jdbc.sql("insert into users(email,password_hash) values(:email,:hash) returning id")
                .param("email",email).param("hash",encoder.encode(request.password())).query(UUID.class).single();
        } catch(DuplicateKeyException duplicate) {
            throw ApiException.conflict("EMAIL_ALREADY_REGISTERED","An account with this email address already exists.");
        }
        int assigned=jdbc.sql("insert into user_role_assignments(user_id,role_id,department_id) select :id,id,:department from roles where code=:role")
            .param("id",id).param("department",request.departmentId()).param("role",request.role().name()).update();
        if(assigned!=1) throw new IllegalStateException("Staff role reference data missing");
        jdbc.sql("insert into department_memberships(user_id,department_id) values(:id,:department)")
            .param("id",id).param("department",request.departmentId()).update();
        audit.record("STAFF_ACCOUNT_CREATED",actor,"SUPER_ADMIN","USER",id.toString(),AuditService.SUCCESS,null,
            Map.of("role",request.role().name(),"departmentId",request.departmentId()));
        return new Staff(id,email,request.role().name(),request.departmentId(),department,"ACTIVE");
    }
}
