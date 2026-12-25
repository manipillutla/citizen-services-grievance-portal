package com.civicportal.grievance.sla;

import static com.civicportal.grievance.sla.SlaModels.*;
import java.sql.*;
import java.time.*;
import java.util.*;
import com.civicportal.grievance.common.web.ApiException;
import com.civicportal.grievance.complaint.workflow.WorkflowModels.Scope;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class SlaRepository {
    private final JdbcClient jdbc;
    private final ObjectMapper json;
    public SlaRepository(JdbcClient jdbc,ObjectMapper json){this.jdbc=jdbc;this.json=json;}
    static OffsetDateTime time(Instant value){return value==null?null:value.atOffset(ZoneOffset.UTC);}
    static Instant instant(ResultSet rs,String name)throws SQLException{
        OffsetDateTime t=rs.getObject(name,OffsetDateTime.class);return t==null?null:t.toInstant();
    }
    private String encode(Policy policy){try{return json.writeValueAsString(policy);}catch(JsonProcessingException e){throw new IllegalStateException(e);}}
    private Policy decode(String policy){try{return json.readValue(policy,Policy.class);}catch(JsonProcessingException e){throw new IllegalStateException(e);}}
    private static Set<Integer> days(ResultSet rs)throws SQLException{
        Set<Integer> values=new LinkedHashSet<>();
        for(Object n:(Object[])rs.getArray("working_days").getArray()) values.add(((Number)n).intValue());
        return values;
    }
    private record RawPolicy(UUID id,int version,String priority,int response,int resolution,boolean pause,int warning,int level2,UUID calendar) {}
    private CalendarConfig calendar(UUID id){
        CalendarConfig c=jdbc.sql("select * from sla_calendars where id=:id").param("id",id)
                .query((rs,n)->new CalendarConfig(id,rs.getInt("calendar_version"),rs.getString("time_zone"),days(rs),
                        rs.getObject("day_start",LocalTime.class),rs.getObject("day_end",LocalTime.class),Set.of())).single();
        Set<LocalDate> holidays=new LinkedHashSet<>(jdbc.sql("select holiday_date from sla_calendar_holidays where calendar_id=:id order by holiday_date")
                .param("id",id).query(LocalDate.class).list());
        return new CalendarConfig(id,c.version(),c.zone(),c.workingDays(),c.opening(),c.closing(),holidays);
    }
    private UUID defaultCalendar(boolean write){
        return jdbc.sql("select id from sla_calendars where code='DEFAULT' and active"+(write?" for update":" for share"))
                .query(UUID.class).optional().orElseThrow(()->ApiException.conflict("SLA_CONFIGURATION","Active default calendar is missing."));
    }
    private static RawPolicy raw(ResultSet rs)throws SQLException{
        return new RawPolicy(rs.getObject("id",UUID.class),rs.getInt("policy_version"),rs.getString("priority"),
                rs.getInt("first_response_minutes"),rs.getInt("resolution_minutes"),rs.getBoolean("pause_on_waiting"),
                rs.getInt("warning_percent"),rs.getInt("level2_percent"),rs.getObject("calendar_id",UUID.class));
    }
    private static Policy combine(RawPolicy p,CalendarConfig c){
        return new Policy(p.id(),p.version(),p.priority(),p.response(),p.resolution(),p.pause(),p.warning(),p.level2(),
                c.id(),c.version(),c.zone(),c.workingDays(),c.opening(),c.closing(),c.holidays());
    }
    public Configuration config(){
        UUID id=defaultCalendar(false);CalendarConfig cal=calendar(id);
        var policies=jdbc.sql("select * from sla_policies where calendar_id=:id and active order by priority")
                .param("id",id).query((rs,n)->combine(raw(rs),cal)).list();
        return new Configuration(policies,cal);
    }
    public void editPolicy(UUID id,PolicyEdit edit){
        UUID calendar=defaultCalendar(true);
        int count=jdbc.sql("""
            update sla_policies set first_response_minutes=:response,resolution_minutes=:resolution,pause_on_waiting=:pause,
            warning_percent=:warning,level2_percent=:level2,policy_version=policy_version+1,updated_at=now()
            where id=:id and active and calendar_id=:calendar and policy_version=:version
            """).param("id",id).param("calendar",calendar).param("version",edit.version()).param("response",edit.responseMinutes())
                .param("resolution",edit.resolutionMinutes()).param("pause",edit.pauseOnWaiting()).param("warning",edit.warningPercent())
                .param("level2",edit.level2Percent()).update();
        if(count!=1) throw ApiException.conflict("VERSION_CONFLICT","SLA policy changed or is unavailable. Refresh first.");
    }
    public void editCalendar(CalendarEdit edit){
        UUID id=defaultCalendar(true);
        String working="{"+String.join(",",edit.workingDays().stream().sorted().map(String::valueOf).toList())+"}";
        int count=jdbc.sql("""
            update sla_calendars set time_zone=:zone,working_days=cast(:days as smallint[]),day_start=:opening,day_end=:closing,
            calendar_version=calendar_version+1,updated_at=now() where id=:id and calendar_version=:version
            """).param("id",id).param("version",edit.version()).param("zone",edit.zone()).param("days",working)
            .param("opening",edit.opening()).param("closing",edit.closing()).update();
        if(count!=1) throw ApiException.conflict("VERSION_CONFLICT","Calendar changed. Refresh first.");
        jdbc.sql("delete from sla_calendar_holidays where calendar_id=:id").param("id",id).update();
        for(LocalDate date:edit.holidays()) jdbc.sql("insert into sla_calendar_holidays(calendar_id,holiday_date,description) values(:id,:date,'Configured demo holiday')")
                .param("id",id).param("date",date).update();
    }
    public Context context(UUID id,boolean lock){
        return jdbc.sql("select id,sla_cycle_no,priority,status,sla_tracking_from,sla_legacy_baseline,escalation_level,reference_number from complaints where id=:id"+(lock?" for update":""))
            .param("id",id).query((rs,n)->new Context(id,rs.getInt("sla_cycle_no"),rs.getString("priority"),rs.getString("status"),
                    instant(rs,"sla_tracking_from"),rs.getBoolean("sla_legacy_baseline"),rs.getInt("escalation_level"),rs.getString("reference_number"))).single();
    }
    public boolean hasSnapshots(UUID id){
        return jdbc.sql("select exists(select 1 from complaint_sla_snapshots where complaint_id=:id)").param("id",id).query(Boolean.class).single();
    }
    public void snapshot(UUID complaint,LocalDate effectiveDate){
        UUID defaultId=defaultCalendar(false);
        // Prefer active explicit subcategory policy only when its priority matches; otherwise the seeded default calendar policy.
        List<RawPolicy> raw=jdbc.sql("""
            select distinct on (p.priority) p.* from complaints c join subcategories s on s.id=c.subcategory_id
            join sla_policies p on (p.id=s.sla_policy_id or p.calendar_id=:defaultCalendar)
            join sla_calendars cal on cal.id=p.calendar_id
            where c.id=:complaint and p.active and cal.active and p.effective_from<=:today
            order by p.priority,(p.id is not distinct from s.sla_policy_id) desc,p.effective_from desc,p.id
            """).param("complaint",complaint).param("defaultCalendar",defaultId).param("today",effectiveDate)
                .query((rs,n)->raw(rs)).list();
        if(raw.size()!=4||!raw.stream().map(RawPolicy::priority).collect(java.util.stream.Collectors.toSet()).equals(PRIORITIES))
            throw ApiException.conflict("SLA_CONFIGURATION","An active effective SLA policy for every priority is required.");
        Map<UUID,CalendarConfig> calendars=new HashMap<>();
        for(RawPolicy p:raw){
            Policy policy=combine(p,calendars.computeIfAbsent(p.calendar(),this::calendar));
            jdbc.sql("insert into complaint_sla_snapshots(complaint_id,priority,snapshot) values(:id,:priority,cast(:snapshot as jsonb))")
                .param("id",complaint).param("priority",policy.priority()).param("snapshot",encode(policy)).update();
        }
    }
    public Policy policy(UUID id,String priority){
        String value=jdbc.sql("select snapshot::text from complaint_sla_snapshots where complaint_id=:id and priority=:priority")
                .param("id",id).param("priority",priority).query(String.class).single();
        return decode(value);
    }
    public Optional<Cycle> cycle(UUID id,int cycle){
        return jdbc.sql("select * from sla_cycles where complaint_id=:id and cycle_no=:cycle")
            .param("id",id).param("cycle",cycle).query((rs,n)->new Cycle(id,cycle,instant(rs,"started_at"),rs.getString("priority"),
                rs.getBoolean("legacy_baseline"),instant(rs,"first_response_at"),instant(rs,"stopped_at"),rs.getString("stop_status"),
                instant(rs,"response_due_at"),instant(rs,"resolution_due_at"),instant(rs,"next_check_at"))).optional();
    }
    public void insertCycle(Context c,Instant start,boolean legacy,Instant responseDue,Instant resolutionDue){
        jdbc.sql("""
            insert into sla_cycles(complaint_id,cycle_no,started_at,priority,legacy_baseline,response_due_at,resolution_due_at,next_check_at)
            values(:id,:cycle,:start,:priority,:legacy,:response,:resolution,:start)
            """).param("id",c.id()).param("cycle",c.cycle()).param("start",time(start)).param("priority",c.priority())
            .param("legacy",legacy).param("response",time(responseDue)).param("resolution",time(resolutionDue)).update();
    }
    public void deadlines(Cycle c,Instant responseDue,Instant resolutionDue,Instant responseWarning,Instant resolutionWarning,Instant next){
        jdbc.sql("update sla_cycles set response_due_at=:response,resolution_due_at=:resolution,response_warning_at=:responseWarning,resolution_warning_at=:resolutionWarning,next_check_at=:next where complaint_id=:id and cycle_no=:cycle")
            .param("id",c.complaintId()).param("cycle",c.cycle()).param("response",time(responseDue))
            .param("resolution",time(resolutionDue),Types.TIMESTAMP_WITH_TIMEZONE)
            .param("responseWarning",time(responseWarning),Types.TIMESTAMP_WITH_TIMEZONE).param("resolutionWarning",time(resolutionWarning),Types.TIMESTAMP_WITH_TIMEZONE).param("next",time(next),Types.TIMESTAMP_WITH_TIMEZONE).update();
    }
    public void acknowledge(Cycle c,Instant now){
        jdbc.sql("update sla_cycles set first_response_at=:now where complaint_id=:id and cycle_no=:cycle and first_response_at is null")
            .param("id",c.complaintId()).param("cycle",c.cycle()).param("now",time(now)).update();
    }
    public void stop(Cycle c,Instant now,String status){
        jdbc.sql("update sla_cycles set stopped_at=:now,stop_status=:status,next_check_at=null where complaint_id=:id and cycle_no=:cycle and stopped_at is null")
            .param("id",c.complaintId()).param("cycle",c.cycle()).param("now",time(now)).param("status",status).update();
    }
    public List<Pause> pauses(Cycle c){
        return jdbc.sql("select * from sla_pause_intervals where complaint_id=:id and cycle_no=:cycle order by started_at,id")
            .param("id",c.complaintId()).param("cycle",c.cycle()).query((rs,n)->new Pause(instant(rs,"started_at"),instant(rs,"ended_at"),rs.getString("reason"))).list();
    }
    public void pause(Cycle c,Instant now,String reason){
        jdbc.sql("insert into sla_pause_intervals(complaint_id,cycle_no,started_at,reason) values(:id,:cycle,:now,:reason)")
                .param("id",c.complaintId()).param("cycle",c.cycle()).param("now",time(now)).param("reason",reason).update();
    }
    public boolean resume(Cycle c,Instant now){
        return jdbc.sql("update sla_pause_intervals set ended_at=:now where complaint_id=:id and cycle_no=:cycle and ended_at is null")
            .param("id",c.complaintId()).param("cycle",c.cycle()).param("now",time(now)).update()>0;
    }
    public Set<String> events(Cycle c){
        return new HashSet<>(jdbc.sql("select event_type from sla_events where complaint_id=:id and cycle_no=:cycle")
            .param("id",c.complaintId()).param("cycle",c.cycle()).query(String.class).list());
    }
    public boolean event(Cycle c,String event){
        return jdbc.sql("insert into sla_events(complaint_id,cycle_no,event_type) values(:id,:cycle,:event) on conflict do nothing")
            .param("id",c.complaintId()).param("cycle",c.cycle()).param("event",event).update()==1;
    }
    public List<Escalation> escalations(Cycle c){
        return jdbc.sql("select * from sla_escalations where complaint_id=:id and cycle_no=:cycle order by level")
            .param("id",c.complaintId()).param("cycle",c.cycle()).query((rs,n)->new Escalation(rs.getInt("level"),rs.getString("trigger_type"),
                rs.getString("reason"),instant(rs,"created_at"))).list();
    }
    public void escalate(Cycle c,int level,String trigger,String reason,UUID actor){
        jdbc.sql("insert into sla_escalations(complaint_id,cycle_no,level,trigger_type,reason,actor_id) values(:id,:cycle,:level,:trigger,:reason,:actor)")
            .param("id",c.complaintId()).param("cycle",c.cycle()).param("level",level).param("trigger",trigger).param("reason",reason)
            .param("actor",actor,Types.OTHER).update();
        // Automatic escalation is a flag; not a citizen-visible status or a workflow version update.
        jdbc.sql("update complaints set escalation_level=:level where id=:id").param("id",c.complaintId()).param("level",level).update();
    }
    public void changePriority(Context c,Cycle cycle,String priority,String reason,UUID actor){
        jdbc.sql("insert into complaint_priority_changes(complaint_id,previous_priority,new_priority,reason,actor_id) values(:id,:old,:new,:reason,:actor)")
            .param("id",c.id()).param("old",c.priority()).param("new",priority).param("reason",reason).param("actor",actor).update();
        jdbc.sql("update complaints set priority=:priority,priority_reason=:reason,version=version+1,updated_at=now() where id=:id")
            .param("id",c.id()).param("priority",priority).param("reason","Manager priority override").update();
        jdbc.sql("update sla_cycles set priority=:priority where complaint_id=:id and cycle_no=:cycle")
            .param("id",c.id()).param("cycle",cycle.cycle()).param("priority",priority).update();
    }
    public List<UUID> due(Instant now){
        return jdbc.sql("""
            select c.id from complaints c join sla_cycles s on s.complaint_id=c.id and s.cycle_no=c.sla_cycle_no
            where s.stopped_at is null and s.next_check_at<=:now order by s.next_check_at,c.id limit 100
            """).param("now",time(now)).query(UUID.class).list();
    }
    public List<UUID> uninitialized(){
        return jdbc.sql("""
            select c.id from complaints c where c.status not in ('RESOLVED','REJECTED','CLOSED') and not exists
            (select 1 from sla_cycles s where s.complaint_id=c.id and s.cycle_no=c.sla_cycle_no)
            order by c.sla_tracking_from,c.id limit 100
            """).query(UUID.class).list();
    }
    public record MonitorRow(UUID id,String reference,String title,String status,String priority,String department,Instant responseDueAt,
                             Instant resolutionDueAt,int level,boolean paused,int cycle,boolean legacy,String responseState,String resolutionState) {}
    public record MonitorPage(List<MonitorRow> items,int page,boolean hasNext,long approaching,long breached,long escalated,long paused) {}
    public MonitorPage monitor(Scope scope,String filter,int page,Instant now){
        Map<String,Object> params=new LinkedHashMap<>();
        String access=switch(scope.actor().role()){
            case OFFICER->{params.put("actor",scope.actor().id());params.put("dep",scope.departmentId());yield "c.current_assignee_id=:actor and c.assigned_department_id=:dep";}
            case MANAGER->{params.put("dep",scope.departmentId());yield "c.assigned_department_id=:dep";}
            case SUPER_ADMIN->"1=1";
            default->throw ApiException.forbidden("ACCESS_DENIED","Staff SLA access required.");
        };
        params.put("now",time(now));
        String cte="""
            with tracked as (
            select c.id,c.reference_number,c.title,c.status,c.priority,d.name department,s.response_due_at,s.resolution_due_at,
                c.escalation_level,s.cycle_no,s.legacy_baseline,
                exists(select 1 from sla_pause_intervals p where p.complaint_id=c.id and p.cycle_no=s.cycle_no and p.ended_at is null) paused,
                case when s.first_response_at is not null then case when s.first_response_at>=s.response_due_at then 'BREACHED' else 'MET' end
                     when s.response_due_at<=:now then 'BREACHED'
                     when s.response_warning_at<=:now then 'APPROACHING'
                     else 'ON_TRACK' end response_state,
                case when s.resolution_due_at<=:now then 'BREACHED'
                     when s.resolution_due_at is null then 'PAUSED'
                     when s.resolution_warning_at<=:now then 'APPROACHING'
                     else 'ON_TRACK' end resolution_state
            from complaints c join departments d on d.id=c.assigned_department_id
            join sla_cycles s on s.complaint_id=c.id and s.cycle_no=c.sla_cycle_no
            where s.stopped_at is null and
            """+access+") ";
        String approaching="(response_state='APPROACHING' or resolution_state='APPROACHING')";
        String breached="(response_state='BREACHED' or resolution_state='BREACHED')";
        long[] counts=jdbc.sql(cte+"select count(*) filter(where "+approaching+") approaching,count(*) filter(where "+breached+
                ") breached,count(*) filter(where escalation_level>0) escalated,count(*) filter(where paused) paused from tracked")
            .params(params).query((rs,n)->new long[]{rs.getLong("approaching"),rs.getLong("breached"),rs.getLong("escalated"),rs.getLong("paused")}).single();
        String condition=switch(filter){case "APPROACHING"->approaching;case "BREACHED"->breached;case "ESCALATED"->"escalation_level>0";case "PAUSED"->"paused";default->"1=1";};
        params.put("offset",(long)page*30);
        List<MonitorRow> rows=jdbc.sql(cte+"select * from tracked where "+condition+" order by escalation_level desc,least(case when response_state<>'MET' then response_due_at end,resolution_due_at),id limit 31 offset :offset")
                .params(params).query((rs,n)->new MonitorRow(rs.getObject("id",UUID.class),rs.getString("reference_number"),rs.getString("title"),
                    rs.getString("status"),rs.getString("priority"),rs.getString("department"),instant(rs,"response_due_at"),instant(rs,"resolution_due_at"),
                    rs.getInt("escalation_level"),rs.getBoolean("paused"),rs.getInt("cycle_no"),rs.getBoolean("legacy_baseline"),rs.getString("response_state"),rs.getString("resolution_state"))).list();
        return new MonitorPage(List.copyOf(rows.subList(0,Math.min(30,rows.size()))),page,rows.size()>30,counts[0],counts[1],counts[2],counts[3]);
    }
}
