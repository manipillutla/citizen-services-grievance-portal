package com.civicportal.grievance.complaint.workflow;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.Map;
import java.util.UUID;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Runs the actual REST, JWT, database and authorization flow against the disposable test database. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@EnabledIfEnvironmentVariable(named="RUN_DB_TESTS",matches="true")
class WorkflowIntegrationTest {
    private static final String PASSWORD="Test-Workflow-Strong-2026";
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcClient jdbc;
    @Autowired PasswordEncoder encoder;

    private record Account(UUID id,String token) {}
    private String login(String email) throws Exception {
        String body=mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(Map.of("email",email,"password",PASSWORD))))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body,"$.accessToken");
    }
    private UUID department(String code) { return jdbc.sql("select id from departments where code=:code").param("code",code).query(UUID.class).single(); }
    private Account staff(String role,UUID department) throws Exception {
        String email=UUID.randomUUID()+"@test.example";
        UUID id=jdbc.sql("insert into users(email,password_hash) values(:email,:hash) returning id")
            .param("email",email).param("hash",encoder.encode(PASSWORD)).query(UUID.class).single();
        jdbc.sql("insert into user_role_assignments(user_id,role_id,department_id) select :id,id,:department from roles where code=:role")
            .param("id",id).param("department",department).param("role",role).update();
        jdbc.sql("insert into department_memberships(user_id,department_id) values(:id,:department)")
            .param("id",id).param("department",department).update();
        return new Account(id,login(email));
    }
    private Account citizen() throws Exception {
        String email=UUID.randomUUID()+"@test.example";
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(Map.of("email",email,"password",PASSWORD,"displayName","Workflow Citizen"))))
            .andExpect(status().isCreated());
        UUID id=jdbc.sql("select id from users where email=:email").param("email",email).query(UUID.class).single();
        return new Account(id,login(email));
    }
    private ResultActions read(Account a,String path) throws Exception {
        return mvc.perform(get("/api/v1"+path).header("Authorization","Bearer "+a.token()));
    }
    private ResultActions write(Account a,String path,Map<String,Object> body) throws Exception {
        return mvc.perform(post("/api/v1"+path).header("Authorization","Bearer "+a.token())
            .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
    }

    @Test
    void onlySuperAdminCanCreateStaffAndNewStaffCanLogin() throws Exception {
        UUID roads=department("ROADS");
        String adminEmail=UUID.randomUUID()+"@test.example";
        UUID adminId=jdbc.sql("insert into users(email,password_hash) values(:email,:hash) returning id")
            .param("email",adminEmail).param("hash",encoder.encode(PASSWORD)).query(UUID.class).single();
        jdbc.sql("insert into user_role_assignments(user_id,role_id) select :id,id from roles where code='SUPER_ADMIN'")
            .param("id",adminId).update();
        Account admin=new Account(adminId,login(adminEmail)),citizen=citizen();
        String email=UUID.randomUUID()+"@test.example";
        var payload=Map.<String,Object>of("email",email,"password",PASSWORD,"role","OFFICER","departmentId",roads);
        write(citizen,"/admin/staff",payload).andExpect(status().isForbidden());
        write(admin,"/admin/staff",Map.of("email",email,"password",PASSWORD,"role","SUPER_ADMIN","departmentId",roads))
            .andExpect(status().isBadRequest());
        write(admin,"/admin/staff",payload).andExpect(status().isCreated())
            .andExpect(jsonPath("$.role").value("OFFICER"))
            .andExpect(jsonPath("$.departmentId").value(roads.toString()))
            .andExpect(jsonPath("$.password").doesNotExist()).andExpect(jsonPath("$.passwordHash").doesNotExist());
        write(admin,"/admin/staff",payload).andExpect(status().isConflict());
        read(citizen,"/admin/staff").andExpect(status().isForbidden());
        read(admin,"/admin/staff").andExpect(status().isOk());
        String token=login(email);
        UUID id=jdbc.sql("select id from users where email=:email").param("email",email).query(UUID.class).single();
        read(new Account(id,token),"/work-queue/mine").andExpect(status().isOk());
        read(new Account(id,token),"/admin/staff").andExpect(status().isForbidden());
        assertEquals(1L,jdbc.sql("select count(*) from audit_events where resource_id=:id and event_type='STAFF_ACCOUNT_CREATED'")
            .param("id",id.toString()).query(Long.class).single().longValue());
    }

    @Test
    void complaintLifeCycleIsRoleScopedAndTransactional() throws Exception {
        UUID roads=department("ROADS"),triage=department("TRIAGE");
        Account owner=citizen(),stranger=citizen(),manager=staff("MANAGER",roads),otherManager=staff("MANAGER",triage),
            first=staff("OFFICER",roads),second=staff("OFFICER",roads),outside=staff("OFFICER",triage);
        UUID category=jdbc.sql("select id from categories where code='ROAD'").query(UUID.class).single();
        UUID sub=jdbc.sql("select id from subcategories where code='ROAD_POTHOLE'").query(UUID.class).single();
        String created=mvc.perform(post("/api/v1/complaints").header("Authorization","Bearer "+owner.token())
            .header("Idempotency-Key",UUID.randomUUID().toString()).contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(Map.of("categoryId",category,"subcategoryId",sub,"title","Workflow test pothole",
                "description","A pothole in a synthetic road needs repair near the test park.","locality","Test park","streetOrLandmark","Test gate"))))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String id=JsonPath.read(created,"$.id"),ref=JsonPath.read(created,"$.referenceNumber");
        String path="/complaints/"+id;
        String managerQueue="/departments/"+roads+"/queue?q="+ref;
        mvc.perform(get("/api/v1/work-queue/mine")).andExpect(status().isUnauthorized());
        read(owner,"/work-queue/mine").andExpect(status().isForbidden());
        read(manager,managerQueue).andExpect(status().isOk()).andExpect(jsonPath("$.items[0].id").value(id));
        read(otherManager,managerQueue).andExpect(status().isForbidden());
        read(first,path).andExpect(status().isNotFound());
        read(stranger,path).andExpect(status().isNotFound());
        read(stranger,"/complaints/by-reference/"+ref).andExpect(status().isNotFound());
        read(stranger,path+"/history").andExpect(status().isNotFound());
        read(owner,"/complaints/mine?q="+ref).andExpect(status().isOk()).andExpect(jsonPath("$.items[0].id").value(id));
        read(manager,"/departments/"+roads+"/officers").andExpect(status().isOk())
            .andExpect(jsonPath("$[*].id",hasItem(first.id().toString())))
            .andExpect(jsonPath("$[*].id",not(hasItem(outside.id().toString()))));
        write(owner,path+"/assignments",Map.of("version",0,"officerId",first.id())).andExpect(status().isForbidden());
        write(otherManager,path+"/assignments",Map.of("version",0,"officerId",first.id())).andExpect(status().isNotFound());
        write(manager,path+"/assignments",Map.of("version",0,"officerId",outside.id())).andExpect(status().isBadRequest());
        write(manager,path+"/assignments",Map.of("version",0,"officerId",first.id())).andExpect(status().isOk())
            .andExpect(jsonPath("$.complaint.status").value("ASSIGNED")).andExpect(jsonPath("$.complaint.version").value(1));
        read(first,"/work-queue/mine?q="+ref+"&status=ASSIGNED").andExpect(status().isOk()).andExpect(jsonPath("$.items[0].id").value(id));
        read(second,"/work-queue/mine?q="+ref).andExpect(status().isOk()).andExpect(jsonPath("$.items").isEmpty());
        read(owner,path).andExpect(status().isOk()).andExpect(jsonPath("$.complaint.assigneeEmail").doesNotExist());
        write(first,path+"/transitions",Map.of("status","IN_PROGRESS","version",0)).andExpect(status().isConflict());
        write(second,path+"/transitions",Map.of("status","IN_PROGRESS","version",1)).andExpect(status().isNotFound());
        write(first,path+"/transitions",Map.of("status","IN_PROGRESS","version",1)).andExpect(status().isOk());
        write(manager,path+"/assignments",Map.of("version",2,"officerId",second.id())).andExpect(status().isBadRequest());
        write(manager,path+"/assignments",Map.of("version",2,"officerId",second.id(),"reason","Workload balancing")).andExpect(status().isOk())
            .andExpect(jsonPath("$.complaint.status").value("ASSIGNED"));
        read(first,path).andExpect(status().isNotFound());
        read(second,"/work-queue/mine?q="+ref).andExpect(status().isOk()).andExpect(jsonPath("$.items[0].id").value(id));
        write(second,path+"/resolve",Map.of("version",3,"summary","Fixed","actionTaken","Patched pothole")).andExpect(status().isConflict());
        write(second,path+"/transitions",Map.of("version",3,"status","IN_PROGRESS","publicNote","Inspection started")).andExpect(status().isOk());
        write(second,path+"/resolve",Map.of("version",4,"summary","Pothole repaired","actionTaken","Patched and inspected")).andExpect(status().isOk())
            .andExpect(jsonPath("$.complaint.status").value("RESOLVED"));
        read(owner,path+"/history").andExpect(status().isOk()).andExpect(jsonPath("$[*].toStatus",hasItem("RESOLVED")));
        read(owner,path).andExpect(status().isOk()).andExpect(jsonPath("$.resolutionSummary").value("Pothole repaired"));
        write(owner,path+"/transitions",Map.of("version",5,"status","CLOSED")).andExpect(status().isOk())
            .andExpect(jsonPath("$.complaint.status").value("CLOSED"));
        assertEquals(2L,jdbc.sql("select count(*) from complaint_assignments where complaint_id=cast(:id as uuid)")
            .param("id",id).query(Long.class).single().longValue());
        assertEquals(1L,jdbc.sql("select count(*) from complaint_assignments where complaint_id=cast(:id as uuid) and ended_at is not null")
            .param("id",id).query(Long.class).single().longValue());
        assertEquals(1L,jdbc.sql("select count(*) from complaints where id=cast(:id as uuid) and closed_at is not null and resolved_at is not null")
            .param("id",id).query(Long.class).single().longValue());
        assertEquals(1L,jdbc.sql("select count(*) from audit_events where resource_id=:id and event_type='COMPLAINT_REASSIGNED'")
            .param("id",id).query(Long.class).single().longValue());
    }

    private String submit(Account owner) throws Exception {
        UUID category=jdbc.sql("select id from categories where code='ROAD'").query(UUID.class).single();
        UUID sub=jdbc.sql("select id from subcategories where code='ROAD_POTHOLE'").query(UUID.class).single();
        String created=mvc.perform(post("/api/v1/complaints").header("Authorization","Bearer "+owner.token())
            .header("Idempotency-Key",UUID.randomUUID().toString()).contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(Map.of("categoryId",category,"subcategoryId",sub,"title","Communication test",
                "description","A synthetic pothole needs repair near the test park.","locality","Test park","streetOrLandmark","Test gate"))))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(created,"$.id");
    }
    private Account admin() throws Exception {
        String email=UUID.randomUUID()+"@test.example";
        UUID id=jdbc.sql("insert into users(email,password_hash) values(:email,:hash) returning id").param("email",email)
            .param("hash",encoder.encode(PASSWORD)).query(UUID.class).single();
        jdbc.sql("insert into user_role_assignments(user_id,role_id) select :id,id from roles where code='SUPER_ADMIN'").param("id",id).update();
        return new Account(id,login(email));
    }

    @Test void clarificationConversationAndNotesAreScopedAndRestorePriorStatus() throws Exception {
        UUID roads=department("ROADS");
        Account owner=citizen(), stranger=citizen(), manager=staff("MANAGER",roads), officer=staff("OFFICER",roads),
            outside=staff("MANAGER",department("TRIAGE")), admin=admin();
        String id=submit(owner),p="/complaints/"+id;
        write(outside,p+"/clarification",Map.of("version",0,"body","Outside request")).andExpect(status().isNotFound());
        write(owner,p+"/clarification",Map.of("version",0,"body","Cannot request")).andExpect(status().isForbidden());
        write(manager,p+"/clarification",Map.of("version",0,"body","Where is the pothole?"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.complaint.status").value("WAITING_FOR_CITIZEN"));
        read(owner,p+"/messages").andExpect(status().isOk()).andExpect(jsonPath("$.clarification.question").value("Where is the pothole?"));
        read(stranger,p+"/messages").andExpect(status().isNotFound());
        write(manager,p+"/internal-notes",Map.of("body","Private staff text")).andExpect(status().isNoContent());
        read(owner,p+"/internal-notes").andExpect(status().isForbidden());
        read(manager,p+"/internal-notes").andExpect(status().isOk()).andExpect(jsonPath("$.items[0].body").value("Private staff text"));
        read(owner,p+"/messages").andExpect(status().isOk()).andExpect(jsonPath("$.messages.items[*].body",not(hasItem("Private staff text"))));
        write(stranger,p+"/clarification/reply",Map.of("version",1,"body","Wrong citizen")).andExpect(status().isNotFound());
        write(owner,p+"/clarification/reply",Map.of("version",0,"body","Stale")).andExpect(status().isConflict());
        write(owner,p+"/clarification/reply",Map.of("version",1,"body","At the gate")).andExpect(status().isOk())
            .andExpect(jsonPath("$.complaint.status").value("UNDER_REVIEW"));
        write(owner,p+"/clarification/reply",Map.of("version",2,"body","Duplicate reply")).andExpect(status().isConflict());
        write(manager,p+"/assignments",Map.of("version",2,"officerId",officer.id())).andExpect(status().isOk());
        write(officer,p+"/clarification",Map.of("version",3,"body","Which lane?")).andExpect(status().isOk());
        write(owner,p+"/clarification/reply",Map.of("version",4,"body","Left lane")).andExpect(status().isOk())
            .andExpect(jsonPath("$.complaint.status").value("ASSIGNED"));
        write(officer,p+"/transitions",Map.of("version",5,"status","IN_PROGRESS")).andExpect(status().isOk());
        write(officer,p+"/clarification",Map.of("version",6,"body","Any further details?")).andExpect(status().isOk());
        write(manager,p+"/clarification/resume",Map.of("version",7,"body","Inspection confirmed location")).andExpect(status().isOk())
            .andExpect(jsonPath("$.complaint.status").value("IN_PROGRESS"));
        write(officer,p+"/messages",Map.of("body","Public work update")).andExpect(status().isNoContent());
        read(owner,p+"/messages").andExpect(status().isOk()).andExpect(jsonPath("$.messages.items[*].body",hasItem("Public work update")));
        write(admin,p+"/messages",Map.of("body","Not permitted")).andExpect(status().isForbidden());
        write(admin,p+"/internal-notes",Map.of("body","Not permitted")).andExpect(status().isForbidden());
        read(admin,p+"/internal-notes").andExpect(status().isOk());
        read(admin,"/admin/complaints?q=Communication test").andExpect(status().isOk());
        read(owner,"/admin/complaints").andExpect(status().isForbidden());
        read(owner,"/admin/audit").andExpect(status().isForbidden());
        read(admin,"/admin/audit?resourceId="+id+"&event=COMPLAINT_NOTES_VIEWED").andExpect(status().isOk())
            .andExpect(jsonPath("$.items[0].eventType").value("COMPLAINT_NOTES_VIEWED"))
            .andExpect(jsonPath("$.items[0].details").doesNotExist());
        read(admin,"/dashboard?view=SUPER_ADMIN").andExpect(status().isOk()).andExpect(jsonPath("$.activeAccounts").isNumber())
            .andExpect(jsonPath("$.byDepartment").isMap());
        assertEquals(1L,jdbc.sql("select count(*) from audit_events where resource_id=:id and event_type='COMPLAINT_NOTES_VIEWED'").param("id",id).query(Long.class).single().longValue());
        read(owner,"/dashboard?view=CITIZEN").andExpect(status().isOk()).andExpect(jsonPath("$.statusCounts.IN_PROGRESS").value(1));
        read(stranger,"/dashboard?view=CITIZEN").andExpect(status().isOk()).andExpect(jsonPath("$.statusCounts.IN_PROGRESS").value(0));
        read(officer,"/dashboard?view=OFFICER").andExpect(status().isOk()).andExpect(jsonPath("$.statusCounts.IN_PROGRESS").value(1));
        read(manager,"/dashboard?view=MANAGER").andExpect(status().isOk()).andExpect(jsonPath("$.workload[*].activeComplaints",hasItem(1)));
        read(outside,"/dashboard?view=MANAGER").andExpect(status().isOk()).andExpect(jsonPath("$.statusCounts.IN_PROGRESS").value(0));
        String inbox=read(owner,"/notifications").andExpect(status().isOk()).andExpect(jsonPath("$.items[*].eventType",hasItem("CLARIFICATION_REQUESTED")))
            .andReturn().getResponse().getContentAsString();
        String notification=JsonPath.read(inbox,"$.items[0].id");
        String preview=JsonPath.read(inbox,"$.items[0].preview");
        org.junit.jupiter.api.Assertions.assertFalse(preview.contains("Public work update"));
        read(officer,"/notifications").andExpect(status().isOk()).andExpect(jsonPath("$.items[*].eventType",hasItem("CLARIFICATION_RECEIVED")));
        write(stranger,"/notifications/"+notification+"/read",Map.of()).andExpect(status().isNotFound());
        write(owner,"/notifications/"+notification+"/read",Map.of()).andExpect(status().isNoContent());
        write(owner,"/notifications/"+notification+"/read",Map.of()).andExpect(status().isNoContent());
        write(owner,"/notifications/read-all",Map.of()).andExpect(status().isNoContent());
        read(owner,"/notifications?unread=true").andExpect(status().isOk()).andExpect(jsonPath("$.unreadCount").value(0)).andExpect(jsonPath("$.items").isEmpty());
    }

    @Test void reopenAndFeedbackHaveIndependentResolutionCyclesAndLimits() throws Exception {
        UUID roads=department("ROADS");
        Account owner=citizen(),stranger=citizen(),manager=staff("MANAGER",roads),officer=staff("OFFICER",roads),admin=admin();
        String id=submit(owner),p="/complaints/"+id;
        write(owner,p+"/feedback",Map.of("version",0,"rating",5)).andExpect(status().isConflict());
        write(manager,p+"/assignments",Map.of("version",0,"officerId",officer.id())).andExpect(status().isOk());
        write(officer,p+"/transitions",Map.of("version",1,"status","IN_PROGRESS")).andExpect(status().isOk());
        write(officer,p+"/resolve",Map.of("version",2,"summary","First repair","actionTaken","Filled pothole")).andExpect(status().isOk());
        read(owner,p+"/feedback").andExpect(status().isOk()).andExpect(jsonPath("$.canSubmit").value(true));
        read(stranger,p+"/feedback").andExpect(status().isNotFound());
        write(owner,p+"/feedback",Map.of("version",3,"rating",0)).andExpect(status().isBadRequest());
        write(owner,p+"/feedback",Map.of("version",3,"rating",4,"comment","Initial repair")).andExpect(status().isOk()).andExpect(jsonPath("$.feedback.cycle").value(1));
        write(owner,p+"/feedback",Map.of("version",3,"rating",4)).andExpect(status().isConflict());
        write(admin,p+"/transitions?view=SUPER_ADMIN",Map.of("version",3,"status","CLOSED")).andExpect(status().isBadRequest());
        write(admin,p+"/transitions?view=SUPER_ADMIN",Map.of("version",3,"status","CLOSED","publicNote","Confirmed repair")).andExpect(status().isOk());
        write(owner,p+"/reopen",Map.of("version",4,"reason","Problem returned")).andExpect(status().isOk())
            .andExpect(jsonPath("$.resolutionCycle").value(2)).andExpect(jsonPath("$.citizenReopenCount").value(1));
        read(officer,p).andExpect(status().isNotFound());
        read(manager,p+"/resolutions").andExpect(status().isOk()).andExpect(jsonPath("$[0].summary").value("First repair"));
        write(manager,p+"/assignments",Map.of("version",5,"officerId",officer.id())).andExpect(status().isOk());
        write(officer,p+"/transitions",Map.of("version",6,"status","IN_PROGRESS")).andExpect(status().isOk());
        write(officer,p+"/resolve",Map.of("version",7,"summary","Second repair","actionTaken","Resurfaced")).andExpect(status().isOk());
        write(owner,p+"/feedback",Map.of("version",8,"rating",5)).andExpect(status().isOk()).andExpect(jsonPath("$.feedback.cycle").value(2));
        write(owner,p+"/reopen",Map.of("version",8,"reason","Still an issue")).andExpect(status().isOk()).andExpect(jsonPath("$.citizenReopenCount").value(2));
        write(manager,p+"/assignments",Map.of("version",9,"officerId",officer.id())).andExpect(status().isOk());
        write(officer,p+"/transitions",Map.of("version",10,"status","IN_PROGRESS")).andExpect(status().isOk());
        write(officer,p+"/resolve",Map.of("version",11,"summary","Third repair","actionTaken","Inspected")).andExpect(status().isOk());
        write(owner,p+"/reopen",Map.of("version",12,"reason","Third attempt")).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("REOPEN_NOT_ELIGIBLE"));
        write(manager,p+"/reopen",Map.of("version",12,"reason","Exceptional review")).andExpect(status().isOk()).andExpect(jsonPath("$.resolutionCycle").value(4));
        read(owner,p+"/resolutions").andExpect(status().isOk()).andExpect(jsonPath("$[*].cycle",hasItem(1)));
        assertEquals(2L,jdbc.sql("select count(*) from complaint_feedback where complaint_id=cast(:id as uuid)").param("id",id).query(Long.class).single().longValue());
    }
    @Test void rejectionIsTerminalAndRequiresReason() throws Exception {
        UUID roads=department("ROADS");
        Account owner=citizen(),manager=staff("MANAGER",roads);
        String id=submit(owner),p="/complaints/"+id;
        write(manager,p+"/reject",Map.of("version",0,"reasonCode","UNKNOWN","explanation","Invalid code")).andExpect(status().isBadRequest());
        write(manager,p+"/reject",Map.of("version",0,"reasonCode","OTHER","explanation","This synthetic issue is invalid")).andExpect(status().isOk())
            .andExpect(jsonPath("$.complaint.status").value("REJECTED"));
        read(owner,p+"/history").andExpect(status().isOk()).andExpect(jsonPath("$[*].publicNote",hasItem("This synthetic issue is invalid")));
        write(owner,p+"/reopen",Map.of("version",1,"reason","Try reopen")).andExpect(status().isConflict());
        write(owner,p+"/messages",Map.of("body","Try message")).andExpect(status().isConflict());
    }

    @Autowired com.civicportal.grievance.sla.SlaService sla;
    @Test void slaLifecycleIsScopedAndUsesFrozenPolicy() throws Exception {
        UUID roads=department("ROADS");
        Account owner=citizen(),other=citizen(),manager=staff("MANAGER",roads),officer=staff("OFFICER",roads),
            outside=staff("MANAGER",department("TRIAGE")),admin=admin();
        String id=submit(owner),p="/complaints/"+id;
        UUID cid=UUID.fromString(id);
        String initial=read(manager,p+"/sla").andExpect(status().isOk())
            .andExpect(jsonPath("$.cycle").value(1)).andExpect(jsonPath("$.firstResponseAt").doesNotExist())
            .andReturn().getResponse().getContentAsString();
        String start=JsonPath.read(initial,"$.startedAt"),responseDue=JsonPath.read(initial,"$.responseDueAt");
        assertEquals(4L,jdbc.sql("select count(*) from complaint_sla_snapshots where complaint_id=:id").param("id",cid).query(Long.class).single().longValue());
        read(other,p+"/sla").andExpect(status().isNotFound());
        read(owner,p+"/sla").andExpect(status().isOk()).andExpect(jsonPath("$.escalations").isEmpty());
        read(owner,"/sla/monitor").andExpect(status().isForbidden());
        read(manager,"/sla/monitor?filter=ALL").andExpect(status().isOk());
        read(admin,"/admin/sla/config").andExpect(status().isOk()).andExpect(jsonPath("$.policies.length()").value(4));
        write(manager,p+"/assignments",Map.of("version",0,"officerId",officer.id())).andExpect(status().isOk());
        read(officer,p+"/sla").andExpect(status().isOk()).andExpect(jsonPath("$.startedAt").value(start)).andExpect(jsonPath("$.firstResponseAt").doesNotExist());
        write(officer,p+"/internal-notes",Map.of("body","Internal review only")).andExpect(status().isNoContent());
        read(officer,p+"/sla").andExpect(status().isOk()).andExpect(jsonPath("$.firstResponseAt").doesNotExist());
        write(officer,p+"/clarification",Map.of("version",1,"body","Which lane is affected?")).andExpect(status().isOk());
        read(manager,p+"/sla").andExpect(status().isOk()).andExpect(jsonPath("$.firstResponseAt").isNotEmpty())
            .andExpect(jsonPath("$.paused").value(true)).andExpect(jsonPath("$.responseDueAt").value(responseDue));
        write(owner,p+"/clarification/reply",Map.of("version",2,"body","The left lane")).andExpect(status().isOk());
        read(manager,p+"/sla").andExpect(status().isOk()).andExpect(jsonPath("$.paused").value(false));
        write(outside,p+"/priority",Map.of("version",3,"priority","URGENT","reason","Safety")).andExpect(status().isNotFound());
        write(owner,p+"/priority",Map.of("version",3,"priority","URGENT","reason","Safety")).andExpect(status().isForbidden());
        write(manager,p+"/priority",Map.of("version",3,"priority","URGENT","reason","New safety information")).andExpect(status().isOk());
        read(manager,p+"/sla").andExpect(status().isOk()).andExpect(jsonPath("$.priority").value("URGENT"))
            .andExpect(jsonPath("$.startedAt").value(start)).andExpect(jsonPath("$.responseTargetMinutes").value(240));
        write(manager,p+"/sla/escalate",Map.of("version",4,"reason","Immediate attention needed")).andExpect(status().isOk())
            .andExpect(jsonPath("$.escalationLevel").value(1));
        write(manager,p+"/sla/escalate",Map.of("version",4,"reason","Stale")).andExpect(status().isConflict());
        write(officer,p+"/transitions",Map.of("version",5,"status","IN_PROGRESS")).andExpect(status().isOk());
        write(officer,p+"/resolve",Map.of("version",6,"summary","Fixed","actionTaken","Patched road")).andExpect(status().isOk());
        read(manager,p+"/sla").andExpect(status().isOk()).andExpect(jsonPath("$.stoppedAt").isNotEmpty()).andExpect(jsonPath("$.resolutionState").value("MET"));
        write(owner,p+"/reopen",Map.of("version",7,"reason","Issue returned")).andExpect(status().isOk());
        read(manager,p+"/sla").andExpect(status().isOk()).andExpect(jsonPath("$.cycle").value(2)).andExpect(jsonPath("$.escalationLevel").value(0));
        assertEquals(2L,jdbc.sql("select count(*) from sla_cycles where complaint_id=:id").param("id",cid).query(Long.class).single().longValue());
    }

    @Test void slaAutomaticBreachesAndEscalationsAreIdempotent() throws Exception {
        Account owner=citizen(),manager=staff("MANAGER",department("ROADS"));
        UUID id=UUID.fromString(submit(owner));
        // Synthetic overdue fixture in the disposable test DB; no production data is altered.
        jdbc.sql("update sla_cycles set started_at=now()-interval '180 days' where complaint_id=:id").param("id",id).update();
        sla.process(id);sla.process(id);
        read(manager,"/complaints/"+id+"/sla").andExpect(status().isOk())
            .andExpect(jsonPath("$.responseState").value("BREACHED")).andExpect(jsonPath("$.resolutionState").value("BREACHED"))
            .andExpect(jsonPath("$.escalationLevel").value(2)).andExpect(jsonPath("$.escalations.length()").value(2));
        assertEquals(2L,jdbc.sql("select count(*) from sla_events where complaint_id=:id and event_type in ('RESPONSE_BREACH','RESOLUTION_BREACH')").param("id",id).query(Long.class).single().longValue());
        assertEquals(2L,jdbc.sql("select count(*) from sla_escalations where complaint_id=:id").param("id",id).query(Long.class).single().longValue());
    }

    private ResultActions put(Account a,String path,Map<String,Object> body) throws Exception {
        return mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/v1"+path)
            .header("Authorization","Bearer "+a.token()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
    }
    @Test void profileUpdatesOnlySignedInUserAndChecksVersion() throws Exception {
        Account owner=citizen(),other=citizen(),officer=staff("OFFICER",department("ROADS"));
        read(owner,"/me/profile").andExpect(status().isOk()).andExpect(jsonPath("$.version").value(0));
        put(owner,"/me/profile",Map.of("version",0,"displayName","Updated Citizen","phone","9876543210","address","Synthetic ward","preferredLanguage","Telugu"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.account.displayName").value("Updated Citizen"))
            .andExpect(jsonPath("$.version").value(1)).andExpect(jsonPath("$.address").value("Synthetic ward"));
        read(owner,"/me").andExpect(status().isOk()).andExpect(jsonPath("$.displayName").value("Updated Citizen"));
        read(other,"/me/profile").andExpect(status().isOk()).andExpect(jsonPath("$.account.displayName").value("Workflow Citizen"));
        put(owner,"/me/profile",Map.of("version",0,"displayName","Stale")).andExpect(status().isConflict());
        put(officer,"/me/profile",Map.of("version",0,"displayName","Officer","address","No")).andExpect(status().isBadRequest());
        put(officer,"/me/profile",Map.of("version",0,"displayName","Officer Name")).andExpect(status().isOk());
        read(officer,"/me").andExpect(status().isOk()).andExpect(jsonPath("$.displayName").value("Officer Name"));
    }

    @Test void routingRulesPreviewConflictRetireAndHistory() throws Exception {
        Account admin=admin(),owner=citizen();
        UUID cat=jdbc.sql("select id from categories where code='ROAD'").query(UUID.class).single();
        UUID sub=jdbc.sql("select id from subcategories where code='ROAD_POTHOLE'").query(UUID.class).single();
        UUID otherDepartment=department("TRIAGE"); // fallback is not a valid target
        UUID activeDepartment=jdbc.sql("select id from departments where active and not is_triage and code<>'ROADS' order by code limit 1").query(UUID.class).single();
        String date=java.time.LocalDate.now(java.time.ZoneOffset.UTC).minusDays(1).toString();
        Map<String,Object> invalid=Map.of("categoryId",cat,"subcategoryId",sub,"departmentId",otherDepartment,"order",5,"validFrom",date);
        write(admin,"/admin/routing-rules",invalid).andExpect(status().isBadRequest());
        Map<String,Object> body=Map.of("categoryId",cat,"subcategoryId",sub,"departmentId",activeDepartment,"order",5,"validFrom",date);
        write(owner,"/admin/routing-rules",body).andExpect(status().isForbidden());
        write(admin,"/admin/routing-rules",body).andExpect(status().isOk());
        String preview=read(admin,"/admin/routing-rules/test?categoryId="+cat+"&subcategoryId="+sub).andExpect(status().isOk())
            .andExpect(jsonPath("$.departmentId").value(activeDepartment.toString())).andReturn().getResponse().getContentAsString();
        String ruleId=JsonPath.read(preview,"$.ruleId");
        try {
            write(admin,"/admin/routing-rules",body).andExpect(status().isConflict());
        } finally {
            write(admin,"/admin/routing-rules/"+ruleId+"/retire",Map.of("version",1,"reason","Synthetic test completed")).andExpect(status().isOk());
        }
        read(admin,"/admin/routing-rules/test?categoryId="+cat+"&subcategoryId="+sub).andExpect(status().isOk())
            .andExpect(jsonPath("$.departmentId").value(department("ROADS").toString()));
        assertEquals(1L,jdbc.sql("select count(*) from configuration_history where entity_id=:id and entity_type='routing_rules'")
            .param("id",UUID.fromString(ruleId)).query(Long.class).single().longValue());
    }

    @Test void priorityConfigValidatesCapAndVersionAndLeavesExistingComplaintUnchanged() throws Exception {
        Account admin=admin(),owner=citizen();
        String complaint=submit(owner);
        UUID policy=jdbc.sql("select id from priority_policies where code='PRIORITY_NORMAL'").query(UUID.class).single();
        int version=jdbc.sql("select policy_version from priority_policies where id=:id").param("id",policy).query(Integer.class).single();
        String path="/admin/priority-policies/config/"+policy;
        var invalid=Map.<String,Object>of("version",version,"defaultPriority","HIGH","maxPriority","LOW","safetyRiskUplift",2,"multipleLocationsUplift",1,"facilityOutageUplift",1);
        put(admin,path,invalid).andExpect(status().isBadRequest());
        var changed=Map.<String,Object>of("version",version,"defaultPriority","HIGH","maxPriority","URGENT","safetyRiskUplift",2,"multipleLocationsUplift",1,"facilityOutageUplift",1);
        put(owner,path,changed).andExpect(status().isForbidden());
        put(admin,path,changed).andExpect(status().isOk());
        try{
            assertEquals("NORMAL",jdbc.sql("select priority from complaints where id=:id").param("id",UUID.fromString(complaint)).query(String.class).single());
            String newId=submit(owner);
            assertEquals("HIGH",jdbc.sql("select priority from complaints where id=:id").param("id",UUID.fromString(newId)).query(String.class).single());
            put(admin,path,changed).andExpect(status().isConflict());
        }finally{
            put(admin,path,Map.of("version",version+1,"defaultPriority","NORMAL","maxPriority","URGENT","safetyRiskUplift",2,"multipleLocationsUplift",1,"facilityOutageUplift",1)).andExpect(status().isOk());
        }
    }

    private ResultActions upload(Account owner,String path,String name,String mime,byte[] bytes,UUID key) throws Exception {
        return mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart("/api/v1"+path)
            .file(new org.springframework.mock.web.MockMultipartFile("file",name,mime,bytes))
            .header("Authorization","Bearer "+owner.token()).header("Idempotency-Key",key.toString()));
    }
    @Test void privateAttachmentsAreRoleScopedValidatedAndIdempotent() throws Exception {
        Account owner=citizen(),other=citizen(),manager=staff("MANAGER",department("ROADS")),officer=staff("OFFICER",department("ROADS")),admin=admin();
        String id=submit(owner),p="/complaints/"+id+"/attachments";
        byte[] pdf="%PDF-1.4\nSynthetic integration test\n%%EOF".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        upload(other,p,"sample.pdf","application/pdf",pdf,UUID.randomUUID()).andExpect(status().isNotFound());
        upload(owner,p,"wrong.png","image/png",pdf,UUID.randomUUID()).andExpect(status().isBadRequest());
        upload(manager,p,"sample.pdf","application/pdf",pdf,UUID.randomUUID()).andExpect(status().isForbidden());
        UUID key=UUID.randomUUID();
        String saved=upload(owner,p,"sample.pdf","application/pdf",pdf,key).andExpect(status().isCreated()).andExpect(jsonPath("$.size").value(pdf.length))
            .andReturn().getResponse().getContentAsString();
        String aid=JsonPath.read(saved,"$.id");
        upload(owner,p,"sample.pdf","application/pdf",pdf,key).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(aid));
        read(owner,p).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        read(other,p+"/"+aid+"/download").andExpect(status().isNotFound());
        read(officer,p).andExpect(status().isNotFound());
        read(manager,p+"/"+aid+"/download").andExpect(status().isOk()).andExpect(header().string("Content-Type","application/octet-stream"))
            .andExpect(content().bytes(pdf));
        read(admin,p).andExpect(status().isOk());
        write(manager,"/complaints/"+id+"/assignments",Map.of("version",0,"officerId",officer.id())).andExpect(status().isOk());
        upload(officer,p,"repair.pdf","application/pdf",pdf,UUID.randomUUID()).andExpect(status().isCreated());
        read(owner,p).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
    }

    @Test void accountStatusAndRoleChangesInvalidateOldTokens() throws Exception {
        Account admin=admin(),owner=citizen(),officer=staff("OFFICER",department("ROADS"));
        read(admin,"/admin/accounts?q="+officer.id()).andExpect(status().isOk());
        read(owner,"/admin/accounts").andExpect(status().isForbidden());
        write(admin,"/admin/accounts/"+admin.id()+"/status",Map.of("version",0,"active",false,"reason","Do not allow")).andExpect(status().isForbidden());
        write(admin,"/admin/accounts/"+owner.id()+"/status",Map.of("version",0,"active",false,"reason","Synthetic test")).andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("DISABLED"));
        read(owner,"/me").andExpect(status().isUnauthorized());
        write(admin,"/admin/accounts/"+owner.id()+"/status",Map.of("version",1,"active",true,"reason","Synthetic test done")).andExpect(status().isOk());
        read(owner,"/me").andExpect(status().isUnauthorized());
        write(admin,"/admin/accounts/"+officer.id()+"/staff-role",Map.of("version",0,"role","MANAGER","departmentId",department("ROADS"),"reason","Synthetic test promotion"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.roles[0]").value("MANAGER"));
        read(officer,"/me").andExpect(status().isUnauthorized());
        String email=jdbc.sql("select email from users where id=:id").param("id",officer.id()).query(String.class).single();
        read(new Account(officer.id(),login(email)),"/departments/"+department("ROADS")+"/queue").andExpect(status().isOk());
    }

    @Test void passwordChangeRequiresExistingPasswordAndInvalidatesSession() throws Exception {
        Account owner=citizen();
        write(owner,"/me/password",Map.of("currentPassword","wrong password","newPassword","New-Workflow-Password-2026")).andExpect(status().isBadRequest());
        write(owner,"/me/password",Map.of("currentPassword",PASSWORD,"newPassword","New-Workflow-Password-2026")).andExpect(status().isNoContent());
        read(owner,"/me").andExpect(status().isUnauthorized());
        String email=jdbc.sql("select email from users where id=:id").param("id",owner.id()).query(String.class).single();
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("email",email,"password",PASSWORD))))
            .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("email",email,"password","New-Workflow-Password-2026"))))
            .andExpect(status().isOk());
    }

    @Test void transferKeepsSlaAndRemovesPreviousAssignmentScope() throws Exception {
        Account owner=citizen(),admin=admin(),manager=staff("MANAGER",department("ROADS")),officer=staff("OFFICER",department("ROADS")),
            triage=staff("MANAGER",department("TRIAGE"));
        String p="/complaints/"+submit(owner);
        String initial=read(manager,p+"/sla").andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String start=JsonPath.read(initial,"$.startedAt");
        write(manager,p+"/assignments",Map.of("version",0,"officerId",officer.id())).andExpect(status().isOk());
        var transfer=Map.<String,Object>of("version",1,"departmentId",department("TRIAGE"),"reason","Synthetic department transfer");
        write(manager,p+"/reroute",transfer).andExpect(status().isForbidden());
        write(admin,p+"/reroute",transfer).andExpect(status().isOk())
            .andExpect(jsonPath("$.complaint.status").value("UNDER_REVIEW")).andExpect(jsonPath("$.complaint.assigneeId").doesNotExist());
        read(manager,p).andExpect(status().isNotFound());read(officer,p).andExpect(status().isNotFound());
        read(triage,p+"/sla").andExpect(status().isOk()).andExpect(jsonPath("$.startedAt").value(start));
        read(officer,"/work-queue/history").andExpect(status().isOk()).andExpect(jsonPath("$.items[0].current").value(false));
        read(owner,"/work-queue/history").andExpect(status().isForbidden());
        String date=java.time.LocalDate.now(java.time.ZoneId.of("Asia/Kolkata")).toString();
        read(triage,"/reports/summary?view=MANAGER&from="+date+"&to="+date).andExpect(status().isOk()).andExpect(jsonPath("$.outcomes.tracked").isNumber());
        read(manager,"/reports/summary?view=SUPER_ADMIN&from="+date+"&to="+date).andExpect(status().isForbidden());
        read(admin,"/reports/summary?view=SUPER_ADMIN&from="+date+"&to="+date).andExpect(status().isOk());
    }

    @Test void localDemoResetIsSingleUseAndDoesNotRevealAccountExistence() throws Exception {
        Account owner=citizen(),admin=admin();
        String email=jdbc.sql("select email from users where id=:id").param("id",owner.id()).query(String.class).single();
        mvc.perform(post("/api/v1/auth/password-reset/request").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(Map.of("email","nonexistent-"+UUID.randomUUID()+"@test.example")))).andExpect(status().isAccepted()).andExpect(content().string(""));
        mvc.perform(post("/api/v1/auth/password-reset/request").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(Map.of("email",email)))).andExpect(status().isAccepted()).andExpect(content().string(""));
        read(owner,"/admin/demo-mail").andExpect(status().isForbidden());
        read(admin,"/admin/demo-mail").andExpect(status().isOk());
        String link=jdbc.sql("select body from notification_outbox where user_id=:id").param("id",owner.id()).query(String.class).single();
        String raw=link.substring(link.indexOf("token=")+6);
        String request=json.writeValueAsString(Map.of("token",raw,"password","Reset-Workflow-Password-2026"));
        mvc.perform(post("/api/v1/auth/password-reset/confirm").contentType(MediaType.APPLICATION_JSON).content(request)).andExpect(status().isNoContent());
        mvc.perform(post("/api/v1/auth/password-reset/confirm").contentType(MediaType.APPLICATION_JSON).content(request)).andExpect(status().isBadRequest());
        read(owner,"/me").andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(Map.of("email",email,"password","Reset-Workflow-Password-2026")))).andExpect(status().isOk());
    }

    @Autowired com.civicportal.grievance.notification.ClosureService closure;
    @Test void automaticClosureRequiresReminderGraceAndIsIdempotent() throws Exception {
        Account owner=citizen(),manager=staff("MANAGER",department("ROADS")),officer=staff("OFFICER",department("ROADS")),other=citizen(),admin=admin();
        String id=submit(owner),p="/complaints/"+id;
        UUID cid=UUID.fromString(id);
        write(manager,p+"/assignments",Map.of("version",0,"officerId",officer.id())).andExpect(status().isOk());
        write(officer,p+"/transitions",Map.of("version",1,"status","IN_PROGRESS")).andExpect(status().isOk());
        write(officer,p+"/resolve",Map.of("version",2,"summary","Fixed","actionTaken","Road repaired")).andExpect(status().isOk());
        read(owner,p+"/closure-schedule").andExpect(status().isOk()).andExpect(jsonPath("$.enabled").value(true));
        read(other,p+"/closure-schedule").andExpect(status().isNotFound());
        jdbc.sql("update complaint_closure_schedule set reminder_at=now()-interval '4 days',close_at=now()-interval '2 days' where complaint_id=:id").param("id",cid).update();
        closure.process(cid);closure.process(cid);
        assertEquals(1L,jdbc.sql("select count(*) from notifications where complaint_id=:id and event_type='AUTO_CLOSE_REMINDER'").param("id",cid).query(Long.class).single().longValue());
        assertEquals("RESOLVED",jdbc.sql("select status from complaints where id=:id").param("id",cid).query(String.class).single());
        jdbc.sql("update complaint_closure_schedule set reminded_at=now()-interval '3 days' where complaint_id=:id").param("id",cid).update();
        jdbc.sql("update closure_settings set enabled=false where singleton").update();
        try{closure.process(cid);assertEquals("RESOLVED",jdbc.sql("select status from complaints where id=:id").param("id",cid).query(String.class).single());}
        finally{jdbc.sql("update closure_settings set enabled=true where singleton").update();}
        closure.process(cid);closure.process(cid);
        assertEquals("CLOSED",jdbc.sql("select status from complaints where id=:id").param("id",cid).query(String.class).single());
        assertEquals(1L,jdbc.sql("select count(*) from notifications where complaint_id=:id and event_type='AUTO_CLOSED'").param("id",cid).query(Long.class).single().longValue());
        read(admin,"/admin/notification-settings").andExpect(status().isOk()).andExpect(jsonPath("$.closure.enabled").value(true));
        read(owner,"/admin/notification-settings").andExpect(status().isForbidden());
        long version=jdbc.sql("select version from notification_templates where event_type='AUTO_CLOSED'").query(Long.class).single();
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/v1/admin/notification-settings/templates/AUTO_CLOSED").header("Authorization","Bearer "+admin.token()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("label","Review period ended","version",version)))).andExpect(status().isOk());
    }
    @Test void perSessionRevocationImmediatelyRejectsOnlySelectedSession() throws Exception {
        Account owner=citizen(),other=citizen();
        String email=jdbc.sql("select email from users where id=:id").param("id",owner.id()).query(String.class).single();
        Account second=new Account(owner.id(),login(email));
        String first=read(owner,"/me/sessions").andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2)).andReturn().getResponse().getContentAsString();
        java.util.List<String> ids=JsonPath.read(first,"$[?(@.current == true)].id");String family=ids.getFirst();
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/v1/me/sessions/"+family).header("Authorization","Bearer "+other.token())).andExpect(status().isNotFound());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/v1/me/sessions/"+family).header("Authorization","Bearer "+second.token())).andExpect(status().isNoContent());
        read(owner,"/me").andExpect(status().isUnauthorized());read(second,"/me").andExpect(status().isOk());
        write(second,"/me/sessions/sign-out-all",Map.of()).andExpect(status().isNoContent());
        read(second,"/me").andExpect(status().isUnauthorized());
    }
    @Test void supportTicketsArePrivateAndAdminCanReplyOnce() throws Exception {
        Account owner=citizen(),other=citizen(),admin=admin();
        String result=write(owner,"/support",Map.of("subject","Demo question","body","How should I use this synthetic portal?")).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String ticket=JsonPath.read(result,"$.id");
        read(other,"/support").andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(0));
        read(owner,"/admin/support").andExpect(status().isForbidden());
        read(admin,"/admin/support").andExpect(status().isOk()).andExpect(jsonPath("$.items[0].id").value(ticket));
        write(admin,"/admin/support/"+ticket+"/reply",Map.of("version",0,"response","Use fictional test data only.")).andExpect(status().isOk());
        write(admin,"/admin/support/"+ticket+"/reply",Map.of("version",0,"response","Duplicate")).andExpect(status().isConflict());
        read(owner,"/support").andExpect(status().isOk()).andExpect(jsonPath("$.items[0].response").value("Use fictional test data only."));
    }
    @Test void internalEvidenceIsNotVisibleOrDownloadableToCitizen() throws Exception {
        Account owner=citizen(),manager=staff("MANAGER",department("ROADS")),officer=staff("OFFICER",department("ROADS"));
        String id=submit(owner),p="/complaints/"+id+"/attachments";
        byte[] pdf="%PDF-1.4\nSynthetic file\n%%EOF".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        upload(owner,p+"?visibility=INTERNAL","hidden.pdf","application/pdf",pdf,UUID.randomUUID()).andExpect(status().isForbidden());
        write(manager,"/complaints/"+id+"/assignments",Map.of("version",0,"officerId",officer.id())).andExpect(status().isOk());
        String result=upload(officer,p+"?visibility=INTERNAL","internal.pdf","application/pdf",pdf,UUID.randomUUID()).andExpect(status().isCreated()).andExpect(jsonPath("$.visibility").value("INTERNAL")).andReturn().getResponse().getContentAsString();
        String aid=JsonPath.read(result,"$.id");
        read(owner,p).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        read(owner,p+"/"+aid+"/download").andExpect(status().isNotFound());
        read(manager,p+"/"+aid+"/download").andExpect(status().isOk()).andExpect(content().bytes(pdf));
        assertEquals(64,jdbc.sql("select length(sha256) from complaint_attachments where id=cast(:id as uuid)").param("id",aid).query(Integer.class).single().intValue());
    }
}
