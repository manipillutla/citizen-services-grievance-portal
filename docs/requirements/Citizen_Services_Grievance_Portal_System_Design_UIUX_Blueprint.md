# Citizen Services & Grievance Management Portal
# System Design & UI/UX Blueprint

**Document ID:** CSP-SD-UX-001  
**Version:** 1.1  
**Status:** Design baseline aligned to SRS v0.3 final requirements (decisions FD-01 to FD-36). Items marked PROPOSED in SRS section 19 await owner approval.  
**Updated:** 18 December 2026 (conflict and gap fixes R-01 to R-35, see SRS Appendix E)  
**Created:** 17 December 2026  
**Related documents:** Full Requirements SRS, Detailed Development Plan, Development Overview  
**Project type:** Independent portfolio/demo project — not an official government system  
**Architecture:** Modular Monolith  
**Initial release:** Municipal and local public-service complaints  
**Audience:** Product owner, developer, fresh Claude/Coding Assistant sessions, QA reviewer, UI designer

> This blueprint translates the approved project requirements into implementable system diagrams, data design, workflows, API contracts, screen inventory, wireframe guidance, and Figma-ready design specifications. Treat it as a design baseline, not as a claim that a Figma file or production implementation already exists. Validate open policy decisions before coding them as fixed rules.

---

## 0. How a new implementation session should use this file

1. Read the SRS first for complete business requirements.
2. Read the Detailed Development Plan for phases, setup, coding workflow, and acceptance gates.
3. Read this blueprint for system/data/API/UI design.
4. Preserve the selected Modular Monolith architecture and MVP scope.
5. Check the decisions register at the end; do not silently invent government-specific policies.
6. Implement only the current phase. For every feature: design → backend → tests → frontend → integration → documentation → commit.
7. If a requirement changes, update the SRS and this blueprint before implementation.
8. Where this blueprint and the SRS differ, SRS v0.3 section 19 (decision register) prevails; this blueprint has been updated to match.

### Design baseline

- React + TypeScript + Vite frontend.
- Java 21 + Spring Boot + Maven backend.
- PostgreSQL database; Flyway owns schema migrations.
- One backend application and one database initially.
- Modular packages and clear module ownership; no cross-module repository access.
- REST API documented with OpenAPI.
- Authentication (FD-17): 15-minute access JWT held in memory only, plus a 7-day rotating refresh token in an `HttpOnly; Secure; SameSite` cookie stored hashed server-side for revocation. No tokens in localStorage or sessionStorage. CSRF header and origin check on `/auth/refresh` and `/auth/logout`.
- Synthetic demo data only; do not use real citizen PII or government branding.
- Responsive, accessible UI; target WCAG 2.2 AA practices where feasible.

---

# 1. System context and architecture

## 1.1 System context diagram

```mermaid
flowchart LR
    Citizen[Citizen / Resident]
    Officer[Department Officer]
    Manager[Department Manager]
    Admin[Super Admin]
    Portal[Citizen Services & Grievance Portal]
    Mail[Email / Notification Provider]
    Storage[Private Attachment Storage]
    DB[(PostgreSQL)]
    Logs[Application Logs / Monitoring]

    Citizen -->|Register, submit, track, respond| Portal
    Officer -->|Queue, investigate, update| Portal
    Manager -->|Review, route, assign, report| Portal
    Admin -->|Configure users, departments, categories, policies| Portal
    Portal -->|Read / write| DB
    Portal -->|Store / retrieve secured files| Storage
    Portal -->|Send notifications| Mail
    Portal -->|Operational events| Logs
```

## 1.2 Deployment view — MVP

```mermaid
flowchart TB
    Browser[Web Browser]
    FE[React + TypeScript SPA<br/>Static web hosting]
    BE[Spring Boot REST API<br/>Single deployable Modular Monolith]
    DB[(PostgreSQL)]
    FileStore[Private file storage<br/>local in dev / managed storage later]
    Email[Email provider adapter]
    CI[GitHub Actions CI]

    Browser --> FE
    FE -->|HTTPS / JSON / REST| BE
    BE --> DB
    BE --> FileStore
    BE --> Email
    CI -. build / test / deploy .-> FE
    CI -. build / test / deploy .-> BE
```

**Trust boundaries:** Browser is untrusted. Backend validates all inputs, authorises every resource access, and does not rely on frontend role checks. Database and file storage are private network/service resources. Production secrets belong in deployment secret storage, never source control.

## 1.3 Modular Monolith module map

```mermaid
flowchart TB
    API[REST Controllers / API DTOs]
    Identity[Identity & Access]
    Citizen[Citizen Profile]
    Dept[Department & Staff]
    Catalogue[Category & Subcategory]
    Complaint[Complaint Management]
    Routing[Routing & Assignment]
    SLA[SLA & Escalation]
    Communication[Citizen Communication]
    Attachment[Attachment Management]
    Notification[Notification]
    Reporting[Reporting]
    Audit[Audit]

    API --> Identity
    API --> Citizen
    API --> Dept
    API --> Catalogue
    API --> Complaint
    API --> Reporting
    Complaint --> Catalogue
    Complaint --> Citizen
    Complaint --> Routing
    Routing --> Dept
    Routing --> SLA
    Complaint --> Communication
    Complaint --> Attachment
    Communication --> Notification
    Identity --> Audit
    Complaint --> Audit
    Routing --> Audit
    SLA --> Audit
    Reporting -. reads approved query/service interfaces .-> Complaint
    Reporting -. reads approved query/service interfaces .-> Routing
```

### Module rules

- Each module owns its entities, repositories, business rules, and migrations logically.
- Other modules use public application/service interfaces, not another module's repositories.
- No circular module dependency.
- Controllers do not contain business logic.
- API DTOs are separate from persistence entities.
- Cross-module writes are orchestrated through application services and a single database transaction when appropriate.
- Use Spring application events for in-process, non-critical notifications. For reliable external event delivery, design a transactional outbox before depending on asynchronous delivery.
- Do not introduce Kafka or microservices simply to make the portfolio look more complex.

## 1.4 Suggested backend package layout

```text
backend/src/main/java/com/citizenportal/
├── common/                 # shared primitives, errors, pagination
├── config/                 # security, OpenAPI, app configuration
├── identity/
│   ├── api/ application/ domain/ infrastructure/
├── citizen/
│   ├── api/ application/ domain/ infrastructure/
├── department/
│   ├── api/ application/ domain/ infrastructure/
├── catalogue/
│   ├── api/ application/ domain/ infrastructure/
├── complaint/
│   ├── api/ application/ domain/ infrastructure/
├── routing/
│   ├── api/ application/ domain/ infrastructure/
├── sla/
│   ├── api/ application/ domain/ infrastructure/
├── communication/
│   ├── api/ application/ domain/ infrastructure/
├── attachment/
│   ├── api/ application/ domain/ infrastructure/
├── notification/
│   ├── api/ application/ domain/ infrastructure/
├── reporting/
│   ├── api/ application/ domain/ infrastructure/
└── audit/
    ├── api/ application/ domain/ infrastructure/
```

---

# 2. Actor and use-case design

## 2.1 Actor use-case diagram

