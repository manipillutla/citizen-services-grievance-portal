package com.civicportal.grievance.identity.staff;

import java.util.*;
import com.civicportal.grievance.audit.AuditService;
import com.civicportal.grievance.common.web.ApiException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/accounts")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class AdminAccountsController {
    public record Account(UUID id,String email,String displayName,String status,List<String> roles,String department,long version){}
    public record Page(List<Account> items,int page,boolean hasNext){}
    public record StatusEdit(@NotNull @PositiveOrZero Long version,@NotNull Boolean active,@NotBlank @Size(max=300) String reason){}
    public record RoleEdit(@NotNull @PositiveOrZero Long version,@NotNull StaffAdministration.StaffRole role,
                           @NotNull UUID departmentId,@NotBlank @Size(max=300) String reason){}
    private final JdbcClient jdbc;
    private final AuditService audit;
    public AdminAccountsController(JdbcClient jdbc,AuditService audit){this.jdbc=jdbc;this.audit=audit;}
    private UUID admin(Jwt jwt){
        UUID id=UUID.fromString(jwt.getSubject());
        if(!jdbc.sql("select exists(select 1 from users u join user_role_assignments a on a.user_id=u.id join roles r on r.id=a.role_id where u.id=:id and u.account_status='ACTIVE' and r.code='SUPER_ADMIN')")
            .param("id",id).query(Boolean.class).single())throw ApiException.forbidden("ACCESS_DENIED","Active Super Admin account required.");
        return id;
    }
    private static ApiException invalid(String detail){return new ApiException(400,"INVALID_ACCOUNT","Invalid account change",detail,null);}
    private static final String SELECT="""
        select u.id,u.email,u.account_status,u.version,coalesce(cp.display_name,sp.display_name) display_name,
          array(select r.code from user_role_assignments a join roles r on r.id=a.role_id where a.user_id=u.id order by r.code) roles,
          (select d.name from department_memberships m join departments d on d.id=m.department_id where m.user_id=u.id and m.active limit 1) department
        from users u left join citizen_profiles cp on cp.user_id=u.id left join staff_profiles sp on sp.user_id=u.id
        """;
    private static Account map(java.sql.ResultSet rs,int row) throws java.sql.SQLException {
        return new Account(rs.getObject("id",UUID.class),rs.getString("email"),rs.getString("display_name"),rs.getString("account_status"),
            Arrays.stream((Object[])rs.getArray("roles").getArray()).map(String::valueOf).toList(),rs.getString("department"),rs.getLong("version"));
    }
    @GetMapping
    public Page list(@AuthenticationPrincipal Jwt jwt,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="") String q){
        admin(jwt);
        if(page<0||page>10000||q.length()>100)throw invalid("Invalid search or page.");
        String term=q.trim().toLowerCase(Locale.ROOT);
        List<Account> rows=jdbc.sql(SELECT+"""
            where strpos(lower(u.email),:term)>0 or strpos(lower(coalesce(cp.display_name,sp.display_name,'')),:term)>0
            order by u.email,u.id limit 21 offset :offset
            """).param("term",term).param("offset",page*20L).query(AdminAccountsController::map).list();
        return new Page(List.copyOf(rows.subList(0,Math.min(20,rows.size()))),page,rows.size()>20);
    }
    private Account lock(UUID id,long version){
        jdbc.sql("select id from users where id=:id for update").param("id",id).query(UUID.class).optional()
            .orElseThrow(()->new ApiException(404,"ACCOUNT_NOT_FOUND","Account not found","Account not found.",null));
        Account account=jdbc.sql(SELECT+" where u.id=:id").param("id",id).query(AdminAccountsController::map).single();
        if(account.version()!=version)throw ApiException.conflict("VERSION_CONFLICT","Account changed. Refresh before editing.");
        if(account.roles().contains("SUPER_ADMIN"))throw ApiException.forbidden("PROTECTED_ACCOUNT","Super Admin accounts are protected from this operation.");
        return account;
    }
    private void noOpenAssignments(UUID id){
        if(jdbc.sql("select exists(select 1 from complaints where current_assignee_id=:id and status not in ('RESOLVED','CLOSED','REJECTED'))")
            .param("id",id).query(Boolean.class).single())throw ApiException.conflict("ACTIVE_ASSIGNMENTS","Reassign this officer's active complaints before changing the account.");
    }
    private void invalidate(UUID id){
        jdbc.sql("update users set version=version+1,session_version=session_version+1,updated_at=now() where id=:id").param("id",id).update();
    }
    private Account get(UUID id){return jdbc.sql(SELECT+" where u.id=:id").param("id",id).query(AdminAccountsController::map).single();}
    @PostMapping("/{id}/status")
    @Transactional
    public Account status(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@Valid @RequestBody StatusEdit request){
        UUID actor=admin(jwt);Account previous=lock(id,request.version());
        String next=request.active()?"ACTIVE":"DISABLED";
        if(next.equals(previous.status()))throw invalid("Account already has that status.");
        if(!request.active())noOpenAssignments(id);
        jdbc.sql("update users set account_status=:status,failed_login_count=0,locked_until=null where id=:id")
            .param("status",next).param("id",id).update();invalidate(id);
        audit.record("ACCOUNT_STATUS_CHANGED",actor,"SUPER_ADMIN","USER",id.toString(),AuditService.SUCCESS,null,
            Map.of("old",previous.status(),"new",next,"reason",request.reason().trim()));
        return get(id);
    }
    @PostMapping("/{id}/staff-role")
    @Transactional
    public Account role(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@Valid @RequestBody RoleEdit request){
        UUID actor=admin(jwt);Account previous=lock(id,request.version());
        if(previous.roles().size()!=1||!Set.of("OFFICER","MANAGER").contains(previous.roles().getFirst()))
            throw invalid("Only an existing single-role staff account may change staff role or department.");
        noOpenAssignments(id);
        if(!jdbc.sql("select exists(select 1 from departments where id=:id and active)").param("id",request.departmentId()).query(Boolean.class).single())
            throw invalid("Choose an active department.");
        jdbc.sql("update department_memberships set active=false,ended_at=now() where user_id=:id and active").param("id",id).update();
        jdbc.sql("delete from user_role_assignments where user_id=:id").param("id",id).update();
        jdbc.sql("insert into user_role_assignments(user_id,role_id,department_id) select :id,id,:dept from roles where code=:role")
            .param("id",id).param("dept",request.departmentId()).param("role",request.role().name()).update();
        jdbc.sql("insert into department_memberships(user_id,department_id) values(:id,:dept)").param("id",id).param("dept",request.departmentId()).update();
        invalidate(id);
        audit.record("STAFF_ROLE_CHANGED",actor,"SUPER_ADMIN","USER",id.toString(),AuditService.SUCCESS,null,
            Map.of("previousRole",previous.roles().getFirst(),"newRole",request.role().name(),"departmentId",request.departmentId(),"reason",request.reason().trim()));
        return get(id);
    }
}
