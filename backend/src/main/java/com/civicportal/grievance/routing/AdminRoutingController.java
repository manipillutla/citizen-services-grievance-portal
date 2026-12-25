package com.civicportal.grievance.routing;

import java.sql.Types;
import java.time.LocalDate;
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
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class AdminRoutingController {
    private final JdbcClient jdbc;
    private final AuditService audit;
    private final RoutingService routing;
    public AdminRoutingController(JdbcClient jdbc,AuditService audit,RoutingService routing){this.jdbc=jdbc;this.audit=audit;this.routing=routing;}
    public record Policy(UUID id,String code,String name,Priority defaultPriority,int safetyRiskUplift,int multipleLocationsUplift,
                         int facilityOutageUplift,Priority maxPriority,int version){}
    public record PolicyEdit(@NotNull @Min(1) Integer version,@NotNull Priority defaultPriority,
                             @NotNull @Min(0) @Max(3) Integer safetyRiskUplift,@NotNull @Min(0) @Max(3) Integer multipleLocationsUplift,
                             @NotNull @Min(0) @Max(3) Integer facilityOutageUplift,@NotNull Priority maxPriority){}
    public record Rule(UUID id,UUID categoryId,UUID subcategoryId,UUID areaId,UUID departmentId,int order,int version,
                       LocalDate validFrom,LocalDate validTo,boolean active){}
    public record RuleInput(@NotNull UUID categoryId,UUID subcategoryId,UUID areaId,@NotNull UUID departmentId,
                            @NotNull @Min(1) @Max(10000) Integer order,@NotNull LocalDate validFrom,LocalDate validTo){}
    public record Retire(@NotNull @Min(1) Integer version,@NotBlank @Size(max=300) String reason){}
    private static ApiException invalid(String detail){return new ApiException(400,"INVALID_CONFIGURATION","Invalid configuration",detail,null);}
    private static ApiException conflict(){return ApiException.conflict("VERSION_CONFLICT","Configuration changed. Refresh and try again.");}
    private UUID admin(Jwt jwt){
        UUID id=UUID.fromString(jwt.getSubject());
        boolean allowed=jdbc.sql("""
            select exists(select 1 from users u join user_role_assignments a on a.user_id=u.id join roles r on r.id=a.role_id
            where u.id=:id and u.account_status='ACTIVE' and r.code='SUPER_ADMIN')
            """).param("id",id).query(Boolean.class).single();
        if(!allowed)throw ApiException.forbidden("ACCESS_DENIED","Active Super Admin account required.");
        return id;
    }
    private void checkCategory(UUID category,UUID subcategory,UUID area){
        if(!jdbc.sql("select exists(select 1 from categories where id=:id and active)").param("id",category).query(Boolean.class).single())
            throw invalid("Select an active category.");
        if(subcategory!=null&&!jdbc.sql("select exists(select 1 from subcategories where id=:id and category_id=:category and active)")
            .param("id",subcategory).param("category",category).query(Boolean.class).single())throw invalid("Select an active subcategory belonging to this category.");
        if(area!=null&&!jdbc.sql("select exists(select 1 from areas where id=:id and active)").param("id",area).query(Boolean.class).single())throw invalid("Select an active area.");
    }
    private List<Policy> policies(){
        return jdbc.sql("""
            select id,code,name,default_priority,safety_risk_uplift,multiple_locations_uplift,facility_outage_uplift,max_priority,policy_version
            from priority_policies where active order by code
            """).query((rs,i)->new Policy(rs.getObject("id",UUID.class),rs.getString("code"),rs.getString("name"),
            Priority.valueOf(rs.getString("default_priority")),rs.getInt("safety_risk_uplift"),rs.getInt("multiple_locations_uplift"),
            rs.getInt("facility_outage_uplift"),Priority.valueOf(rs.getString("max_priority")),rs.getInt("policy_version"))).list();
    }
    @GetMapping("/priority-policies/config")
    public List<Policy> priorityConfig(@AuthenticationPrincipal Jwt jwt){admin(jwt);return policies();}
    @PutMapping("/priority-policies/config/{id}")
    @Transactional
    public List<Policy> editPriority(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@Valid @RequestBody PolicyEdit edit){
        UUID actor=admin(jwt);
        if(edit.maxPriority().ordinal()<edit.defaultPriority().ordinal())throw invalid("Maximum priority must be at least the base priority.");
        int updated=jdbc.sql("""
            update priority_policies set default_priority=:base,safety_risk_uplift=:safety,multiple_locations_uplift=:multiple,
              facility_outage_uplift=:outage,max_priority=:max,policy_version=policy_version+1,updated_at=now()
            where id=:id and active and policy_version=:version
            """).param("base",edit.defaultPriority().name()).param("safety",edit.safetyRiskUplift()).param("multiple",edit.multipleLocationsUplift())
            .param("outage",edit.facilityOutageUplift()).param("max",edit.maxPriority().name()).param("id",id).param("version",edit.version()).update();
        if(updated!=1)throw conflict();
        audit.record("PRIORITY_POLICY_UPDATED",actor,"SUPER_ADMIN","PRIORITY_POLICY",id.toString(),AuditService.SUCCESS,null,
            Map.of("previousVersion",edit.version(),"base",edit.defaultPriority().name(),"maximum",edit.maxPriority().name()));
        return policies();
    }
    private List<Rule> rules(){
        return jdbc.sql("select * from routing_rules order by active desc,category_id,subcategory_id nulls first,area_id nulls first,valid_from desc,rule_order,id")
            .query((rs,i)->new Rule(rs.getObject("id",UUID.class),rs.getObject("category_id",UUID.class),rs.getObject("subcategory_id",UUID.class),
            rs.getObject("area_id",UUID.class),rs.getObject("department_id",UUID.class),rs.getInt("rule_order"),rs.getInt("rule_version"),
            rs.getObject("valid_from",LocalDate.class),rs.getObject("valid_to",LocalDate.class),rs.getBoolean("active"))).list();
    }
    @GetMapping("/routing-rules")
    public List<Rule> list(@AuthenticationPrincipal Jwt jwt){admin(jwt);return rules();}
    @PostMapping("/routing-rules")
    @Transactional
    public List<Rule> create(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody RuleInput rule){
        UUID actor=admin(jwt);
        if(rule.subcategoryId()==null&&rule.areaId()==null)throw invalid("Manage category-wide defaults on the Categories page.");
        // Lock the category so two concurrent overlapping specific rules cannot both be installed.
        jdbc.sql("select id from categories where id=:id for update").param("id",rule.categoryId()).query(UUID.class).optional()
            .orElseThrow(()->invalid("Category not found."));
        checkCategory(rule.categoryId(),rule.subcategoryId(),rule.areaId());
        if(!jdbc.sql("select exists(select 1 from departments where id=:id and active and not is_triage)").param("id",rule.departmentId()).query(Boolean.class).single())
            throw invalid("Select an active service department (Central Triage is the fallback).");
        if(rule.validTo()!=null&&rule.validTo().isBefore(rule.validFrom()))throw invalid("End date must not be before start date.");
        boolean overlaps=jdbc.sql("""
           select exists(select 1 from routing_rules where active and category_id=:category
             and subcategory_id is not distinct from cast(:sub as uuid) and area_id is not distinct from cast(:area as uuid)
             and valid_from<=coalesce(cast(:end as date),'infinity'::date)
             and coalesce(valid_to,'infinity'::date)>=:start)
           """).param("category",rule.categoryId()).param("sub",rule.subcategoryId(),Types.OTHER).param("area",rule.areaId(),Types.OTHER)
           .param("start",rule.validFrom()).param("end",rule.validTo(),Types.DATE).query(Boolean.class).single();
        if(overlaps)throw ApiException.conflict("ROUTING_RULE_OVERLAP","An active rule already covers this scope and date range. Retire it or select a non-overlapping period.");
        UUID id=jdbc.sql("""
           insert into routing_rules(category_id,subcategory_id,area_id,department_id,rule_order,valid_from,valid_to)
           values(:cat,:sub,:area,:dept,:order,:start,:end) returning id
           """).param("cat",rule.categoryId()).param("sub",rule.subcategoryId(),Types.OTHER).param("area",rule.areaId(),Types.OTHER)
           .param("dept",rule.departmentId()).param("order",rule.order()).param("start",rule.validFrom()).param("end",rule.validTo(),Types.DATE).query(UUID.class).single();
        audit.record("ROUTING_RULE_CREATED",actor,"SUPER_ADMIN","ROUTING_RULE",id.toString(),AuditService.SUCCESS,null,Map.of());
        return rules();
    }
    @PostMapping("/routing-rules/{id}/retire")
    @Transactional
    public List<Rule> retire(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@Valid @RequestBody Retire request){
        UUID actor=admin(jwt);
        int changed=jdbc.sql("""
           update routing_rules set active=false,rule_version=rule_version+1,updated_at=now()
           where id=:id and active and rule_version=:version and (subcategory_id is not null or area_id is not null)
           """).param("id",id).param("version",request.version()).update();
        if(changed!=1)throw conflict();
        audit.record("ROUTING_RULE_RETIRED",actor,"SUPER_ADMIN","ROUTING_RULE",id.toString(),AuditService.SUCCESS,null,Map.of("reason",request.reason().trim()));
        return rules();
    }
    @GetMapping("/routing-rules/test")
    public RoutingService.RoutingResult test(@AuthenticationPrincipal Jwt jwt,@RequestParam UUID categoryId,@RequestParam UUID subcategoryId,
                                             @RequestParam(required=false) UUID areaId){
        admin(jwt);checkCategory(categoryId,subcategoryId,areaId);return routing.resolve(categoryId,subcategoryId,areaId);
    }
}