```mermaid
flowchart LR
    Citizen((Citizen))
    Officer((Officer))
    Manager((Department Manager))
    Admin((Super Admin))

    subgraph Portal[Portal Use Cases]
        Register[Register / Sign in]
        Profile[Manage profile]
        Create[Submit complaint]
        Track[Track complaint]
        Respond[Respond to clarification]
        Feedback[Rate resolution / feedback]
        Queue[View assigned work]
        Update[Investigate and update status]
        Notes[Add internal note]
        Resolve[Resolve complaint]
        Assign[Review / assign / reassign]
        Monitor[Monitor department SLA / workload]
        Report[View reports]
        Configure[Manage departments and staff]
        Catalogue[Manage complaint catalogue]
        Policy[Configure routing, priority and SLA]
        AuditView[Review audit records]
    end

    Citizen --> Register
    Citizen --> Profile
    Citizen --> Create
    Citizen --> Track
    Citizen --> Respond
    Citizen --> Feedback
    Officer --> Queue
    Officer --> Update
    Officer --> Notes
    Officer --> Resolve
    Manager --> Assign
    Manager --> Monitor
    Manager --> Report
    Manager --> Queue
    Admin --> Configure
    Admin --> Catalogue
    Admin --> Policy
    Admin --> Report
    Admin --> AuditView
```

## 2.2 Role access matrix (final, v1.1)

| Capability | Citizen | Officer | Department Manager | Super Admin |
|---|---:|---:|---:|---:|
| Submit complaint | Own | No | No | No |
| View complaints | Own only | Assigned only, plus read-only past assignments (FD-24) | Own department (including Central Triage if designated) | Any, every content view audited (FD-25) |
| Update complaint processing | No | Assigned only | Own department | Assign/reassign, reroute, exceptional close or reopen only, with reason, audited |
| Add citizen-visible update | Own response to clarification | Yes, assigned | Yes, department | Only for a support reason, audited |
| Add internal note | No | Yes, assigned | Yes, department | Audited access only |
| Assign / reassign work | No | No | Own department | Yes, audited |
| Change priority | No | Request review only | Yes, with reason | Configure policy; override audited |
| Reject | No | Assigned, in progress, with reason | Under review, with reason | Exceptional, audited |
| Reopen | Within 14 days, max 2 | No | Any time, with reason | Any time, with reason |
| Manage departments, catalogue, routing, priority and SLA policy, calendars | No | No | No (read-only view of own department policy, P1) | Yes (FD-26) |
| Manage staff roles and accounts | No | No | No | Yes |
| View reports | Own submissions | Own queue | Own department | Global |
| View audit events | No | No | No | Yes |

**Rule:** A role grants a capability, but the resource scope still applies. A citizen must not access another citizen's complaint by changing an ID in the URL. Officers are restricted by assignment/department policy. Super Admin access is privileged and audited.

---

# 3. Complaint lifecycle and internal workflows

## 3.1 Complaint status state machine (final, v1.1)

Same model as SRS FR-09 (single authoritative definition). The earlier diagram showed ESCALATED as a status and allowed some different transitions; those variants are retired (resolution log R-10 to R-13).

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

### Transition guardrails

- Every transition is validated server-side against current status, role, resource scope and the matrix above.
- `REJECTED` requires a reason code and a citizen-visible explanation; it is not for ordinary workload delay.
- `WAITING_FOR_CITIZEN` requires a public question, an optional response due date and applies the SLA pause policy.
- `RESOLVED` requires resolution text; evidence is optional per subcategory policy.
- `CLOSED` is final except through the controlled reopen transition (T12) with a reason and audit event.
- Escalation never loses the previous work state; it is a flag and record, not a status.
- All status changes create immutable history rows in the same transaction; no direct status edit bypasses history.

## 3.2 Citizen complaint journey

```mermaid
sequenceDiagram
    actor Citizen
    participant UI as React Portal
    participant API as Spring Boot API
    participant Cat as Catalogue Module
    participant Complaint as Complaint Module
    participant Routing as Routing/SLA Modules
    participant DB as PostgreSQL
    participant Notify as Notification Module

    Citizen->>UI: Choose category and complete form
    UI->>API: Load active categories/subcategories
    API->>Cat: Query active catalogue
    Cat-->>API: Category metadata / form guidance
    API-->>UI: Catalogue response
    Citizen->>UI: Submit complaint
    UI->>API: POST /api/v1/complaints
    API->>Complaint: Validate request and citizen ownership
    Complaint->>Cat: Validate active subcategory
    Complaint->>DB: Save complaint + initial history
    Complaint->>Routing: Resolve department and initial priority/SLA
    Routing->>DB: Save routing/SLA snapshot
    Complaint->>Notify: Complaint submitted event
    Notify-->>DB: Persist in-app notification/outbox
    API-->>UI: 201 Created + complaint reference
    UI-->>Citizen: Confirmation and tracking link
```

## 3.3 Department routing and fallback

```mermaid
flowchart TD
    Start[New complaint submitted]
    Active[Validate active subcategory]
    Rule[Find active subcategory routing rule]
    Fallback[Find active category fallback rule]
    Central[Send to central triage queue]
    Department[Resolve department]
    Queue[Create unassigned department queue item]
    SLA[Apply policy snapshot and due dates]
    Notify[Notify queue / manager]
    End[Record routing decision and audit event]

    Start --> Active --> Rule
    Rule -->|Found| Department
    Rule -->|No rule| Fallback
    Fallback -->|Found| Department
    Fallback -->|No rule| Central
    Department --> Queue --> SLA --> Notify --> End
    Central --> SLA
```

Routing rules should include effective dates, active state, category/subcategory, target department, optional ward/area condition, fallback behavior, and who changed the rule. Do not hardcode department names into business logic.

**Central Triage (FD-27).** When no active rule applies, the complaint is assigned to the seeded `Central Triage` department (`is_triage = true`, cannot be deactivated). Its status remains UNDER_REVIEW, so `complaints.assigned_department_id` is never null. Managers designated for triage and Super Admin work this queue and reroute with a mandatory reason.

## 3.4 Priority calculation model (configurable, illustrative)

Citizen must not directly set official priority. System suggests a priority from configurable criteria, and authorised manager can override with a recorded reason.

| Input | Example signal | Design consideration |
|---|---|---|
| Safety risk | Exposed electrical wire, open manhole | High weight; emergency wording and safety disclaimer |
| Public impact | Many residents / major public road | Medium/high weight |
| Service severity | No water vs low pressure | Category-configurable |
| Time sensitivity | Flooding during heavy rain | Context dependent |
| Vulnerability / access | Public facility accessibility issue | Policy review needed |

**Illustrative levels:** `LOW`, `NORMAL`, `HIGH`, `URGENT`. These are demo defaults only; real public-service policy must be confirmed. The UI should show “Priority assigned by portal” and explain if the user asks, not claim emergency response guarantees.

## 3.5 SLA lifecycle and escalation

