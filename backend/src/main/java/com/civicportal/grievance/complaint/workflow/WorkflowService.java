package com.civicportal.grievance.complaint.workflow;

import static com.civicportal.grievance.complaint.workflow.WorkflowModels.*;

import java.util.List;
import com.civicportal.grievance.sla.SlaService;
import com.civicportal.grievance.sla.SlaModels;
import com.civicportal.grievance.sla.SlaRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import com.civicportal.grievance.notification.NotificationService;
import com.civicportal.grievance.notification.ClosureService;
import static com.civicportal.grievance.notification.NotificationService.Event.*;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import com.civicportal.grievance.audit.AuditService;
import com.civicportal.grievance.common.web.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WorkflowService {
    private final WorkflowRepository repository;
    private final AuditService audit;
    private final CommunicationRepository communication;
    private final NotificationService notifications;
    private final ClosureService closure;
    private final Clock clock;
    private final SlaService sla;
    public WorkflowService(WorkflowRepository repository, AuditService audit, CommunicationRepository communication,
                           NotificationService notifications, Clock clock, SlaService sla, ClosureService closure) {
        this.repository=repository; this.audit=audit; this.communication=communication; this.notifications=notifications; this.clock=clock; this.sla=sla; this.closure=closure;
    }

    private Scope scope(Actor actor) {
        if (!repository.hasActiveRole(actor)) throw ApiException.forbidden("ACCESS_DENIED","Your account or role is no longer active.");
        UUID department = switch(actor.role()) {
            case OFFICER, MANAGER -> repository.activeDepartment(actor).orElseThrow(
                () -> ApiException.forbidden("NO_ACTIVE_DEPARTMENT","An active department membership is required."));
            default -> null;
        };
        return new Scope(actor,department);
    }

    private static ApiException missing() {
        return new ApiException(404,"COMPLAINT_NOT_FOUND","Complaint not found","The complaint does not exist or is not available to you.",null);
    }
    private static ApiException invalid(String detail) {
        return new ApiException(400,"INVALID_REQUEST","Invalid request",detail,null);
    }
    private static void requireRole(Actor actor,Role... roles) {
        if(!Set.of(roles).contains(actor.role())) throw ApiException.forbidden("ACCESS_DENIED","You cannot perform this action.");
    }
    private static void checkVersion(Locked locked,long version) {
        if(locked.version()!=version) throw ApiException.conflict("VERSION_CONFLICT","The complaint changed. Refresh it before trying again.");
    }
    private static ApiException invalidTransition() {
        return ApiException.conflict("INVALID_TRANSITION","This action is not permitted for the current complaint status.");
    }
    private static String trim(String value) {
        return value==null||value.isBlank()?null:value.trim();
    }

    @Transactional(isolation=Isolation.REPEATABLE_READ)
    public QueuePage queue(Actor actor,UUID department,Filter filter) {
        requireRole(actor,Role.CITIZEN,Role.OFFICER,Role.MANAGER,Role.SUPER_ADMIN);
        Scope scope=scope(actor);
        if(actor.role()==Role.MANAGER && !scope.departmentId().equals(department))
            throw ApiException.forbidden("DEPARTMENT_SCOPE","Only your own department is available.");
        if(filter.page()<0||filter.page()>10000||filter.size()<1||filter.size()>100)
            throw invalid("Page must be 0–10000 and size must be 1–100.");
        if(filter.q()!=null&&filter.q().length()>100) throw invalid("Search must be at most 100 characters.");
        if(filter.priority()!=null&&!Set.of("LOW","NORMAL","HIGH","URGENT").contains(filter.priority()))
            throw invalid("Unknown priority.");
        if(actor.role()!=Role.MANAGER&&actor.role()!=Role.SUPER_ADMIN&&filter.unassigned()!=null) throw invalid("Assignment filter is for managers only.");
        QueuePage result=repository.queue(scope,filter);
        if(actor.role()==Role.SUPER_ADMIN) for(QueueItem item:result.items()) log(actor,item.id(),"COMPLAINT_LIST_VIEWED",Map.of());
        return result;
    }

    @Transactional(isolation=Isolation.REPEATABLE_READ)
    public Detail detail(Actor actor,UUID id,String reference) {
        Scope scope=scope(actor);
        Detail detail=repository.detail(scope,id,reference).orElseThrow(WorkflowService::missing);
        if(actor.role()==Role.SUPER_ADMIN) audit.record("COMPLAINT_VIEWED",actor.id(),actor.role().name(),"COMPLAINT",
            detail.complaint().id().toString(),AuditService.SUCCESS,null,Map.of());
        return detail;
    }

    @Transactional(isolation=Isolation.REPEATABLE_READ)
    public List<HistoryItem> history(Actor actor,UUID id) {
        Scope scope=scope(actor);
        repository.detail(scope,id,null).orElseThrow(WorkflowService::missing);
        if(actor.role()==Role.SUPER_ADMIN) audit.record("COMPLAINT_HISTORY_VIEWED",actor.id(),actor.role().name(),"COMPLAINT",
            id.toString(),AuditService.SUCCESS,null,Map.of());
        return repository.history(scope,id);
    }

    @Transactional(readOnly=true)
    public List<Officer> officers(Actor actor,UUID department) {
        requireRole(actor,Role.MANAGER,Role.SUPER_ADMIN);
        Scope scope=scope(actor);
        if(actor.role()==Role.MANAGER&&!department.equals(scope.departmentId()))
            throw ApiException.forbidden("DEPARTMENT_SCOPE","Only your own department is available.");
        return repository.officers(department);
    }

    @Transactional
    public Detail assign(Actor actor,UUID id,AssignmentRequest request) {
        requireRole(actor,Role.MANAGER,Role.SUPER_ADMIN);
        Scope scope=scope(actor);
        Locked locked=repository.lock(scope,id).orElseThrow(WorkflowService::missing);
        checkVersion(locked,request.version());
        boolean reassign=locked.status()==Status.ASSIGNED||locked.status()==Status.IN_PROGRESS;
        if(!reassign&&locked.status()!=Status.UNDER_REVIEW&&locked.status()!=Status.REOPENED) throw invalidTransition();
        if(request.officerId().equals(locked.assigneeId())&&reassign)
            throw ApiException.conflict("ALREADY_ASSIGNED","Select a different officer to reassign.");
        String reason=trim(request.reason());
        if((reassign||actor.role()==Role.SUPER_ADMIN)&&reason==null) throw invalid("A reason is required for this assignment.");
        if(!repository.eligibleOfficer(locked.departmentId(),request.officerId()))
            throw invalid("Select an active officer in the complaint's department.");
        sla.start(id,false);
        repository.assign(locked,request.officerId(),actor.id(),reason);
        repository.history(locked,Status.ASSIGNED,reassign?"REASSIGNED":"ASSIGNED_BY_MANAGER",null,actor.id());
        log(actor,id,reassign?"COMPLAINT_REASSIGNED":"COMPLAINT_ASSIGNED",Map.of("officerId",request.officerId()));
        notifications.record(id,reassign?REASSIGNED:ASSIGNED,null);
        if(locked.status()!=Status.ASSIGNED) notifications.record(id,STATUS_CHANGED_PUBLIC,null);
        return repository.detail(scope,id,null).orElseThrow(WorkflowService::missing);
    }

    @Transactional
    public Detail reroute(Actor actor,UUID id,RerouteRequest request){
        requireRole(actor,Role.SUPER_ADMIN);
        Scope scope=scope(actor);
        Locked locked=checked(scope,id,request.version());
        if(!Set.of(Status.UNDER_REVIEW,Status.REOPENED,Status.ASSIGNED,Status.IN_PROGRESS).contains(locked.status()))throw invalidTransition();
        if(locked.departmentId().equals(request.departmentId()))throw invalid("Select a different department.");
        if(!repository.activeDepartment(request.departmentId()))throw invalid("Select an active department.");
        sla.start(id,false);
        repository.reroute(locked,request.departmentId(),actor.id(),required(request.reason()));
        repository.history(locked,Status.UNDER_REVIEW,"DEPARTMENT_REROUTED","Complaint transferred to another service department.",actor.id());
        notifications.record(id,DEPARTMENT_REROUTED,locked.assigneeId());
        log(actor,id,"COMPLAINT_REROUTED",Map.of("previousDepartmentId",locked.departmentId(),"newDepartmentId",request.departmentId(),"reason",required(request.reason())));
        return scopedDetail(scope,id);
    }

    @Transactional
    public Detail transition(Actor actor,UUID id,TransitionRequest request) {
        requireRole(actor,Role.OFFICER,Role.CITIZEN,Role.MANAGER,Role.SUPER_ADMIN);
        Scope scope=scope(actor);
        Locked locked=repository.lock(scope,id).orElseThrow(WorkflowService::missing);
        checkVersion(locked,request.version());
        Status next=request.status();
        String reason;
        if(actor.role()==Role.OFFICER&&locked.status()==Status.ASSIGNED&&next==Status.IN_PROGRESS) {
            reason="WORK_STARTED";
        } else if(Set.of(Role.CITIZEN,Role.MANAGER,Role.SUPER_ADMIN).contains(actor.role())&&locked.status()==Status.RESOLVED&&next==Status.CLOSED) {
            if(actor.role()!=Role.CITIZEN&&trim(request.publicNote())==null) throw invalid("A closing reason is required.");
            reason=actor.role()==Role.CITIZEN?"CITIZEN_CONFIRMED":actor.role()==Role.SUPER_ADMIN?"ADMIN_CONFIRMED":"MANAGER_CONFIRMED";
        } else throw invalidTransition();
        if(next==Status.CLOSED) { sla.stop(id,"CLOSED",actor,false); repository.close(id,reason); closure.cancel(id); }
        else { sla.start(id,false); if(trim(request.publicNote())!=null) sla.publicResponse(id,actor); repository.changeStatus(id,next); }
        repository.history(locked,next,reason,trim(request.publicNote()),actor.id());
        notifications.record(id,STATUS_CHANGED_PUBLIC,null);
        log(actor,id,"COMPLAINT_STATUS_CHANGED",Map.of("from",locked.status().name(),"to",next.name()));
        return repository.detail(scope,id,null).orElseThrow(WorkflowService::missing);
    }

    @Transactional
    public Detail resolve(Actor actor,UUID id,ResolutionRequest request) {
        requireRole(actor,Role.OFFICER);
        Scope scope=scope(actor);
        Locked locked=repository.lock(scope,id).orElseThrow(WorkflowService::missing);
        checkVersion(locked,request.version());
        if(locked.status()!=Status.IN_PROGRESS) throw invalidTransition();
        String summary=trim(request.summary()),action=trim(request.actionTaken());
        if(summary==null||action==null) throw invalid("Resolution summary and action taken are required.");
        sla.stop(id,"RESOLVED",actor,true);
        repository.resolve(id,summary,action); closure.schedule(id);
        communication.archiveResolution(id);
        notifications.record(id,RESOLVED,null);
        repository.history(locked,Status.RESOLVED,"RESOLVED_BY_OFFICER",summary,actor.id());
        log(actor,id,"COMPLAINT_RESOLVED",Map.of());
        return repository.detail(scope,id,null).orElseThrow(WorkflowService::missing);
    }
    @Transactional(readOnly=true)
    public ClosureService.Schedule closureSchedule(Actor actor,UUID id){
        scopedDetail(scope(actor),id);
        return closure.current(id);
    }
    @Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ)
    public Dashboard dashboard(Actor actor) {
        return repository.dashboard(scope(actor));
    }

    private Detail scopedDetail(Scope scope,UUID id) {
        return repository.detail(scope,id,null).orElseThrow(WorkflowService::missing);
    }
    private Locked checked(Scope scope,UUID id,long version) {
        Locked locked=repository.lock(scope,id).orElseThrow(WorkflowService::missing);
        checkVersion(locked,version);
        return locked;
    }
    private static String required(String text) {
        String value=trim(text);
        if(value==null) throw invalid("A message or reason is required.");
        return value;
    }
    private static boolean terminal(Status status) {
        return status==Status.CLOSED||status==Status.REJECTED||status==Status.RESOLVED;
    }

    @Transactional(isolation=Isolation.REPEATABLE_READ)
    public Conversation conversation(Actor actor,UUID id,int page) {
        if(page<0||page>10000) throw invalid("Invalid page.");
        scopedDetail(scope(actor),id);
        if(actor.role()==Role.SUPER_ADMIN) log(actor,id,"COMPLAINT_MESSAGES_VIEWED",Map.of());
        return new Conversation(communication.messages(id,false,page),communication.clarification(id).orElse(null));
    }
    @Transactional(isolation=Isolation.REPEATABLE_READ)
    public MessagePage notes(Actor actor,UUID id,int page) {
        requireRole(actor,Role.OFFICER,Role.MANAGER,Role.SUPER_ADMIN);
        if(page<0||page>10000) throw invalid("Invalid page.");
        scopedDetail(scope(actor),id);
        if(actor.role()==Role.SUPER_ADMIN) log(actor,id,"COMPLAINT_NOTES_VIEWED",Map.of());
        return communication.messages(id,true,page);
    }
    @Transactional
    public void postMessage(Actor actor,UUID id,MessageRequest request,boolean internal) {
        if(internal) requireRole(actor,Role.OFFICER,Role.MANAGER);
        else requireRole(actor,Role.CITIZEN,Role.OFFICER,Role.MANAGER);
        Scope scope=scope(actor);
        Locked locked=repository.lock(scope,id).orElseThrow(WorkflowService::missing);
        String body=required(request.body());
        if(terminal(locked.status())) throw invalidTransition();
        if(internal) {
            communication.addNote(id,actor,body);
            log(actor,id,"INTERNAL_NOTE_ADDED",Map.of());
        } else {
            boolean citizen=actor.role()==Role.CITIZEN;
            communication.addMessage(id,actor,citizen?"CITIZEN_MESSAGE":"PUBLIC_UPDATE",body);
            if(!citizen) sla.publicResponse(id,actor);
            notifications.record(id,citizen?CITIZEN_MESSAGE:PUBLIC_UPDATE,null);
            log(actor,id,"PUBLIC_MESSAGE_ADDED",Map.of());
        }
    }

    @Transactional
    public Detail clarify(Actor actor,UUID id,ClarificationRequest request) {
        requireRole(actor,Role.OFFICER,Role.MANAGER);
        Scope scope=scope(actor);
        Locked locked=checked(scope,id,request.version());
        if(!((actor.role()==Role.MANAGER&&locked.status()==Status.UNDER_REVIEW)||
            (actor.role()==Role.OFFICER&&Set.of(Status.ASSIGNED,Status.IN_PROGRESS).contains(locked.status())))) throw invalidTransition();
        if(request.dueDate()!=null&&request.dueDate().isBefore(LocalDate.now(clock.withZone(ZoneId.of("Asia/Kolkata")))))
            throw invalid("The clarification due date cannot be in the past.");
        UUID message=communication.addMessage(id,actor,"CLARIFICATION_REQUEST",required(request.body()));
        communication.requestClarification(locked,message,request.dueDate());
        sla.publicResponse(id,actor);
        sla.pause(id,actor);
        repository.changeStatus(id,Status.WAITING_FOR_CITIZEN);
        repository.history(locked,Status.WAITING_FOR_CITIZEN,"CLARIFICATION_REQUESTED",null,actor.id());
        notifications.record(id,CLARIFICATION_REQUESTED,null);
        log(actor,id,"CLARIFICATION_REQUESTED",Map.of());
        return scopedDetail(scope,id);
    }
    @Transactional
    public Detail reply(Actor actor,UUID id,ReplyRequest request,boolean resume) {
        if(resume) requireRole(actor,Role.OFFICER,Role.MANAGER); else requireRole(actor,Role.CITIZEN);
        Scope scope=scope(actor);
        Locked locked=checked(scope,id,request.version());
        if(locked.status()!=Status.WAITING_FOR_CITIZEN) throw invalidTransition();
        Clarification clarification=communication.clarification(id).orElseThrow(WorkflowService::invalidTransition);
        Status next=locked.assigneeId()==null?Status.UNDER_REVIEW:clarification.previousStatus();
        UUID message=communication.addMessage(id,actor,resume?"CLARIFICATION_RESUMED":"CLARIFICATION_REPLY",required(request.body()));
        communication.finishClarification(clarification.id(),resume?"RESUMED":"REPLIED",message);
        if(resume) sla.publicResponse(id,actor);
        sla.resume(id,actor);
        repository.changeStatus(id,next);
        repository.history(locked,next,resume?"CLARIFICATION_RESUMED":"CLARIFICATION_RECEIVED",null,actor.id());
        notifications.record(id,STATUS_CHANGED_PUBLIC,null);
        if(!resume) notifications.record(id,CLARIFICATION_RECEIVED,null);
        log(actor,id,resume?"CLARIFICATION_RESUMED":"CLARIFICATION_RECEIVED",Map.of());
        return scopedDetail(scope,id);
    }
    @Transactional
    public Detail reject(Actor actor,UUID id,RejectionRequest request) {
        requireRole(actor,Role.MANAGER,Role.OFFICER);
        Scope scope=scope(actor);
        Locked locked=checked(scope,id,request.version());
        if(!((actor.role()==Role.MANAGER&&locked.status()==Status.UNDER_REVIEW)||
                (actor.role()==Role.OFFICER&&locked.status()==Status.IN_PROGRESS))) throw invalidTransition();
        if(!Set.of("OUTSIDE_JURISDICTION","DUPLICATE","INSUFFICIENT_INFORMATION","INVALID_COMPLAINT","OTHER").contains(request.reasonCode()))
            throw invalid("Choose a valid rejection reason.");
        sla.stop(id,"REJECTED",actor,true);
        repository.changeStatus(id,Status.REJECTED);
        repository.history(locked,Status.REJECTED,request.reasonCode(),required(request.explanation()),actor.id());
        notifications.record(id,STATUS_CHANGED_PUBLIC,null);
        log(actor,id,"COMPLAINT_REJECTED",Map.of("reasonCode",request.reasonCode()));
        return scopedDetail(scope,id);
    }
    @Transactional
    public Detail reopen(Actor actor,UUID id,ReasonRequest request) {
        requireRole(actor,Role.CITIZEN,Role.MANAGER,Role.SUPER_ADMIN);
        Scope scope=scope(actor);
        Locked locked=checked(scope,id,request.version());
        if(locked.status()!=Status.RESOLVED&&locked.status()!=Status.CLOSED) throw invalidTransition();
        Detail original=scopedDetail(scope,id);
        if(actor.role()==Role.CITIZEN&&(original.resolvedAt()==null||original.citizenReopenCount()>=2||
            clock.instant().isAfter(original.resolvedAt().plus(Duration.ofDays(14)))))
            throw ApiException.conflict("REOPEN_NOT_ELIGIBLE","Citizen reopening is limited to 14 days from resolution and two reopenings.");
        String reason=required(request.reason());
        closure.cancel(id); repository.reopen(id,actor.role()==Role.CITIZEN);
        sla.start(id,true);
        repository.history(locked,Status.REOPENED,"COMPLAINT_REOPENED",reason,actor.id());
        notifications.record(id,REOPENED,locked.assigneeId());
        notifications.record(id,STATUS_CHANGED_PUBLIC,null);
        log(actor,id,"COMPLAINT_REOPENED",Map.of("previousCycle",original.resolutionCycle()));
        return scopedDetail(scope,id);
    }
    @Transactional(isolation=Isolation.REPEATABLE_READ)
    public List<ResolutionCycle> resolutions(Actor actor,UUID id) {
        scopedDetail(scope(actor),id);
        if(actor.role()==Role.SUPER_ADMIN) log(actor,id,"COMPLAINT_RESOLUTIONS_VIEWED",Map.of());
        return communication.resolutions(id);
    }
    @Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ)
    public FeedbackState feedback(Actor actor,UUID id) {
        requireRole(actor,Role.CITIZEN);
        Detail detail=scopedDetail(scope(actor),id);
        return feedbackState(id,detail);
    }
    private FeedbackState feedbackState(UUID id,Detail detail) {
        Feedback existing=communication.feedback(id,detail.resolutionCycle()).orElse(null);
        return new FeedbackState(detail.resolutionCycle(),existing==null&&detail.resolvedAt()!=null&&
            Set.of("RESOLVED","CLOSED").contains(detail.complaint().status()),existing);
    }
    @Transactional
    public FeedbackState submitFeedback(Actor actor,UUID id,FeedbackRequest request) {
        requireRole(actor,Role.CITIZEN);
        Scope scope=scope(actor);
        checked(scope,id,request.version());
        Detail detail=scopedDetail(scope,id);
        if(!feedbackState(id,detail).canSubmit()) throw ApiException.conflict("FEEDBACK_NOT_AVAILABLE","Feedback is only available once per completed resolution cycle.");
        communication.saveFeedback(id,detail.resolutionCycle(),actor.id(),request.rating(),trim(request.comment()));
        log(actor,id,"FEEDBACK_SUBMITTED",Map.of("cycle",detail.resolutionCycle(),"rating",request.rating()));
        return feedbackState(id,detail);
    }
    @Transactional(isolation=Isolation.REPEATABLE_READ)
    public SlaModels.View slaView(Actor actor,UUID id) {
        scopedDetail(scope(actor),id);
        if(actor.role()==Role.SUPER_ADMIN) log(actor,id,"COMPLAINT_SLA_VIEWED",Map.of());
        return sla.current(id,actor.role()!=Role.CITIZEN);
    }
    @Transactional(isolation=Isolation.REPEATABLE_READ)
    public SlaRepository.MonitorPage slaMonitor(Actor actor,String filter,int page) {
        requireRole(actor,Role.OFFICER,Role.MANAGER,Role.SUPER_ADMIN);
        SlaRepository.MonitorPage result=sla.monitor(scope(actor),filter,page);
        if(actor.role()==Role.SUPER_ADMIN) for(var item:result.items()) log(actor,item.id(),"COMPLAINT_SLA_VIEWED",Map.of());
        return result;
    }
    @Transactional
    public SlaModels.View escalate(Actor actor,UUID id,ReasonRequest request) {
        requireRole(actor,Role.MANAGER);
        Scope scope=scope(actor); checked(scope,id,request.version());
        sla.manualEscalate(id,actor,required(request.reason()));
        // Bump only for a manual operation so stale forms cannot escalate twice.
        repository.bumpVersion(id);
        return sla.current(id,true);
    }
    @Transactional
    public Detail priority(Actor actor,UUID id,SlaModels.PriorityRequest request) {
        requireRole(actor,Role.MANAGER);
        Scope scope=scope(actor); checked(scope,id,request.version());
        sla.priority(id,actor,request.priority(),required(request.reason()));
        return scopedDetail(scope,id);
    }
    @Transactional
    public SlaModels.Configuration slaConfig(Actor actor) {
        requireRole(actor,Role.SUPER_ADMIN);scope(actor);return sla.configuration();
    }
    @Transactional
    public SlaModels.Configuration editSlaPolicy(Actor actor,UUID id,SlaModels.PolicyEdit request) {
        requireRole(actor,Role.SUPER_ADMIN);scope(actor);return sla.editPolicy(id,request,actor);
    }
    @Transactional
    public SlaModels.Configuration editSlaCalendar(Actor actor,SlaModels.CalendarEdit request) {
        requireRole(actor,Role.SUPER_ADMIN);scope(actor);return sla.editCalendar(request,actor);
    }
    private void log(Actor actor,UUID id,String event,Map<String,Object> details) {
        audit.record(event,actor.id(),actor.role().name(),"COMPLAINT",id.toString(),AuditService.SUCCESS,null,details);
    }
}
