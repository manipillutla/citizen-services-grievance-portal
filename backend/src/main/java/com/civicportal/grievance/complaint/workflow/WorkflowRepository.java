package com.civicportal.grievance.complaint.workflow;

import static com.civicportal.grievance.complaint.workflow.WorkflowModels.*;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class WorkflowRepository {
    private final JdbcClient jdbc;
    public WorkflowRepository(JdbcClient jdbc) { this.jdbc = jdbc; }

    private static final String SELECT = """
        select c.id, c.reference_number, c.title, c.status, c.priority, c.category_id,
               cat.name as category_name, d.name as department_name, c.submitted_at, c.updated_at,
               c.assigned_department_id,c.current_assignee_id, u.email as assignee_email, a.assigned_at, c.version,
               c.description, c.service_location, sub.name as subcategory_name,
               c.priority_reason, c.resolution_summary, c.resolution_action, c.resolved_at, c.sla_cycle_no, c.citizen_reopen_count, c.closed_at
        from complaints c
        join categories cat on cat.id=c.category_id
        join subcategories sub on sub.id=c.subcategory_id
        join departments d on d.id=c.assigned_department_id
        left join users u on u.id=c.current_assignee_id
        left join complaint_assignments a on a.complaint_id=c.id and a.ended_at is null
        """;

    public boolean hasActiveRole(Actor actor) {
        return jdbc.sql("""
            select exists(select 1 from users u join user_role_assignments ura on ura.user_id=u.id
                join roles r on r.id=ura.role_id
                where u.id=:id and u.account_status='ACTIVE' and r.code=:role)
            """).param("id", actor.id()).param("role", actor.role().name()).query(Boolean.class).single();
    }
    public Optional<UUID> activeDepartment(Actor actor) {
        return jdbc.sql("""
            select m.department_id from department_memberships m
            join departments d on d.id=m.department_id
            join users u on u.id=m.user_id
            join user_role_assignments ura on ura.user_id=u.id and ura.department_id=m.department_id
            join roles r on r.id=ura.role_id
            where m.user_id=:id and m.active and d.active and u.account_status='ACTIVE' and r.code=:role
            """).param("id",actor.id()).param("role",actor.role().name()).query(UUID.class).optional();
    }

    // Every complaint selection uses a server-derived scope. Never accept an officer or citizen id from clients.
    private static String predicate(Scope scope, Map<String,Object> params) {
        return switch(scope.actor().role()) {
            case CITIZEN -> { params.put("actor",scope.actor().id()); yield "c.citizen_id=:actor"; }
            case OFFICER -> {
                params.put("actor",scope.actor().id()); params.put("department",scope.departmentId());
                yield "c.current_assignee_id=:actor and c.assigned_department_id=:department";
            }
            case MANAGER -> { params.put("department",scope.departmentId()); yield "c.assigned_department_id=:department"; }
            case SUPER_ADMIN -> "1=1";
        };
    }

    private static Instant instant(ResultSet rs, String name) throws SQLException {
        OffsetDateTime value=rs.getObject(name, OffsetDateTime.class);
        return value==null?null:value.toInstant();
    }

    private static QueueItem item(ResultSet rs, boolean staff) throws SQLException {
        return new QueueItem(rs.getObject("id",UUID.class),rs.getString("reference_number"),rs.getString("title"),
            rs.getString("status"),rs.getString("priority"),rs.getObject("category_id",UUID.class),
            rs.getString("category_name"),rs.getString("department_name"),instant(rs,"submitted_at"),instant(rs,"updated_at"),
            staff?rs.getObject("current_assignee_id",UUID.class):null,staff?rs.getString("assignee_email"):null,
            staff?instant(rs,"assigned_at"):null,rs.getLong("version"),staff?rs.getObject("assigned_department_id",UUID.class):null);
    }

    public QueuePage queue(Scope scope, Filter filter) {
        Map<String,Object> params = new LinkedHashMap<>();
        List<String> where = new ArrayList<>();
        where.add(predicate(scope,params));
        if (filter.q()!=null && !filter.q().isBlank()) {
            where.add("(strpos(lower(c.reference_number),lower(:q))>0 or strpos(lower(c.title),lower(:q))>0)");
            params.put("q",filter.q().trim());
        }
        if(filter.status()!=null) { where.add("c.status=:status"); params.put("status",filter.status().name()); }
        if(filter.priority()!=null) { where.add("c.priority=:priority"); params.put("priority",filter.priority()); }
        if(filter.categoryId()!=null) { where.add("c.category_id=:category"); params.put("category",filter.categoryId()); }
        if(Boolean.TRUE.equals(filter.unassigned())) where.add("c.current_assignee_id is null");
        else if(Boolean.FALSE.equals(filter.unassigned())) where.add("c.current_assignee_id is not null");
        String ordering = scope.actor().role()==Role.CITIZEN ? "c.submitted_at desc" :
            "case c.priority when 'URGENT' then 0 when 'HIGH' then 1 when 'NORMAL' then 2 else 3 end, c.submitted_at asc";
        params.put("limit",filter.size()+1); params.put("offset",(long)filter.page()*filter.size());
        List<QueueItem> rows=jdbc.sql(SELECT+" where "+String.join(" and ",where)+" order by "+ordering+", c.id limit :limit offset :offset")
            .params(params).query((rs,n)->item(rs,scope.actor().role()!=Role.CITIZEN)).list();
        boolean next=rows.size()>filter.size();
        return new QueuePage(List.copyOf(rows.subList(0,Math.min(rows.size(),filter.size()))),filter.page(),filter.size(),next);
    }

    public Optional<Detail> detail(Scope scope, UUID id, String reference) {
        Map<String,Object> params=new LinkedHashMap<>();
        String predicate=predicate(scope,params);
        if(id!=null) { predicate+=" and c.id=:id"; params.put("id",id); }
        else { predicate+=" and c.reference_number=:reference"; params.put("reference",reference); }
        return jdbc.sql(SELECT+" where "+predicate).params(params).query((rs,n)->new Detail(
            item(rs,scope.actor().role()!=Role.CITIZEN),rs.getString("description"),rs.getString("service_location"),
            rs.getString("subcategory_name"),rs.getString("priority_reason"),rs.getString("resolution_summary"),
            rs.getString("resolution_action"),instant(rs,"resolved_at"),rs.getInt("sla_cycle_no"),rs.getInt("citizen_reopen_count"),instant(rs,"closed_at"))).optional();
    }

    public List<HistoryItem> history(Scope scope, UUID id) {
        Map<String,Object> params=new LinkedHashMap<>();
        String predicate=predicate(scope,params); params.put("id",id);
        return jdbc.sql("""
            select h.from_status,h.to_status,h.public_note,h.created_at
            from complaint_status_history h join complaints c on c.id=h.complaint_id
            where c.id=:id and
            """+predicate+" order by h.created_at, case when h.from_status is null then 0 else 1 end, h.id")
            .params(params).query((rs,n)->new HistoryItem(rs.getString("from_status"),rs.getString("to_status"),
                rs.getString("public_note"),instant(rs,"created_at"))).list();
    }

    public Optional<Locked> lock(Scope scope, UUID id) {
        Map<String,Object> params=new LinkedHashMap<>();
        String predicate=predicate(scope,params); params.put("id",id);
        return jdbc.sql("select c.id,c.assigned_department_id,c.current_assignee_id,c.status,c.version from complaints c where c.id=:id and "
            +predicate+" for update of c").params(params).query((rs,n)->new Locked(rs.getObject("id",UUID.class),
                rs.getObject("assigned_department_id",UUID.class),rs.getObject("current_assignee_id",UUID.class),
                Status.valueOf(rs.getString("status")),rs.getLong("version"))).optional();
    }

    private static final String OFFICERS = """
        select u.id,u.email from users u
        join department_memberships m on m.user_id=u.id
        join departments d on d.id=m.department_id
        join user_role_assignments ura on ura.user_id=u.id and ura.department_id=m.department_id
        join roles r on r.id=ura.role_id
        where m.department_id=:department and m.active and d.active and u.account_status='ACTIVE' and r.code='OFFICER'
        """;
    public List<Officer> officers(UUID department) {
        return jdbc.sql(OFFICERS+" order by u.email").param("department",department)
            .query((rs,n)->new Officer(rs.getObject("id",UUID.class),rs.getString("email"))).list();
    }
    public boolean eligibleOfficer(UUID department, UUID officer) {
        return jdbc.sql(OFFICERS+" and u.id=:officer for share of u,m,ura,d")
            .param("department",department).param("officer",officer)
            .query((rs,n)->rs.getObject("id",UUID.class)).optional().isPresent();
    }

    public void assign(Locked complaint, UUID officer, UUID actor, String reason) {
        jdbc.sql("update complaint_assignments set ended_at=now() where complaint_id=:id and ended_at is null")
            .param("id",complaint.id()).update();
        jdbc.sql("insert into complaint_assignments(complaint_id,officer_id,assigned_by,reason) values (:id,:officer,:actor,:reason)")
            .param("id",complaint.id()).param("officer",officer).param("actor",actor).param("reason",reason,Types.VARCHAR).update();
        jdbc.sql("update complaints set current_assignee_id=:officer,status='ASSIGNED',updated_at=now(),version=version+1 where id=:id")
            .param("officer",officer).param("id",complaint.id()).update();
    }

    public boolean activeDepartment(UUID id) {
        return jdbc.sql("select id from departments where id=:id and active for share")
            .param("id",id).query(UUID.class).optional().isPresent();
    }
    public void reroute(Locked c,UUID department,UUID actor,String reason){
        jdbc.sql("insert into complaint_reroutes(complaint_id,previous_department_id,new_department_id,actor_id,reason) values(:id,:old,:new,:actor,:reason)")
            .param("id",c.id()).param("old",c.departmentId()).param("new",department).param("actor",actor).param("reason",reason).update();
        jdbc.sql("update complaint_assignments set ended_at=now() where complaint_id=:id and ended_at is null").param("id",c.id()).update();
        jdbc.sql("update complaints set assigned_department_id=:department,current_assignee_id=null,status='UNDER_REVIEW',updated_at=now(),version=version+1 where id=:id")
            .param("department",department).param("id",c.id()).update();
    }

    public void changeStatus(UUID id, Status status) {
        jdbc.sql("update complaints set status=cast(:status as varchar),updated_at=now(),version=version+1, closed_at=case when cast(:status as varchar)='CLOSED' then now() else closed_at end, closed_reason=case when cast(:status as varchar)='CLOSED' then 'CITIZEN_CONFIRMED' else closed_reason end where id=:id")
            .param("status",status.name()).param("id",id).update();
    }
    public void bumpVersion(UUID id) {
        jdbc.sql("update complaints set version=version+1,updated_at=now() where id=:id").param("id",id).update();
    }
    public void close(UUID id,String reason) {
        jdbc.sql("update complaints set status='CLOSED',closed_at=now(),closed_reason=:reason,updated_at=now(),version=version+1 where id=:id")
            .param("id",id).param("reason",reason).update();
    }
    public void reopen(UUID id,boolean citizen) {
        jdbc.sql("update complaint_assignments set ended_at=now() where complaint_id=:id and ended_at is null").param("id",id).update();
        jdbc.sql("""
            update complaints set status='REOPENED',current_assignee_id=null,resolved_at=null,closed_at=null,
            resolution_summary=null,resolution_action=null,closed_reason=null,escalation_level=0,
            sla_cycle_no=sla_cycle_no+1,reopen_count=reopen_count+1,citizen_reopen_count=citizen_reopen_count+:increment,
            updated_at=now(),version=version+1 where id=:id
            """).param("id",id).param("increment",citizen?1:0).update();
    }
    public Dashboard dashboard(Scope scope) {
        Map<String,Object> params=new LinkedHashMap<>();
        String condition=predicate(scope,params);
        Map<String,Long> counts=new LinkedHashMap<>();
        for(Status status:Status.values()) counts.put(status.name(),0L);
        jdbc.sql("select c.status,count(*) as total from complaints c where "+condition+" group by c.status").params(params)
            .query((rs,n)->Map.entry(rs.getString("status"),rs.getLong("total"))).list().forEach(e->counts.put(e.getKey(),e.getValue()));
        List<QueueItem> recent=scope.actor().role()==Role.SUPER_ADMIN?List.of():jdbc.sql(SELECT+" where "+condition+" order by c.updated_at desc,c.id limit 5")
            .params(params).query((rs,n)->item(rs,scope.actor().role()!=Role.CITIZEN)).list();
        List<Workload> workload=scope.actor().role()==Role.MANAGER?jdbc.sql("""
            select u.email,count(*) as total from complaints c join users u on u.id=c.current_assignee_id where
            """+condition+" and c.status in ('ASSIGNED','IN_PROGRESS','WAITING_FOR_CITIZEN') group by u.email order by total desc,u.email limit 50")
            .params(params).query((rs,n)->new Workload(rs.getString("email"),rs.getLong("total"))).list():List.of();
        long unassigned=scope.actor().role()==Role.MANAGER||scope.actor().role()==Role.SUPER_ADMIN?
            jdbc.sql("select count(*) from complaints c where "+condition+" and c.current_assignee_id is null and c.status in ('UNDER_REVIEW','REOPENED','WAITING_FOR_CITIZEN')")
                .params(params).query(Long.class).single():0;
        Long accounts=null;
        Map<String,Long> byDepartment=new LinkedHashMap<>(),byCategory=new LinkedHashMap<>();
        if(scope.actor().role()==Role.SUPER_ADMIN) {
            accounts=jdbc.sql("select count(*) from users where account_status='ACTIVE'").query(Long.class).single();
            jdbc.sql("select d.name,count(c.id) as total from departments d left join complaints c on c.assigned_department_id=d.id group by d.id,d.name order by total desc,d.name limit 50")
                .query((rs,n)->Map.entry(rs.getString("name"),rs.getLong("total"))).list().forEach(e->byDepartment.put(e.getKey(),e.getValue()));
            jdbc.sql("select cat.name,count(c.id) as total from categories cat left join complaints c on c.category_id=cat.id group by cat.id,cat.name order by total desc,cat.name limit 50")
                .query((rs,n)->Map.entry(rs.getString("name"),rs.getLong("total"))).list().forEach(e->byCategory.put(e.getKey(),e.getValue()));
        }
        return new Dashboard(counts,recent,workload,unassigned,accounts,byDepartment,byCategory);
    }
    public void resolve(UUID id,String summary,String action) {
        jdbc.sql("""
            update complaints set status='RESOLVED',resolution_summary=:summary,resolution_action=:action,
                resolved_at=now(),updated_at=now(),version=version+1 where id=:id
            """).param("summary",summary).param("action",action).param("id",id).update();
    }
    public void history(Locked complaint, Status next, String reason, String note, UUID actor) {
        jdbc.sql("""
            insert into complaint_status_history(complaint_id,from_status,to_status,reason_code,public_note,actor_user_id)
            values (:id,:from,:to,:reason,:note,:actor)
            """).param("id",complaint.id()).param("from",complaint.status().name()).param("to",next.name())
            .param("reason",reason).param("note",note,Types.VARCHAR).param("actor",actor).update();
    }
}