```mermaid
flowchart TD
    Created[Complaint created]
    Policy[Load category / subcategory SLA policy]
    Snapshot[Store policy snapshot and target due date]
    Active[Work active]
    Pause{Permitted pause reason?}
    PauseSLA[Pause clock and record reason / start]
    Resume[Citizen response / pause end / manager action]
    Due{Due date approaching or overdue?}
    Warn[Notify officer and manager]
    Escalate[Create escalation record and audit]
    Complete[Resolve / close]
    Created --> Policy --> Snapshot --> Active
    Active --> Pause
    Pause -->|Yes| PauseSLA --> Resume --> Active
    Pause -->|No| Due
    Due -->|No| Active
    Due -->|Near due| Warn --> Active
    Due -->|Overdue| Escalate --> Active
    Active --> Complete
```

### SLA records must retain

- Policy ID/version and policy snapshot at complaint creation.
- Response target and resolution target.
- Calendar type (calendar hours vs business hours) and time zone.
- Start time, due time, pause intervals, pause reason, resume time.
- Breach timestamp, escalation level, escalation target, acknowledgement.
- Category/priority-specific policy; configurable without recompiling.
- Clock behaviour is final in section 3.6 (FD-21 to FD-23): only `WAITING_FOR_CITIZEN` pauses the resolution clock, controlled by a per-policy flag.

---

## 3.6 Final priority and SLA rules (v1.1)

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

## 3.7 Notification events (v1.1)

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

---

# 4. Database design

## 4.1 ER diagram — proposed logical schema

This is a logical baseline to be converted into reviewed PostgreSQL DDL and Flyway migrations. Use UUID primary keys unless a reviewed reason favors another type. Keep human-readable complaint reference numbers separate from internal IDs.

```mermaid
erDiagram
    USERS ||--o| CITIZEN_PROFILES : has
    USERS ||--o{ USER_ROLE_ASSIGNMENTS : receives
    ROLES ||--o{ USER_ROLE_ASSIGNMENTS : assigned
    DEPARTMENTS ||--o{ DEPARTMENT_MEMBERSHIPS : includes
    USERS ||--o{ DEPARTMENT_MEMBERSHIPS : member
    DEPARTMENTS ||--o{ CATEGORIES : handles
    CATEGORIES ||--o{ SUBCATEGORIES : contains
    SUBCATEGORIES ||--o{ ROUTING_RULES : routed_by
    DEPARTMENTS ||--o{ ROUTING_RULES : target
    SUBCATEGORIES ||--o{ SLA_POLICIES : governed_by
    USERS ||--o{ COMPLAINTS : submits
    CATEGORIES ||--o{ COMPLAINTS : classifies
    SUBCATEGORIES ||--o{ COMPLAINTS : type
    DEPARTMENTS ||--o{ COMPLAINTS : routed_to
    COMPLAINTS ||--o{ COMPLAINT_ASSIGNMENTS : assignment_history
    USERS ||--o{ COMPLAINT_ASSIGNMENTS : assigned_officer
    COMPLAINTS ||--o{ COMPLAINT_STATUS_HISTORY : status_history
    USERS ||--o{ COMPLAINT_STATUS_HISTORY : changed_by
    COMPLAINTS ||--o{ COMPLAINT_MESSAGES : communication
    USERS ||--o{ COMPLAINT_MESSAGES : author
    COMPLAINTS ||--o{ COMPLAINT_INTERNAL_NOTES : internal_notes
    USERS ||--o{ COMPLAINT_INTERNAL_NOTES : author
    COMPLAINTS ||--o{ ATTACHMENTS : contains
    USERS ||--o{ ATTACHMENTS : uploaded_by
    COMPLAINTS ||--o{ SLA_INSTANCES : has_clock
    SLA_POLICIES ||--o{ SLA_INSTANCES : policy_applied
    SLA_INSTANCES ||--o{ SLA_PAUSE_INTERVALS : paused_by
    SLA_INSTANCES ||--o{ SLA_ESCALATIONS : escalation
    COMPLAINTS ||--o| COMPLAINT_FEEDBACK : feedback
    USERS ||--o{ NOTIFICATIONS : receives
    COMPLAINTS ||--o{ NOTIFICATIONS : related_to
    USERS ||--o{ AUDIT_EVENTS : actor
```

## 4.2 Proposed table catalogue

| Table | Purpose | Important relationships |
|---|---|---|
| `users` | Login identity, email/phone, account state | Roles, citizen profile, memberships |
| `citizen_profiles` | Citizen display name and minimal contact/profile fields | 1:1 user |
| `roles` | Role catalogue | User role assignments |
| `permissions` | Optional granular permission catalogue | Role permissions |
| `role_permissions` | Permission mapping | Roles ↔ permissions |
| `user_role_assignments` | User role grant and scope | User, role, optional department |
| `departments` | Department/master-data | Staff memberships, complaint routing |
| `department_memberships` | Staff-to-department and active membership | User, department |
| `categories` | Top-level complaint category | Subcategories |
| `subcategories` | Complaint type, form guidance, default policy references | Category, routing, SLA |
| `routing_rules` | Configurable category/subcategory/area to department routing | Subcategory, department |
| `priority_policies` | Configurable scoring/priority thresholds | Category/subcategory |
| `sla_policies` | Response/resolution target policy | Category/subcategory |
| `complaints` | Current complaint record and current state | Citizen, category, department |
| `complaint_assignments` | Assignment/reassignment history | Complaint, officer, manager |
| `complaint_status_history` | Immutable status transitions | Complaint, actor |
| `complaint_messages` | Citizen-visible conversation/update | Complaint, author |
| `complaint_internal_notes` | Staff-only notes, never exposed in citizen APIs | Complaint, author |
| `attachments` | Metadata for secured stored files | Complaint, uploader |
| `sla_instances` | Policy snapshot and active clock for each complaint | Complaint, policy |
| `sla_pause_intervals` | Pause/resume interval history | SLA instance |
| `sla_escalations` | Escalation record and acknowledgement | SLA instance, complaint |
| `notifications` | In-app notification records | Recipient, optional complaint |
| `notification_outbox` | Reliable external notification dispatch queue | Notification/event |
| `complaint_feedback` | Citizen satisfaction/feedback after resolution | Complaint, citizen |
| `audit_events` | Security/business audit trail | Actor, optional resource |
| `refresh_tokens` | Optional refresh-token persistence/revocation, if chosen | User |
| `password_reset_tokens` | Single-use expiring password reset flow | User |
| `areas` | Demo wards/zones reference data (8 seeded) | Complaints, optional routing |
| `sla_calendars` | Working days, hours, time zone | SLA policies |
| `sla_calendar_holidays` | Holiday dates per calendar | SLA calendars |

**MVP note:** Some tables can be deferred until their feature is implemented, but the schema must be designed coherently. `service_applications` and related workflow tables belong to a later phase, not the initial complaint MVP.

## 4.3 Key columns and constraints — baseline

### `users`

| Column | Type | Rules |
|---|---|---|
| `id` | UUID | PK |
| `email` | VARCHAR(254) | unique normalised email; required (FD-14) |
| `phone` | VARCHAR(20) | optional; normalised; unique only if product policy requires |
| `password_hash` | VARCHAR(255) | never store raw password |
| `account_status` | VARCHAR(20) | e.g. `ACTIVE`, `LOCKED`, `DISABLED`, check constraint |
| `email_verified_at` | TIMESTAMPTZ | nullable |
| `created_at` | TIMESTAMPTZ | not null |
| `updated_at` | TIMESTAMPTZ | not null |

