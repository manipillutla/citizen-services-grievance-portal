# Citizen Services & Grievance Management Portal

## Software Requirements Specification (SRS)

**Document version:** 0.3 -- Final requirements baseline (pending owner approval of items marked PROPOSED)\
**Previous version:** 0.2 (expanded draft)\
**Status:** Requirements finalised. Conflicts and gaps found across the SRS, Development Plan, Detailed Development Plan and System Design Blueprint are resolved in section 19 (decision register FD-01 to FD-36) and Appendix E (resolution log R-01 to R-35). Items marked PROPOSED are working defaults that become final when the project owner approves them.\
**Document type:** Software Requirements Specification\
**Project type:** Independent portfolio project\
**Stack:** React + TypeScript, Java 21 (LTS), Spring Boot, Spring Security, PostgreSQL, Flyway, Maven\
**Companion documents:** Development Plan (overview), Detailed Development Plan v2.2, System Design and UI/UX Blueprint v1.1

------------------------------------------------------------------------

## 1. Document Purpose

This document defines the proposed business, functional, non-functional,
security, data, workflow, and acceptance requirements for a Citizen
Services & Grievance Management Portal.

The document is intended to be the baseline for requirements review,
solution architecture, database design, API design, UI/UX design,
development, testing, and deployment.

**Important:** This is an independent portfolio project inspired by
common e-governance workflows. It is not an official APCRDA or Andhra
Pradesh Government application and must not use government branding,
imply government endorsement, or collect real citizens' sensitive
information.

## 2. Project Overview

### 2.1 Problem Statement

Citizens may need a convenient way to submit public-service complaints
or service requests, provide supporting documents, track progress, and
receive updates. Departments need a structured way to receive, assign,
process, escalate, and report on those requests.

The proposed application provides a central web platform for these
activities.

### 2.2 Project Objectives

1.  Allow citizens to register and securely access the portal.
2.  Allow citizens to submit municipal/local complaints in the first release; support configurable service applications in a later phase.
3.  Generate a unique reference number for every submission.
4.  Route submissions to the appropriate department.
5.  Allow department staff to assign and process work.
6.  Provide transparent status tracking and communication.
7.  Notify users about important changes.
8.  Provide dashboards, operational reports, and audit history.
9.  Enforce role-based access and protect personal information.
10. Demonstrate production-style full-stack engineering practices.

### 2.3 Project Scope -- Proposed Baseline

The initial release is a responsive web application focused on municipal
and local public-service complaints. It includes:

- Citizen-facing portal.
- Department officer workspace.
- Department manager workspace.
- Super administrator workspace.
- Configurable complaint categories and subcategories.
- Complaint submission, department routing, assignment, processing,
  escalation, resolution, and tracking.
- Document attachment support.
- In-app notifications; email may be enabled later.
- Basic operational reporting and audit capabilities.

The initial complaint catalogue covers roads and transportation,
sanitation and waste management, water supply, public street lighting,
drainage and flooding, public facilities, and selected town-planning /
public-space issues. The portal is an independent portfolio simulation;
it does not represent a real municipal authority or guarantee that a
real-world department will act on a submitted complaint.

Revenue, agriculture, education, health, police, private utility billing,
individual household electricity faults, emergency dispatch, and legally
valid government service applications are outside this initial scope.
A native Android/iOS application is not included in the initial release.

### 2.4 Scope Decisions (final in v0.3)

The earlier provisional assumptions table is replaced by the decision register in section 19. In summary: complaints only (service applications deferred), one fictional Demo District with 8 wards, responsive web only, one SPA with role-specific areas, English with i18n-ready strings, PostgreSQL, modular monolith, local file storage behind an abstraction, in-app notifications first with an email adapter port for later. Every item still marked PROPOSED in section 19 is a working default awaiting owner approval; it must not be changed silently during implementation (see section 21).

## 3. Stakeholders and User Roles

### 3.1 Citizen

A citizen can: - Register and sign in. - Manage their profile. - Create
complaints and service applications. - Upload supporting files. - View
their own submissions. - Track status and timeline. - Respond to
clarification requests. - Receive notifications. - Reopen an eligible
resolved complaint. - Submit feedback after closure.

### 3.2 Department Officer

A department officer can: - View submissions assigned to them. - View
permitted submission details and attachments. - Update processing
status. - Add internal notes. - Send clarification requests to
citizens. - Add public responses. - Record resolution details. - View
their own workload and history.

An officer must not access submissions outside their authorised
department or assignment unless a manager grants the required access.

### 3.3 Department Manager

A department manager can: - View the department queue. - Review new
submissions. - Assign or reassign work to officers in their
department. - Set priority where authorised. - Monitor workload and
overdue submissions. - Escalate submissions. - Review resolution
information. - View department-level reports. - Return incomplete work
for further action.

### 3.4 Super Administrator

A super administrator can: - Manage user accounts and account status. -
Create and maintain departments. - Manage categories and service
definitions. - Assign roles and permissions. - Configure routing and
workflow settings. - View system-wide reports. - Review audit events. -
Configure notification templates and system settings.

Administrative actions must be audited.

### 3.5 Final Access Model (v0.3)

- **Citizen:** own complaints only. A reference number never grants access (FR-06 note, BR-23).
- **Officer:** complaints currently assigned to the officer, plus a read-only history of the officer's own past assignments (FD-24). Wider department visibility granted by a manager is P2.
- **Department manager:** all complaints of the manager's own department, including the Central Triage department when the manager is designated for triage. One department membership per staff user in the MVP (FD-28).
- **Super Admin:** may view any complaint; every content view is audited (FD-25). Write actions are limited to assign/reassign, reroute and exceptional close or reopen, each with a mandatory reason.
- **Configuration rights** (catalogue, routing, priority and SLA policy, calendars, roles, audit search) are Super Admin only in the MVP; managers get a read-only view of their own department's policies as P1 (FD-26).

## 4. Functional Requirements

Priority definitions: - **P0 -- Must have:** Required for the first
usable release. - **P1 -- Should have:** Important, but may follow the
core workflow. - **P2 -- Could have:** Optional enhancement.

### FR-01: Registration and Account Management

  -----------------------------------------------------------------------
  ID                      Requirement             Priority
  ----------------------- ----------------------- -----------------------
  FR-01.01                The system shall allow  P0
                          a citizen to register   
                          using the approved      
                          identity fields and a   
                          unique email address or 
                          mobile number.          

  FR-01.02                The system shall        P0
                          validate required       
                          fields and reject       
                          duplicate accounts      
                          according to the        
                          configured uniqueness   
                          rules.                  

  FR-01.03                The system shall        P0
                          securely store          
                          passwords using a       
                          modern adaptive         
                          password hash.          

  FR-01.04                The system shall        P0
                          support sign-in and     
                          sign-out.               

  FR-01.05                The system shall        P0
                          support a secure        
                          password-reset process. 

  FR-01.06                The system shall allow  P0
                          users to view and       
                          update permitted        
                          profile fields.         

  FR-01.07                The system shall allow  P1
                          administrators to       
                          activate, deactivate,   
                          or lock accounts.       

  FR-01.08                The system should       P1
                          support email or mobile 
                          verification before     
                          enabling selected       
                          account actions.        
  -----------------------------------------------------------------------

**Business rules** - A user must be authenticated before accessing
protected functions. - A user may only update their own profile unless
an authorised administrator performs an audited administrative action. -
Passwords must never be stored or logged in plain text.

**v0.3 clarifications for FR-01 (these take precedence over the table above where they differ)**

- Login identifier is the email address: required, normalised and unique. Phone is optional, unverified and not required to be unique (FD-14). This narrows FR-01.01.
- FR-01.05 password reset: single-use token, 30-minute expiry, generic response whether or not the email exists, delivered through the `EmailSender` port. In the MVP the dev/demo adapter writes to `notification_outbox` (FD-07, FD-16). This resolves the conflict between a P0 reset flow and deferred email delivery.
- FR-01.08 email or mobile verification stays P1 and starts only when a real email adapter exists (FD-15).
- Registration and login are rate limited. Default: 5 failed logins per account and IP within 15 minutes triggers a 15-minute lock; login errors are generic.
- Password rules: minimum 10 characters, checked against a small common-password list, stored with BCrypt (cost 10 or higher) or Argon2id.

### FR-02: Authentication and Authorisation

  -----------------------------------------------------------------------
  ID                      Requirement             Priority
  ----------------------- ----------------------- -----------------------
  FR-02.01                The system shall        P0
                          authenticate users      
                          securely.               

  FR-02.02                The system shall        P0
                          enforce role-based      
                          access control (RBAC).  

  FR-02.03                The system shall        P0
                          protect backend         
                          endpoints independently 
                          of frontend route       
                          restrictions.           

  FR-02.04                The system shall        P0
                          prevent users from      
                          accessing records       
                          outside their           
                          ownership, department,  
                          or assignment scope.    

  FR-02.05                The system shall        P1
                          support access-token    
                          expiry and secure       
                          refresh or              
                          re-authentication       
                          behaviour.              

  FR-02.06                The system should       P1
                          record                  
                          security-relevant       
                          events such as repeated 
                          failed logins and       
                          account lockouts.       
  -----------------------------------------------------------------------

**Initial roles:** CITIZEN, OFFICER, DEPARTMENT_MANAGER, SUPER_ADMIN.

Permissions must be defined explicitly. A role name alone must not be
used as a substitute for record-level authorisation.

**v0.3 clarifications for FR-02**

