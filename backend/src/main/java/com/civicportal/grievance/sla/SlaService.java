package com.civicportal.grievance.sla;

import static com.civicportal.grievance.sla.SlaModels.*;
import static com.civicportal.grievance.sla.SlaMath.*;
import java.time.*;
import java.util.*;
import com.civicportal.grievance.audit.AuditService;
import com.civicportal.grievance.common.web.ApiException;
import com.civicportal.grievance.complaint.workflow.WorkflowModels.Actor;
import com.civicportal.grievance.complaint.workflow.WorkflowModels.Scope;
import com.civicportal.grievance.notification.NotificationService;
import com.civicportal.grievance.notification.NotificationService.Event;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

@Service
public class SlaService {
    private final SlaRepository repository;
    private final AuditService audit;
    private final NotificationService notifications;
    private final Clock clock;
    public SlaService(SlaRepository repository,AuditService audit,NotificationService notifications,Clock clock){
        this.repository=repository;this.audit=audit;this.notifications=notifications;this.clock=clock;
    }
    private static boolean terminal(String status){return Set.of("RESOLVED","CLOSED","REJECTED").contains(status);}
    private void log(UUID id,Actor actor,String event,Map<String,Object> details) {
        audit.record(event,actor==null?null:actor.id(),actor==null?"SYSTEM":actor.role().name(),"COMPLAINT",
                id.toString(),AuditService.SUCCESS,null,details);
    }
    private Instant now(Cycle cycle) {
        Instant now=clock.instant();
        return now.isBefore(cycle.startedAt())?cycle.startedAt():now;
    }
    private Cycle load(Context c){return repository.cycle(c.id(),c.cycle()).orElseThrow();}
    private Cycle ensure(Context context,boolean reopened){
        Optional<Cycle> existing=repository.cycle(context.id(),context.cycle());
        if(existing.isPresent()) return existing.get();
        if(terminal(context.status())) return null;
        Instant start=reopened?clock.instant():context.trackingFrom();
        boolean legacy=!reopened&&context.legacy();
        if(!repository.hasSnapshots(context.id())) repository.snapshot(context.id(),LocalDate.now(clock.withZone(ZoneId.of("Asia/Kolkata"))));
        Policy policy=repository.policy(context.id(),context.priority());
        BusinessCalendar calendar=policy.calendar();
        repository.insertCycle(context,start,legacy,calendar.addSeconds(start,target(policy.responseMinutes(),100)),
            calendar.addSeconds(start,target(policy.resolutionMinutes(),100)));
        Cycle cycle=load(context);
        if(context.status().equals("WAITING_FOR_CITIZEN")&&policy.pauseOnWaiting()) {
            repository.pause(cycle,start,"LEGACY_WAITING_BASELINE");
            log(context.id(),null,"SLA_PAUSED",Map.of("cycle",cycle.cycle(),"legacy",legacy));
        }
        log(context.id(),null,"SLA_STARTED",Map.of("cycle",cycle.cycle(),"legacy",legacy,"policyVersion",policy.version()));
        return cycle;
    }
    private record Targets(Instant responseWarning,Instant responseDue,Instant resolutionWarning,Instant resolutionDue,Instant level2) {}
    private Targets targets(Cycle c,Policy policy,List<Pause> pauses){
        BusinessCalendar cal=policy.calendar();
        return new Targets(cal.addSeconds(c.startedAt(),target(policy.responseMinutes(),policy.warningPercent())),
            cal.addSeconds(c.startedAt(),target(policy.responseMinutes(),100)),
            due(cal,c.startedAt(),target(policy.resolutionMinutes(),policy.warningPercent()),pauses),
            due(cal,c.startedAt(),target(policy.resolutionMinutes(),100),pauses),
            due(cal,c.startedAt(),target(policy.resolutionMinutes(),policy.level2Percent()),pauses));
    }
    /** Row lock acquired on the complaint before any mutation; both scheduler and workflow use the same ordering. */
    private void refresh(Context context,Cycle cycle,Instant at){
        if(cycle==null||cycle.stoppedAt()!=null) return;
        Context current=repository.context(context.id(),false);
        Policy policy=repository.policy(cycle.complaintId(),cycle.priority());
        Targets t=targets(cycle,policy,repository.pauses(cycle));
        Set<String> sent=repository.events(cycle);
        int level=current.level();
        Instant responseEnd=cycle.firstResponseAt()==null?at:cycle.firstResponseAt();
        boolean responseBreach=reached(t.responseDue(),responseEnd);
        boolean resolutionBreach=reached(t.resolutionDue(),at);
        // Skip historical warnings when the same evaluation already encounters a breach; never issue warnings after completion.
        if(!responseBreach&&cycle.firstResponseAt()==null&&reached(t.responseWarning(),at))
            emit(cycle,sent,"RESPONSE_WARNING",Event.SLA_WARNING,t.responseDue(),policy.zone());
        if(!resolutionBreach&&reached(t.resolutionWarning(),at))
            emit(cycle,sent,"RESOLUTION_WARNING",Event.SLA_WARNING,t.resolutionDue(),policy.zone());
        if(responseBreach) emit(cycle,sent,"RESPONSE_BREACH",Event.SLA_BREACHED,t.responseDue(),policy.zone());
        if(resolutionBreach) emit(cycle,sent,"RESOLUTION_BREACH",Event.SLA_BREACHED,t.resolutionDue(),policy.zone());
        if(level<1&&(responseBreach||resolutionBreach)) {
            raise(cycle,1,"AUTOMATIC",responseBreach?"First-response target breached":"Resolution target breached",null);
            level=1;
        }
        if(level<2&&reached(t.level2(),at)) {
            if(level==0){raise(cycle,1,"AUTOMATIC","Resolution target breached",null);level=1;}
            raise(cycle,2,"AUTOMATIC","Resolution elapsed escalation threshold reached",null);
            level=2;
        }
        List<Instant> pending=new ArrayList<>();
        if(cycle.firstResponseAt()==null&&!responseBreach){
            if(!sent.contains("RESPONSE_WARNING")) candidate(pending,t.responseWarning(),at);
            candidate(pending,t.responseDue(),at);
        }
        if(!resolutionBreach){
            if(!sent.contains("RESOLUTION_WARNING")) candidate(pending,t.resolutionWarning(),at);
            candidate(pending,t.resolutionDue(),at);
        }
        if(level<2) candidate(pending,t.level2(),at);
        repository.deadlines(cycle,t.responseDue(),t.resolutionDue(),t.responseWarning(),t.resolutionWarning(),pending.stream().min(Comparator.naturalOrder()).orElse(null));
    }
    private static void candidate(List<Instant> values,Instant due,Instant at){if(due!=null&&due.isAfter(at)) values.add(due);}
    private void emit(Cycle cycle,Set<String> sent,String key,Event event,Instant deadline,String zone){
        if(sent.add(key)&&repository.event(cycle,key)){
            String clockType=key.startsWith("RESPONSE")?"First response":"Resolution";
            String suffix=clockType+(deadline==null?" · deadline paused":" · due "+deadline.atZone(ZoneId.of(zone)).format(java.time.format.DateTimeFormatter.ofPattern("dd MMM HH:mm z",Locale.ENGLISH)));
            notifications.recordSla(cycle.complaintId(),event,suffix);
            log(cycle.complaintId(),null,"SLA_"+key,Map.of("cycle",cycle.cycle(),"dueAt",String.valueOf(deadline)));
        }
    }
    private void raise(Cycle cycle,int level,String trigger,String reason,Actor actor){
        repository.escalate(cycle,level,trigger,reason,actor==null?null:actor.id());
        notifications.recordSla(cycle.complaintId(),level==1?Event.SLA_ESCALATED_L1:Event.SLA_ESCALATED_L2,"Level "+level);
        log(cycle.complaintId(),actor,"SLA_ESCALATED",Map.of("cycle",cycle.cycle(),"level",level,"trigger",trigger,"reason",reason));
    }
    @Transactional(propagation=Propagation.MANDATORY)
    public void start(UUID id,boolean reopened){
        Context c=repository.context(id,true);
        Cycle cycle=ensure(c,reopened);
        if(cycle!=null) refresh(c,cycle,now(cycle));
    }
    @Transactional(propagation=Propagation.MANDATORY)
    public void publicResponse(UUID id,Actor actor){
        Context c=repository.context(id,true);Cycle cycle=ensure(c,false);
        if(cycle==null||cycle.stoppedAt()!=null||cycle.firstResponseAt()!=null) return;
        Instant at=now(cycle);
        refresh(c,cycle,at);
        repository.acknowledge(cycle,at);
        log(id,actor,"SLA_FIRST_RESPONSE_RECORDED",Map.of("cycle",cycle.cycle()));
        refresh(c,load(c),at);
    }
    @Transactional(propagation=Propagation.MANDATORY)
    public void pause(UUID id,Actor actor){
        Context c=repository.context(id,true);Cycle cycle=ensure(c,false);
        if(cycle==null||cycle.stoppedAt()!=null) return;
        Instant at=now(cycle);refresh(c,cycle,at);
        if(repository.policy(id,cycle.priority()).pauseOnWaiting()&&repository.pauses(cycle).stream().noneMatch(p->p.endedAt()==null)){
            repository.pause(cycle,at,"WAITING_FOR_CITIZEN");
            log(id,actor,"SLA_PAUSED",Map.of("cycle",cycle.cycle()));
        }
        refresh(c,cycle,at);
    }
    @Transactional(propagation=Propagation.MANDATORY)
    public void resume(UUID id,Actor actor){
        Context c=repository.context(id,true);Cycle cycle=ensure(c,false);
        if(cycle==null||cycle.stoppedAt()!=null) return;
        Instant at=now(cycle);refresh(c,cycle,at);
        closePause(cycle,at,actor);
        refresh(c,cycle,at);
    }
    private void closePause(Cycle cycle,Instant at,Actor actor){
        Optional<Pause> paused=repository.pauses(cycle).stream().filter(p->p.endedAt()==null).findFirst();
        if(paused.isPresent()&&repository.resume(cycle,at)){
            long seconds=Duration.between(paused.get().startedAt(),at).getSeconds();
            long business=repository.policy(cycle.complaintId(),cycle.priority()).calendar().secondsBetween(paused.get().startedAt(),at);
            log(cycle.complaintId(),actor,"SLA_RESUMED",Map.of("cycle",cycle.cycle(),"durationSeconds",seconds,"businessSeconds",business));
        }
    }
    @Transactional(propagation=Propagation.MANDATORY)
    public void stop(UUID id,String status,Actor actor,boolean meaningfulResponse){
        Context c=repository.context(id,true);Cycle cycle=ensure(c,false);
        if(cycle==null||cycle.stoppedAt()!=null) return;
        Instant at=now(cycle);refresh(c,cycle,at);
        if(meaningfulResponse&&cycle.firstResponseAt()==null){
            repository.acknowledge(cycle,at);
            log(id,actor,"SLA_FIRST_RESPONSE_RECORDED",Map.of("cycle",cycle.cycle()));
        }
        closePause(cycle,at,actor);
        cycle=load(c);refresh(c,cycle,at);
        repository.stop(cycle,at,status);
        log(id,actor,"SLA_STOPPED",Map.of("cycle",cycle.cycle(),"status",status,"resolutionState",view(c,load(c),at,true).resolutionState()));
    }
    @Transactional(propagation=Propagation.MANDATORY)
    public void manualEscalate(UUID id,Actor actor,String reason){
        Context c=repository.context(id,true);Cycle cycle=ensure(c,false);
        if(cycle==null||cycle.stoppedAt()!=null) throw ApiException.conflict("SLA_CLOSED","Only active complaints can be escalated.");
        refresh(c,cycle,now(cycle));int level=repository.context(id,false).level();
        if(level>=2) throw ApiException.conflict("ESCALATION_LIMIT","Complaint already has escalation level 2.");
        raise(cycle,level+1,"MANUAL",reason,actor);
        refresh(c,cycle,now(cycle));
    }
    @Transactional(propagation=Propagation.MANDATORY)
    public void priority(UUID id,Actor actor,String priority,String reason){
        Context c=repository.context(id,true);Cycle cycle=ensure(c,false);
        if(cycle==null||cycle.stoppedAt()!=null) throw ApiException.conflict("SLA_CLOSED","Only active complaints can change priority.");
        if(!PRIORITIES.contains(priority)) throw new ApiException(400,"INVALID_PRIORITY","Invalid priority","Choose LOW, NORMAL, HIGH or URGENT.",null);
        if(priority.equals(c.priority())) throw ApiException.conflict("SAME_PRIORITY","Select a different priority.");
        Instant at=now(cycle);refresh(c,cycle,at);cycle=load(c);
        Map<String,Object> changes=new LinkedHashMap<>();
        changes.put("oldPriority",c.priority());changes.put("newPriority",priority);changes.put("reason",reason);
        changes.put("oldResponseDue",cycle.responseDueAt().toString());changes.put("oldResolutionDue",String.valueOf(cycle.resolutionDueAt()));
        repository.changePriority(c,cycle,priority,reason,actor.id());
        Cycle changed=load(c);
        Policy next=repository.policy(id,priority);
        boolean waiting=c.status().equals("WAITING_FOR_CITIZEN");
        if(!next.pauseOnWaiting()) closePause(changed,at,actor);
        else if(waiting&&repository.pauses(changed).stream().noneMatch(p->p.endedAt()==null)){
            repository.pause(changed,at,"PRIORITY_POLICY_PAUSE");
            log(id,actor,"SLA_PAUSED",Map.of("cycle",changed.cycle(),"reason","PRIORITY_POLICY_CHANGE"));
        }
        refresh(repository.context(id,false),changed,at);
        Cycle saved=load(c);
        changes.put("newResponseDue",saved.responseDueAt().toString());changes.put("newResolutionDue",String.valueOf(saved.resolutionDueAt()));
        log(id,actor,"COMPLAINT_PRIORITY_CHANGED",changes);
    }
    public View current(UUID id,boolean staff){
        Context c=repository.context(id,false);
        return repository.cycle(id,c.cycle()).map(cycle->view(c,cycle,now(cycle),staff)).orElse(null);
    }
    private View view(Context c,Cycle cycle,Instant asOf,boolean staff){
        Policy policy=repository.policy(cycle.complaintId(),cycle.priority());
        List<Pause> pauses=repository.pauses(cycle);
        Targets t=targets(cycle,policy,pauses);
        Instant end=cycle.stoppedAt()==null?asOf:cycle.stoppedAt();
        Instant responseEnd=cycle.firstResponseAt()==null?end:cycle.firstResponseAt();
        boolean paused=cycle.stoppedAt()==null&&pauses.stream().anyMatch(p->p.endedAt()==null);
        String responseState=reached(t.responseDue(),responseEnd)?"BREACHED":cycle.firstResponseAt()!=null?"MET":
                cycle.stoppedAt()!=null?"STOPPED":reached(t.responseWarning(),end)?"APPROACHING":"ON_TRACK";
        String resolutionState=reached(t.resolutionDue(),end)?"BREACHED":cycle.stoppedAt()!=null?
                ("RESOLVED".equals(cycle.stopStatus())?"MET":"STOPPED"):paused?"PAUSED":reached(t.resolutionWarning(),end)?"APPROACHING":"ON_TRACK";
        return new View(cycle.cycle(),cycle.legacy(),cycle.startedAt(),staff?cycle.priority():null,staff?policy.version():0,
            policy.responseMinutes(),policy.resolutionMinutes(),t.responseDue(),t.resolutionDue(),cycle.firstResponseAt(),cycle.stoppedAt(),
            responseState,resolutionState,elapsed(policy.calendar(),cycle.startedAt(),responseEnd,List.of()),
            elapsed(policy.calendar(),cycle.startedAt(),end,pauses),paused,staff?c.level():0,policy.zone(),
            staff?pauses:List.of(),staff?repository.escalations(cycle):List.of());
    }
    @Transactional(propagation=Propagation.REQUIRES_NEW)
    public void process(UUID id){
        Context c=repository.context(id,true);Cycle cycle=ensure(c,false);
        if(cycle!=null) refresh(c,cycle,now(cycle));
    }
    public List<UUID> pending(){
        LinkedHashSet<UUID> ids=new LinkedHashSet<>(repository.uninitialized());
        ids.addAll(repository.due(clock.instant()));
        return List.copyOf(ids);
    }
    public SlaRepository.MonitorPage monitor(Scope scope,String filter,int page){
        if(page<0||page>10000||!Set.of("ALL","APPROACHING","BREACHED","ESCALATED","PAUSED").contains(filter))
            throw new ApiException(400,"INVALID_REQUEST","Invalid request","Invalid SLA filter or page.",null);
        return repository.monitor(scope,filter,page,clock.instant());
    }
    @Transactional(propagation=Propagation.MANDATORY)
    public Configuration configuration(){return repository.config();}
    @Transactional(propagation=Propagation.MANDATORY)
    public Configuration editPolicy(UUID id,PolicyEdit edit,Actor actor){
        repository.editPolicy(id,edit);
        audit.record("SLA_POLICY_UPDATED",actor.id(),actor.role().name(),"SLA_POLICY",id.toString(),AuditService.SUCCESS,null,
            Map.of("previousVersion",edit.version(),"responseMinutes",edit.responseMinutes(),"resolutionMinutes",edit.resolutionMinutes(),
                "pauseOnWaiting",edit.pauseOnWaiting(),"warningPercent",edit.warningPercent(),"level2Percent",edit.level2Percent()));
        return repository.config();
    }
    @Transactional(propagation=Propagation.MANDATORY)
    public Configuration editCalendar(CalendarEdit edit,Actor actor){
        try{
            new BusinessCalendar(ZoneId.of(edit.zone()),edit.workingDays(),edit.opening(),edit.closing(),edit.holidays());
            if(Duration.between(edit.opening(),edit.closing()).toMinutes()<60||edit.opening().getSecond()!=0||edit.closing().getSecond()!=0||edit.opening().getNano()!=0||edit.closing().getNano()!=0) throw new IllegalArgumentException("Working period must be at least one hour and use whole minutes");
        }catch(RuntimeException ex){throw new ApiException(400,"INVALID_CALENDAR","Invalid calendar","Choose a valid time zone, working days and at least one hour of opening time, using whole minutes.",null);}
        repository.editCalendar(edit);
        Configuration configured=repository.config();
        audit.record("SLA_CALENDAR_UPDATED",actor.id(),actor.role().name(),"SLA_CALENDAR",configured.calendar().id().toString(),AuditService.SUCCESS,null,
            Map.of("previousVersion",edit.version(),"zone",edit.zone(),"holidayCount",edit.holidays().size()));
        return configured;
    }
}