### `citizen_profiles`

| Column | Type | Rules |
|---|---|---|
| `user_id` | UUID | PK and FK to users |
| `display_name` | VARCHAR(120) | required |
| `preferred_language` | VARCHAR(20) | optional; supported language code |
| `address_text` | VARCHAR(300) | optional; collect only if justified |
| `created_at` / `updated_at` | TIMESTAMPTZ | required |

Avoid Aadhaar, biometrics, date of birth, or unnecessary sensitive information. Do not require a full home address for every complaint; complaint location can be a separate service location.

### `departments`

| Column | Type | Rules |
|---|---|---|
| `id` | UUID | PK |
| `code` | VARCHAR(40) | unique stable code |
| `name` | VARCHAR(150) | required |
| `description` | VARCHAR(500) | optional |
| `contact_email` | VARCHAR(254) | optional |
| `active` | BOOLEAN | required |
| `created_at` / `updated_at` | TIMESTAMPTZ | required |

### `categories` and `subcategories`

- UUID primary key; stable unique code; display name; description; active flag; sort order.
- `subcategories.category_id` is a required FK.
- Optional default department, form guidance, attachment policy, priority policy ID, SLA policy ID.
- Avoid hardcoded enum values for user-configurable catalogue entries.
- Use `deleted_at`/inactive state rather than deleting categories referenced by historic complaints.

### `complaints`

| Column | Type | Rules |
|---|---|---|
| `id` | UUID | PK |
| `reference_number` | VARCHAR(30) | unique, human-readable generated reference |
| `citizen_id` | UUID | FK users; required |
| `category_id` | UUID | FK categories; required |
| `subcategory_id` | UUID | FK subcategories; required |
| `title` | VARCHAR(180) | required |
| `description` | TEXT | required; length limits |
| `service_location` | VARCHAR(300) | required; public-service issue location |
| `ward_or_area` | VARCHAR(120) | optional |
| `latitude` / `longitude` | NUMERIC(9,6) | optional; collect only with explicit user choice |
| `status` | VARCHAR(30) | validated status code/check constraint |
| `priority` | VARCHAR(20) | system-assigned/authorised override |
| `assigned_department_id` | UUID | FK departments; required. Central triage is a seeded department (FD-27) |
| `current_assignee_id` | UUID | FK users; nullable in unassigned queue |
| `submitted_at` | TIMESTAMPTZ | required |
| `resolved_at` / `closed_at` | TIMESTAMPTZ | nullable |
| `created_at` / `updated_at` | TIMESTAMPTZ | required |
| `version` | BIGINT | optimistic locking if used |

### Additions and corrections (v1.1)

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

### History and communication

- `complaint_status_history`: `id`, `complaint_id`, `from_status`, `to_status`, `reason_code`, `public_note`, `actor_user_id`, `created_at`.
- `complaint_assignments`: `id`, `complaint_id`, `department_id`, `assignee_user_id`, `assigned_by_user_id`, `assignment_reason`, `assigned_at`, `ended_at`.
- `complaint_messages`: `id`, `complaint_id`, `author_user_id`, `message_type`, `body`, `visibility` (citizen-visible only in this table), `created_at`.
- `complaint_internal_notes`: `id`, `complaint_id`, `author_user_id`, `body`, `created_at`; never expose via citizen response DTOs.
- Audit events capture privileged actions, not every harmless UI click.

## 4.4 Indexing and data integrity

Initial index candidates (confirm via query plans later):

- Unique index on `users.email` after normalisation.
- Unique index on `complaints.reference_number`.
- `(citizen_id, submitted_at DESC)` for citizen history.
- `(assigned_department_id, status, priority, submitted_at)` for department queue.
- `(current_assignee_id, status, submitted_at)` for officer queue.
- `(status, target_due_at)` or equivalent SLA table index for overdue work.
- `(complaint_id, created_at)` on status history, messages, assignments.
- FK indexes where PostgreSQL query patterns justify them.
- Use check constraints for bounded enum-like values and positive SLA durations.
- Avoid cascade deleting complaint/audit/history data.
- Use optimistic locking or transactional consistency to avoid two staff members overwriting each other's changes.

## 4.5 Data retention and privacy

- Keep citizen data minimal and purpose-specific.
- Use synthetic demo records only.
- Define retention/deletion/anonymisation policy before real deployment.
- Private attachments must not have public static URLs.
- Audit logs must not contain passwords, JWTs, reset tokens, or full sensitive message payloads.
- Use UTC timestamps in storage; display local time in UI with an explicit configured time zone.

---

# 5. API contract blueprint

## 5.1 API conventions

- Base path: `/api/v1`
- JSON request/response; HTTPS outside local development.
- UUIDs in resource URLs; human complaint reference in display/search.
- Pagination: `page`, `size`, `sort`; default size 20, maximum 100.
- Filtering via documented query parameters.
- Use `application/problem+json`-style consistent errors or a documented equivalent.
- OpenAPI is the source of truth for API docs.
- Do not expose persistence entities directly.
- All state-changing operations require authentication, authorisation, validation, and audit where applicable.

## 5.2 Resource map (final, v1.1)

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

## 5.3 Example complaint create request

Required request header: `Idempotency-Key: <client-generated UUID>` (FR-04.13). Retrying with the same key returns the original complaint.

```json
{
  "categoryId": "11111111-1111-1111-1111-111111111111",
  "subcategoryId": "22222222-2222-2222-2222-222222222222",
  "title": "Streetlight not working near the bus stop",
  "description": "The public streetlight has not been working for several nights.",
  "serviceLocation": "Main road near the public bus stop",
  "wardOrArea": "Demo Ward 04",
  "latitude": null,
  "longitude": null
}
```

## 5.4 Example successful response

```json
{
  "id": "33333333-3333-3333-3333-333333333333",
  "referenceNumber": "CSP-2026-7K4M9Q2X",
  "status": "UNDER_REVIEW",
  "priority": "NORMAL",
  "submittedAt": "2026-12-17T09:30:00Z",
  "message": "Complaint submitted successfully."
}
```

## 5.5 Error model

```json
{
  "type": "https://example.invalid/problems/validation-error",
  "title": "Request validation failed",
  "status": 400,
  "code": "VALIDATION_ERROR",
  "detail": "One or more fields are invalid.",
  "traceId": "server-generated-correlation-id",
  "fieldErrors": [
    {
      "field": "description",
      "code": "REQUIRED",
      "message": "Please describe the issue."
    }
  ]
}
```

Never return stack traces, SQL messages, internal file paths, secrets, or unfiltered exception details to clients.

---

# 6. Screen inventory and navigation

## 6.1 Sitemap