- Authentication mechanism (FD-17): 15-minute access JWT held in memory only; 7-day rotating refresh token in an `HttpOnly; Secure; SameSite` cookie, stored hashed server-side for revocation. No tokens in localStorage or sessionStorage. Cookie-authenticated endpoints (`/auth/refresh`, `/auth/logout`) require a CSRF header and origin check. FR-02.05 is therefore satisfied by this design, not left open.
- Disabled or locked accounts cannot sign in or refresh; existing refresh tokens are revoked when an account is disabled or its role changes.
- Negative authorisation tests (citizen A reading citizen B's complaint, officer reading an unassigned complaint, manager acting on another department, citizen calling a staff transition) are mandatory acceptance tests.

### FR-03: Citizen Profile

  -----------------------------------------------------------------------
  ID                      Requirement             Priority
  ----------------------- ----------------------- -----------------------
  FR-03.01                The citizen shall be    P0
                          able to view their      
                          profile.                

  FR-03.02                The citizen shall be    P0
                          able to update          
                          permitted contact and   
                          address details.        

  FR-03.03                The system shall        P0
                          validate profile data.  

  FR-03.04                The system should       P1
                          display the citizen's   
                          submission history.     
  -----------------------------------------------------------------------

Collect only the personal data required for the approved use cases.
Avoid collecting Aadhaar numbers or other highly sensitive identifiers
for this portfolio project.

### FR-04: Complaint Management

  -----------------------------------------------------------------------
  ID                      Requirement             Priority
  ----------------------- ----------------------- -----------------------
  FR-04.01                A citizen shall be able P0
                          to create a complaint.  

  FR-04.02                A complaint shall       P0
                          include a subject,      
                          description, category,  
                          location details where  
                          relevant, and contact   
                          preference where        
                          required.               

  FR-04.03                The system shall        P0
                          validate mandatory      
                          fields before           
                          submission.             

  FR-04.04                The system shall        P0
                          generate a unique,      
                          non-sequential public   
                          reference number.       

  FR-04.05                The citizen shall be    P0
                          able to view their      
                          submitted complaint.    

  FR-04.06                The citizen shall be    P0
                          able to view the        
                          complaint's status and  
                          history.                

  FR-04.07                The system shall route  P0
                          the complaint to a      
                          configured department   
                          or review queue.        

  FR-04.08                An authorised officer   P0
                          shall be able to add a  
                          public response and an  
                          internal note.          

  FR-04.09                The system shall        P0
                          preserve the history of 
                          status changes.         

  FR-04.10                The system should       P2
                          support duplicate or    
                          related complaint       
                          linking.                

  FR-04.11                The system should allow P1
                          an eligible citizen to  
                          request reopening of a  
                          resolved complaint.     
  -----------------------------------------------------------------------

**Business rules** - A complaint must belong to the citizen who
submitted it. - A complaint must have a valid category. - The
category-to-department mapping must be configurable. - Internal notes
must never be visible to citizens. - A citizen must not directly set a
complaint to RESOLVED or CLOSED. - Reopening must follow a configured
time window and permission rule.

**v0.3 additions to FR-04 (new requirement rows; these take precedence over the table above where they differ)**

| ID | Requirement | Priority |
|---|---|---|
| FR-04.04 (amended) | The reference number has the format `CSP-YYYY-XXXXXXXX` (FD-18): 8 random characters from an unambiguous 31-character alphabet (digits 2-9, letters A-Z except I, L, O), unique constraint, retry on collision. It is non-sequential and is never an authorisation token. | P0 |
| FR-04.12 | The complaint form and category pages show emergency guidance (real emergency services or utility provider for immediate danger, fire, medical emergencies, active crime, exposed live conductors) and state that the portal is not an emergency service. | P0 |
| FR-04.13 | `POST /complaints` requires an `Idempotency-Key`. A retry with the same key returns the original complaint instead of creating a duplicate (SRS section 13). | P0 |
| FR-04.14 | Attachments are uploaded after the complaint is accepted (FD-29). An upload failure never rolls back the complaint; the citizen can retry from the detail page. | P0 |
| FR-04.15 | The citizen cannot delete a submitted complaint (BR-08). Withdrawal by the citizen is out of scope for the MVP. | P0 |
| FR-04.16 | The system stores the initial priority, current priority, priority reason, routing snapshot, SLA policy snapshot and escalation level on or alongside each complaint (section 8 additions). | P0 |

### FR-04A: Initial Municipal and Local Complaint Catalogue

The catalogue below is the proposed seed configuration for the first
release. Categories and subcategories are reference data, not values
hardcoded into frontend or backend logic. Each subcategory must have an
active/inactive flag, display description, responsible department,
required form fields, attachment guidance, default priority policy, and
applicable SLA policy. Names are illustrative and must not be presented
as an official organisation chart.

**Final seed catalogue (v0.3)**

| Code | Category | Subcategories (seed) | Default department |
|---|---|---|---|
| ROAD | Roads and transportation | Pothole / damaged road surface; damaged footpath; blocked public road; damaged road sign or public traffic signal; temporary obstruction (fallen tree, debris) on road or roadside | Roads and Engineering |
| WASTE | Sanitation and waste management | Missed garbage collection; overflowing public bin; illegal dumping on public land; public-area cleanliness; public toilet cleaning; mosquito-breeding waste or stagnant refuse | Sanitation and Public Health |
| WATER | Water supply (public infrastructure) | Public water-pipe leakage; damaged public tap; low pressure at a public supply point; interruption at a public or community supply point; suspected contamination in a public supply source | Water Supply |
| LIGHT | Public street lighting | Streetlight not working; multiple lights out on a road; damaged public lighting pole; exposed or damaged wiring on public lighting infrastructure (emergency guidance shown) | Electrical / Street Lighting |
| DRAIN | Drainage and flooding | Blocked storm-water drain; overflowing public drain; sewage overflow in a public area; rainwater stagnation; damaged or missing drain cover; localised public-road flooding | Drainage and Storm Water |
| FACILITY | Public facilities and open spaces | Park maintenance; damaged playground equipment; public toilet structural damage; community hall maintenance; damaged public seating or fixtures | Parks and Public Facilities |
| PLAN | Town planning and public-space obstruction | Construction debris on public land; encroachment or structure obstructing a public footpath or road; suspected unauthorised work affecting public space; damage to a public boundary or civic asset | Town Planning / Enforcement (Central Triage if jurisdiction is unclear) |

Boundary rules added in v0.3 to remove overlaps:

- **Temporary physical obstruction** (fallen tree, debris on the carriageway) belongs to ROAD. **Structures, vendors or construction encroaching on public land** belong to PLAN.
- **Public toilet cleaning** belongs to WASTE. **Public toilet structural damage** belongs to FACILITY.
- The category is named **Public street lighting** (code LIGHT), not "Electricity". Household wiring, private connections and electricity billing remain out of scope. Exposed live conductors always show the emergency banner telling the citizen to contact the real emergency or electricity provider immediately; submitting through the portal is never presented as an emergency response.
- Seed department codes: ROADS, SANITATION, WATER, LIGHTING, DRAINAGE, FACILITIES, PLANNING and TRIAGE (Central Triage, system department).

**Catalogue boundaries and examples**

- The portal accepts complaints about public assets and public-service
  delivery only. It must ask the citizen to confirm that the reported
  location or asset is a public facility where that distinction matters.
- Private-property disputes, neighbour disputes, private water/electricity
  bills, household wiring faults, and requests for emergency response are
  not ordinary portal complaints. The UI must display appropriate
  guidance and must not imply that this portal is an emergency service.
- For immediate danger, fire, medical emergencies, active crime, or
  exposed live electrical conductors, display a clear instruction to
  contact the appropriate real emergency service/provider immediately;
  do not rely on portal submission.
- A suspected issue must be described neutrally. The portal records an
  allegation for review and must not label a person or activity unlawful
  before an authorised assessment.

### FR-04B: Complaint Form and Conditional Fields

The citizen complaint form shall collect:

1. Category and subcategory (both selected from active catalogue data).
2. Short title and detailed description.
3. Location: district, locality/area, street or landmark, and optional
   ward/zone; exact GPS coordinates are optional and require consent.
4. Whether the issue concerns a public asset/service, where applicable.
5. When the issue was noticed and whether it is ongoing (optional).
6. Optional photo/document attachments, subject to file security rules.
7. Preferred contact channel from the citizen's verified account options.

The form shall show category-specific guidance and conditional fields.
For example, a streetlight complaint may request a pole number or nearby
landmark; a pothole complaint may request road name and approximate size;
a waste complaint may ask whether collection was missed or a public bin
is overflowing. Do not request Aadhaar, bank details, passwords, or
unnecessary sensitive personal data.

### FR-04C: Department Routing Rules

1. The primary routing key is the active subcategory-to-department
   mapping; category-level mapping is the fallback.
2. An optional geographic rule may route to a ward/zone/team within the
   responsible department.
3. A newly submitted complaint enters the mapped department's
   unassigned queue with status UNDER_REVIEW. The system does not silently
   assign it to an individual officer.
4. If no valid mapping exists, the complaint is routed to the seeded Central Triage department (FD-27), visible to authorised managers and administrators; its status stays UNDER_REVIEW and `TRIAGE_REQUIRED` is only a queue label, not a status.
   The citizen still receives a reference number.
5. A manager may correct the department or subcategory with a mandatory
   reason. The system records old and new values, actor, and timestamp,
   and notifies the affected queue.
6. Routing configuration changes apply to new submissions by default;
   existing complaints retain their recorded routing snapshot unless an
   authorised manager explicitly reroutes them.
7. Routing rules must support effective dates and active/inactive state.
   Conflicting active rules must be rejected during configuration.

### FR-04D: Priority Assessment

Priority is system-calculated from configured rules and may be adjusted
only by an authorised manager with a recorded reason. Citizens cannot
choose or raise their own priority. Initial levels are:

| Priority | Typical criteria | Proposed first review target |
|---|---|---|
| URGENT | Credible immediate public-safety risk or major disruption to an essential public facility; emergency services are still contacted separately where needed | Within 4 business hours during configured service hours |
| HIGH | Significant disruption, multiple affected locations/users, or worsening public infrastructure issue | Within 1 business day |
| NORMAL | Routine single-location maintenance or service issue | Within 2 business days |
| LOW | Minor, non-urgent maintenance or improvement suggestion | Within 3 business days |

The assessment may consider reported safety risk, impact, number of
people/locations affected, service disruption, and category-specific
policy. Missing information must not automatically create an urgent
classification. The manager can correct priority with an audit reason.
The system must retain the initial and current priority and the reason
for every change.

### FR-04E: SLA and Escalation Management

SLA values below are proposed demonstration defaults, not statutory or
official service guarantees. Super Admin can configure first-response
and resolution targets by priority, category/subcategory, department,
working calendar, and effective date.

| Priority | First response target | Resolution target (working days) |
|---|---:|---:|
| URGENT | 4 business hours | 1 |
| HIGH | 1 business day | 3 |
| NORMAL | 2 business days | 7 |
| LOW | 3 business days | 15 |

- SLA clock starts when the complaint is successfully submitted.
- First response means a meaningful public acknowledgement or
  clarification/processing message, not an automated receipt alone.
- Resolution clock uses the configured working calendar and time zone.
- The resolution clock pauses while status is WAITING_FOR_CITIZEN and
  resumes when the citizen responds or the authorised review resumes.
  Pause duration and reason must be recorded.
- SLA clock stops on RESOLVED, REJECTED, or CLOSED; reopening starts a
  new resolution cycle linked to the previous cycle.
- The system shall flag approaching deadlines (proposed at 80% elapsed),
  overdue items, and breached first-response targets.
- Escalation may be triggered by a breach, a manager action, or a
  configured high-risk rule. Escalation changes ownership/visibility,
  not the complaint facts or citizen's submitted description.
- Administrators can configure working days, business hours, holidays,
  pause rules, escalation levels, and notification recipients.

### FR-04G: Finalised Priority and SLA Rules (v0.3)

**Priority (FD-31).** Base priority comes from the subcategory's default priority policy. Intake risk questions (shown only where the subcategory marks them relevant) can raise it: reported immediate safety risk +2 levels, multiple locations or many people affected +1, essential public facility fully out of service +1, capped at URGENT. Unanswered or "don't know" answers add nothing, so missing information never creates an urgent classification. The citizen never sees or sets a priority field. A manager may change priority with a mandatory reason; the initial priority, current priority and every change are retained. Every URGENT complaint is reviewed by a manager within its first-response window, which limits the effect of a citizen overstating risk.

**Seed default priorities.** NORMAL unless listed. LOW: public-area cleanliness, park maintenance, community hall maintenance, damaged public seating or fixtures. HIGH: blocked public road, sewage overflow in a public area, localised public-road flooding, interruption of a public supply point, suspected contamination in a public supply source, exposed or damaged wiring on public lighting infrastructure, damaged or missing drain cover.

**SLA clock (FD-21, FD-22, FD-23).**

- Calendar: Monday to Friday, 09:30 to 17:30, time zone `Asia/Kolkata`, with a configurable holiday list. One business day is 8 business hours.
- The clock starts when the complaint is successfully submitted.
- First response means a meaningful public message (acknowledgement with next step, clarification request or processing update), not the automatic receipt.
- The resolution clock pauses only in `WAITING_FOR_CITIZEN` when the policy flag `pause_on_waiting` is true (default true). Pause start, end, reason and duration are stored in `sla_pause_intervals`. The first-response clock never pauses.
- Reassignment does not reset or extend any clock.
- A priority change recalculates both due dates from the original start time using the new priority's targets. The old and new due dates are audited.
- Editing an SLA policy applies only to complaints created afterwards. Each complaint keeps a policy snapshot (policy id, version and values).
- Reopening starts a new SLA cycle (`cycle_no + 1`) linked to the previous cycle. Exactly one cycle is open at a time.
- Warning at 80% of the elapsed target notifies the officer and the manager. A breach sets escalation level 1 and notifies the manager. At 150% of the resolution target the level becomes 2 and Super Admin is notified. Manual escalation by a manager (with reason) raises the level by one.
- A scheduled job evaluates SLA state periodically and is idempotent, so a job restart never duplicates warnings or escalations.

### FR-04F: Internal Processing Workflow

1. **Submission:** Validate fields and attachments, create the complaint
   and reference number, save the selected category/subcategory and
   routing snapshot, calculate initial priority/SLA, and create an audit
   event.
2. **Triage / review:** Department manager checks completeness, public
   asset jurisdiction, category, location, possible duplicates, and
   routing. The manager may accept, request citizen clarification,
   reroute, link a duplicate, or reject with a citizen-visible reason.
3. **Assignment:** Manager assigns the complaint to an active officer
   belonging to the responsible department/team. Assignment history is
   retained.
4. **Investigation / action:** Officer reviews details and attachments,
   records internal notes, optionally records site-inspection/action
   details, and sends citizen-visible updates separately.
5. **Clarification:** Officer sends a specific question and optional
   response due date. The complaint enters WAITING_FOR_CITIZEN; internal
   notes remain private. When the citizen responds, the complaint returns to the status it held before waiting (transition T08) and the assignee, or the department managers if it is unassigned, are notified.
6. **Resolution:** Officer records resolution summary, action taken,
   resolution date, and optional evidence. Manager review of resolutions is not part of the MVP (FD-30); a manager can reopen the complaint with a reason instead.
7. **Closure:** Citizen may confirm closure, or the system may close
   after a configurable no-response period with advance notification.
   The closure policy must be visible to the citizen.
8. **Reopen / escalate:** Eligible complaints may be reopened within a configurable window with a reason (defaults in FD-20). Escalation requires a reason and
   retains the prior assignment/status history.

Every action must be authorised server-side and recorded with actor,
timestamp, action, old/new values where relevant, and reason. Public
messages and internal notes must use separate visibility controls.

### FR-05: Government Service Applications

This is a later-phase module and is not part of the municipal complaint
MVP. If implemented later, it will use clearly labelled demonstration
services and synthetic data.

  -----------------------------------------------------------------------
  ID                      Requirement             Priority
  ----------------------- ----------------------- -----------------------
  FR-05.01                A citizen shall be able P1
                          to browse available     
                          service definitions.    

  FR-05.02                A service definition    P1
                          shall show its          
                          description,            
                          eligibility guidance,   
                          required documents, and 
                          expected processing     
                          information where       
                          configured.             

  FR-05.03                A citizen shall be able P1
                          to submit an            
                          application for an      
                          enabled service.        

  FR-05.04                The system shall        P1
                          validate                
                          service-specific fields 
                          and required            
                          attachments.            

  FR-05.05                The system shall        P1
                          generate a unique       
                          application reference   
                          number.                 

  FR-05.06                An authorised officer   P1
                          shall be able to review 
                          and process an          
                          application.            

  FR-05.07                An officer shall be     P1
                          able to request missing 
                          information from the    
                          citizen.                

  FR-05.08                A citizen shall be able P1
                          to provide the          
                          requested information.  

  FR-05.09                The citizen shall be    P1
                          able to track           
                          application status and  
                          history.                
  -----------------------------------------------------------------------

Any later demonstration of this module must use clearly labelled
synthetic services and data. It must not imply that a real government
certificate or approval is being issued.

### FR-06: Submission Tracking

  -----------------------------------------------------------------------
  ID                      Requirement             Priority
  ----------------------- ----------------------- -----------------------
  FR-06.01                A citizen shall be able P0
                          to view all their       
                          complaints and          
                          applications in one     
                          place.                  

  FR-06.02                A citizen shall be able P0
                          to search by reference  
                          number.                 

  FR-06.03                The system shall show   P0
                          the current status,     
                          submission date, and    
                          latest update.          

  FR-06.04                The system shall        P0
                          display a chronological 
                          timeline of public      
                          status changes and      
                          responses.              

  FR-06.05                The system should       P1
                          support filtering by    
                          type, status, and date. 
  -----------------------------------------------------------------------

A reference number alone must not grant access to private submission
details. Authentication and ownership checks remain mandatory.

### FR-07: Department and Category Management

  -----------------------------------------------------------------------
  ID                      Requirement             Priority
  ----------------------- ----------------------- -----------------------
  FR-07.01                An authorised           P0
                          administrator shall be  
                          able to create and      
                          update departments.     

  FR-07.02                An authorised           P0
                          administrator shall be  
                          able to create and      
                          update complaint        
                          categories.             

  FR-07.03                Each enabled category   P0
                          shall map to a          
                          responsible department  
                          or review queue.        

  FR-07.04                An administrator shall  P1
                          be able to activate or  
                          deactivate categories.  

  FR-07.05                The system should       P1
                          support                 
                          category-specific       
                          required fields.        

  FR-07.06                An administrator shall  P0
                          manage subcategories,   
                          department mappings,    
                          priority policies, and 
                          SLA policies.           

  FR-07.07                The system shall        P0
                          validate routing-rule   
                          conflicts and preserve  
                          effective-dated         
                          configuration history. 

  FR-07.08                The system shall        P0
                          route unmapped items to 
                          a controlled triage     
                          queue.                  
  -----------------------------------------------------------------------

A department or category that is inactive must not be offered for new
submissions, but historical records must remain readable to authorised
users.

### FR-08: Assignment and Work Queue

  -----------------------------------------------------------------------
  ID                      Requirement             Priority
  ----------------------- ----------------------- -----------------------
  FR-08.01                A department manager    P0
                          shall be able to view   
                          the department's        
                          unassigned queue.       

  FR-08.02                A manager shall be able P0
                          to assign a submission  
                          to an eligible officer  
                          in that department.     

  FR-08.03                A manager shall be able P0
                          to reassign a           
                          submission with a       
                          recorded reason.        

  FR-08.04                An officer shall be     P0
                          able to view their      
                          assigned work queue.    

  FR-08.05                The system shall record P0
                          assignment history.     

  FR-08.06                The system should       P1
                          support priority and    
                          due-date filters.       

  FR-08.07                The system shall        P0
                          calculate and display  
                          first-response and     
                          resolution deadlines.  

  FR-08.08                The system shall        P0
                          flag approaching and   
                          breached SLAs and      
                          support audited        
                          escalation.            
  -----------------------------------------------------------------------

An officer must be active and authorised for the relevant department
before assignment.

### FR-09: Workflow and Status Management

The workflow is enforced by one central workflow service that checks the current status, requested status, actor role, resource scope (ownership, department, assignment), required reason or data, and SLA effect. The transition matrix lives in backend code or configuration; invalid transitions are rejected. This section is the single authoritative definition (v0.3); it replaces the earlier transition list and the different variants in the plans and blueprint (resolution log R-10 to R-13).

**Primary statuses (citizen-visible):** SUBMITTED, UNDER_REVIEW, ASSIGNED, IN_PROGRESS, WAITING_FOR_CITIZEN, RESOLVED, CLOSED, REJECTED, REOPENED.

**Not statuses:** ESCALATED (flag plus record, FD-23), TRIAGE_REQUIRED (queue label via the Central Triage department, FD-27), priority and SLA flags (separate fields).

```mermaid
stateDiagram-v2
    [*] --> SUBMITTED
    SUBMITTED --> UNDER_REVIEW: T01 system routing
    UNDER_REVIEW --> ASSIGNED: T02 manager assigns
    UNDER_REVIEW --> WAITING_FOR_CITIZEN: T03 manager asks clarification
    UNDER_REVIEW --> REJECTED: T04 manager rejects
    ASSIGNED --> IN_PROGRESS: T05 officer starts work
    ASSIGNED --> WAITING_FOR_CITIZEN: T06 clarification
    IN_PROGRESS --> WAITING_FOR_CITIZEN: T07 clarification
    WAITING_FOR_CITIZEN --> UNDER_REVIEW: T08 resume (no assignee yet)
    WAITING_FOR_CITIZEN --> ASSIGNED: T08 resume
    WAITING_FOR_CITIZEN --> IN_PROGRESS: T08 resume
    IN_PROGRESS --> RESOLVED: T09 officer resolves
    IN_PROGRESS --> REJECTED: T10 officer rejects
    RESOLVED --> CLOSED: T11 confirm or auto-close
    RESOLVED --> REOPENED: T12 reopen
    CLOSED --> REOPENED: T12 reopen
    REOPENED --> ASSIGNED: T13 manager assigns
    ASSIGNED --> ASSIGNED: T14 reassign
    IN_PROGRESS --> ASSIGNED: T14 reassign
    REJECTED --> [*]
```

| ID | Transition | Allowed actor | Required data / guard | SLA effect |
|---|---|---|---|---|
| T01 | SUBMITTED to UNDER_REVIEW | System, in the same transaction as submission | Routing resolved to a department or to Central Triage | Clock already started at submission |
| T02 | UNDER_REVIEW to ASSIGNED | Department manager (own department); Super Admin (audited) | Active officer in the same department; assignment record | None |
| T03 | UNDER_REVIEW to WAITING_FOR_CITIZEN | Department manager | Public clarification question; optional response due date | Pause resolution clock if policy allows |
| T04 | UNDER_REVIEW to REJECTED | Department manager | Reason code and citizen-visible explanation | Stop clocks |
| T05 | ASSIGNED to IN_PROGRESS | Assigned officer | None | None |
| T06 | ASSIGNED to WAITING_FOR_CITIZEN | Assigned officer | As T03 | Pause if policy allows |
| T07 | IN_PROGRESS to WAITING_FOR_CITIZEN | Assigned officer | As T03 | Pause if policy allows |
| T08 | WAITING_FOR_CITIZEN to the status held before waiting | Citizen response (system action); or officer/manager resume with a reason | Previous status is read from status history. If still unassigned it returns to UNDER_REVIEW | Resume; record pause duration |
| T09 | IN_PROGRESS to RESOLVED | Assigned officer | Resolution summary, action taken, resolution date; evidence optional per subcategory policy | Stop resolution clock; record on-time or breached |
| T10 | IN_PROGRESS to REJECTED | Assigned officer | Reason code and citizen-visible explanation | Stop clocks |
| T11 | RESOLVED to CLOSED | Citizen confirmation; system auto-close (P1); manager or Super Admin with reason | Policy text shown to citizen | None |
| T12 | RESOLVED or CLOSED to REOPENED | Citizen within the reopen window; manager or Super Admin at any time | Mandatory reason; window and count rules from FD-20 | Start a new SLA cycle linked to the previous cycle |
| T13 | REOPENED to ASSIGNED | Department manager (may choose the previous officer) | Active officer in the department | None |
| T14 | ASSIGNED or IN_PROGRESS to ASSIGNED (reassign) | Department manager; Super Admin (audited) | Mandatory reason; previous assignment is ended, never deleted | Clock is not reset |

Notes:

- `REJECTED` is terminal in the MVP. There is no appeal; the citizen may file a new complaint.
- `ESCALATED` is not a primary status (FD-23). Escalation is recorded in `sla_escalations` and `complaints.escalation_level`, and it does not change the citizen-visible status.
- `TRIAGE_REQUIRED` is not a status. A complaint in Central Triage stays `UNDER_REVIEW` with `assigned_department_id` pointing to the `Central Triage` department.
- Any transition not listed above is rejected with a conflict error and is audited when the attempt was by an authenticated user.
- Every transition writes an immutable `complaint_status_history` row (actor, timestamp, from, to, reason) in the same transaction as the status change.

### FR-10: Notifications and Communication

  -----------------------------------------------------------------------
  ID                      Requirement             Priority
  ----------------------- ----------------------- -----------------------
  FR-10.01                The system shall create P0
                          an in-app notification  
                          when a submission is    
                          successfully created.   

  FR-10.02                The system shall notify P1
                          the citizen when a      
                          public status update    
                          occurs.                 

  FR-10.03                The system shall notify P1
                          an officer when work is 
                          assigned or reassigned. 

  FR-10.04                The system should       P1
                          support email           
                          notifications when      
                          email delivery is       
                          configured.             

  FR-10.05                A user shall be able to P1
                          view and mark           
                          notifications as read.  

  FR-10.06                The system shall avoid  P0
                          exposing sensitive      
                          details in notification 
                          previews.               
  -----------------------------------------------------------------------

Email delivery failure must not silently undo a successfully saved
complaint or application. Notification delivery should be retriable and
observable.

**v0.3 clarifications for FR-10.** FR-10.02, FR-10.03 and FR-10.05 are P1 in the table but are included in the MVP because the acceptance criteria and MVP list require them (R-24). The in-app notification event catalogue is:

| Event | Recipient | Priority | Preview text rule |
|---|---|---|---|
| COMPLAINT_SUBMITTED | Citizen; department manager queue | P0 | Reference number only |
| STATUS_CHANGED_PUBLIC | Citizen | P0 for MVP | New status label only |
| CLARIFICATION_REQUESTED | Citizen | P0 for MVP | "More information needed on CSP-..." |
| CLARIFICATION_RECEIVED | Assignee, or department managers if unassigned | P0 for MVP | Reference number only |
| ASSIGNED / REASSIGNED | Officer | P0 for MVP | Reference number and priority label |
| SLA_WARNING (80%) | Officer and manager | P0 for MVP | Reference number and due time |
| SLA_BREACHED / ESCALATED | Manager (L1); Super Admin (L2) | P0 for MVP | Reference number and level |
| ROUTED_TO_TRIAGE | Triage managers and Super Admin | P0 for MVP | Reference number only |
| RESOLVED | Citizen | P0 for MVP | "Your complaint has been resolved" |
| AUTO_CLOSE_REMINDER | Citizen | P1 | Reference number and closing date |
| REOPENED | Manager and previous assignee | P0 for MVP | Reference number only |

Previews never contain the complaint title, description, location or message text (FR-10.06). Notifications are written in the same transaction as the business change; external delivery uses the outbox and may fail or retry without affecting the complaint (BR-11).

### FR-11: Document Management

  -----------------------------------------------------------------------
  ID                      Requirement             Priority
  ----------------------- ----------------------- -----------------------
  FR-11.01                A citizen shall be able P0
                          to attach permitted     
                          files to a submission.  

  FR-11.02                The system shall        P0
                          validate file type and  
                          file size.              

  FR-11.03                The system shall        P0
                          generate safe storage   
                          names rather than       
                          trusting uploaded       
                          filenames.              

  FR-11.04                The system shall        P0
                          restrict document       
                          access to authorised    
                          users.                  

  FR-11.05                The system should       P1
                          support document        
                          download or preview     
                          where safe.             

  FR-11.06                The system should       P1
                          record document         
                          metadata and upload     
                          history.                
  -----------------------------------------------------------------------

Security controls: - Allow-list permitted file types. - Enforce size
limits. - Reject executable and disallowed content. - Do not serve
uploaded files as executable content. - Store files outside the public
web root or in private object storage. - Consider malware scanning
before production use. - Use synthetic documents for demonstrations.

**v0.3 clarifications for FR-11 (FD-08, FD-29).** Allow-list JPEG, PNG and PDF. Maximum 5 MB per file and 10 attachments per complaint, enforced on frontend and backend. Validate extension, declared MIME type and file signature; reject anything else. Store with a random key outside the web root; record `sha256`, display name, content type, size, uploader, visibility (`CITIZEN_VISIBLE` or `INTERNAL`) and context (`SUBMISSION`, `MESSAGE`, `RESOLUTION`). Staff may add resolution evidence marked citizen-visible or internal. Stripping EXIF/GPS data from images is P1. Download always passes an authorisation check (BR-10).

### FR-12: Dashboards and Reporting

**Citizen dashboard** - Total submissions. - Open submissions. -
Resolved submissions. - Recent updates. - Quick links to create a
complaint or application.

**Officer dashboard** - Assigned submissions. - New assignments. -
In-progress work. - Items waiting for citizen response. - Overdue items
where due dates are configured.

**Manager dashboard** - Department submission totals. - Unassigned
queue. - Workload by officer. - Status distribution. - Overdue and
escalated cases.

**Administrator dashboard** - System-wide user and submission counts. -
Department-level summaries. - Category-level summaries. - Activity and
audit summaries.

Reports must respect role and department access boundaries. Export
functionality is P2 unless explicitly approved.

### FR-13: Feedback

  -----------------------------------------------------------------------
  ID                      Requirement             Priority
  ----------------------- ----------------------- -----------------------
  FR-13.01                A citizen should be     P1
                          able to submit feedback 
                          after a complaint is    
                          resolved or closed.     

  FR-13.02                Feedback may include a  P1
                          rating and optional     
                          comment.                

  FR-13.03                A citizen shall not     P1
                          submit repeated         
                          feedback for the same   
                          resolution unless a     
                          configured correction   
                          process permits it.     

  FR-13.04                Managers should be able P2
                          to view aggregate       
                          feedback for their      
                          department.             
  -----------------------------------------------------------------------

Feedback must not be used as a substitute for a formal appeal or
grievance process.

**v0.3 clarification for FR-13.** Feedback is allowed once per resolution cycle (a reopened and re-resolved complaint can receive new feedback). It is available for RESOLVED and CLOSED complaints.

### FR-14: Audit Logging

  -----------------------------------------------------------------------
  ID                      Requirement             Priority
  ----------------------- ----------------------- -----------------------
  FR-14.01                The system shall record P0
                          important actions such  
                          as assignment, status   
                          changes, role changes,  
                          and administrative      
                          updates.                

  FR-14.02                Each audit event shall  P0
                          record actor, action,   
                          target record,          
                          timestamp, and relevant 
                          change summary.         

  FR-14.03                Audit records shall not P0
                          be editable through     
                          normal application      
                          functions.              

  FR-14.04                Authorised              P1
                          administrators shall be 
                          able to search audit    
                          records.                
  -----------------------------------------------------------------------

Do not store passwords, access tokens, or unnecessary sensitive content
in audit logs.

**v0.3 clarification for FR-14.** Besides the events listed, audit: Super Admin content views of complaints (FD-25), priority changes, routing changes, SLA pauses, resumes, breaches, escalations and policy changes, role changes, account lock and unlock, attachment rejection, and failed authorisation attempts by authenticated users. Audit rows are append-only.

### FR-15: Search and Filtering

  -----------------------------------------------------------------------
  ID                      Requirement             Priority
  ----------------------- ----------------------- -----------------------
  FR-15.01                Citizens shall be able  P0
                          to search their own     
                          records by reference    
                          number.                 

  FR-15.02                Officers shall be able  P1
                          to filter assigned      
                          records by status and   
                          date.                   

  FR-15.03                Managers shall be able  P1
                          to filter department    
                          records by category,    
                          officer, status,        
                          priority, and date.     

  FR-15.04                Administrators shall be P1
                          able to search          
                          permitted system        
                          records.                

  FR-15.05                Search results shall    P0
                          enforce the same access 
                          rules as direct record  
                          retrieval.              
  -----------------------------------------------------------------------

### FR-16: Administration and Configuration

  -----------------------------------------------------------------------
  ID                      Requirement             Priority
  ----------------------- ----------------------- -----------------------
  FR-16.01                Super Admin shall       P0
                          manage users and role   
                          assignments.            

  FR-16.02                Super Admin shall       P0
                          manage departments and  
                          categories.             

  FR-16.03                Super Admin shall       P1
                          manage service          
                          definitions when the    
                          service module is       
                          enabled.                

  FR-16.04                Super Admin shall       P1
                          configure workflow and  
                          notification settings   
                          within permitted        
                          limits.                 

  FR-16.05                Administrative changes  P0
                          shall create audit      
                          events.                 
  -----------------------------------------------------------------------

------------------------------------------------------------------------

## 5. Core Business Rules

  -----------------------------------------------------------------------
  Rule ID                             Business rule
  ----------------------------------- -----------------------------------
  BR-01                               Every complaint and application
                                      must have a unique reference
                                      number.

  BR-02                               A citizen can access only their own
                                      submissions.

  BR-03                               Officers can access only
                                      submissions allowed by their
                                      department and assignment
                                      permissions.

  BR-04                               Managers can manage work only
                                      within their authorised department
                                      scope.

  BR-05                               Only authorised roles can assign,
                                      reassign, resolve, reject, close,
                                      or reopen records.

  BR-06                               Internal notes are visible only to
                                      authorised staff.

  BR-07                               Every status transition must record
                                      actor, timestamp, old status, new
                                      status, and reason where required.

  BR-08                               A submission cannot be deleted
                                      through normal user functions after
                                      it has entered processing.

  BR-09                               Inactive categories and departments
                                      cannot receive new submissions.

  BR-10                               File access must be authorised
                                      independently of knowledge of a
                                      file URL or identifier.

  BR-11                               Notification failures must not
                                      corrupt the underlying submission
                                      transaction.

  BR-12                               All displayed dates and times must
                                      use a consistent stored timezone
                                      strategy; store timestamps in UTC
                                      and display in the configured local
                                      timezone.

  BR-13                               Demonstration data must be
                                      synthetic.

  BR-14                               The application must not claim to
                                      issue legally valid government
                                      certificates or approvals.

  BR-15                               Complaint categories and
                                      subcategories are configurable
                                      reference data, not hardcoded UI
                                      options.

  BR-16                               Department routing is based on the
                                      active subcategory mapping, with a
                                      controlled triage fallback.

  BR-17                               Citizens cannot set priority; only
                                      system rules and authorised,
                                      audited manager overrides can do so.

  BR-18                               SLA targets are configurable
                                      demonstration policies and must not
                                      be described as official guarantees.

  BR-19                               SLA pauses, resumes, breaches, and
                                      escalations must be auditable.

  BR-20                               Public responses and internal staff
                                      notes must be stored and authorised
                                      separately.

  BR-21                               Existing complaints retain their
                                      routing/category snapshot when
                                      configuration changes; migration or
                                      rerouting requires an authorised
                                      action.
  -----------------------------------------------------------------------

**Additional business rules (v0.3)**

| Rule ID | Business rule |
|---|---|
| BR-22 | Citizen reopening is limited to 14 days from `resolved_at` and 2 reopenings per complaint; managers and Super Admin may reopen at any time with a reason (FD-20). |
| BR-23 | A reference number is a lookup key only. Access always requires authentication and an ownership or scope check. |
| BR-24 | Every Super Admin view of complaint content creates an audit event (FD-25). |
| BR-25 | The Central Triage department cannot be deactivated or deleted. |
| BR-26 | An attachment upload failure never rolls back the complaint. |
| BR-27 | Notification previews never contain complaint title, description, location or message text. |
| BR-28 | A priority change recalculates SLA due dates from the original start time and the change is audited. |
| BR-29 | Each complaint has exactly one open SLA cycle; reopening closes the previous cycle and opens a linked new one. |
| BR-30 | An officer's access to a complaint ends when it is reassigned, except for the read-only record of past assignments. |

## 6. Use Cases

### UC-01: Citizen Registers

**Primary actor:** Citizen\
**Precondition:** Citizen does not already have an account using the
selected unique identifier.\
**Main flow:** 1. Citizen opens registration. 2. Citizen enters required
details. 3. System validates the input. 4. System checks uniqueness. 5.
System securely stores the account. 6. System requests verification if
enabled. 7. System confirms registration.

**Alternative flows:** - Required field missing: show field-level
validation. - Duplicate identifier: show a safe error and offer sign-in
or recovery. - Verification failure: allow a controlled retry.

**Postcondition:** Account exists in the configured initial state.

### UC-02: Citizen Submits a Complaint

**Primary actor:** Citizen\
**Precondition:** Citizen is authenticated and an active category
exists.\
**Main flow:** 1. Citizen selects Create Complaint. 2. System displays
the complaint form. 3. Citizen selects category and enters details. 4.
Citizen attaches permitted documents if needed. 5. Citizen reviews and
submits. 6. System validates all fields and files. 7. System saves the
complaint and generates a reference number. 8. System routes the
complaint to the configured queue. 9. System creates a notification. 10.
System displays the confirmation and reference number.

**Alternative flows:** - Invalid form: display validation errors without
losing valid input. - Invalid attachment: reject the file and explain
the permitted formats/size. - Save failure: show an error and do not
display a false success message. - Routing configuration missing: place
the record in a controlled administrator review queue and log the issue.

**Postcondition:** A complaint exists with status SUBMITTED or the
configured initial review state.

### UC-03: Manager Assigns a Complaint

**Primary actor:** Department Manager\
**Precondition:** Manager is authenticated; complaint is in the
manager's department queue.\
**Main flow:** 1. Manager opens the unassigned queue. 2. Manager selects
a complaint. 3. Manager selects an eligible officer. 4. System validates
department membership and officer status. 5. Manager confirms
assignment. 6. System records assignment history. 7. System updates the
workflow state. 8. System notifies the officer.

**Alternative flow:** If the officer is inactive or belongs to another
department, reject the assignment.

**Postcondition:** Complaint is assigned and the action is audited.

### UC-04: Officer Updates a Complaint

**Primary actor:** Department Officer\
**Precondition:** Complaint is assigned to the officer or otherwise
accessible under explicit permissions.\
**Main flow:** 1. Officer opens assigned work. 2. Officer reviews
details and permitted attachments. 3. Officer adds a public response or
internal note. 4. Officer selects a valid next status. 5. System
validates permission and transition. 6. System records the update and
audit event. 7. System creates any required citizen notification.

**Postcondition:** Complaint history reflects the action.

### UC-05: Citizen Tracks a Submission

**Primary actor:** Citizen\
**Precondition:** Citizen is authenticated.\
**Main flow:** 1. Citizen opens My Submissions. 2. Citizen selects a
record or searches by reference number. 3. System verifies ownership. 4.
System displays status, timeline, public responses, and permitted
attachments.

**Alternative flow:** If the record does not belong to the citizen,
return a safe not-found/unauthorised response without disclosing its
existence.

### UC-06: Officer Requests Clarification

**Primary actor:** Department Officer\
**Precondition:** Officer is authorised to process the submission.\
**Main flow:** 1. Officer selects Request Clarification. 2. Officer
enters a citizen-visible question and optional due date. 3. System
validates the request. 4. System changes status to WAITING_FOR_CITIZEN.
5. System notifies the citizen. 6. Citizen responds through the portal.
7. System records the response and returns the item to the configured
review queue.

### UC-07: Super Admin Creates a Department

**Primary actor:** Super Admin\
**Precondition:** Super Admin is authenticated and authorised.\
**Main flow:** 1. Admin opens department management. 2. Admin enters
department name, code, description, and status. 3. System validates
uniqueness and required fields. 4. System saves the department. 5.
System records an audit event.

### UC-08: Citizen Submits Feedback

**Primary actor:** Citizen\
**Precondition:** Complaint is in an eligible resolved/closed state and
feedback has not already been submitted.\
**Main flow:** 1. Citizen opens the completed complaint. 2. System
displays the feedback form. 3. Citizen selects a rating and optionally
enters a comment. 4. System validates and stores feedback. 5. System
confirms submission.

------------------------------------------------------------------------

## 7. Status and Workflow Definitions

### 7.1 Proposed Complaint Statuses

  ---------------------------------------------------------------------------
  Status                  Meaning                 Typical responsible role
  ----------------------- ----------------------- ---------------------------
  SUBMITTED               Citizen has submitted   System
                          the complaint           

  UNDER_REVIEW            Complaint is being      Manager or review team
                          checked/routed          

  ASSIGNED                Complaint is assigned   Manager
                          to an officer           

  IN_PROGRESS             Officer is              Officer
                          investigating or acting 

  WAITING_FOR_CITIZEN     More information is     Officer
                          required                

  RESOLVED                Resolution details have Officer
                          been recorded           

  CLOSED                  Processing is complete  Citizen/system/authorised
                          under the closure       role
                          policy                  

  REJECTED                Complaint cannot be     Authorised staff
                          processed, with reason  

  ESCALATED               Complaint requires      Manager
                          higher-level attention  

  REOPENED                Previously resolved     Authorised role
                          complaint is being      
                          reviewed again          
  ---------------------------------------------------------------------------

**v0.3 note on the table above.** ESCALATED is not a primary status (it is a flag and record, FD-23). The authoritative status model and transitions are in FR-09.

### 7.2 Workflow Requirements

-   Maintain a transition matrix in backend code or configuration.
-   Validate every transition server-side.
-   Require reasons for rejection, reassignment, escalation, and
    reopening.
-   Maintain immutable status history.
-   Separate internal notes from citizen-visible messages.
-   Define closure and reopening policy before implementation.

## 8. Data Requirements -- Conceptual Model

The following entities are proposed. Exact attributes, constraints,
indexes, and relationships will be finalised during database design.

  Entity                 Purpose
  ---------------------- -----------------------------------------
  User                   Login identity and account status
  Role                   Named application role
  Permission             Fine-grained capability
  UserRole               User-to-role mapping
  Department             Organisational department
  DepartmentMembership   User's department and designation
  Category               Top-level complaint classification
  Subcategory            Detailed complaint type and form guidance
  RoutingRule            Category, subcategory, and optional area routing
  SLAPolicy              Configurable response and resolution targets
  PriorityAssessment     Initial/current priority and change reasons
  SLAEvent               SLA start, pause, resume, breach, and stop events
  ServiceDefinition      Configurable service catalogue (future phase)
  Complaint              Citizen complaint master record and routing snapshot
  ServiceApplication     Service application master record (future phase)
  Assignment             Assignment and reassignment history
  StatusHistory          Workflow transition history
  Comment                Public response or internal note
  Attachment             Uploaded document metadata
  Notification           In-app notification and delivery status
  Feedback               Citizen rating and feedback
  AuditLog               Security and business audit events

**Entity additions and corrections (v0.3).** The duplicate `Department` row above is removed. Added or changed items:

| Item | Addition |
|---|---|
| `areas` (new table) | `id`, `code`, `name`, `active`; seeded with 8 demo wards. Complaints reference an area (optional) in addition to free-text location. |
| `departments` | Add `is_triage BOOLEAN`. Exactly one active triage department is seeded and cannot be deactivated. |
| `complaints` | Add `area_id`, `initial_priority`, `priority_reason`, `routing_rule_id`, `routing_snapshot` (JSONB: category, subcategory, department, rule version, reason), `escalation_level` (0 to 2), `sla_cycle_no`, `reopen_count`, `closed_reason`, `idempotency_key` (unique per citizen). |
| `attachments` | Add `visibility` (`CITIZEN_VISIBLE` or `INTERNAL`), `context` (`SUBMISSION`, `MESSAGE`, `RESOLUTION`), `sha256`, `content_type`, `size_bytes`, `storage_key`, `scan_state`. |
| `sla_calendars` and `sla_calendar_holidays` (new tables) | Working days, business hours, time zone and holiday dates referenced by SLA policies. |
| `sla_policies` | Add `pause_on_waiting BOOLEAN` and a version number used for snapshots. |
| `sla_instances` | Add `cycle_no`, linked previous cycle, first-response and resolution due times, outcome. |
| `notifications` | Add `event_type` and a generic preview field. |
| `notification_outbox` | Doubles as the demo mailbox for the `EmailSender` dev adapter. |
| `department_memberships` | One active membership per staff user in the MVP, enforced by a partial unique index. |
| Seed data | Departments (including Central Triage), 7 categories with subcategories, 8 areas, default SLA calendar and holidays, SLA and priority policies, routing rules, and synthetic demo users for each role. |

### 8.1 Data Design Principles

-   Use generated internal primary keys.
-   Use separate public reference numbers for citizen-facing tracking.
-   Use foreign keys and appropriate unique constraints.
-   Use created/updated timestamps.
-   Use optimistic locking where concurrent updates are possible.
-   Add indexes for common filters such as status, department, assigned
    officer, category, and created date.
-   Use soft deactivation for reference data where historical integrity
    matters.
-   Avoid storing redundant personal information in multiple tables.
-   Define retention and deletion rules before production use.

## 9. Non-Functional Requirements

### 9.1 Security

-   Use Spring Security and a secure authentication mechanism.
-   Hash passwords using a modern adaptive algorithm such as BCrypt or
    Argon2.
-   Enforce least privilege and server-side RBAC.
-   Validate ownership, department scope, and assignment scope on every
    protected record operation.
-   Validate and encode user input appropriately.
-   Protect against common web vulnerabilities, including SQL injection,
    XSS, CSRF where applicable, broken access control, and insecure file
    upload.
-   Apply rate limiting to authentication and sensitive endpoints.
-   Keep secrets outside source control.
-   Use HTTPS in deployed environments.
-   Do not log passwords, tokens, or sensitive document contents.

**v0.3 security decisions.** Authentication follows FD-17; uploads follow FD-08; passwords follow the FR-01 clarifications. CORS is restricted to configured origins and is unnecessary when the SPA is served by the backend (FD-32). Security headers (CSP, `X-Content-Type-Options`, `Referrer-Policy`, frame protection) are enabled. Rate limits (defaults, configurable): login 5 failures per 15 minutes per account and IP; complaint submission 10 per hour per citizen; uploads 20 per hour per user. Dependency vulnerability scanning runs in CI.

### 9.2 Performance

Proposed initial targets, to be measured and adjusted: - Typical read
API response: under 1 second at the agreed test load. - Typical write
API response: under 2 seconds excluding external delivery services. -
Use pagination for list endpoints. - Avoid N+1 database query
patterns. - Add indexes based on query patterns and explain plans.

### 9.3 Availability and Reliability

-   Handle application errors consistently.
-   Use database transactions for related business changes.
-   Ensure notification delivery does not compromise core transactions.
-   Provide health-check endpoints for deployment monitoring.
-   Log errors with correlation/request identifiers.
-   Define backup and restore procedures before production use.

### 9.4 Usability and Accessibility

-   Responsive layouts for desktop, tablet, and mobile browsers.
-   Clear validation messages.
-   Consistent navigation and page layouts.
-   Keyboard-accessible controls.
-   Labels for form fields.
-   Sufficient colour contrast.
-   Do not communicate status using colour alone.

### 9.5 Maintainability

-   Use a layered backend structure.
-   Keep controllers thin and business rules in services/domain
    components.
-   Use DTOs rather than exposing persistence entities directly.
-   Centralise validation and exception handling.
-   Use database migrations.
-   Maintain automated tests.
-   Document setup and configuration.

### 9.6 Scalability

-   Start with a modular monolith.
-   Separate modules by business capability.
-   Use stateless application instances where practical.
-   Keep file storage abstracted from local filesystem implementation.
-   Consider caching and asynchronous processing only when justified by
    measured needs.

### 9.7 Privacy

-   Use synthetic data during development and demonstrations.
-   Collect only fields necessary for defined functions.
-   Restrict access to personal data.
-   Define data retention and deletion policies.
-   Do not use real government identity data in the portfolio
    demonstration.

## 10. Selected Technical Architecture

**Architecture decision:** Modular monolith for the initial portfolio MVP. One Spring Boot backend deployable, one PostgreSQL database, and one React + TypeScript web client. This is an accepted technical direction, documented further in the detailed development plan (ADR-001). Do not start with microservices or split the database into separate service databases at MVP stage.

### 10.1 High-level architecture diagram

```mermaid
flowchart TB
    U[Citizen / Officer / Manager / Admin] --> WEB[React + TypeScript Responsive Web App]
    WEB -->|REST / JSON| API[Spring Boot Modular Monolith]
    API --> ID[Identity & Access]
    API --> CIT[Citizen & User Management]
    API --> ADM[Department / Category Administration]
    API --> CMP[Complaint Management]
    API --> ROUTE[Routing / Assignment / Priority]
    API --> WF[Workflow / Public Communication]
    API --> SLA[SLA / Escalation]
    API --> ATT[Attachment Management]
    API --> NOT[Notifications]
    API --> REP[Reporting]
    API --> AUD[Audit]
    ID & CIT & ADM & CMP & ROUTE & WF & SLA & ATT & NOT & REP & AUD --> DB[(PostgreSQL)]
    DB --> MIG[Flyway Migrations]
    API -. adapter .-> FILE[Local File Storage initially]
    API -. optional later .-> EMAIL[Email Provider]
```

### 10.2 Frontend

- React + TypeScript
- React Router
- TanStack Query for server state
- Tailwind CSS or a consistent component library (confirm during UI foundation)
- Form validation library selected during implementation
- Centralised API client, error handling, loading and empty states
- Responsive web app; native mobile apps are out of scope for MVP

### 10.3 Backend

- Java 21 LTS
- Spring Boot (choose a supported release compatible with Java 21)
- Spring Web, Spring Security, Spring Data JPA, Hibernate
- Bean Validation
- PostgreSQL driver
- Flyway database migrations
- OpenAPI/Swagger
- JUnit 5, Mockito; Testcontainers only if practical for the laptop/resources
- Maven Wrapper for repeatable builds

### 10.4 Initial module boundaries

- identity / access
- citizen / user
- department / administration
- category catalogue
- complaint
- routing / assignment
- workflow / communication
- SLA / escalation
- attachment
- notification
- feedback
- reporting
- audit
- common technical infrastructure

Each module owns its application logic and persistence access. Other modules must not directly call its repository or write its tables; collaborate through module services/interfaces or application events. Avoid circular dependencies. API DTOs must not expose JPA entities. Shared `common` code is for genuinely cross-cutting technical concerns, not a dumping ground for business logic.

### 10.5 Infrastructure and tools

- Git and GitHub monorepo
- PostgreSQL local install initially (Docker is optional later, not required to start)
- DBeaver Community
- Flyway
- diagrams.net for editable architecture/ER diagrams
- GitHub Actions CI after local build/test works
- Local file storage behind an attachment-storage interface initially; external object storage can be added later
- In-app notifications initially; email provider integration is optional and pending MVP decision

**Hosting decision (FD-32).** Build the React app and let the Spring Boot application serve it, giving one deployable and one origin, which avoids cross-site cookie and CORS problems with the refresh-token cookie. A separate static host plus API host is possible but then requires a same-site arrangement (for example a shared parent domain). Docker is optional and not an MVP gate. Free-tier limits and sleep behaviour must be re-verified immediately before deployment.

### 10.6 Future microservice extraction

Only consider extracting a module after a real need is demonstrated: independent scaling/deployment, team ownership, fault isolation, security isolation, or a distinct availability requirement. Candidate modules might include notification, reporting, or attachment storage. Extract incrementally, define a stable API/event contract, give the service ownership of its data, and add operational controls before production use. This is a future option, not an MVP task.

## 11. API Requirements -- Initial Resource Outline

Exact paths, request/response schemas, pagination format, and error
codes will be defined in the API design phase.

  ---------------------------------------------------------------------------
  Resource                                Example operations
  --------------------------------------- -----------------------------------
  `/api/v1/auth`                          register, login, refresh, logout,
                                          password recovery

  `/api/v1/users/me`                      get and update own profile

  `/api/v1/departments`                   list active departments; admin
                                          management

  `/api/v1/categories`                    list active categories; admin
                                          management

  `/api/v1/complaints`                    create, list own, retrieve own

  `/api/v1/complaints/{id}/history`       retrieve permitted timeline

  `/api/v1/complaints/{id}/assignments`   manager assignment actions

  `/api/v1/complaints/{id}/priority`      authorised priority review

  `/api/v1/complaints/{id}/escalations`   escalation actions/history

  `/api/v1/complaints/{id}/status`        authorised workflow transition

  `/api/v1/complaints/{id}/comments`      public response/internal note

  `/api/v1/complaints/{id}/attachments`   upload/list/download authorised
                                          files

  `/api/v1/service-definitions`           browse configured services

  `/api/v1/service-applications`          create and track applications

  `/api/v1/notifications`                 list and mark read

  `/api/v1/feedback`                      submit and view permitted feedback

  `/api/v1/reports`                       role-scoped reports

  `/api/v1/admin/audit-logs`              authorised audit search
  ---------------------------------------------------------------------------

API design rules: - Version APIs. - Use appropriate HTTP methods and
status codes. - Validate inputs on the server. - Use consistent error
response structures. - Paginate collection endpoints. - Do not expose
internal entity fields unnecessarily. - Enforce authorisation at the
service/data-access boundary. - Document endpoints with OpenAPI.

### 11.1 Final Endpoint Names (v0.3)

The three source documents used different names for the same resources. These names are agreed and replace the outline above where they differ.

| Area | Final endpoints (all under `/api/v1`) |
|---|---|
| Auth | `POST /auth/register`, `/auth/login`, `/auth/refresh`, `/auth/logout`, `/auth/forgot-password`, `/auth/reset-password` |
| Profile | `GET /me`, `PATCH /me` |
| Catalogue (read) | `GET /catalogue/categories`, `GET /catalogue/categories/{id}/subcategories`, `GET /catalogue/areas` |
| Complaints | `POST /complaints` (requires `Idempotency-Key` header), `GET /complaints/mine`, `GET /complaints/{id}`, `GET /complaints/by-reference/{reference}`, `GET /complaints/{id}/history` |
| Communication | `POST /complaints/{id}/messages`, `POST /complaints/{id}/clarification-response`, `POST /complaints/{id}/internal-notes`, `GET /complaints/{id}/internal-notes` (staff only) |
| Workflow | `POST /complaints/{id}/transitions`, `POST /complaints/{id}/resolve`, `POST /complaints/{id}/assignments`, `POST /complaints/{id}/priority`, `POST /complaints/{id}/escalations` |
| Attachments | `POST /complaints/{id}/attachments`, `GET /attachments/{id}/download` |
| Feedback | `POST /complaints/{id}/feedback`, `GET /complaints/{id}/feedback` |
| Queues | `GET /work-queue/mine` (officer), `GET /departments/{id}/queue` (manager, including the Central Triage department) |
| Notifications | `GET /notifications`, `POST /notifications/{id}/read`, `POST /notifications/read-all` |
| Reports | `GET /reports/department-summary`, `GET /reports/sla`, `GET /reports/system-summary` |
| Admin | `/admin/users`, `/admin/departments`, `/admin/catalogue/categories`, `/admin/catalogue/subcategories`, `/admin/routing-rules`, `/admin/priority-policies`, `/admin/sla-policies`, `/admin/sla-calendars`, `/admin/audit-events` (each `GET`, `POST`, `PATCH` as applicable) |

Retired names (do not use): `/users/me`, `/citizens/me`, `/categories`, `/complaint-categories`, `/complaints/{id}/status`, `/complaints/{id}/comments`, `/manager/queues`, `/officer/assignments`, `/admin/audit-logs`, `/admin/configuration`. Paths, DTOs and error codes are still finalised in the OpenAPI contract (Detailed Plan Phase 6), but these names are the agreed starting point.

## 12. User Interface Requirements -- Proposed Screens

### Public and Citizen Screens

1.  Landing page.
2.  Registration.
3.  Login.
4.  Password recovery.
5.  Citizen dashboard.
6.  Profile.
7.  Create complaint with dynamic category/subcategory fields.
8.  Complaint confirmation.
9.  My complaints.
10. Complaint details and timeline.
11. Service catalogue.
12. Service application form.
13. My service applications.
14. Notifications.
15. Feedback form.

### Officer Screens

1.  Officer dashboard.
2.  Assigned work queue.
3.  Submission details.
4.  Add response/internal note.
5.  Request clarification.
6.  Update status.
7.  Work history.

### Manager Screens

1.  Department dashboard.
2.  Unassigned queue.
3.  Department submission list.
4.  Assignment/reassignment screen.
5.  Officer workload.
6.  Priority and SLA monitoring queue.
7.  Escalation queue.
8.  Department reports.

### Super Admin Screens

1.  System dashboard.
2.  User management.
3.  Role and permission management.
4.  Department management.
5.  Category and subcategory catalogue management.
6.  Department and geographic routing-rule management.
7.  Priority policy and SLA calendar management.
8.  Service definition management (future phase).
9.  Workflow configuration.
10. Notification configuration.
11. Audit log search.

**v0.3 note on screens.** Service catalogue, service application form and My service applications (citizen items 11 to 13), and service definition management (admin item 8) are post-MVP. Add to the MVP: an emergency guidance banner on the complaint form, a closure/reopen policy notice on the resolved complaint screen, a Central Triage queue view for designated managers and Super Admin, and (demo only) a Super Admin view of the dev mailbox (`notification_outbox`).

## 13. Validation and Error Handling

-   Every input must be validated on the backend, even if frontend
    validation exists.
-   Validation errors should identify the affected field where safe.
-   Return consistent error structures with a trace/correlation
    identifier.
-   Do not expose stack traces or internal implementation details to end
    users.
-   Distinguish validation, authentication, authorisation, conflict,
    not-found, and server errors.
-   Handle duplicate submissions safely, using idempotency protection
    where appropriate.
-   Prevent double-clicks or network retries from creating duplicate
    records when the same submission request is retried.

## 14. Testing Requirements

### 14.1 Unit Tests

-   Service-layer business rules.
-   Workflow transition rules.
-   Assignment permissions.
-   Validation rules.
-   Reference number generation.
-   Category/subcategory validation and routing-rule selection.
-   Priority calculation and authorised override.
-   SLA calculation, pause/resume, breach, and escalation.
-   Notification orchestration.

### 14.2 Integration Tests

-   Repository/database operations.
-   Authentication and authorisation.
-   Complaint creation and retrieval.
-   Assignment and status updates.
-   Category-to-department routing and triage fallback.
-   SLA lifecycle and escalation events.
-   File metadata and access controls.
-   Notification persistence.

### 14.3 API Tests

-   Valid and invalid requests.
-   Missing/expired authentication.
-   Role and ownership restrictions.
-   Pagination and filtering.
-   Conflict and invalid workflow transitions.

### 14.4 Frontend Tests

-   Form validation.
-   Login and protected navigation.
-   Citizen complaint submission.
-   Tracking and timeline display.
-   Role-specific navigation.
-   Error, loading, and empty states.

### 14.5 End-to-End Scenarios

1.  Citizen registers and logs in.
2.  Citizen submits a complaint.
3.  Manager assigns the complaint.
4.  Officer processes it.
5.  Officer requests clarification.
6.  Citizen responds.
7.  Officer resolves the complaint.
8.  Citizen views the resolution and submits feedback.

## 15. Acceptance Criteria -- First Release

The first release is accepted when all of the following are true:

-   A citizen can register, sign in, and manage permitted profile
    fields.
-   A citizen can create a complaint with valid data.
-   The system generates a unique reference number.
-   The selected category/subcategory is active and dynamically loaded
    from the configured catalogue.
-   The complaint is routed to the mapped department or triage queue.
-   The system calculates priority and first-response/resolution targets
    using the active policy.
-   Approaching and breached SLA items are visible to authorised staff.
-   A manager can assign it to an eligible officer and record any
    reassignment reason.
-   The officer can process it using valid workflow transitions.
-   Public responses and internal notes are separated.
-   The citizen can track status and view the public timeline.
-   Authorised users can upload and access permitted documents securely.
-   In-app notifications are created for defined events.
-   Role, ownership, department, and assignment restrictions are
    enforced by the backend.
-   Important actions, priority changes, routing changes, SLA pauses,
    and escalations are recorded in audit history.
-   Automated tests cover routing fallback, priority rules, SLA clock
    behaviour, workflow transitions, and security rules.
-   API documentation and project setup instructions are available.
-   The application can be run locally using documented steps.

**Additional acceptance criteria (v0.3)**

-   Retrying the same `POST /complaints` with the same `Idempotency-Key` returns the original complaint and creates no duplicate.
-   Reference numbers match `CSP-YYYY-XXXXXXXX`, are unique and are not sequential.
-   A complaint with no active routing rule appears in the Central Triage queue with status UNDER_REVIEW and still gets a reference number.
-   Password reset works end to end in the demo using the dev mailbox adapter.
-   Uploads outside the allow-list, over 5 MB, or with a mismatching file signature are rejected; the complaint itself is unaffected by an upload failure.
-   A citizen can reopen a resolved complaint within 14 days and not after; a manager can reopen with a reason at any time.
-   SLA tests cover business-calendar arithmetic, holiday skipping, pause and resume, priority-change recalculation, the 80% warning, breach (level 1) and 150% (level 2) escalation, and reopening cycles.
-   Every transition T01 to T14 has a positive test and the invalid-transition and wrong-role negative tests.
-   Super Admin viewing a complaint creates an audit event.
-   Notification previews contain no complaint text.
-   The seed data loads the Central Triage department, 7 categories, 8 wards, the default SLA calendar and synthetic demo users for all four roles.

## 16. Out of Scope for Initial Release

Unless explicitly added during requirements approval: - Native mobile
applications. - Real payment processing. - Integration with live
government databases. - Aadhaar or other national identity
verification. - Legally valid certificate issuance. - Digital
signatures. - Production SMS gateway integration. - GIS mapping and live
geospatial integrations. - AI-based complaint classification or
automatic decision-making. - Microservices deployment. - Multi-state
production rollout.

These may be considered later as separate, scoped enhancements.

## 17. Risks and Mitigations

  -----------------------------------------------------------------------
  Risk                                Mitigation
  ----------------------------------- -----------------------------------
  Scope becomes too large             Deliver a complaint-management MVP
                                      before enabling service
                                      applications

  Unclear government workflow         Use configurable demonstration
  assumptions                         workflows and document assumptions

  Sensitive data exposure             Use synthetic data and enforce
                                      least-privilege access

  Insecure attachments                Allow-list formats, enforce size
                                      limits, store privately, and scan
                                      before production

  Complex role permissions            Define a permission matrix and test
                                      negative access cases

  Notification provider failure       Persist notifications and retry
                                      delivery asynchronously

  Overengineering                     Start with a modular monolith and
                                      add infrastructure only when needed

  AI-generated code defects           Review generated code, run tests,
                                      and understand every change
  -----------------------------------------------------------------------

## 18. Suggested Delivery Phases

### Phase 0 -- Requirements Approval

-   Confirm project scope and user roles.
-   Approve complaint and service workflows.
-   Confirm languages, geography, and platform scope.
-   Finalise MVP and deferred features.

### Phase 1 -- Solution Design

-   Use-case diagrams.
-   Permission matrix.
-   Workflow transition matrix.
-   ER diagram and database schema.
-   API contracts.
-   Wireframes.

### Phase 2 -- Foundation

-   Repository setup.
-   Backend and frontend scaffolding.
-   Database migrations.
-   Global error handling.
-   Logging and configuration.
-   Authentication and authorisation.

### Phase 3 -- Complaint MVP

-   Citizen profile.
-   Complaint creation.
-   Reference number.
-   Department routing.
-   Citizen tracking.
-   Officer and manager workflows.

### Phase 4 -- Supporting Features

-   Attachments.
-   Notifications.
-   Comments and clarification.
-   Audit logs.
-   Dashboards and reports.

### Phase 5 -- Service Applications

-   Service catalogue.
-   Configurable forms.
-   Application processing workflow.
-   Tracking and notifications.

### Phase 6 -- Quality and Delivery

-   Automated test suite.
-   Security review.
-   Responsive UI review.
-   Docker deployment.
-   CI pipeline.
-   README, architecture diagram, screenshots, and demo data.

**v0.3 note on phases.** The phase list above is a high-level view. For execution, the numbered phases in Detailed Development Plan v2.2 (Phases 1 to 18) are canonical (FD-36). SRS Phase 5 (service applications) is post-MVP and Phase 6 items such as Docker are not MVP gates.

## 19. Requirements Decisions Register (final, v0.3)

State legend: **SELECTED** means agreed earlier and fixed. **PROPOSED** means a working default chosen to close an open question; it becomes final when the project owner approves it, and it must not be changed silently. **DEFERRED** means intentionally postponed past the MVP.

Mapping from the old register: D-01 to FD-01, D-02 and D-14 to FD-02, D-03 to FD-03, D-04 to FD-04, D-05 to FD-05, D-06 to FD-06, D-07 to FD-07, D-08 to FD-08, D-09 to FD-09, D-10 to FD-10, D-11 to FD-11, D-12 to FD-12, D-13 to FD-13. Appendix C.4 open decisions map to FD-14, FD-15, FD-19 to FD-22 and FD-13.

| ID | Decision area | Final value | State |
|---|---|---|---|
| FD-01 | Submission types | Complaints only in the MVP. Service applications (FR-05) are deferred to a post-MVP phase. | SELECTED |
| FD-02 | Geography | One fictional **Demo District** with 8 seeded wards (`Demo Ward 01` to `Demo Ward 08`) held in an `areas` reference table. Ward-based routing rules are deferred (P2); the data model supports them. Replaces D-02 and D-14 (duplicates). | PROPOSED |
| FD-03 | Client platform | Responsive web application only. No native mobile app. | PROPOSED |
| FD-04 | Admin experience | One React SPA with role-specific areas; no separate admin application. | PROPOSED |
| FD-05 | Languages | English. All UI strings externalised (i18n-ready) so Telugu can be added later. | PROPOSED |
| FD-06 | MVP scope | SRS Appendix A (16 items) plus citizen feedback as the last MVP slice. Audit logging is built from the first slice onward, not as a late add-on. | PROPOSED |
| FD-07 | Email | No external email provider in the MVP. A `EmailSender` port is implemented by a dev/demo adapter that writes to `notification_outbox` (viewable by Super Admin in demo). A real SMTP adapter can be added later without changing callers. | PROPOSED |
| FD-08 | Uploads | In MVP. Allow-list: JPEG, PNG, PDF. Max 5 MB per file, max 10 attachments per complaint. Validate extension, declared MIME and file signature. Random storage keys, private storage, authorised download only. EXIF/GPS stripping for images is P1. | PROPOSED |
| FD-09 | Analytics and export | Role dashboards plus SLA summary. CSV/other exports are P2. | PROPOSED |
| FD-10 | Sample service applications | None selected; decided when the post-MVP service module starts. | DEFERRED |
| FD-11 | Initial domain | Municipal and local public-service complaints. | SELECTED |
| FD-12 | Seed catalogue | SRS FR-04A as corrected in v0.3 (7 categories, codes ROAD, WASTE, WATER, LIGHT, DRAIN, FACILITY, PLAN). Reference data, editable by Super Admin. | PROPOSED |
| FD-13 | SLA targets | FR-04E demonstration defaults. Not statutory, not a promise by any real authority. | PROPOSED |
| FD-14 | Login identifier | Email is required, normalised and unique. Phone is optional, not verified and not required to be unique. | PROPOSED |
| FD-15 | Account verification | No email/mobile verification in the MVP (no real mail provider). Authenticated account is sufficient for the demo. Verification becomes P1 once a real email adapter exists. | PROPOSED |
| FD-16 | Password reset | Single-use token, 30-minute expiry, delivered through `EmailSender` (see FD-07). Generic response whether or not the email exists. | PROPOSED |
| FD-17 | Authentication | Short-lived access JWT (15 min) held in memory only. Rotating refresh token (7 days) in an `HttpOnly; Secure; SameSite` cookie, stored hashed server-side so it can be revoked. Nothing sensitive in localStorage/sessionStorage. CSRF protection (custom header plus origin check) on cookie-authenticated endpoints (`/auth/refresh`, `/auth/logout`). | PROPOSED |
| FD-18 | Reference number | `CSP-YYYY-XXXXXXXX`: 8 random characters from an unambiguous 31-character alphabet (digits 2-9, letters A-Z except I, L, O) (no `0 O 1 I L`), unique constraint with retry. Non-sequential per FR-04.04. A reference number never grants access on its own. | PROPOSED |
| FD-19 | Closure | Citizen confirmation closes a resolved complaint (P0). Auto-close after a no-response period is P1: default 7 days, reminder on day 5, configurable, can be switched off. Citizen-visible policy text on the resolved screen. | PROPOSED |
| FD-20 | Reopening | Citizen may reopen from RESOLVED or CLOSED within 14 days of `resolved_at`, with a reason, maximum 2 citizen reopenings. Manager or Super Admin may reopen at any time with a reason. After the window the citizen files a new complaint that can reference the old one. | PROPOSED |
| FD-21 | SLA calendar | Mon to Fri, 09:30 to 17:30, time zone `Asia/Kolkata`, seeded synthetic demo holidays; all configurable by Super Admin. | PROPOSED |
| FD-22 | SLA clock rules | Resolution clock pauses only in `WAITING_FOR_CITIZEN`, controlled by a per-policy flag (default on). First-response clock never pauses. Reassignment does not reset the clock. A priority change recalculates due dates from the original start time using the new priority's policy, recording old and new values. Editing an SLA policy affects only complaints created afterwards (policy snapshot). | PROPOSED |
| FD-23 | Escalation model | Escalation is a **flag plus record**, not a primary status. `escalation_level` 0 to 2. L1 (manager notified, queue flag) at breach. L2 (Super Admin notified) when elapsed time reaches 150% of the resolution target. Manager may escalate manually with a reason. Warning at 80% elapsed. | PROPOSED |
| FD-24 | Officer visibility | Assigned complaints only, plus read-only view of their own past assignments. Manager-granted wider access is P2. | PROPOSED |
| FD-25 | Super Admin access | May view any complaint; every content view creates an audit event. Write actions limited to assign/reassign, reroute and exceptional close/reopen, each with a reason. | PROPOSED |
| FD-26 | Configuration rights | Catalogue, routing, priority and SLA policy, calendars, roles and audit search are Super Admin only in the MVP. Managers get a read-only view of their own department's policies (P1). | PROPOSED |
| FD-27 | Central triage | `Central Triage` is a seeded system department (`is_triage = true`) that cannot be deactivated. `complaints.assigned_department_id` is therefore never null. | PROPOSED |
| FD-28 | Staff membership | One department membership per staff user in the MVP. Multi-department staff are post-MVP. | PROPOSED |
| FD-29 | Attachment flow | Two steps: the complaint is accepted first, then files upload. An upload failure never rolls back the complaint; the citizen can retry from the detail page. | PROPOSED |
| FD-30 | Manager review of resolutions | Not in the MVP (P2). Managers can reopen with a reason instead. | PROPOSED |
| FD-31 | Priority calculation | Configurable policy: base priority from the subcategory, plus modifiers (reported safety risk +2, multiple locations/people affected +1, essential public facility out of service +1), capped at URGENT. Missing or "don't know" answers add nothing. Every URGENT complaint is reviewed by a manager within its first-response window. Initial and current priority are both kept. | PROPOSED |
| FD-32 | Hosting | Local-first. For the demo prefer one deployable (Spring Boot serves the built SPA) so cookies stay same-origin and CORS is not needed. Verify current free-tier limits immediately before deployment. | PROPOSED |
| FD-33 | Data retention | Synthetic data only; seed and reset scripts provided. No real-user deployment, so no retention policy is required before real use. | SELECTED |
| FD-34 | Naming and schema | UUID primary keys, plural `snake_case` tables, `TIMESTAMPTZ` in UTC, Flyway migrations only (never edit an applied migration). | PROPOSED |
| FD-35 | Requirement IDs | SRS IDs (`FR-xx.yy`, `BR-xx`) are canonical. Example IDs such as `FR-CMP-001` in the plans were illustrative and are retired. | PROPOSED |
| FD-36 | Phase numbering | Detailed Development Plan numbering (Phases 1 to 18) is canonical. The overview plan's numbering is legacy and mapped to it. | PROPOSED |

## 20. Definition of Ready for Development

**Level 1: requirements ready (this document).** Met once the owner approves the PROPOSED items in section 19: roles and permissions (3.5, C.2), business rules (section 5, BR-22 to BR-30), workflow (FR-09), priority and SLA (FR-04G), catalogue (FR-04A), data additions (section 8), acceptance criteria (section 15) and the decision register (section 19).

**Level 2: design ready (before feature coding).** Still to be produced, in this order (Appendix B): physical PostgreSQL schema and the first Flyway migration, OpenAPI contract for the first slice, wireframes for the first slice, a requirement-to-test traceability table. These are design artefacts, not open requirements.

**Level 3: module ready (per module, before it is built).** Its roles and permissions, business rules, main and alternate flows, field and validation rules, API contract, UI states, testable acceptance criteria and module dependencies are written down.

Development of any module may begin only when Level 1 is met, Level 2 is met for that module, and Level 3 is met for that module.

## 21. Change Control

Any change to approved requirements should record: - Requirement ID
affected. - Description of the proposed change. - Reason for the
change. - Impact on data model, API, UI, security, and testing. -
Approval status. - Updated document version.

------------------------------------------------------------------------

## Appendix A -- Recommended MVP

To deliver a credible working application without excessive scope, the
recommended MVP is:

1.  Authentication and role-based access.
2.  Citizen profile.
3.  Department and category setup.
4.  Complaint submission.
5.  Unique reference number.
6.  Department queue and officer assignment.
7.  Officer processing and status lifecycle.
8.  Citizen tracking and public timeline.
9.  Secure document upload.
10. In-app notifications.
11. Basic dashboards.
12. Audit logs.
13. Configurable complaint taxonomy and department routing.
14. System-calculated priority and configurable SLA tracking.
15. Triage fallback, manager assignment, audited reassignment, and
    escalation.
16. Separate public communication and internal notes.

The service-application module, advanced analytics, email delivery,
advanced geographic routing, and additional workflow automation can
follow after the complaint MVP is stable.

## Appendix B -- Next Design Artefacts

After requirements approval, prepare these artefacts in order:

1.  Stakeholder and role permission matrix.
2.  Detailed use-case specifications.
3.  Complaint workflow transition matrix.
4.  Entity Relationship Diagram (ERD).
5.  Database table and column specification.
6.  REST API contract.
7.  UI sitemap and wireframes.
8.  Development backlog with user stories and acceptance criteria.
9.  Test plan and test cases.

## Appendix C -- Initial Workflow and SLA Configuration Notes

### C.1 Suggested Department Seed Records

The first development dataset may use these illustrative departments:
Roads and Engineering; Sanitation and Public Health; Water Supply;
Electrical / Street Lighting; Drainage and Storm Water; Parks and Public
Facilities; Town Planning / Enforcement; and Central Triage. These are
logical project departments only. The data model must allow the project
administrator to rename, merge, split, activate, or deactivate them.

### C.2 Suggested Complaint Processing Permissions

| Action | Citizen | Officer | Department Manager | Super Admin |
|---|---|---|---|---|
| Create complaint | Own account | No (unless test role explicitly enabled) | No | No |
| View complaint | Own only | Assigned only, plus read-only past assignments (FD-24) | Own department | Any complaint; every content view audited (FD-25) |
| Add public response | Respond to clarification | Yes, assigned scope | Yes, department scope | Only for support/admin reason, audited |
| Add internal note | No | Yes, assigned scope | Yes, department scope | Audited support access only |
| Assign / reassign | No | No | Yes, own department | Yes, audited |
| Change priority | No | Request review only | Yes, with reason | Configure policy / audited override |
| Resolve / reject | No | Yes, assigned scope subject to policy | Review / override within department | Exceptional audited action |
| Configure catalogue / SLA | No | No | No | Yes |

Final permission checks must combine role, department membership, record assignment, and action-specific policy.

**v0.3 note.** Where this table and section 3.5 differ, section 3.5 and FD-24 to FD-26 prevail. In the table above, officers cannot reject at UNDER_REVIEW (a manager does, T04) but may reject an assigned, in-progress complaint with a reason (T10).

### C.3 SLA Calculation Examples

- If a NORMAL complaint is submitted on a configured working day, the
  first-response deadline is two business days after submission under
  the configured business calendar.
- If the officer requests citizen information, the system records the
  pause start. The resolution clock resumes when a citizen response is
  received or an authorised officer resumes processing.
- If the complaint reaches the configured 80% warning threshold, the
  responsible officer and manager receive an in-app warning. If the
  deadline passes, it appears in the overdue queue and follows the
  configured escalation policy.
- These examples illustrate software behaviour only. The project must
  not present the sample targets as statutory deadlines or as a promise
  by any real public authority.

**v0.3 note.** The final calendar, pause, reassignment, recalculation and escalation rules are in FR-04G and FD-21 to FD-23; the examples above remain valid illustrations.

### C.4 Decisions Taken on the Former Open Items (v0.3)

| Former open item | Resolution | Reference |
|---|---|---|
| 1. Sample geographic area and ward structure | Fictional Demo District, 8 seeded wards | FD-02 |
| 2. Seed categories, subcategories and department labels | Corrected catalogue in FR-04A; department codes ROADS, SANITATION, WATER, LIGHTING, DRAINAGE, FACILITIES, PLANNING, TRIAGE | FD-12 |
| 3. SLA defaults versus other demo values | FR-04E defaults retained as configurable demo values | FD-13 |
| 4. Closure and reopening windows | Auto-close default 7 days (P1); citizen reopen 14 days, max 2 | FD-19, FD-20 |
| 5. Citizen email notifications in MVP | No; in-app plus `EmailSender` port with demo adapter | FD-07 |
| 6. Verified email or mobile for submission | No verification in MVP; authenticated account is enough for the demo | FD-15 |

**End of SRS v0.3 (final requirements baseline, pending owner approval of items marked PROPOSED).**


## Appendix D -- Implementation Handoff / Fresh Coding Session

This section is intended to hand the project to a new implementation session (including an AI coding assistant) without losing agreed decisions. Read the SRS and the Detailed End-to-End Development Plan before editing or generating code.

### Source-of-truth documents

1. `Citizen_Services_Grievance_Portal_Full_Requirements_SRS.md` -- functional scope, business rules, roles, workflows, validation, and acceptance criteria.
2. `Citizen_Services_Grievance_Portal_Detailed_Development_Plan.md` -- execution steps, selected architecture, module boundaries, testing, delivery phases, and ADR-001. This is the current detailed implementation guide (version 2.1).
3. `Citizen_Services_Grievance_Portal_Development_Plan.md` -- older high-level overview; update it when key decisions change, and defer to the detailed plan if they differ.

4. `Citizen_Services_Grievance_Portal_System_Design_UIUX_Blueprint.md` -- system context, state machine, ER and table catalogue, API blueprint, screens and wireframe guidance (version 1.1). Where it differs from the SRS, the SRS v0.3 decisions in section 19 prevail and the blueprint has been updated to match.

### Agreed project baseline

- Independent portfolio/learning application; never claim government/APCRDA/municipal endorsement.
- Initial domain: municipal and local public-service complaints (Option A).
- Architecture: modular monolith; one Java 21 + Spring Boot backend deployable, one PostgreSQL database, React + TypeScript frontend.
- Backend modules have clear boundaries and data ownership; no cross-module repository access or circular dependencies.
- Start locally on Windows with lightweight tooling; native PostgreSQL first, Docker optional later.
- Build one feature at a time with requirements → design → backend → tests → frontend → integration → docs → commit.
- Use synthetic demo data only; do not collect Aadhaar or unnecessary sensitive data.
- Microservices, service applications, native mobile apps, and real government integration are not MVP requirements.

### Current implementation state and first task

- Documentation and planning are prepared; no source-code implementation is confirmed as started.
- Start at **Detailed Development Plan Phase 1: Development Environment Setup**.
- First inspect installed versions and available disk/RAM; report what is present and missing. Do not reinstall working tools unnecessarily.
- Next complete GitHub/repository setup, requirements review, architecture/data/API design, and then bootstrap backend/frontend.
- Do not jump straight into complaint feature coding before the project structure, schema, API contracts, and acceptance criteria are reviewed.

### Requirements status (v0.3)

Requirements are finalised in this document; items marked PROPOSED in section 19 await owner approval. Design artefacts still to be produced before feature coding: physical schema and first Flyway migration, OpenAPI for the first slice, wireframes for the first slice. Start at Detailed Development Plan Phase 1 as before.

### Instructions for a coding assistant

- Preserve the selected modular-monolith direction; do not redesign as microservices without asking and documenting a reason.
- Do not silently invent answers to pending decisions. Propose sensible demo defaults and label them for user approval.
- Work in small, verifiable tasks; explain commands before asking the user to run them, especially commands that delete or overwrite files.
- Generate runnable code, tests, migrations, and concise documentation; verify build/test results and distinguish verified success from expected success.
- Keep secrets in environment variables or ignored local configuration. Never commit credentials or real citizen data.
- Maintain the plan's phase checklist and update SRS/API/architecture docs whenever approved behaviour changes.

**Handoff status:** Ready to begin environment verification and repository foundation. Not yet ready to claim the application itself is implemented or production-ready.


## Appendix E -- Conflict and Gap Resolution Log (v0.3)

This log lists every inconsistency or gap found when the four project documents were reviewed together, and how it was resolved. Documents were updated as noted.

| ID | Finding | Resolution | Updated in |
|---|---|---|---|
| R-01 | SRS header said Java 17+; plans and Appendix D require Java 21 | Java 21 LTS everywhere | SRS |
| R-02 | SRS header had two "Document version" lines | One version line (0.3) | SRS |
| R-03 | Detailed Plan and Blueprint listed "Electricity and street lighting" including exposed wires; SRS limits scope to public street lighting and sends live conductors to real emergency providers | Category is Public street lighting (LIGHT) with emergency banner; household wiring out of scope | SRS, Plan, Blueprint |
| R-04 | Department names differed between SRS Appendix C.1 and Blueprint Appendix A | SRS C.1 names and codes are canonical | Blueprint |
| R-05 | Overlaps inside the SRS catalogue (obstruction vs encroachment; public toilet in two categories) | Boundary rules added | SRS, Blueprint |
| R-06 | SRS requires non-sequential reference numbers; Blueprint example looked sequential | Random format CSP-YYYY-XXXXXXXX (FD-18) | SRS, Blueprint |
| R-07 | Officer visibility inconsistent across documents | Assigned only (FD-24) | SRS, Blueprint, Plans |
| R-08 | Super Admin access worded three ways | Any complaint, content views audited (FD-25) | SRS, Blueprint |
| R-09 | Blueprint gave managers limited routing/SLA/role/audit rights; SRS FR-16 is admin only | Super Admin only in MVP (FD-26) | Blueprint |
| R-10 | ESCALATED was a status, a flag, or undecided depending on document | Flag plus record (FD-23) | SRS, Blueprint, Plan |
| R-11 | TRIAGE_REQUIRED was a marker while Blueprint allowed a null department | Central Triage seeded department (FD-27) | SRS, Blueprint |
| R-12 | Transition sets differed between SRS and Blueprint | Single table T01 to T14 (FR-09) | SRS, Blueprint, Plan |
| R-13 | After clarification the complaint returned to the review queue (FR-04F) or to IN_PROGRESS (FR-09) | Returns to the prior status (T08) | SRS, Blueprint, Plan |
| R-14 | Manager review of resolutions: "if configured" (SRS), "if required" (Plan), absent from MVP | Deferred (FD-30) | SRS, Plan |
| R-15 | Auto-close configurable (SRS) versus not until approved (Blueprint) | P1, default 7 days, switchable (FD-19) | SRS, Blueprint, Plan |
| R-16 | SLA pause behaviour stated three ways | Pause only in WAITING_FOR_CITIZEN, per-policy flag (FD-22) | SRS, Blueprint, Plan |
| R-17 | Calendar, reassignment, priority-change and policy-update SLA behaviour undefined | FD-21, FD-22, FR-04G | SRS, Blueprint, Plan |
| R-18 | Authentication mechanism differed (generic, JWT, session or token) | FD-17 | SRS, Blueprint, Plan |
| R-19 | API names differed across the three documents | Final endpoint table | SRS, Blueprint |
| R-20 | Password reset is P0 but email delivery is deferred | EmailSender port with demo adapter (FD-07, FD-16) | SRS, Blueprint |
| R-21 | Login by "email or mobile" versus email with optional phone | Email required, phone optional (FD-14) | SRS, Blueprint |
| R-22 | Attachments at submission versus upload endpoint after creation | Two-step flow (FD-29) | SRS, Blueprint, Plan |
| R-23 | Duplicate decisions D-02 and D-14; duplicate Department entity | Merged and removed | SRS |
| R-24 | Notification rows P1 but needed by MVP acceptance criteria | Included in MVP with event catalogue | SRS, Plan |
| R-25 | Feedback P1 in SRS, in plan MVP order, missing from Appendix A | Last MVP slice (FD-06) | SRS, Plan |
| R-26 | No audit slice in plan MVP order despite acceptance requiring audit | Audit foundation in slice 2 | Plan |
| R-27 | Missing data: areas, priority and SLA fields, attachment visibility, calendars and holidays | Data additions | SRS, Blueprint, Plan |
| R-28 | Notification events and recipients undefined | Event catalogue | SRS, Plan |
| R-29 | Overview plan phase numbers differ from Detailed Plan (for example officer workflow Phase 11 vs 13) | Detailed Plan numbering canonical, mapping table (FD-36) | Overview, Plan |
| R-30 | Source-of-truth lists omitted the System Design Blueprint | Blueprint added as document 4 | SRS, Plan, Overview |
| R-31 | Requirement ID schemes differed (FR-CMP-001 vs FR-04.01) | SRS IDs canonical (FD-35) | Plan |
| R-32 | SRS Phase 6 lists Docker deployment; plans make Docker optional | Docker optional, not an MVP gate | SRS, Plan |
| R-33 | Separate static host plus API host conflicts with cookie-based refresh token | Single deployable preferred (FD-32) | SRS, Plan, Blueprint |
| R-34 | Attachment limits unspecified ("modest cap") | 5 MB, 10 files, JPEG/PNG/PDF (FD-08) | SRS, Blueprint |
| R-35 | Retention policy "required before production use" although there is no production use | Synthetic data only, no real deployment (FD-33) | SRS |
| R-36 | FD-18 called the alphabet base-32, but excluding 0, O, 1, I and L leaves 31 characters (found while implementing the reference generator) | Wording corrected to a 31-character alphabet | SRS, Plan |

**Not yet verified.** The wireframe sections of the Blueprint (sections 6 to 8), the metrics section (10) and the overview plan's installation checklist were not re-checked for conflicts in this pass.


---

## Implementation snapshot — V1010 (25 December 2026)

The earlier requirement/design text remains the source of truth; this dated appendix records implementation rather than approving unresolved decisions. See [UI coverage](../design/UI-COVERAGE.md), [verification](../verification/V1010-VERIFICATION.md) and [update guide](../../UPDATE_GUIDE.md).

Implemented core: business-hour SLA cycles, warning/breach/escalation, reasoned priority override, frozen configuration snapshots, versioned routing and default-policy administration, private evidence after submission, role profiles/password change, guarded staff/account administration with immediate session-generation checks, exceptional department reroute, scoped summary reports, past-officer history metadata and local demo reset. All previous catalogue, workflow, conversation, feedback and notification functions remain.

Implementation choices requiring operational review before production: PostgreSQL byte storage (5 MiB/file, ten files per complaint) avoids losing files without a deployment change, but needs scanning, retention and/or an object-storage adapter before real use. Existing active cases use a clearly labelled SLA upgrade-time baseline; no historic outcomes are fabricated. Reset uses an inspectable dev/test outbox only; hosted delivery stays disabled. Default calendars/targets are synthetic demo settings, not statutory or service guarantees. The scheduler requires a live process. No arbitrary user-created permissions or new roles, no deployment change.

Remaining: pre-submit evidence, real mail and notification templates, contact workflow, device/session management, auto-close/reminder policy, additional scoped SLA authoring, reporting/export and responsive/visual acceptance. Manager resolution review still needs owner decision. No requirement marked proposed is automatically approved by this implementation record.

---

## Release acceptance update — V1014 (25 December 2026)

The V1010 snapshot above is historical. V1014 adds the planned P1 closure/reminder working defaults (FD-19), editable in-app notification labels, session list and immediate individual/all revocation, evidence selection before complaint acceptance (actual upload afterwards), staff evidence visibility/context, SHA-256 of stored bytes, new JPEG/PNG image metadata stripping, aggregate CSV, and authenticated support tickets with private admin reply. Notification previews remain generic and contain no complaint body. Optional permission-based phone/browser alerts use the portal's unread count while signed in and the page is running; no external SMS/email delivery, no service credentials.

The closure switch starts enabled with seven calendar-day closure and day-five reminder on **new resolutions only**, with at least two days after actual reminder. Existing resolved rows are not retrospectively scheduled. If hosting sleeps, evaluation resumes later. The explicit switch pauses future checks; changed day values apply to newly scheduled resolutions. These remain demo defaults, not government commitments.

For a same-day portfolio release, retain the complaint MVP scope and run the local test/release steps in [UPDATE_GUIDE.md](../../UPDATE_GUIDE.md). [UI coverage](../design/UI-COVERAGE.md) marks actual implemented/partial frames. [Verification](../verification/V1014-VERIFICATION.md) distinguishes test evidence from pending owner acceptance. The original decision register is not rewritten. No real email/SMS or verified phone ownership, malware scanning, scalable storage, persisted draft, map pin, scoped SLA authoring, dynamic permissions or advanced analytics has been added. DEC-025 resolution review remains an explicit owner decision outside MVP; service-application module and additional workflow automation remain post-MVP. No deployment-file modifications.


## UI V2.1 implementation — 25 December 2026

Owner-approved presentation revision layered on the V1014 schema. The [approved HTML](../design/CivicConnect_Figma_Design_Pack.html) is the current visual reference. Both Super Admin navigation groups are independent accordions; dashboard and account are pinned and only the central menu may overflow. The remaining three roles use direct, deduplicated links. Account settings consolidates profile, password, sessions and browser alerts. Service directory merges Services/Categories; old URL redirects. Signed-in help uses the existing private support API; fictitious contact information and repeated authenticated disclaimers are removed. Meaningful public/registration disclosure remains. Manager workload and aggregate reporting are separate views; aggregate CSV omits personal identifiers. Dashboards use live scoped data rather than illustrative metrics. No new schema, migration, API, deployment, environment or business-rule change; role and record-scope checks remain server-enforced. No approval of previously deferred decisions is implied. See [frame coverage](../design/UI-COVERAGE.md), [verification](../verification/UI-V2.1-VERIFICATION.md) and [update guide](../../UPDATE_GUIDE.md).
