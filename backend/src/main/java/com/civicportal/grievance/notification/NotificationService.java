package com.civicportal.grievance.notification;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import com.civicportal.grievance.common.web.ApiException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

@Service
public class NotificationService {
    public enum Event {
        COMPLAINT_SUBMITTED("Complaint submitted"), STATUS_CHANGED_PUBLIC("Complaint status changed"),
        CLARIFICATION_REQUESTED("Clarification requested"), CLARIFICATION_RECEIVED("Clarification received"),
        ASSIGNED("Complaint assigned"), REASSIGNED("Complaint reassigned"),
        DEPARTMENT_REROUTED("Complaint transferred to another department"), ROUTED_TO_TRIAGE("Complaint routed to central triage"), RESOLVED("Complaint resolved"),
        REOPENED("Complaint reopened"), PUBLIC_UPDATE("New complaint update"), CITIZEN_MESSAGE("New citizen message"),
        SLA_WARNING("SLA warning"), SLA_BREACHED("SLA breached"), SLA_ESCALATED_L1("SLA escalated"), SLA_ESCALATED_L2("SLA escalated"), AUTO_CLOSE_REMINDER("Review your resolution before automatic closure"), AUTO_CLOSED("Complaint automatically closed");
        final String label;
        Event(String label) { this.label=label; }
    }

    private final JdbcClient jdbc;
    public NotificationService(JdbcClient jdbc) { this.jdbc=jdbc; }

    // Recipients and preview are derived from persisted context, never from a client request.
    @Transactional(propagation=Propagation.MANDATORY)
    public void record(UUID complaint,Event event,UUID previousAssignee) {
        String suffix=null;
        if(event==Event.STATUS_CHANGED_PUBLIC) suffix=jdbc.sql("select status from complaints where id=:id").param("id",complaint).query(String.class).single().replace('_',' ');
        else if(event==Event.ASSIGNED||event==Event.REASSIGNED) suffix=jdbc.sql("select priority from complaints where id=:id").param("id",complaint).query(String.class).single();
        write(complaint,event,previousAssignee,suffix);
    }
    @Transactional(propagation=Propagation.MANDATORY)
    public void recordSla(UUID complaint,Event event,String suffix) {
        if(!List.of(Event.SLA_WARNING,Event.SLA_BREACHED,Event.SLA_ESCALATED_L1,Event.SLA_ESCALATED_L2).contains(event))
            throw new IllegalArgumentException("Not an SLA event");
        write(complaint,event,null,suffix);
    }
    @Transactional(propagation=Propagation.MANDATORY)
    public void recordClosureReminder(UUID complaint,Instant closeAt){
        write(complaint,Event.AUTO_CLOSE_REMINDER,null,"Review by "+closeAt.atZone(java.time.ZoneId.of("Asia/Kolkata")).toLocalDate());
    }
    @Transactional(readOnly=true)
    public long unreadCount(UUID recipient){
        active(recipient);
        return jdbc.sql("select count(*) from notifications where recipient_id=:recipient and read_at is null").param("recipient",recipient).query(Long.class).single();
    }
    private void write(UUID complaint,Event event,UUID previousAssignee,String suffix) {
        String citizen="select c.citizen_id from complaints c where c.id=:id";
        String assignee="select c.current_assignee_id from complaints c where c.id=:id";
        String managers="""
            select m.user_id from complaints c join department_memberships m on m.department_id=c.assigned_department_id
            join user_role_assignments ura on ura.user_id=m.user_id and ura.department_id=m.department_id
            join roles r on r.id=ura.role_id where c.id=:id and m.active and r.code='MANAGER'
            """;
        String supers="select ura.user_id from user_role_assignments ura join roles r on r.id=ura.role_id where r.code='SUPER_ADMIN'";
        String recipients=switch(event) {
            case COMPLAINT_SUBMITTED -> citizen+" union "+managers;
            case ROUTED_TO_TRIAGE -> managers+" union "+supers;
            case ASSIGNED,REASSIGNED -> assignee;
            case CLARIFICATION_RECEIVED,CITIZEN_MESSAGE -> assignee+" union "+managers+" and c.current_assignee_id is null";
            case SLA_WARNING -> assignee+" union "+managers;
            case SLA_BREACHED,SLA_ESCALATED_L1 -> managers;
            case SLA_ESCALATED_L2 -> supers;
            case DEPARTMENT_REROUTED -> citizen+" union "+managers+(previousAssignee!=null?" union select cast(:previous as uuid)":"");
            case REOPENED -> managers+(previousAssignee!=null?" union select cast(:previous as uuid)":"");
            default -> citizen;
        };
        String label=jdbc.sql("select label from notification_templates where event_type=:event").param("event",event.name()).query(String.class).optional().orElse(event.label);
        String sql="""
            insert into notifications(recipient_id,complaint_id,event_type,preview)
            select distinct u.id,c.id,:event,left(:label || ' — ' || c.reference_number || :suffix,180)
            from complaints c join users u on u.id in (
            """+recipients+") where c.id=:id and u.account_status='ACTIVE'";
        var statement=jdbc.sql(sql).param("id",complaint).param("event",event.name()).param("label",label).param("suffix",suffix==null?"":" · "+suffix);
        if((event==Event.REOPENED||event==Event.DEPARTMENT_REROUTED)&&previousAssignee!=null) statement.param("previous",previousAssignee);
        statement.update();
    }