```mermaid
flowchart TD
    Public[Public / Landing]
    Auth[Register / Login / Forgot Password]
    Citizen[Citizen Portal]
    Officer[Officer Workspace]
    Manager[Department Manager Workspace]
    Admin[Super Admin Console]

    Public --> Auth
    Auth --> Citizen
    Auth --> Officer
    Auth --> Manager
    Auth --> Admin

    Citizen --> CHome[Citizen Dashboard]
    Citizen --> New[New Complaint]
    Citizen --> My[My Complaints]
    Citizen --> Detail[Complaint Detail / Timeline]
    Citizen --> Profile[Profile / Preferences]
    Detail --> Reply[Clarification / Message]
    Detail --> Feedback[Feedback]

    Officer --> OHome[Officer Dashboard]
    Officer --> OQueue[My Work Queue]
    Officer --> ODetail[Complaint Workspace]
    ODetail --> Investigation[Progress / Public Update]
    ODetail --> Internal[Internal Notes]
    ODetail --> Resolve[Resolution]

    Manager --> MHome[Department Dashboard]
    Manager --> MQueue[Department Queue]
    Manager --> Assign[Assignment / Reassignment]
    Manager --> SLA[Overdue / SLA Monitor]
    Manager --> Reports[Department Reports]

    Admin --> AUsers[Users / Role Assignments]
    Admin --> ADept[Departments / Memberships]
    Admin --> ACat[Categories / Subcategories]
    Admin --> ARules[Routing Rules]
    Admin --> APolicy[Priority / SLA Policies]
    Admin --> AAudit[Audit Log]
    Admin --> AReports[Global Reports]
```

## 6.2 Screen inventory

| ID | Screen | Audience | Main actions | Key states |
|---|---|---|---|---|
| PUB-01 | Landing page | Public | Learn portal purpose, login/register | Responsive, accessible |
| AUTH-01 | Register | Citizen | Create account | Invalid, duplicate, success |
| AUTH-02 | Login | All | Sign in | Invalid, locked, success |
| AUTH-03 | Forgot/reset password | All | Request and complete reset | Generic success, expired token |
| CIT-01 | Citizen dashboard | Citizen | Start complaint, view recent submissions | First-time empty state |
| CIT-02 | New complaint form | Citizen | Choose category, enter details, upload files, submit | Conditional fields, validation, upload failure |
| CIT-03 | My complaints | Citizen | Search/filter/paginate own complaints | Empty, loading, no results |
| CIT-04 | Complaint detail | Citizen | View public timeline, send response, download permitted files | Waiting for citizen, resolved, closed |
| CIT-05 | Profile | Citizen | Edit minimal profile/preferences | Save/error |
| OFF-01 | Officer dashboard | Officer | View assigned/urgent/due work | No work, overdue badge |
| OFF-02 | Officer queue | Officer | Filter/sort/open assigned cases | Empty, loading |
| OFF-03 | Complaint workspace | Officer | Investigate, public update, internal note, request clarification, resolve | Permission/state guard |
| MGR-01 | Manager dashboard | Manager | Department workload, due/overdue, trends | No data, filtered |
| MGR-02 | Department queue | Manager | Review, assign, reassign, escalate | Unassigned queue |
| MGR-03 | SLA monitor | Manager | View nearing/overdue, acknowledge escalation | Filter and audit |
| MGR-04 | Department reports | Manager | View summary and export if allowed | Empty / date range |
| ADM-01 | User & role admin | Super Admin | Activate/disable, assign role/scope | Confirmation, audit |
| ADM-02 | Department admin | Super Admin | Create/edit/deactivate departments | Referential integrity |
| ADM-03 | Catalogue admin | Super Admin | Manage category/subcategory and form hints | Historic complaint protection |
| ADM-04 | Routing admin | Super Admin | Configure mappings and fallback | Overlap/conflict validation |
| ADM-05 | Priority/SLA policy admin | Super Admin | Configure policy versions | Effective dates, preview |
| ADM-06 | Audit log | Super Admin | Search privileged actions | Restricted access |
| ADM-07 | Global reports | Super Admin | View system-wide summary | Privacy-safe aggregation |

---

# 7. UI wireframe guidance

These low-fidelity wireframes are structure and interaction references, not final pixel-perfect screens.

## 7.1 Citizen dashboard

```text
┌──────────────────────────────────────────────────────────────────────┐
│ CSP Portal     Dashboard  My Complaints  Help       Profile  Sign out│
├──────────────────────────────────────────────────────────────────────┤
│ Hello, [Citizen]                                                      │
│ Track local service complaints and receive updates.                  │
│                                                                      │
│ ┌──────────────────────────────┐  ┌────────────────────────────────┐ │
│ │ [ + Submit a Complaint ]     │  │ My Complaints                  │ │
│ │ Report a public service      │  │ Total: 4   In progress: 2       │ │
│ │ issue at a local location.   │  │ Waiting: 1  Resolved: 1         │ │
│ └──────────────────────────────┘  └────────────────────────────────┘ │
│                                                                      │
│ Recent submissions                                                   │
│ Ref          Category       Submitted      Status       [View]       │
│ CSP-...1234  Street light   17 Dec         Under review  [View]      │
│ CSP-...1228  Road damage    14 Dec         In progress   [View]      │
│ CSP-...1201  Waste          10 Dec         Resolved      [View]      │
│                                                                      │
│ Status explanation • Privacy • Accessibility • Contact               │
└──────────────────────────────────────────────────────────────────────┘
```

## 7.2 New complaint form

```text
┌──────────────────────────────────────────────────────────────────────┐
│ CSP Portal    New Complaint                              [Cancel]     │
├──────────────────────────────────────────────────────────────────────┤
│ Step 1 of 1 — Describe the public-service issue                     │
│                                                                      │
│ Category *        [Select category                         v]        │
│ Subcategory *     [Select issue type                        v]        │
│ Title *           [Short summary of the issue...................]    │
│ Description *     [What happened? When? Any useful details?........] │
│                   [...............................................]  │
│ Location *        [Street / area / village / landmark.............] │
│ Ward / Area       [Optional.......................................]  │
│ Attach photos     [Choose files]  JPG/PNG/PDF; size limit shown      │
│                                                                      │
│ Category guidance: [Show what details/photos may help.]              │
│ Privacy note: Do not upload IDs or unrelated personal documents.     │
│                                                                      │
│                         [Save Draft] [Submit Complaint]                │
└──────────────────────────────────────────────────────────────────────┘
```

## 7.3 Complaint detail and citizen timeline

```text
┌──────────────────────────────────────────────────────────────────────┐
│ My Complaints  >  CSP-2026-7K4M9Q2X                                  │
├──────────────────────────────────────────────────────────────────────┤
│ Streetlight not working near the bus stop         [UNDER REVIEW]    │
│ Category: Electricity & Street Lighting   Priority: Normal           │
│ Location: Main road near bus stop                                    │
│ Submitted: 17 Dec 2026                                                │
│                                                                      │
│ Progress timeline                                                    │
│ ● 17 Dec 09:30 — Complaint submitted                                  │
│ ● 17 Dec 10:10 — Sent to responsible department                      │
│ ○ Officer assignment pending                                         │
│                                                                      │
│ Updates / messages                                                   │
│ [Public update from department appears here]                         │
│                                                                      │
│ [Reply to clarification..........................................]   │
│ [Send response]                                                       │
│                                                                      │
│ Attachments: [Photo 1] [Download permitted file]                     │
│                                                                      │
│ Internal staff notes are never shown in this citizen view.           │
└──────────────────────────────────────────────────────────────────────┘
```

## 7.4 Officer workspace

