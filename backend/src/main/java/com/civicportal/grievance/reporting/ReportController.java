package com.civicportal.grievance.reporting;

import java.time.*;
import java.util.*;
import com.civicportal.grievance.common.web.ApiException;
import com.civicportal.grievance.complaint.workflow.WorkflowRepository;
import static com.civicportal.grievance.complaint.workflow.WorkflowModels.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class ReportController {
    public record Group(String name,long total,long active,long resolved,long rejected){}
    public record Team(UUID id,String email,long active,long waiting,long resolved){}
    public record Outcomes(long tracked,long legacy,long responseMet,long responseBreached,long resolutionMet,long resolutionBreached,long escalated,long feedbackCount,Double averageRating){}
    public record Report(LocalDate from,LocalDate to,List<Group> departments,List<Group> categories,List<Team> team,Outcomes outcomes){}
    public record History(UUID id,String reference,String category,Instant assignedAt,Instant endedAt,boolean current){}
    public record HistoryPage(List<History> items,int page,boolean hasNext){}
    private final JdbcClient jdbc;private final WorkflowRepository workflow;
    public ReportController(JdbcClient jdbc,WorkflowRepository workflow){this.jdbc=jdbc;this.workflow=workflow;}
    private Actor actor(Jwt jwt,Role role){
        Actor a=new Actor(UUID.fromString(jwt.getSubject()),role);
        if(!workflow.hasActiveRole(a))throw ApiException.forbidden("ACCESS_DENIED","An active role is required.");
        return a;
    }
    private UUID department(Actor a){return workflow.activeDepartment(a).orElseThrow(()->ApiException.forbidden("NO_ACTIVE_DEPARTMENT","An active department is required."));}
    private static ApiException invalid(String detail){return new ApiException(400,"INVALID_REPORT_FILTER","Invalid report filter",detail,null);}
    private static OffsetDateTime time(LocalDate date){return date.atStartOfDay(ZoneId.of("Asia/Kolkata")).toOffsetDateTime();}
    private List<Group> groups(String join,String name,Map<String,Object> params,String where){
        return jdbc.sql("""
           select %s as name,count(*) total,
           count(*) filter(where c.status not in ('RESOLVED','CLOSED','REJECTED')) active,
           count(*) filter(where c.status in ('RESOLVED','CLOSED')) resolved,
           count(*) filter(where c.status='REJECTED') rejected
           from complaints c %s where %s group by %s order by total desc,name
           """.formatted(name,join,where,name)).params(params)
            .query((rs,n)->new Group(rs.getString("name"),rs.getLong("total"),rs.getLong("active"),rs.getLong("resolved"),rs.getLong("rejected"))).list();
    }
    @GetMapping("/reports/summary")
    @PreAuthorize("hasAnyRole('MANAGER','SUPER_ADMIN')")
    @Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ)
    public Report summary(@AuthenticationPrincipal Jwt jwt,@RequestParam Role view,@RequestParam LocalDate from,@RequestParam LocalDate to){
        if(view!=Role.MANAGER&&view!=Role.SUPER_ADMIN)throw ApiException.forbidden("ACCESS_DENIED","Reports are for managers and administrators.");
        if(!jwt.getClaimAsStringList("roles").contains(view.name()))throw ApiException.forbidden("ACCESS_DENIED","Role not available.");
        Actor a=actor(jwt,view);
        if(from.getYear()<2000||to.getYear()>2100||to.isBefore(from)||java.time.temporal.ChronoUnit.DAYS.between(from,to)>366)throw invalid("Choose a date range of at most 367 calendar days.");
        Map<String,Object> params=new HashMap<>();params.put("from",time(from));params.put("to",time(to.plusDays(1)));
        String where="c.submitted_at>=:from and c.submitted_at<:to";
        UUID dept=view==Role.MANAGER?department(a):null;
        if(dept!=null){where+=" and c.assigned_department_id=:department";params.put("department",dept);}
        List<Group> departments=groups("join departments d on d.id=c.assigned_department_id","d.name",params,where);
        List<Group> categories=groups("join categories cat on cat.id=c.category_id","cat.name",params,where);
        List<Team> team=dept==null?List.of():jdbc.sql("""
            select u.id,u.email,
            count(c.id) filter(where c.status in ('ASSIGNED','IN_PROGRESS','WAITING_FOR_CITIZEN')) active,
            count(c.id) filter(where c.status='WAITING_FOR_CITIZEN') waiting,
            count(c.id) filter(where c.status in ('RESOLVED','CLOSED')) resolved
            from users u join department_memberships m on m.user_id=u.id and m.active
            join user_role_assignments a on a.user_id=u.id and a.department_id=m.department_id
            join roles r on r.id=a.role_id and r.code='OFFICER'
            left join complaints c on c.current_assignee_id=u.id and c.assigned_department_id=m.department_id
            where u.account_status='ACTIVE' and m.department_id=:dept group by u.id,u.email order by active desc,u.email
            """).param("dept",dept).query((rs,n)->new Team(rs.getObject("id",UUID.class),rs.getString("email"),rs.getLong("active"),rs.getLong("waiting"),rs.getLong("resolved"))).list();
        long[] sla=jdbc.sql("""
           select count(s.complaint_id) tracked,count(*) filter(where s.legacy_baseline) legacy,
           count(*) filter(where s.first_response_at is not null and s.first_response_at<s.response_due_at) response_met,
           count(*) filter(where s.response_due_at is not null and coalesce(s.first_response_at,s.stopped_at,now())>=s.response_due_at) response_breached,
           count(*) filter(where s.stop_status='RESOLVED' and s.resolution_due_at is not null and s.stopped_at<s.resolution_due_at) resolution_met,
           count(*) filter(where s.resolution_due_at is not null and coalesce(s.stopped_at,now())>=s.resolution_due_at) resolution_breached
           from complaints c join sla_cycles s on s.complaint_id=c.id where
           """+where).params(params).query((rs,n)->new long[]{rs.getLong("tracked"),rs.getLong("legacy"),rs.getLong("response_met"),
                rs.getLong("response_breached"),rs.getLong("resolution_met"),rs.getLong("resolution_breached")}).single();
        long escalated=jdbc.sql("select count(*) from complaints c where "+where+" and c.escalation_level>0").params(params).query(Long.class).single();
        record Rating(long count,Double mean){}
        Rating rating=jdbc.sql("select count(f.rating) rating_count,avg(f.rating)::double precision mean from complaints c join complaint_feedback f on f.complaint_id=c.id where "+where)
            .params(params).query((rs,n)->new Rating(rs.getLong("rating_count"),rs.getObject("mean",Double.class))).single();
        return new Report(from,to,departments,categories,team,new Outcomes(sla[0],sla[1],sla[2],sla[3],sla[4],sla[5],escalated,rating.count(),rating.mean()));
    }
    @GetMapping("/work-queue/history")
    @PreAuthorize("hasRole('OFFICER')")
    @Transactional(readOnly=true)
    public HistoryPage history(@AuthenticationPrincipal Jwt jwt,@RequestParam(defaultValue="0") int page){
        Actor a=actor(jwt,Role.OFFICER);UUID dept=department(a);
        if(page<0||page>10000)throw invalid("Invalid page.");
        List<History> rows=jdbc.sql("""
           select c.id,c.reference_number,cat.name as category,h.assigned_at,h.ended_at,
            (h.ended_at is null and c.current_assignee_id=:officer and c.assigned_department_id=:department) as current
           from complaint_assignments h join complaints c on c.id=h.complaint_id join categories cat on cat.id=c.category_id
           where h.officer_id=:officer order by h.assigned_at desc,h.id limit 21 offset :offset
           """).param("officer",a.id()).param("department",dept).param("offset",page*20L)
            .query((rs,n)->new History(rs.getObject("id",UUID.class),rs.getString("reference_number"),rs.getString("category"),
               rs.getObject("assigned_at",OffsetDateTime.class).toInstant(),Optional.ofNullable(rs.getObject("ended_at",OffsetDateTime.class)).map(OffsetDateTime::toInstant).orElse(null),rs.getBoolean("current"))).list();
        return new HistoryPage(List.copyOf(rows.subList(0,Math.min(20,rows.size()))),page,rows.size()>20);
    }
}