    public record Item(UUID id,UUID complaintId,String eventType,String preview,Instant createdAt,Instant readAt) {}
    public record Inbox(List<Item> items,long unreadCount,int page,boolean hasNext) {}
    private void active(UUID actor) {
        if(!jdbc.sql("select exists(select 1 from users where id=:id and account_status='ACTIVE')")
                .param("id",actor).query(Boolean.class).single())
            throw ApiException.forbidden("ACCESS_DENIED","Your account is not active.");
    }
    @Transactional(readOnly=true)
    public Inbox inbox(UUID recipient,boolean unread,int page,int size) {
        active(recipient);
        if(page<0||page>10000||size<1||size>100) throw new ApiException(400,"INVALID_REQUEST","Invalid request","Invalid page or size.",null);
        List<Item> rows=jdbc.sql("select * from notifications where recipient_id=:recipient"+(unread?" and read_at is null":"")
            +" order by created_at desc,id limit :limit offset :offset")
            .param("recipient",recipient).param("limit",size+1).param("offset",(long)page*size)
            .query((rs,n)->new Item(rs.getObject("id",UUID.class),rs.getObject("complaint_id",UUID.class),
                rs.getString("event_type"),rs.getString("preview"),rs.getObject("created_at",OffsetDateTime.class).toInstant(),
                rs.getObject("read_at",OffsetDateTime.class)==null?null:rs.getObject("read_at",OffsetDateTime.class).toInstant())).list();
        long count=jdbc.sql("select count(*) from notifications where recipient_id=:recipient and read_at is null")
            .param("recipient",recipient).query(Long.class).single();
        return new Inbox(List.copyOf(rows.subList(0,Math.min(size,rows.size()))),count,page,rows.size()>size);
    }
    @Transactional
    public void read(UUID recipient,UUID id) {
        active(recipient);
        int updated=jdbc.sql("update notifications set read_at=coalesce(read_at,now()) where id=:id and recipient_id=:recipient")
            .param("id",id).param("recipient",recipient).update();
        if(updated==0) throw new ApiException(404,"NOTIFICATION_NOT_FOUND","Notification not found","Notification is unavailable.",null);
    }
    @Transactional
    public void readAll(UUID recipient) {
        active(recipient);
        jdbc.sql("update notifications set read_at=now() where recipient_id=:recipient and read_at is null")
            .param("recipient",recipient).update();
    }
}