```text
┌──────────────────────────────────────────────────────────────────────┐
│ Officer Workspace    My Queue  Due Soon  Notifications  Profile       │
├──────────────────────────────────────────────────────────────────────┤
│ Filters: [Status v] [Priority v] [Category v] [Search reference...]  │
│                                                                      │
│ Queue                                                                  │
│ Ref          Issue             Priority   Status       Due      Open │
│ CSP-...1234  Streetlight       Normal     Assigned      20 Dec   [>] │
│ CSP-...1228  Road damage       High       In progress   18 Dec   [>] │
├──────────────────────────────────────────────────────────────────────┤
│ Selected complaint                                                   │
│ [Citizen-safe details] [Attachments] [History]                       │
│ Public update: [message box] [Send update]                            │
│ Internal note: [staff-only box] [Add note]                            │
│ Actions: [Start work] [Request clarification] [Resolve] [Escalate]    │
│ Resolution: [Outcome text] [Evidence attachment] [Submit resolution] │
└──────────────────────────────────────────────────────────────────────┘
```

## 7.5 Manager assignment screen

```text
┌──────────────────────────────────────────────────────────────────────┐
│ Department Manager   Dashboard  Queue  SLA Monitor  Reports           │
├──────────────────────────────────────────────────────────────────────┤
│ Unassigned / Needs Review: 12     Near SLA: 4     Overdue: 2           │
│                                                                      │
│ Complaint list                                                        │
│ [Select] Ref        Category       Priority   Age       Suggested    │
│ [ ]      CSP-...    Drainage       High       3h        Drainage team│
│ [ ]      CSP-...    Road damage    Normal     1d        Roads team   │
│                                                                      │
│ Assign selected to: [Officer / team v]                                │
│ Assignment reason: [..............................................]   │
│ [Assign] [Reassign] [Escalate]                                        │
│                                                                      │
│ Assignment changes are recorded in history and audit.                │
└──────────────────────────────────────────────────────────────────────┘
```

## 7.6 Super Admin catalogue and routing screen

```text
┌──────────────────────────────────────────────────────────────────────┐
│ Admin Console   Users  Departments  Catalogue  Routing  SLA  Audit     │
├──────────────────────────────────────────────────────────────────────┤
│ Categories / Subcategories                                           │
│ Code         Name                 Active   Default Department         │
│ ELEC         Street lighting      Yes      Electrical Services        │
│ ROAD         Potholes / roads     Yes      Roads & Transport           │
│ WASTE        Missed collection    Yes      Sanitation                  │
│                                                                      │
│ [Create] [Edit] [Deactivate]                                          │
│                                                                      │
│ Routing rule editor                                                  │
│ Category: [Electricity v]  Subcategory: [Street lighting v]           │
│ Department: [Electrical Services v]  Area condition: [Optional]       │
│ Fallback: [Central triage v]  Effective from: [Date]                  │
│ [Validate conflicts] [Save rule]                                      │
└──────────────────────────────────────────────────────────────────────┘
```

---

# 8. Figma-ready UI design specification

**A real editable Figma file is not included in this Markdown deliverable.** The following specifications are structured so a designer or design-capable tool can create the Figma project consistently.

## 8.1 Figma file structure

Create a Figma file named **CSP Portal — Product UI / UX** with pages:

1. `00 — Cover & Product Context`
2. `01 — Foundations / Tokens`
3. `02 — Components`
4. `03 — Public & Authentication`
5. `04 — Citizen Portal`
6. `05 — Officer Workspace`
7. `06 — Department Manager`
8. `07 — Super Admin`
9. `08 — Responsive & Accessibility`
10. `09 — Prototype Flows`

## 8.2 Visual direction

- Product feel: trustworthy, calm, civic-service oriented, modern and neutral.
- Avoid government logos, seals, flags, official insignia, or claims of government endorsement.
- Use a restrained teal/blue primary palette, neutral gray surfaces, and accessible semantic colors.
- Clear, readable text; no dense dashboard-only layouts on mobile.
- Citizen journey should feel simple and reassuring; staff screens can be information-dense but must preserve hierarchy.
- Show complaint reference and status clearly.
- Do not show fabricated real departments or official contact numbers in the demo; use clearly labeled synthetic sample data.

## 8.3 Starter design tokens (provisional)

| Token | Value | Usage |
|---|---|---|
| `color.brand.700` | `#0F5F67` | Primary actions, active navigation |
| `color.brand.600` | `#147780` | Hover/secondary emphasis |
| `color.brand.50` | `#EAF5F5` | Soft brand backgrounds |
| `color.text.primary` | `#17212B` | Main text |
| `color.text.secondary` | `#526170` | Supporting text |
| `color.surface` | `#FFFFFF` | Cards and content |
| `color.canvas` | `#F5F7F9` | Page background |
| `color.border` | `#D8E0E6` | Dividers and outlines |
| `color.success` | `#237A45` | Resolved/success |
| `color.warning` | `#9A6200` | Due soon / waiting |
| `color.danger` | `#B42318` | Error/urgent |
| `font.family` | Inter or system sans | Interface text |
| `font.body` | 16 px / 24 px line | Body and form text |
| `font.label` | 14 px / 20 px line | Labels and metadata |
| `font.h1` | 32 px / 40 px line | Page heading |
| `font.h2` | 24 px / 32 px line | Section heading |
| `radius.card` | 12 px | Cards |
| `radius.control` | 8 px | Inputs/buttons |
| `spacing.base` | 4 px grid | Consistent spacing |

These tokens are a starting point. Check contrast and refine in Figma; semantic color must not be the only way status is conveyed.

## 8.4 Components to design

- Button: primary, secondary, tertiary, danger, disabled, loading.
- Text input, textarea, select, searchable select.
- Form label, helper text, required indicator, inline error.
- File upload with progress, accepted type/size, failure/retry.
- Status badge with icon and text.
- Priority badge with icon and text.
- Complaint reference card.
- Complaint timeline event.
- Data table with responsive alternative.
- Pagination and filter bar.
- Empty state, loading skeleton, error state, success banner.
- Modal/dialog with confirmation and focus management.
- Toast/notification.
- Navigation sidebar, top bar, mobile menu.
- Profile menu and notification list.
- Accessible date-range picker and search.

## 8.5 Required Figma frames

| Frame | Desktop | Tablet | Mobile |
|---|---:|---:|---:|
| Landing page | 1440 | 1024 | 390 |
| Register / Login | 1440 | 768 | 390 |
| Citizen dashboard | 1440 | 1024 | 390 |
| Complaint form | 1440 | 1024 | 390 |
| Complaint detail timeline | 1440 | 1024 | 390 |
| Officer queue | 1440 | 1024 | 390 |
| Officer workspace | 1440 | 1024 | 390 |
| Manager dashboard | 1440 | 1024 | 390 |
| Manager assignment queue | 1440 | 1024 | 390 |
| Admin catalogue/routing | 1440 | 1024 | 390 |

Use Auto Layout, reusable components, variants, constraints, and named styles. Mobile data tables should transform into cards or stacked rows rather than force horizontal scrolling where possible.

## 8.6 Prototype flows

