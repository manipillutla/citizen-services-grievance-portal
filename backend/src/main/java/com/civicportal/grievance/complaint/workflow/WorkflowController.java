package com.civicportal.grievance.complaint.workflow;

import static com.civicportal.grievance.complaint.workflow.WorkflowModels.*;
import com.civicportal.grievance.sla.SlaModels;
import com.civicportal.grievance.sla.SlaRepository;

import java.util.List;
import java.util.UUID;
import com.civicportal.grievance.common.web.ApiException;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class WorkflowController {
    private final WorkflowService service;
    public WorkflowController(WorkflowService service) { this.service=service; }

    private static Actor actor(Jwt jwt,Role role) {
        List<String> roles=jwt.getClaimAsStringList("roles");
        if(roles==null||!roles.contains(role.name())) throw ApiException.forbidden("ACCESS_DENIED","You do not have this role.");
        return new Actor(UUID.fromString(jwt.getSubject()),role);
    }
    private static Actor view(Jwt jwt,Role requested) {
        if(requested!=null) return actor(jwt,requested);
        List<String> roles=jwt.getClaimAsStringList("roles");
        if(roles!=null) for(Role role:List.of(Role.SUPER_ADMIN,Role.MANAGER,Role.OFFICER,Role.CITIZEN))
            if(roles.contains(role.name())) return actor(jwt,role);
        throw ApiException.forbidden("ACCESS_DENIED","Your account does not have a complaint role.");
    }
    @GetMapping("/admin/complaints")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public QueuePage adminQueue(@AuthenticationPrincipal Jwt jwt,@RequestParam(required=false) String q,
        @RequestParam(required=false) Status status,@RequestParam(required=false) String priority,
        @RequestParam(required=false) UUID categoryId,@RequestParam(required=false) Boolean unassigned,
        @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) {
        return service.queue(actor(jwt,Role.SUPER_ADMIN),null,new Filter(q,status,priority,categoryId,unassigned,page,size));
    }
    @GetMapping("/work-queue/mine")
    @PreAuthorize("hasRole('OFFICER')")
    public QueuePage officerQueue(@AuthenticationPrincipal Jwt jwt,@RequestParam(required=false) String q,
        @RequestParam(required=false) Status status,@RequestParam(required=false) String priority,
        @RequestParam(required=false) UUID categoryId,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) {
        return service.queue(actor(jwt,Role.OFFICER),null,new Filter(q,status,priority,categoryId,null,page,size));
    }
    @GetMapping("/departments/{id}/queue")
    @PreAuthorize("hasRole('MANAGER')")
    public QueuePage managerQueue(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@RequestParam(required=false) String q,
        @RequestParam(required=false) Status status,@RequestParam(required=false) String priority,
        @RequestParam(required=false) UUID categoryId,@RequestParam(required=false) Boolean unassigned,
        @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) {
        return service.queue(actor(jwt,Role.MANAGER),id,new Filter(q,status,priority,categoryId,unassigned,page,size));
    }
    @GetMapping("/complaints/mine")
    @PreAuthorize("hasRole('CITIZEN')")
    public QueuePage citizenQueue(@AuthenticationPrincipal Jwt jwt,@RequestParam(required=false) String q,
        @RequestParam(required=false) Status status,@RequestParam(required=false) UUID categoryId,
        @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) {
        return service.queue(actor(jwt,Role.CITIZEN),null,new Filter(q,status,null,categoryId,null,page,size));
    }
    @GetMapping("/complaints/{id}")
    @PreAuthorize("hasAnyRole('CITIZEN','OFFICER','MANAGER','SUPER_ADMIN')")
    public Detail detail(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@RequestParam(required=false) Role view) {
        return service.detail(view(jwt,view),id,null);
    }
    @GetMapping("/complaints/by-reference/{reference}")
    @PreAuthorize("hasAnyRole('CITIZEN','OFFICER','MANAGER','SUPER_ADMIN')")
    public Detail reference(@AuthenticationPrincipal Jwt jwt,@PathVariable String reference,@RequestParam(required=false) Role view) {
        return service.detail(view(jwt,view),null,reference);
    }
    @GetMapping("/complaints/{id}/history")
    @PreAuthorize("hasAnyRole('CITIZEN','OFFICER','MANAGER','SUPER_ADMIN')")
    public List<HistoryItem> history(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@RequestParam(required=false) Role view) {
        return service.history(view(jwt,view),id);
    }
    @GetMapping("/departments/{id}/officers")
    @PreAuthorize("hasAnyRole('MANAGER','SUPER_ADMIN')")
    public List<Officer> officers(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@RequestParam(required=false) Role view) {
        return service.officers(view(jwt,view),id);
    }
    @PostMapping({"/complaints/{id}/assignments","/complaints/{id}/assign"})
    @PreAuthorize("hasAnyRole('MANAGER','SUPER_ADMIN')")
    public Detail assign(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@RequestParam(required=false) Role view,
                         @Valid @RequestBody AssignmentRequest request) {
        return service.assign(view(jwt,view),id,request);
    }
    @PostMapping("/complaints/{id}/reroute")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Detail reroute(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@Valid @RequestBody RerouteRequest request){
        return service.reroute(actor(jwt,Role.SUPER_ADMIN),id,request);
    }
    @PostMapping("/complaints/{id}/transitions")
    @PreAuthorize("hasAnyRole('OFFICER','CITIZEN','MANAGER','SUPER_ADMIN')")
    public Detail transition(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@RequestParam(required=false) Role view,
                             @Valid @RequestBody TransitionRequest request) {
        return service.transition(view(jwt,view),id,request);
    }
    @PostMapping("/complaints/{id}/resolve")
    @PreAuthorize("hasRole('OFFICER')")
    public Detail resolve(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@Valid @RequestBody ResolutionRequest request) {
        return service.resolve(actor(jwt,Role.OFFICER),id,request);
    }

    @GetMapping("/dashboard")
    public Dashboard dashboard(@AuthenticationPrincipal Jwt jwt,@RequestParam(required=false) Role view) {
        return service.dashboard(view(jwt,view));
    }
    @GetMapping("/complaints/{id}/messages")
    public Conversation messages(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@RequestParam(required=false) Role view,
                                 @RequestParam(defaultValue="0") int page) { return service.conversation(view(jwt,view),id,page); }
    @PostMapping("/complaints/{id}/messages")
    @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void message(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@RequestParam(required=false) Role view,
                        @Valid @RequestBody MessageRequest request) { service.postMessage(view(jwt,view),id,request,false); }
    @GetMapping("/complaints/{id}/internal-notes")
    @PreAuthorize("hasAnyRole('OFFICER','MANAGER','SUPER_ADMIN')")
    public MessagePage notes(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@RequestParam(required=false) Role view,
                            @RequestParam(defaultValue="0") int page) { return service.notes(view(jwt,view),id,page); }
    @PostMapping("/complaints/{id}/internal-notes")
    @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('OFFICER','MANAGER','SUPER_ADMIN')")
    public void note(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@RequestParam(required=false) Role view,
                     @Valid @RequestBody MessageRequest request) { service.postMessage(view(jwt,view),id,request,true); }
    @PostMapping("/complaints/{id}/clarification")
    @PreAuthorize("hasAnyRole('MANAGER','OFFICER')")
    public Detail clarify(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@RequestParam(required=false) Role view,
                         @Valid @RequestBody ClarificationRequest request) { return service.clarify(view(jwt,view),id,request); }
    @PostMapping("/complaints/{id}/clarification/reply")
    @PreAuthorize("hasRole('CITIZEN')")
    public Detail reply(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@Valid @RequestBody ReplyRequest request) {
        return service.reply(actor(jwt,Role.CITIZEN),id,request,false);
    }
    @PostMapping("/complaints/{id}/clarification/resume")
    @PreAuthorize("hasAnyRole('MANAGER','OFFICER')")
    public Detail resume(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@RequestParam(required=false) Role view,
                         @Valid @RequestBody ReplyRequest request) { return service.reply(view(jwt,view),id,request,true); }
    @PostMapping("/complaints/{id}/reject")
    @PreAuthorize("hasAnyRole('MANAGER','OFFICER')")
    public Detail reject(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@RequestParam(required=false) Role view,
                         @Valid @RequestBody RejectionRequest request) { return service.reject(view(jwt,view),id,request); }
    @PostMapping("/complaints/{id}/reopen")
    @PreAuthorize("hasAnyRole('CITIZEN','MANAGER','SUPER_ADMIN')")
    public Detail reopen(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@RequestParam(required=false) Role view,
                         @Valid @RequestBody ReasonRequest request) { return service.reopen(view(jwt,view),id,request); }
    @GetMapping("/complaints/{id}/resolutions")
    public List<ResolutionCycle> resolutions(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@RequestParam(required=false) Role view) {
        return service.resolutions(view(jwt,view),id);
    }
    @GetMapping("/complaints/{id}/feedback")
    @PreAuthorize("hasRole('CITIZEN')")
    public FeedbackState feedback(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id) {
        return service.feedback(actor(jwt,Role.CITIZEN),id);
    }
    @PostMapping("/complaints/{id}/feedback")
    @PreAuthorize("hasRole('CITIZEN')")
    public FeedbackState submitFeedback(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@Valid @RequestBody FeedbackRequest request) {
        return service.submitFeedback(actor(jwt,Role.CITIZEN),id,request);
    }

    @GetMapping("/complaints/{id}/closure-schedule")
    @PreAuthorize("hasAnyRole('CITIZEN','OFFICER','MANAGER','SUPER_ADMIN')")
    public org.springframework.http.ResponseEntity<com.civicportal.grievance.notification.ClosureService.Schedule> closureSchedule(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@RequestParam(required=false) Role view){
        var schedule=service.closureSchedule(view(jwt,view),id);
        return schedule==null?org.springframework.http.ResponseEntity.noContent().build():org.springframework.http.ResponseEntity.ok(schedule);
    }
    @GetMapping("/complaints/{id}/sla")
    public org.springframework.http.ResponseEntity<SlaModels.View> sla(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@RequestParam(required=false) Role view) {
        SlaModels.View result=service.slaView(view(jwt,view),id);
        return result==null?org.springframework.http.ResponseEntity.noContent().build():org.springframework.http.ResponseEntity.ok(result);
    }
    @GetMapping("/sla/monitor")
    @PreAuthorize("hasAnyRole('OFFICER','MANAGER','SUPER_ADMIN')")
    public SlaRepository.MonitorPage monitor(@AuthenticationPrincipal Jwt jwt,@RequestParam(required=false) Role view,
        @RequestParam(defaultValue="ALL") String filter,@RequestParam(defaultValue="0") int page) {return service.slaMonitor(view(jwt,view),filter,page);}
    @PostMapping("/complaints/{id}/sla/escalate")
    @PreAuthorize("hasRole('MANAGER')")
    public SlaModels.View escalate(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@Valid @RequestBody ReasonRequest request) {
        return service.escalate(actor(jwt,Role.MANAGER),id,request);
    }
    @PostMapping("/complaints/{id}/priority")
    @PreAuthorize("hasRole('MANAGER')")
    public Detail priority(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@Valid @RequestBody SlaModels.PriorityRequest request) {
        return service.priority(actor(jwt,Role.MANAGER),id,request);
    }
    @GetMapping("/admin/sla/config")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public SlaModels.Configuration slaConfig(@AuthenticationPrincipal Jwt jwt) {return service.slaConfig(actor(jwt,Role.SUPER_ADMIN));}
    @PutMapping("/admin/sla/policies/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public SlaModels.Configuration editPolicy(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@Valid @RequestBody SlaModels.PolicyEdit request) {
        return service.editSlaPolicy(actor(jwt,Role.SUPER_ADMIN),id,request);
    }
    @PutMapping("/admin/sla/calendar")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public SlaModels.Configuration editCalendar(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody SlaModels.CalendarEdit request) {
        return service.editSlaCalendar(actor(jwt,Role.SUPER_ADMIN),request);
    }
}
