package com.civicportal.grievance.complaint.workflow;

import static com.civicportal.grievance.complaint.workflow.WorkflowModels.*;
import java.sql.Types;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class CommunicationRepository {
    private final JdbcClient jdbc;
    public CommunicationRepository(JdbcClient jdbc) { this.jdbc=jdbc; }

    public MessagePage messages(UUID id,boolean internal,int page) {
        // Table names are selected by server code, not supplied by the client.
        String table=internal?"complaint_internal_notes":"complaint_messages";
        String kind=internal?"'INTERNAL_NOTE' as kind":"kind";
        List<Message> rows=jdbc.sql("select id,author_role,"+kind+",body,created_at from "+table+
            " where complaint_id=:id order by created_at desc,id limit 51 offset :offset")
            .param("id",id).param("offset",page*50L)
            .query((rs,n)->new Message(rs.getObject("id",UUID.class),rs.getString("author_role"),rs.getString("kind"),
                rs.getString("body"),rs.getObject("created_at",OffsetDateTime.class).toInstant())).list();
        return new MessagePage(List.copyOf(rows.subList(0,Math.min(50,rows.size()))),rows.size()>50);
    }
    public UUID addMessage(UUID id,Actor actor,String kind,String body) {
        return jdbc.sql("insert into complaint_messages(complaint_id,author_id,author_role,kind,body) values (:id,:author,:role,:kind,:body) returning id")
            .param("id",id).param("author",actor.id()).param("role",actor.role().name()).param("kind",kind).param("body",body).query(UUID.class).single();
    }
    public void addNote(UUID id,Actor actor,String body) {
        jdbc.sql("insert into complaint_internal_notes(complaint_id,author_id,author_role,body) values (:id,:author,:role,:body)")
            .param("id",id).param("author",actor.id()).param("role",actor.role().name()).param("body",body).update();
    }
    public Optional<Clarification> clarification(UUID id) {
        return jdbc.sql("""
            select q.id,q.previous_status,q.due_date,m.body,q.requested_at from complaint_clarifications q
            join complaint_messages m on m.id=q.question_id where q.complaint_id=:id and q.completed_at is null
            """).param("id",id).query((rs,n)->new Clarification(rs.getObject("id",UUID.class),Status.valueOf(rs.getString("previous_status")),
                rs.getObject("due_date",LocalDate.class),rs.getString("body"),rs.getObject("requested_at",OffsetDateTime.class).toInstant())).optional();
    }
    public void requestClarification(Locked complaint,UUID message,LocalDate dueDate) {
        jdbc.sql("insert into complaint_clarifications(complaint_id,question_id,previous_status,due_date) values (:id,:message,:status,:due)")
            .param("id",complaint.id()).param("message",message).param("status",complaint.status().name()).param("due",dueDate,Types.DATE).update();
    }
    public void finishClarification(UUID clarification,String kind,UUID message) {
        jdbc.sql("update complaint_clarifications set completed_at=now(),completion_kind=:kind,response_id=:message where id=:id and completed_at is null")
            .param("id",clarification).param("kind",kind).param("message",message).update();
    }
    public void archiveResolution(UUID id) {
        jdbc.sql("""
            insert into complaint_resolution_cycles(complaint_id,cycle_no,summary,action_taken,resolved_at)
            select id,sla_cycle_no,resolution_summary,resolution_action,resolved_at from complaints where id=:id
            """).param("id",id).update();
    }
    public List<ResolutionCycle> resolutions(UUID id) {
        return jdbc.sql("select * from complaint_resolution_cycles where complaint_id=:id order by cycle_no desc")
            .param("id",id).query((rs,n)->new ResolutionCycle(rs.getInt("cycle_no"),rs.getString("summary"),
                rs.getString("action_taken"),rs.getObject("resolved_at",OffsetDateTime.class).toInstant())).list();
    }
    public Optional<Feedback> feedback(UUID id,int cycle) {
        return jdbc.sql("select * from complaint_feedback where complaint_id=:id and cycle_no=:cycle")
            .param("id",id).param("cycle",cycle).query((rs,n)->new Feedback(rs.getInt("cycle_no"),rs.getInt("rating"),
                rs.getString("comment"),rs.getObject("created_at",OffsetDateTime.class).toInstant())).optional();
    }
    public void saveFeedback(UUID id,int cycle,UUID citizen,int rating,String comment) {
        jdbc.sql("insert into complaint_feedback(complaint_id,cycle_no,citizen_id,rating,comment) values (:id,:cycle,:citizen,:rating,:comment)")
            .param("id",id).param("cycle",cycle).param("citizen",citizen).param("rating",rating).param("comment",comment,Types.VARCHAR).update();
    }
}