- Citizen: Landing → Register/Login → Dashboard → New Complaint → Submit → Confirmation → Complaint Detail → Clarification Reply → Resolution → Feedback.
- Officer: Login → My Queue → Complaint Workspace → Add Public Update → Request Clarification / Resolve.
- Manager: Login → Department Dashboard → Queue → Assign/Reassign → SLA Monitor.
- Admin: Login → Department → Category/Subcategory → Routing Rule → SLA Policy → Audit Log.

---

# 9. Attachment and security flows

## 9.1 Secure upload sequence

```mermaid
sequenceDiagram
    actor User
    participant UI as Browser
    participant API as Spring Boot
    participant Auth as Authorisation
    participant Scan as File Validation
    participant Store as Private Storage
    participant DB as PostgreSQL

    User->>UI: Select file
    UI->>API: Upload file + complaint ID
    API->>Auth: Verify user and complaint scope
    Auth-->>API: Allowed
    API->>Scan: Check size, extension, MIME, file signature
    Scan-->>API: Valid / rejected
    API->>Store: Save with generated storage key
    Store-->>API: Storage key
    API->>DB: Save metadata and uploader
    API-->>UI: Attachment ID + display metadata
    UI-->>User: Upload complete
```

### Attachment rules

- Allowlist file types; do not trust filename extension or client MIME alone. Initial allow-list: JPEG, PNG, PDF. Maximum 5 MB per file and 10 attachments per complaint (FD-08). Files are uploaded after the complaint is accepted; an upload failure never rolls back the complaint (FD-29).
- Enforce size/count limits at frontend and backend.
- Generate storage names; never use user filename as storage path.
- Store files outside public web root or in private object storage.
- Download endpoint must authorise each request and stream/redirect only through a controlled mechanism.
- Consider malware scanning before real deployment.
- Avoid serving HTML/SVG or executable formats unless safely handled.
- Record checksum, original safe display name, MIME, size, storage key, uploader, upload time, and scan state.
- Delete/quarantine rejected files and record an appropriate audit/security event.

## 9.2 Security control checklist

- Password hashing with a modern adaptive algorithm through a trusted library.
- Login rate limiting and generic authentication error messages.
- Password reset tokens single-use and expiring after 30 minutes, delivered through the `EmailSender` port (dev adapter writes to `notification_outbox`). Email verification is not in the MVP (FD-15).
- Backend resource-level authorisation; no IDOR.
- Input validation and output encoding.
- Authentication per FD-17: access token in memory, refresh token in an `HttpOnly; Secure; SameSite` cookie; CSRF header and origin check on cookie-authenticated endpoints.
- CORS restricted to configured frontend origins.
- Secrets outside Git; environment-specific configuration.
- Security headers, HTTPS, dependency scanning, and safe logging.
- Audit role changes, complaint assignment/status overrides, policy changes, attachment access if required, and privileged record access.
- Never put internal notes in citizen-facing API DTOs or exports.
- Use least privilege for database and deployment accounts.

---

# 10. Reporting and dashboard metrics

## Citizen metrics

- Total submitted, under review, assigned, in progress, waiting for citizen, resolved/closed.
- Recent updates and pending response requests.
- Do not expose department internal workload or other citizens' data.

## Officer metrics

- Assigned open work.
- Priority breakdown.
- Due soon / overdue count.
- Waiting for citizen.
- Recently updated work.

## Manager metrics

- New/unassigned queue.
- Work by status and priority.
- Workload by officer.
- SLA due soon / breached.
- Average response/resolution duration with date range and caveats.
- Reassignment/escalation count.

## Admin metrics

- Aggregate volume by category, department, ward/area, status, and time.
- Routing fallback count and unmapped categories.
- SLA policy performance.
- Active accounts and department configuration health.
- All global views must be role restricted and use privacy-safe aggregation.

---

# 11. Test design and traceability

## 11.1 Core end-to-end scenarios

1. Citizen registers and signs in.
2. Citizen submits a valid complaint and receives unique reference.
3. Invalid/inactive subcategory is rejected with a clear validation error.
4. Routing rule sends complaint to configured department.
5. Missing routing rule sends complaint to central triage and creates an alert.
6. Manager assigns complaint to an active officer in their department.
7. Officer cannot access an unrelated department's complaint.
8. Officer requests clarification; citizen sees public message and can respond.
9. Internal note is never visible through citizen API/UI.
10. Officer resolves complaint with required resolution summary.
11. Citizen sees public resolution and submits feedback.
12. Reopen is allowed only under configured policy and records reason/history.
13. SLA pause and resume produce correct clock history.
14. Overdue complaint creates escalation record without losing current work state.
15. Attachment upload/download enforces ownership, type, size, and permissions.
16. Deactivated department/category cannot receive new complaints but historic complaints remain readable.
17. Role change is audited and takes effect according to token/session policy.
18. Two staff updates do not silently overwrite each other.
19. API pagination/filtering returns only authorised records.
20. Admin changes routing/SLA configuration and the change is auditable.

### Additional scenarios (v1.1)

1. Retry of the same submission with the same `Idempotency-Key` creates one complaint.
2. Complaint with no routing rule lands in Central Triage with status UNDER_REVIEW.
3. Manager reroutes from triage with a reason; history and notifications are recorded.
4. Officer requests clarification; resolution clock pauses; citizen replies; complaint returns to its previous status and the clock resumes.
5. Complaint reaches 80% of target (warning), breaches (level 1) and reaches 150% (level 2).
6. Manager changes priority; due dates are recalculated and the old and new values are audited.
7. Citizen reopens within 14 days; a second SLA cycle starts. After 14 days the same attempt is refused.
8. Super Admin opens a complaint; an audit event exists.
9. Upload of a disallowed file type or oversize file is rejected without affecting the complaint.
10. Password reset using the demo mailbox adapter.

## 11.2 Requirement traceability template

| Requirement ID | Design section | API | UI screen | Test ID | Status |
|---|---|---|---|---|
| FR-04 complaint submission | §3.2, §4.3 | `POST /complaints` | CIT-02 | E2E-02 | Planned |
| FR-04C routing | §3.3 | Complaint create / admin routing | ADM-04 | E2E-04/05 | Planned |
| FR-04E SLA | §3.5 | SLA admin / reports | MGR-03, ADM-05 | E2E-13/14 | Planned |
| FR-06 tracking | §3.1, §6 | `GET /complaints/{id}` | CIT-04 | E2E-08/10 | Planned |
| FR-11 attachments | §9.1 | Attachment endpoints | CIT-02/CIT-04/OFF-03 | E2E-15 | Planned |
| FR-14 audit | §1.3, §9.2 | Admin audit | ADM-06 | E2E-17 | Planned |

Expand this matrix as implementation stories and test cases are created.

---

# 12. Deployment, observability, and future growth

## 12.1 Deployment evolution

```mermaid
flowchart LR
    Dev[Local Development<br/>React + Spring Boot + PostgreSQL]
    Git[GitHub Repository]
    CI[GitHub Actions<br/>Build + Test + Checks]
    Demo[Portfolio Demo Deployment<br/>Static Frontend + API]
    DB[(Managed PostgreSQL)]
    Storage[Managed Private Storage]

    Dev --> Git --> CI
    CI --> Demo
    Demo --> DB
    Demo --> Storage
```

