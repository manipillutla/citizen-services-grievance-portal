package com.civicportal.grievance.notification;

import java.time.*;
import java.util.*;
import com.civicportal.grievance.audit.AuditService;
import com.civicportal.grievance.complaint.workflow.WorkflowRepository;
import static com.civicportal.grievance.complaint.workflow.WorkflowModels.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

@Service
public class ClosureService {
    public record Settings(boolean enabled,int reminderDays,int closureDays,long version){}
    public record Schedule(Instant reminderAt,Instant closeAt,Instant remindedAt,boolean enabled){}
    private final JdbcClient jdbc;
    private final WorkflowRepository workflow;
    private final NotificationService notifications;
    private final AuditService audit;
    public ClosureService(JdbcClient jdbc,WorkflowRepository workflow,NotificationService notifications,AuditService audit){
        this.jdbc=jdbc;this.workflow=workflow;this.notifications=notifications;this.audit=audit;
    }
    public Settings settings(){return jdbc.sql("select * from closure_settings where singleton").query((r,n)->new Settings(r.getBoolean("enabled"),r.getInt("reminder_days"),r.getInt("closure_days"),r.getLong("version"))).single();}
    @Transactional(propagation=Propagation.MANDATORY)
    public void schedule(UUID complaint){
        Settings s=settings();
        if(!s.enabled())return;
        jdbc.sql("""
            insert into complaint_closure_schedule(complaint_id,cycle_no,reminder_at,close_at)
            select id,sla_cycle_no,resolved_at+make_interval(days=>:reminder),resolved_at+make_interval(days=>:closure)
            from complaints where id=:id and status='RESOLVED'
            on conflict do nothing
            """).param("reminder",s.reminderDays()).param("closure",s.closureDays()).param("id",complaint).update();
    }
    @Transactional(propagation=Propagation.MANDATORY)
    public void cancel(UUID complaint){jdbc.sql("update complaint_closure_schedule set completed_at=now() where complaint_id=:id and completed_at is null").param("id",complaint).update();}
    public Schedule current(UUID complaint){
        return jdbc.sql("""
            select q.reminder_at,greatest(q.close_at,coalesce(q.reminded_at+interval '2 days',q.close_at)) as close_at,q.reminded_at,s.enabled
            from complaint_closure_schedule q join complaints c on c.id=q.complaint_id and c.sla_cycle_no=q.cycle_no cross join closure_settings s
            where c.id=:id and c.status='RESOLVED' and q.completed_at is null
            """).param("id",complaint).query((r,n)->new Schedule(r.getObject("reminder_at",OffsetDateTime.class).toInstant(),
                r.getObject("close_at",OffsetDateTime.class).toInstant(),r.getObject("reminded_at",OffsetDateTime.class)==null?null:r.getObject("reminded_at",OffsetDateTime.class).toInstant(),r.getBoolean("enabled"))).optional().orElse(null);
    }
    public List<UUID> pending(){return jdbc.sql("""
        select q.complaint_id from complaint_closure_schedule q join complaints c on c.id=q.complaint_id and c.sla_cycle_no=q.cycle_no
        join users u on u.id=c.citizen_id cross join closure_settings s
        where s.enabled and u.account_status='ACTIVE' and c.status='RESOLVED' and q.completed_at is null
        and ((q.reminded_at is null and q.reminder_at<=now()) or
        (q.reminded_at is not null and greatest(q.close_at,q.reminded_at+interval '2 days')<=now()))
        order by q.reminder_at limit 100
        """).query(UUID.class).list();}
    @Transactional
    public void process(UUID id){
        // Lock complaint first, matching manual closure/reopening.
        var row=jdbc.sql("""
            select c.id,c.assigned_department_id,c.current_assignee_id,c.version,c.sla_cycle_no
            from complaints c join users u on u.id=c.citizen_id where c.id=:id and c.status='RESOLVED' and u.account_status='ACTIVE' for update of c
            """).param("id",id).query((r,n)->new Locked(r.getObject("id",UUID.class),r.getObject("assigned_department_id",UUID.class),
                r.getObject("current_assignee_id",UUID.class),Status.RESOLVED,r.getLong("version"))).optional().orElse(null);
        if(row==null)return;
        // Lock switch so an admin's disable cannot race with a scheduled write.
        if(!jdbc.sql("select enabled from closure_settings where singleton for share").query(Boolean.class).single())return;
        int reminder=jdbc.sql("""
          update complaint_closure_schedule q set reminded_at=now()
          from complaints c where q.complaint_id=:id and c.id=q.complaint_id and c.sla_cycle_no=q.cycle_no and q.completed_at is null
          and q.reminded_at is null and q.reminder_at<=now()
          """).param("id",id).update();
        if(reminder>0){
            notifications.recordClosureReminder(id,current(id).closeAt());
            audit.record("AUTO_CLOSE_REMINDER",null,"SYSTEM","COMPLAINT",id.toString(),AuditService.SUCCESS,null,Map.of());return;
        }
        int close=jdbc.sql("""
          update complaint_closure_schedule q set completed_at=now()
          from complaints c where q.complaint_id=:id and c.id=q.complaint_id and c.sla_cycle_no=q.cycle_no and q.completed_at is null
          and q.reminded_at is not null and greatest(q.close_at,q.reminded_at+interval '2 days')<=now()
          """).param("id",id).update();
        if(close==0)return;
        workflow.close(id,"SYSTEM_AUTO_CLOSED");
        workflow.history(row,Status.CLOSED,"SYSTEM_AUTO_CLOSED","Automatically closed after the resolution review period. You may still reopen if eligible.",null);
        notifications.record(id,NotificationService.Event.AUTO_CLOSED,null);
        audit.record("COMPLAINT_AUTO_CLOSED",null,"SYSTEM","COMPLAINT",id.toString(),AuditService.SUCCESS,null,Map.of());
    }
}
