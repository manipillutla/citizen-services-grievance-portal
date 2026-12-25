package com.civicportal.grievance.complaint.workflow;

import static com.civicportal.grievance.complaint.workflow.WorkflowModels.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Optional;
import java.util.UUID;
import com.civicportal.grievance.audit.AuditService;
import com.civicportal.grievance.common.web.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WorkflowServiceTest {
    final WorkflowRepository repository=mock(WorkflowRepository.class);
    final AuditService audit=mock(AuditService.class);
    final WorkflowService service=new WorkflowService(repository,audit,mock(CommunicationRepository.class),mock(com.civicportal.grievance.notification.NotificationService.class),java.time.Clock.systemUTC(),mock(com.civicportal.grievance.sla.SlaService.class),mock(com.civicportal.grievance.notification.ClosureService.class));
    final UUID department=UUID.randomUUID(),id=UUID.randomUUID(),officer=UUID.randomUUID();
    final Actor manager=new Actor(UUID.randomUUID(),Role.MANAGER);
    final Scope scope=new Scope(manager,department);

    @BeforeEach void setup() {
        when(repository.hasActiveRole(manager)).thenReturn(true);
        when(repository.activeDepartment(manager)).thenReturn(Optional.of(department));
    }
    @Test void managerCannotReadAnotherDepartment() {
        ApiException error=assertThrows(ApiException.class,()->service.queue(manager,UUID.randomUUID(),
            new Filter(null,null,null,null,null,0,20)));
        assertEquals(403,error.status());
        verify(repository,never()).queue(any(),any());
    }
    @Test void staleVersionCannotAssign() {
        when(repository.lock(scope,id)).thenReturn(Optional.of(new Locked(id,department,null,Status.UNDER_REVIEW,2)));
        ApiException error=assertThrows(ApiException.class,()->service.assign(manager,id,new AssignmentRequest(officer,1L,null)));
        assertEquals("VERSION_CONFLICT",error.code());
        verify(repository,never()).assign(any(),any(),any(),any());
    }
    @Test void reassignmentNeedsReason() {
        when(repository.lock(scope,id)).thenReturn(Optional.of(new Locked(id,department,UUID.randomUUID(),Status.IN_PROGRESS,2)));
        ApiException error=assertThrows(ApiException.class,()->service.assign(manager,id,new AssignmentRequest(officer,2L,"  ")));
        assertEquals(400,error.status());
        verify(repository,never()).assign(any(),any(),any(),any());
    }
    @Test void ineligibleOfficerCannotBeAssigned() {
        when(repository.lock(scope,id)).thenReturn(Optional.of(new Locked(id,department,null,Status.UNDER_REVIEW,0)));
        when(repository.eligibleOfficer(department,officer)).thenReturn(false);
        assertEquals(400,assertThrows(ApiException.class,()->service.assign(manager,id,new AssignmentRequest(officer,0L,null))).status());
        verify(repository,never()).assign(any(),any(),any(),any());
    }
    @Test void citizenCannotAssignEvenWithValidComplaintId() {
        Actor citizen=new Actor(UUID.randomUUID(),Role.CITIZEN);
        assertEquals(403,assertThrows(ApiException.class,()->service.assign(citizen,id,new AssignmentRequest(officer,0L,null))).status());
        verify(repository,never()).lock(any(),any());
    }
}