Free/demo hosting is optional and may change its limits or sleep behavior. Verify current terms before deployment. Do not promise production availability from a portfolio free tier.

**Preferred demo shape (FD-32).** One deployable: the Spring Boot application serves the built React app, so the refresh-token cookie stays same-origin and CORS is not needed. A separate static host plus API host only works with a same-site arrangement. Docker is optional and not an MVP gate.

## 12.2 Observability baseline

- Structured application logs with correlation/trace ID.
- Health endpoints for liveness/readiness without leaking secrets.
- Metrics: request count, latency, errors, database pool usage, queue/outbox backlog, SLA job failures.
- Error tracking only with privacy-safe payloads.
- Alerts for failed notification dispatch, failed scheduled SLA checks, and repeated authentication failures.
- Audit events are business/security records, separate from technical logs.

## 12.3 Future modular extraction criteria

Extract a module only when evidence shows a real need, such as independent scaling, release cadence, availability boundary, ownership by a separate team, or external integration isolation.

Potential candidates later:
1. Notification delivery.
2. Reporting/read model.
3. Attachment processing.
4. Identity/access if shared across products.

Use strangler/gradual extraction; define API contract, data ownership, observability, CI/CD, operational ownership, and failure behavior before splitting. Keep the initial Modular Monolith maintainable and testable.

---

# 13. Decisions and implementation gates (final, v1.1)

The authoritative register is SRS v0.3 section 19 (FD-01 to FD-36). The rows below are the ones that affect this blueprint. SELECTED means fixed; PROPOSED means a working default awaiting owner approval.

| Former open decision | Final value | Ref | State |
|---|---|---|---|
| Complaint-only vs service applications | Complaint-only MVP; service applications later | FD-01 | SELECTED |
| Citizen login identifier | Email required and unique; phone optional, unverified | FD-14 | PROPOSED |
| Email verification | Not in MVP | FD-15 | PROPOSED |
| Authentication token approach | Memory access JWT plus rotating HttpOnly refresh cookie | FD-17 | PROPOSED |
| Department/ward seed data | Synthetic; 8 demo wards; SRS C.1 departments | FD-02, FD-12 | PROPOSED |
| Complaint reference format | `CSP-YYYY-XXXXXXXX` random, non-sequential | FD-18 | PROPOSED |
| Priority levels and calculation | LOW/NORMAL/HIGH/URGENT; base plus modifiers | FD-31 | PROPOSED |
| SLA calendar | Mon to Fri 09:30 to 17:30, Asia/Kolkata, demo holidays | FD-21 | PROPOSED |
| SLA pause states | WAITING_FOR_CITIZEN only, per-policy flag | FD-22 | PROPOSED |
| Resolution auto-close | P1, default 7 days, reminder day 5, switchable | FD-19 | PROPOSED |
| Citizen reopening window | 14 days from resolution, max 2; manager any time with reason | FD-20 | PROPOSED |
| Attachment max size/types | 5 MB, 10 files, JPEG/PNG/PDF | FD-08 | PROPOSED |
| Map/location | Text plus ward dropdown; coordinates optional later | FD-02 | PROPOSED |
| Notification delivery | In-app; EmailSender port with demo adapter | FD-07 | PROPOSED |
| UI languages | English; i18n-ready | FD-05 | PROPOSED |
| Escalation model | Flag plus record, levels 0 to 2 | FD-23 | PROPOSED |
| Data retention | Synthetic only, no real deployment | FD-33 | SELECTED |

## Definition of design readiness

**Status (v1.1).** Requirement-level items (scope, access matrix, transitions, seed catalogue, routing fallback, priority and SLA as configurable demo policies, attachment approach, ADR-001) are now written down and need only owner approval of the PROPOSED items. The remaining items below are design artefacts still to be produced, in the order of section 14. Detailed Plan Phase 5 produces the physical schema and Phase 6 the OpenAPI contract.


Before feature coding begins, verify:

- [ ] MVP scope approved and service applications deferred or explicitly included.
- [ ] Role/resource access matrix approved.
- [ ] Status transitions and transition guards approved.
- [ ] Category/subcategory seed data approved as synthetic demo data.
- [ ] Routing fallback behavior approved.
- [ ] Priority and SLA examples marked as configurable demo policies.
- [ ] Logical ERD reviewed and converted into PostgreSQL DDL.
- [ ] API contract and DTO/error conventions approved.
- [ ] Screen inventory and wireframes reviewed.
- [ ] Figma frames/components created or explicitly scheduled as a separate design task.
- [ ] Attachment privacy/security approach approved.
- [ ] Test scenarios linked to requirements.
- [ ] ADR-001 Modular Monolith retained unless new evidence justifies change.

---

# 14. Suggested design delivery sequence

1. Review and approve open decisions.
2. Convert logical ERD into physical PostgreSQL schema and Flyway migration plan.
3. Complete API contract in OpenAPI, including DTOs and permissions.
4. Finalise status machine, routing policy, priority rules, SLA clock behavior.
5. Create Figma foundations/components and high-priority screens.
6. Review accessibility, responsive behavior, and role-based screen states.
7. Link requirements → schema → API → screen → tests.
8. Start Phase 1 environment setup and implementation only after design readiness.

**Next implementation target:** Foundation setup, then database migration `V1__identity_department_catalogue_baseline.sql` after the physical schema is reviewed. Do not start by building all screens or creating a large unreviewed database migration.

---

## Appendix A — Final seed catalogue (v1.1)

Same catalogue as SRS FR-04A (v0.3). Department codes: ROADS, SANITATION, WATER, LIGHTING, DRAINAGE, FACILITIES, PLANNING and TRIAGE (Central Triage).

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

These are illustrative categories for a portfolio demo. Do not imply official jurisdiction, actual department ownership, or guaranteed emergency response.

## Appendix B — Naming conventions

- Java packages: lowercase, domain/module oriented.
- Java classes: PascalCase; methods/fields: camelCase.
- PostgreSQL: `snake_case`; tables plural or consistently singular (choose one before migrations; this blueprint uses plural).
- API resources: plural nouns, lowercase, `/api/v1`.
- React components: PascalCase; feature folders grouped by domain.
- Test names: `should_<expected_behavior>_when_<condition>`.
- Flyway: `V1__...sql`, `V2__...sql`; never edit an applied migration.
- Diagram source: Mermaid in Markdown; keep diagram IDs and labels understandable.

## Appendix C — Glossary

| Term | Meaning |
|---|---|
| Complaint | Citizen report about a municipal/local public-service issue |
| Category | Broad complaint domain, e.g. Roads |
| Subcategory | Specific issue type, e.g. Pothole |
| Routing | Selecting responsible department/queue |
| Assignment | Selecting an officer or team to handle the complaint |
| Priority | Relative urgency/impact level, configured by policy |
| SLA | Target time for acknowledgement/response/resolution |
| Internal note | Staff-only discussion, never citizen-visible |
| Public update | Citizen-visible message or progress event |
| Modular Monolith | One deployable application with well-separated internal modules |
| ADR | Architecture Decision Record documenting a decision and rationale |
| IDOR | Insecure Direct Object Reference; accessing another user's record by manipulating an ID |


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
