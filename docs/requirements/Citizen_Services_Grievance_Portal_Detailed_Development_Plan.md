# Citizen Services & Grievance Management Portal
# Detailed End-to-End Development Plan

**Document version:** 2.2  
**Status:** Detailed execution guide, aligned to SRS v0.3 final requirements baseline (decisions FD-01 to FD-36) and System Design Blueprint v1.1  
**Requirements baseline:** `Citizen_Services_Grievance_Portal_Full_Requirements_SRS.md` v0.3, section 19 and Appendix E    
**Project scope:** Municipal and local public-service complaints  
**Architecture direction:** Modular monolith (selected for the initial release; designed for selective future extraction)  
**Primary stack:** Java 21, Spring Boot, React, TypeScript, PostgreSQL  
**Repository strategy:** GitHub monorepo  
**Cost objective:** Use free/open-source tools and free tiers where practical

---

## Document purpose

This is the practical execution guide for building the Citizen Services & Grievance Management Portal from an empty development machine to a tested portfolio deployment.

It expands every development phase into:

- Objective and expected outcome
- Prerequisites
- Detailed tasks and implementation guidance
- Suggested project structure or technical decisions
- Tests and verification
- Deliverables
- Definition of done / exit criteria
- Common mistakes to avoid

This is an independent portfolio project. It must not be represented as an official APCRDA, Andhra Pradesh Government, or municipal-government system. Use fabricated demonstration data only.

## How to use this plan

1. Complete phases in order.
2. Do not skip a phase's exit criteria.
3. Record decisions that are not yet approved instead of silently assuming them.
4. Build features in small vertical slices: database → backend → tests → frontend → integration → documentation.
5. Commit working changes to a feature branch and merge through a pull request.
6. Keep this plan, the SRS, the System Design Blueprint, architecture diagrams, and API specifications in the GitHub repository.
7. Requirements are final in SRS v0.3. Where this plan, the overview plan or the blueprint differs from the SRS decision register (section 19), the SRS prevails; the differences found in review are logged in SRS Appendix E.

---

# Part A — Project foundations

## Phase 1 — Development environment setup

### 1.1 Objective

Prepare the Windows development machine so that the frontend, backend, and database can be built and run locally.

### 1.2 Recommended tools

| Tool | Recommended choice | Purpose | Cost |
|---|---|---|---|
| Operating system | Windows 11 | Local development | Existing |
| Code editor | Visual Studio Code | Frontend and general editing | Free |
| Java IDE (optional) | IntelliJ IDEA Community or VS Code | Java development | Free |
| Java | JDK 21 LTS | Backend runtime/compiler | Free |
| Backend framework | Spring Boot | REST API and business logic | Free |
| Build tool | Maven Wrapper | Repeatable Java builds | Free |
| JavaScript runtime | Node.js LTS | Frontend tooling | Free |
| Frontend | React + TypeScript | Web application | Free |
| Package manager | npm | Frontend dependencies | Free |
| Database | PostgreSQL | Persistent data | Free |
| Database GUI | DBeaver Community | Inspect and query database | Free |
| Version control | Git | Source history | Free |
| Repository | GitHub Free | Remote repository and pull requests | Free plan |
| API client | Bruno or Postman Free | Manual API testing | Free options |
| Diagrams | diagrams.net | Architecture and ER diagrams | Free |
| API documentation | OpenAPI / Swagger UI | API contract and exploration | Free |
| Backend tests | JUnit 5, Mockito | Unit and integration tests | Free |
| Frontend tests | Vitest, React Testing Library | UI and component tests | Free |

Use a Spring Boot release compatible with JDK 21. Select a supported Node.js LTS release at setup time.

### 1.3 Installation sequence

1. Install JDK 21.
2. Install Git.
3. Install Node.js LTS (npm is included).
4. Install VS Code and useful extensions.
5. Install PostgreSQL.
6. Install DBeaver Community.
7. Install an API client.
8. Install Java IDE if desired.
9. Restart the terminal after installation or PATH changes.
10. Verify each installation.

### 1.4 Verification commands

Run in PowerShell or Command Prompt:

```powershell
java -version
javac -version
node -v
npm -v
git --version
psql --version
```

If Maven is installed globally:

```powershell
mvn -version
```

The project should use the Maven Wrapper (`mvnw` / `mvnw.cmd`) so contributors do not depend on a particular globally installed Maven version.

### 1.5 Configure Git

```bash
git config --global user.name "Your Name"
git config --global user.email "your-github-email@example.com"
git config --global init.defaultBranch main
```

Use the email associated with the GitHub account, or a GitHub-provided private no-reply address if preferred.

### 1.6 Local machine considerations

For a laptop with 8 GB RAM:

- Install PostgreSQL directly on Windows initially.
- Avoid running several Docker containers until needed.
- Close unused browser tabs and IDE processes during builds.
- Run backend and frontend separately.
- Do not install multiple database servers unless required.
- Add Docker later for reproducible packaging or deployment practice.

### 1.7 Phase 1 verification

- [ ] `java -version` reports JDK 21.
- [ ] `node -v` and `npm -v` work.
- [ ] `git --version` works.
- [ ] PostgreSQL service starts.
- [ ] DBeaver can connect to local PostgreSQL.
- [ ] VS Code opens the project directory.
- [ ] Git identity is configured.

**Deliverable:** Verified local development environment.

**Exit criteria:** Required tools run successfully and a basic Java and Node project can be executed locally.

---

## Phase 2 — GitHub repository and project workspace

### 2.1 Objective

Create a single source of truth for application code, design documents, issues, and project history.

### 2.2 Repository

Suggested repository name:

```text
citizen-services-grievance-portal
```

Use a single GitHub repository (monorepo) for the first version.

### 2.3 Initial folder structure

```text
citizen-services-grievance-portal/
├── docs/
│   ├── requirements/
│   │   ├── Citizen_Services_Grievance_Portal_Full_Requirements_SRS.md
│   │   ├── Citizen_Services_Grievance_Portal_Detailed_Development_Plan.md
│   │   ├── Citizen_Services_Grievance_Portal_Development_Plan.md
│   │   └── Citizen_Services_Grievance_Portal_System_Design_UIUX_Blueprint.md
│   ├── architecture/
│   ├── database/
│   ├── api/
│   ├── testing/
│   └── decisions/
├── backend/
├── frontend/
├── database/
│   ├── README.md
│   └── sample-data/
├── deployment/
├── .github/
│   └── PULL_REQUEST_TEMPLATE.md
├── .gitignore
├── CONTRIBUTING.md
└── README.md
```

The exact Spring Boot and React subfolders will be generated in their respective directories.

### 2.4 Create the repository

1. Sign in to GitHub.
2. Create a new repository with the proposed name.
3. Choose public or private. Public is useful for a portfolio; private is suitable during early development.
4. Add a short project description.
5. Add a README and Java/Node-oriented `.gitignore`, or create them locally.
6. Clone the repository.
7. Create the initial folder structure.
8. Copy approved project documents into `docs/requirements/`.
9. Commit and push the initial documentation.

Example:

```bash
git clone https://github.com/YOUR_USERNAME/citizen-services-grievance-portal.git
cd citizen-services-grievance-portal
git switch -c docs/initial-project-structure
git add .
git commit -m "docs: add initial project structure and development plan"
git push -u origin docs/initial-project-structure
```

Open a pull request and merge it into `main`.

### 2.5 Branching policy

- `main`: stable, reviewed code.
- `feature/<name>`: new functionality.
- `fix/<name>`: bug fixes.
- `docs/<name>`: documentation-only work.
- `test/<name>`: test additions or changes.

Example feature branches:

```text
feature/backend-bootstrap
feature/frontend-bootstrap
feature/database-migrations
feature/authentication
feature/department-configuration
feature/complaint-submission
feature/complaint-routing
feature/officer-workflow
feature/citizen-tracking
```

### 2.6 Commit convention

Use concise conventional-style commit messages:

```text
feat: add complaint submission endpoint
fix: prevent unauthorised complaint access
test: add complaint routing service tests
docs: document authentication API
refactor: separate complaint workflow service
build: configure backend test workflow
chore: update development dependencies
```

### 2.7 Pull request checklist

Every pull request should answer:

- What requirement or issue does this change implement?
- What changed?
- How was it tested?
- Are database migrations included if needed?
- Is API documentation updated?
- Are secrets or personal data excluded?
- Are there screenshots for UI changes?
- Are known limitations recorded?

### 2.8 Security files

Add a `.gitignore` that excludes at least:

```gitignore
.env
.env.*
!.env.example
target/
node_modules/
dist/
build/
.idea/
.vscode/
*.log
.DS_Store
```

Do not commit passwords, tokens, private keys, database dumps containing real data, or production credentials.

### 2.9 Phase 2 verification

- [ ] Repository exists.
- [ ] Local clone works.
- [ ] `main` branch exists.
- [ ] Project folders exist.
- [ ] SRS and development plan are committed.
- [ ] `.gitignore` excludes local secrets and build output.
- [ ] First pull request has been merged.

**Deliverable:** GitHub repository with initial documentation and branch workflow.

**Exit criteria:** The project can be cloned on another machine and its structure and setup instructions are understandable.

---

## Phase 3 — Requirements review and approval

### 3.1 Objective

Convert the draft SRS into an agreed implementation baseline.

### 3.2 Scope

Initial release is limited to municipal and local public-service complaints, such as:

1. Roads and transportation.
2. Sanitation and waste management.
3. Water supply.
4. Public street lighting (household wiring and electricity billing are out of scope).
5. Drainage and flooding.
6. Public facilities.
7. Town planning and public-space obstruction.

The system is configurable so more departments can be added later. Revenue, police, education, health, and other government-wide services are not part of the first release unless explicitly approved as a scope change.

### 3.3 Confirm user roles

| Role | Main responsibility |
|---|---|
| CITIZEN | Submit and track own complaints; respond to clarification; provide feedback |
| OFFICER | Work on complaints assigned to the officer; communicate progress; record resolution |
| DEPARTMENT_MANAGER | Review department queue; assign/reassign officers; monitor workload and escalation |
| SUPER_ADMIN | Configure departments, categories, users, workflow rules, and system settings |

**Decision (FD-24, FD-25, FD-26):** officers see assigned complaints only, plus a read-only history of their own past assignments. Managers see their own department. Super Admin may view any complaint with every content view audited. Configuration (catalogue, routing, priority and SLA policy, calendars, roles, audit search) is Super Admin only in the MVP.

### 3.4 Confirm complaint submission fields

Common fields:

- Category and subcategory.
- Title.
- Description.
- Location: address/area, ward or zone where applicable.
- Optional map coordinates only if a map/location feature is approved.
- Attachments subject to type and size limits.
- Citizen contact details from the account profile, not repeatedly requested on every complaint.

Category-specific fields should be configurable. Avoid collecting unnecessary sensitive information.

### 3.5 Confirm status lifecycle

Proposed status flow:

```text
SUBMITTED
   |
   v
UNDER_REVIEW
   |
   v
ASSIGNED
   |
   v
IN_PROGRESS
   |
   +----> WAITING_FOR_CITIZEN
   |              |
   |              v
   |         IN_PROGRESS
   |
   v
RESOLVED
   |
   v
CLOSED
```

Additional outcomes:

- REJECTED: only with a reason and authorised role.
- ESCALATED: escalation marker or workflow state according to the final design.
- REOPENED: only under approved conditions and within the configured reopening policy.

Do not allow arbitrary status updates. Define valid transitions and who can perform each one.

**Final (v2.2):** the authoritative transition table T01 to T14 is in SRS FR-09 and reproduced in section 13.5a. ESCALATED is a flag plus record, not a status (FD-23). TRIAGE_REQUIRED is the Central Triage department, not a status (FD-27). After a clarification the complaint returns to the status it held before waiting (T08).

### 3.6 Confirm priority and SLA policy

Priority levels proposed:

- URGENT
- HIGH
- NORMAL
- LOW

Priority should be calculated by system rules using factors such as safety impact, service impact, and configured category rules. Citizens should describe the issue but should not be able to force a priority level.

Illustrative SLA defaults only (not official government commitments):

| Priority | First response target | Resolution target |
|---|---:|---:|
| Urgent | 4 business hours | 1 working day |
| High | 1 business day | 3 working days |
| Normal | 2 business days | 7 working days |
| Low | 3 business days | 15 working days |

**Final defaults (FD-21 to FD-23, SRS FR-04G):** Monday to Friday 09:30 to 17:30 in `Asia/Kolkata` with seeded demo holidays; only WAITING_FOR_CITIZEN pauses the resolution clock (per-policy flag); warning at 80%, level 1 escalation at breach, level 2 at 150% of the resolution target. All values are configurable by Super Admin and are demonstration policies, not official commitments.

### 3.7 Acceptance criteria

Write measurable acceptance criteria for each MVP feature. Example:

**Complaint submission**
- Given a signed-in citizen with valid form details,
- when the citizen submits the complaint,
- then the system stores it, generates a unique reference number, records the initial history event, routes it to the configured queue, and displays confirmation.

### 3.8 Requirements traceability

Maintain a simple table using the canonical SRS IDs (FD-35). The `FR-CMP-001` style IDs in the example rows were illustrative and are replaced below:

| Requirement ID | Requirement | Design reference | Test reference | Status |
|---|---|---|---|---|
| FR-04.01 | Citizen submits complaint | Complaint API design | Complaint submission tests | Pending |
| FR-04.07, BR-16 | Route by configured subcategory | Routing design | Routing service tests | Pending |
| FR-09, BR-07 | Enforce valid status transitions | Workflow design | Workflow tests | Pending |

**Deliverable:** Approved SRS, role matrix, complaint catalogue, status transition table, priority/SLA decisions, and acceptance criteria.

**Exit criteria:** The MVP scope and business rules are explicit enough to design without guessing.

### 3.9 Finalised requirements baseline (v2.2)

Requirements are now final in SRS v0.3. Items marked SELECTED are fixed; items marked PROPOSED are working defaults awaiting owner approval, and they must not be changed silently.

**Approval checklist (tick when the owner has approved each group of PROPOSED decisions).**

- [ ] Scope and platform: FD-02 geography, FD-03 web only, FD-04 one SPA, FD-05 English with i18n, FD-06 MVP list, FD-09 reports.
- [ ] Identity: FD-14 email login, FD-15 no verification in MVP, FD-16 password reset, FD-17 token strategy.
- [ ] Catalogue and routing: FD-12 seed catalogue, FD-27 Central Triage department, FD-28 one department per staff user.
- [ ] Workflow: FR-09 transitions T01 to T14, FD-19 closure, FD-20 reopening, FD-23 escalation flag, FD-30 no manager review in MVP.
- [ ] Priority and SLA: FD-13, FD-21, FD-22, FD-31.
- [ ] Access model: FD-24 officer visibility, FD-25 Super Admin access, FD-26 configuration rights.
- [ ] Files and notifications: FD-07 EmailSender port, FD-08 upload limits, FD-29 two-step upload.
- [ ] Identifiers and technical conventions: FD-18 reference format, FD-34 naming, FD-35 requirement IDs, FD-36 phase numbering, FD-32 hosting shape.

**Gate to Phase 4:** the checklist above is approved, the SRS decision register is committed to the repository, and the conflict log (SRS Appendix E) has been read.

**Requirements versus design.** Finalising requirements does not by itself make a module ready to code. The physical schema (Phase 5), OpenAPI contract (Phase 6) and wireframes for the first slice are still design deliverables, produced before the slice that needs them.

---

## Phase 4 — System architecture and technical design

### 4.1 Objective

Define the responsibilities and boundaries of the application before implementing features.

### 4.2 Recommended architecture

Use a modular monolith initially. It keeps deployment and local development simple while maintaining clear domain boundaries.

```text
React + TypeScript browser application
                |
                | HTTPS / JSON REST
                v
       Spring Boot application
                |
      +---------+----------+
      |         |          |
   Security  Domain      API layer
             modules
      |         |
      +----+----+
           |
       PostgreSQL
           |
    Flyway migrations

Optional external services later:
- Email provider
- Object/file storage
- Monitoring/log aggregation
```

### 4.3 Architecture decision — modular monolith

**Decision: use a modular monolith for the first release. Do not start with microservices.** This is a deliberate architecture choice, not a temporary excuse to put all code into one large package.

The application will initially have:

- One React + TypeScript frontend application.
- One Spring Boot backend application and deployable artifact.
- One PostgreSQL database.
- Clearly separated business modules inside the backend.
- Module-owned data and explicit interfaces between modules.
- One CI pipeline and a straightforward local development workflow.

A modular monolith keeps deployment, debugging, transactions, and local setup manageable for a small project/team. The module boundaries make future extraction possible if actual business or operational needs justify it. Microservices introduce network calls, distributed failure handling, service deployment, observability, data consistency, and operational overhead; do not add that complexity just to label the project as microservices.

#### 4.3.1 High-level deployment view

```mermaid
flowchart TB
    U[Citizen / Officer / Manager / Admin] --> WEB[React + TypeScript Web App]
    WEB -->|HTTPS REST / JSON| API[Spring Boot Modular Monolith]
    API --> SEC[Authentication & Authorization]
    API --> MOD[Business Modules]
    MOD --> DB[(PostgreSQL)]
    API --> FS[File Storage Adapter]
    API -. optional .-> MAIL[Email Provider Adapter]
    API --> OBS[Application Logs / Metrics]
    DB --> MIG[Flyway Schema Migrations]
```

The optional provider adapters are interfaces in the application. Their implementations can change without changing complaint or workflow business rules.

#### 4.3.2 Backend module map

```mermaid
flowchart TB
    subgraph APP[Spring Boot Application - one deployable unit]
      ID[Identity & Access]
      CIT[Citizen Management]
      ADM[Administration]
      CAT[Category Catalogue]
      CMP[Complaint Management]
      ASG[Routing & Assignment]
      WF[Workflow & Communication]
      SLA[SLA & Escalation]
      ATT[Attachment Management]
      NOT[Notifications]
      FDB[Feedback]
      AUD[Audit]
      REP[Reporting]
      COM[Common Technical Infrastructure]
    end
    ID --> CIT
    ADM --> CAT
    CAT --> CMP
    CMP --> ASG
    ASG --> WF
    WF --> SLA
    CMP --> ATT
    WF --> NOT
    WF --> FDB
    ID --> AUD
    WF --> AUD
    CMP --> REP
    ASG --> REP
    SLA --> REP
    COM -. shared technical support .-> ID
    COM -. shared technical support .-> CMP
    COM -. shared technical support .-> WF
```

The arrows show typical business collaboration, not permission to access another module's tables or repositories. Keep dependencies one-way where practical and prevent circular dependencies.

#### 4.3.3 Backend package structure

Use a package-by-business-capability structure rather than organizing the entire application only by technical layer.

```text
backend/src/main/java/com/example/citizenportal/
├── CitizenPortalApplication.java
├── identity/
│   ├── api/
│   ├── application/
│   ├── domain/
│   └── infrastructure/
├── citizen/
│   ├── api/  ├── application/  ├── domain/  └── infrastructure/
├── administration/
├── catalogue/
├── complaint/
├── assignment/
├── workflow/
├── sla/
├── attachment/
├── notification/
├── feedback/
├── audit/
├── reporting/
└── shared/
    ├── config/
    ├── security/
    ├── errors/
    └── observability/
```

For each business module, keep its own API/facade, application services, domain rules, and persistence adapters. The abbreviated tree above is a guide; expand each module consistently when implementation begins. Avoid creating a giant global `controller`, `service`, and `repository` package containing every feature.

#### 4.3.4 Module boundary rules — mandatory

1. **Module owns its data.** A module is the only module allowed to write its tables and use its repositories directly.
2. **No cross-module repository access.** For example, the assignment module must not inject `ComplaintRepository`; it should call a public complaint-module interface or consume a published event.
3. **Communicate through public interfaces.** Use a small application facade/service interface for synchronous operations. Use application events for non-blocking side effects such as notification requests or audit projections.
4. **No circular dependencies.** If A needs B and B needs A, reconsider ownership or introduce a well-defined application-level event/interface.
5. **Keep domain rules inside the owning module.** Controllers should orchestrate requests, not contain business logic.
6. **Keep API DTOs separate from persistence entities.** Never expose JPA entities as REST response contracts.
7. **Avoid a shared-database free-for-all.** One physical PostgreSQL database is acceptable initially, but table ownership must remain clear. Do not let modules query or update other modules' tables as a shortcut.
8. **Keep `shared` small.** It is for genuinely cross-cutting technical concerns, not a dumping ground for business logic.
9. **Use explicit transaction boundaries.** A single database transaction may coordinate a use case across modules when appropriate, but ownership and public interfaces remain explicit.
10. **Test module contracts.** Add tests that verify important dependencies and prevent accidental access to internal packages where practical.

#### 4.3.5 Synchronous calls and application events

Use a direct module interface when the caller needs an immediate answer or the operation must participate in the same use case. Use Spring application events for in-process side effects where the publisher should not depend on the consumer.

```mermaid
sequenceDiagram
    actor Citizen
    participant API as Complaint API
    participant CMP as Complaint Module
    participant ASG as Assignment Module
    participant EVT as Application Event
    participant NOT as Notification Module
    participant DB as PostgreSQL
    Citizen->>API: Submit complaint
    API->>CMP: submit(command)
    CMP->>DB: Save complaint
    CMP->>ASG: route(new complaint)
    ASG->>DB: Save assignment
    CMP-->>EVT: ComplaintSubmitted event
    EVT-->>NOT: Handle notification request
    NOT->>DB: Save in-app notification
    API-->>Citizen: Reference number + status
```

This diagram is conceptual: choose and document the exact transaction/event ordering during implementation. Do not assume an in-memory Spring event is durable across process failure. If reliable asynchronous delivery becomes necessary, introduce a transactional outbox and a worker/queue as a measured enhancement. Kafka is not required for the initial MVP.

### 4.4 Backend module responsibilities

Suggested logical modules:

| Module | Owns / responsible for |
|---|---|
| `identity` | Users, credentials, roles, authentication lifecycle and access checks |
| `citizen` | Citizen profile and citizen-specific preferences |
| `administration` | Departments, wards/zones, staff membership and administrative configuration |
| `catalogue` | Complaint categories, subcategories and configurable form definitions |
| `complaint` | Complaint record, reference number, description, location and citizen ownership |
| `assignment` | Department queues, officer assignment and reassignment history |
| `workflow` | Allowed status transitions, public updates, internal notes and resolution details |
| `sla` | Response/resolution clocks, pause rules and escalation policy |
| `attachment` | Attachment metadata, storage adapter and authorised download checks |
| `notification` | In-app notifications and optional email adapter |
| `feedback` | Citizen satisfaction feedback after resolution |
| `audit` | Important business/security action history |
| `reporting` | Role-filtered dashboards and read-oriented aggregates |

These are logical boundaries inside one backend, not separate deployable services.

### 4.5 Frontend application areas

- Public/authentication pages.
- Citizen portal.
- Officer workspace.
- Department-manager workspace.
- Super-admin workspace.
- Shared components and API client.

### 4.6 Architecture decisions to record

Create short Architecture Decision Records (ADRs) for decisions such as:

- Modular monolith rather than microservices.
- PostgreSQL as primary relational database.
- Flyway for schema migrations.
- Authentication/session or token approach.
- File storage strategy.
- SLA business-calendar rules.
- Audit-history strategy.
- API versioning policy.

### 4.7 Security design

Define before coding:

- Password hashing using a recognised adaptive password encoder.
- Authentication lifecycle and logout behaviour.
- Role-based permissions.
- Record-level authorisation.
- Ownership checks for citizen complaints.
- Department/assignment checks for staff.
- Validation and output encoding.
- CORS policy.
- CSRF approach appropriate to the chosen authentication mechanism.
- Rate limiting for sensitive endpoints where feasible.
- Safe file-upload validation.
- Secret and configuration management.
- Audit events for privileged actions.

Never rely only on frontend route guards or hidden buttons for security.

### 4.8 File upload design

Specify:

- Allowed file extensions and actual content types.
- Maximum file size and number of files.
- Random server-generated storage names.
- Storage outside executable/public application paths.
- Malware scanning strategy if a real deployment is ever considered.
- Download authorisation checks.
- Retention and deletion policy.
- Whether files are stored locally for development and in object storage for demo deployment.

### 4.9 API design conventions

Agree on:

- Resource naming.
- HTTP methods and status codes.
- Request/response DTOs.
- Validation error format.
- Pagination and sorting.
- Filtering.
- Authentication requirements.
- API versioning where needed.
- Correlation/request ID logging.

Example resource outline:

```text
/api/v1/auth
/api/v1/citizens/me
/api/v1/departments
/api/v1/complaint-categories
/api/v1/complaints
/api/v1/complaints/{complaintId}/history
/api/v1/complaints/{complaintId}/attachments
/api/v1/manager/queues
/api/v1/officer/assignments
/api/v1/admin/configuration
/api/v1/notifications
```

Final endpoint names must be defined in the OpenAPI contract. **v2.2:** the resource list above is superseded by the agreed names in section 6.3a.

**Deliverables:** Architecture diagrams, module map, package structure, security design, API conventions, ADRs, and file-storage decision.

**Exit criteria:** Each major feature has a clear owning module, module dependencies are understood, and the security boundary is documented.

### 4.10 Future growth and microservice extraction strategy

Do not split modules into services based only on expected future growth. Review the evidence periodically and extract a module only when there is a concrete operational or organizational reason.

**Possible reasons to extract a module:**

- It needs to scale independently because its workload is materially different (for example, high-volume notifications or report generation).
- It needs independent deployment or release cadence.
- It has a clear business boundary and stable contract with the rest of the application.
- A separate team can own and operate it end-to-end.
- Availability, security, or regulatory isolation requires a separate runtime boundary.
- Monitoring shows that keeping it in-process is creating a real bottleneck or reliability problem.

**Do not extract yet when:**

- The application is still an MVP or has low/unknown traffic.
- There is one developer or a very small team.
- The module's boundaries and data ownership are still changing.
- The only reason is to use more technologies or make the architecture look advanced.

#### 4.10.1 Evolution path

```mermaid
flowchart TD
    A[Stage 1: Modular monolith
One Spring Boot app + one PostgreSQL database] --> B{Measured need for independent
scale, deployment, ownership or isolation?}
    B -->|No| C[Keep modular monolith
Improve indexes, caching, queries and capacity]
    C --> B
    B -->|Yes| D[Select one well-bounded module]
    D --> E[Define API/event contract and data ownership]
    E --> F[Extract incrementally using an adapter / strangler approach]
    F --> G[Deploy and observe the new service independently]
    G --> H[Remove old in-process implementation after validation]
    H --> B
```

#### 4.10.2 Candidate extraction order (not a commitment)

| Candidate | Why it might be extracted | Keep it in the monolith until |
|---|---|---|
| Notifications | Independent delivery volume, retries, provider integrations | In-app notifications and low-volume email remain easy to operate in-process |
| Reporting | Expensive read queries or separate analytics workload | Reports are small and can use indexed/read-optimised queries |
| Attachments | Storage, scanning, or bandwidth requirements differ | A storage adapter handles local/object storage adequately |
| Identity | Shared identity platform or strict security boundary needed by multiple applications | This portal is the only application using the identity module |
| Complaint/workflow | Large domain/team boundary and independent release requirements | Complaint lifecycle and assignment remain tightly coordinated business operations |

Do not promise that every module will become a microservice. Some modules may remain together permanently.

#### 4.10.3 Safe extraction principles

1. Keep module contracts independent of Spring/JPA implementation details where practical.
2. Define an explicit API or event contract before moving code.
3. Give the extracted service ownership of its data; avoid two services writing the same tables.
4. Introduce network timeouts, retries with limits, idempotency, tracing, and failure handling before relying on remote calls.
5. Use an outbox or another durable messaging approach when events must not be lost.
6. Migrate incrementally; avoid a full rewrite. A strangler-style approach can route selected capabilities to the new service while the rest stays in the monolith.
7. Add deployment automation, health checks, logs, metrics, alerts, and rollback procedures before production use.
8. Reassess the architecture with real usage and operational evidence after each extraction.

### 4.11 Architecture Decision Record (ADR-001)

**Title:** Start with a modular monolith

- **Status:** Accepted for the initial project implementation.
- **Context:** The project is being developed as a portfolio MVP by a small team (initially one developer). The domain has distinct capabilities, but traffic, team size, and independent deployment needs are not yet established.
- **Decision:** Build one Spring Boot application with explicit business modules, one PostgreSQL database, and a React + TypeScript frontend. Keep module interfaces and data ownership clear.
- **Alternatives considered:** A tightly coupled layered monolith; microservices from day one.
- **Why this decision:** It reduces infrastructure and distributed-systems overhead while retaining boundaries that make future selective extraction possible.
- **Consequences:** One deployment and simpler local testing initially. Modules must follow dependency/data ownership rules. Independent scaling/deployment is not available per module until a justified extraction occurs.
- **Revisit when:** Measured workload, team ownership, availability, security isolation, or release requirements show that a particular module should run independently.

---

## Phase 5 — Database design

### 5.1 Objective

Design a relational schema that supports the complaint lifecycle and future category/department configuration.

### 5.2 Design sequence

1. Identify entities from approved requirements.
2. Define each entity's responsibility.
3. Define primary and foreign keys.
4. Define cardinality and relationships.
5. Define unique constraints and indexes.
6. Define created/updated timestamps and audit fields.
7. Define deletion and retention behaviour.
8. Review access patterns and reporting queries.
9. Draw the ER diagram.
10. Review the model before generating migrations.

### 5.3 Candidate entities

| Domain | Candidate tables |
|---|---|
| Identity | users, roles, user_roles, citizen_profiles |
| Organisation | departments, department_memberships, service_areas |
| Catalogue | complaint_categories, complaint_subcategories, routing_rules, form_field_definitions |
| Complaint | complaints, complaint_attachments |
| Assignment | complaint_assignments |
| Workflow | complaint_status_history, complaint_internal_notes, complaint_public_updates |
| SLA | sla_policies, complaint_sla_instances, sla_events |
| Communication | notifications, notification_preferences |
| Feedback | complaint_feedback |
| Audit | audit_logs |

This is a candidate list, not a final schema. Avoid creating duplicate history or assignment tables without defining their distinct purpose.

### 5.3a Entity additions and corrections (v2.2)

Add these to the candidate entities above before writing the first migration:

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

### 5.4 Important data rules

- Use a stable internal primary key (for example UUID or generated numeric ID) and a separate human-readable complaint reference number.
- Complaint reference numbers must be unique.
- Store timestamps consistently (prefer UTC in the database).
- Store the citizen's ownership relationship explicitly.
- Keep internal notes separate from citizen-visible updates.
- Preserve status history instead of overwriting the only status value.
- Preserve assignment history when an officer changes.
- Store attachment metadata in the database; store file bytes in the selected storage system.
- Use foreign keys and database constraints for data integrity.
- Use indexes for common filters such as status, department, assigned officer, created date, and complaint reference.
- Do not store Aadhaar or other unnecessary sensitive identifiers.

### 5.5 Database naming and migration policy

Use consistent snake_case table and column names. Use Flyway migrations, for example:

```text
backend/src/main/resources/db/migration/
├── V1__create_identity_tables.sql
├── V2__create_department_tables.sql
├── V3__create_complaint_catalogue.sql
└── V4__create_complaint_tables.sql
```

Never edit an already-applied migration in a shared environment. Add a new migration for a schema change.

### 5.6 Seed data

Create synthetic seed data for:

- A few demonstration departments.
- Complaint categories and subcategories.
- Demonstration users for each role.
- A small set of fake complaints.

Do not use real people's personal information.

### 5.7 Database verification

- Apply migrations to an empty local database.
- Rebuild the database from migrations.
- Verify constraints and relationships.
- Test unique complaint reference enforcement.
- Test indexes with expected query patterns.
- Verify sample data is synthetic.

**Deliverables:** ER diagram, data dictionary, migration plan, seed-data script.

**Exit criteria:** A clean database can be created from version-controlled migrations and supports the approved MVP workflows.

---

## Phase 6 — API contract design

### 6.1 Objective

Define the frontend/backend contract before both sides are implemented.

### 6.2 API design tasks

For each endpoint, define:

- Purpose.
- HTTP method and path.
- Required role.
- Path/query parameters.
- Request body.
- Response body.
- Validation rules.
- Success status.
- Error responses.
- Pagination/filtering behaviour.
- Authorisation rules.

### 6.3 Example API groups

| API group | Example operations |
|---|---|
| Authentication | Register, login, logout, current user |
| Citizen profile | View/update own profile |
| Catalogue | List categories and subcategories |
| Complaint | Create, list own, view own details |
| Attachments | Upload and download authorised files |
| Manager | View department queue, assign/reassign |
| Officer | View assigned work, update progress |
| Workflow | Request clarification, resolve, reject, reopen |
| Administration | Manage departments, categories, policies |
| Notifications | List and mark notifications read |
| Feedback | Submit feedback after resolution |
| Reporting | Role-scoped summary counts |

### 6.3a Agreed endpoint names (v2.2)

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

### 6.4 Standard response and error model

Use a consistent response shape. For validation failures, return field-specific messages. Do not return stack traces, SQL details, secrets, or internal implementation information.

### 6.5 API documentation

- Maintain OpenAPI definitions or annotations.
- Add example requests and responses.
- Document authentication requirements.
- Document role access.
- Keep the contract updated with each API change.

### 6.6 API verification

Use Bruno or Postman collections to verify:

- Successful request.
- Missing required fields.
- Invalid field formats.
- Unauthenticated access.
- Insufficient role.
- Access to another citizen's complaint.
- Access to an unassigned staff complaint.
- Not-found resources.
- Invalid status transitions.

**Deliverable:** OpenAPI specification and API test collection.

**Exit criteria:** The first MVP endpoints have agreed contracts that frontend and backend can implement independently.

---

# Part B — Application implementation

## Phase 7 — Backend foundation

### 7.1 Objective

Create a maintainable Spring Boot application with database connectivity, migrations, validation, error handling, and test support.

### 7.2 Generate the application

Use Spring Initializr or the IDE project wizard. Select a compatible Spring Boot version and JDK 21.

Typical dependencies:

- Spring Web.
- Spring Data JPA.
- Spring Security.
- Bean Validation.
- PostgreSQL Driver.
- Flyway.
- Actuator.
- Springdoc OpenAPI (if compatible with the selected Spring Boot version).
- Spring Boot Test.

Add only dependencies needed for the first foundation; avoid unnecessary libraries.

### 7.3 Suggested backend structure

```text
backend/
├── src/main/java/.../
│   ├── config/
│   ├── common/
│   │   ├── exception/
│   │   ├── response/
│   │   └── validation/
│   ├── identity/
│   ├── administration/
│   ├── catalogue/
│   ├── complaint/
│   ├── assignment/
│   ├── workflow/
│   ├── sla/
│   ├── notification/
│   ├── feedback/
│   ├── audit/
│   └── reporting/
├── src/main/resources/
│   ├── application.yml
│   └── db/migration/
├── src/test/
├── pom.xml
└── mvnw.cmd
```

Package by feature/domain rather than placing every controller, service, and repository for the entire system in one large global package.

### 7.4 Configure environments

Use separate configuration profiles where appropriate:

- `local`: local development.
- `test`: automated tests.
- `prod`: hosted deployment.

Use environment variables for credentials. Commit only `.env.example` or documented placeholder configuration.

### 7.5 Build foundational components

- Health endpoint.
- PostgreSQL connection.
- Flyway migration.
- Global exception handler.
- Request validation.
- Standard API error response.
- Logging and request correlation ID.
- OpenAPI/Swagger.
- Baseline security configuration.
- Test configuration.

### 7.6 Backend test baseline

Test:

- Application context starts.
- Database connection works.
- Migrations run.
- Health endpoint responds.
- Invalid request returns expected validation response.
- Unexpected exception does not expose stack trace.

### 7.7 Commands

Use the Maven Wrapper from the backend directory:

```powershell
.\mvnw.cmd test
.\mvnw.cmd package
```

### 7.8 Phase verification

**Deliverable:** Running Spring Boot foundation.

**Exit criteria:** Backend starts locally, connects to PostgreSQL, applies migrations, exposes documented health endpoint, and passes baseline tests.

---

## Phase 8 — Frontend foundation

### 8.1 Objective

Create a structured React + TypeScript application with routing, shared UI, API integration conventions, and test support.

### 8.2 Create the application

Use the current Vite React TypeScript template:

```bash
npm create vite@latest frontend -- --template react-ts
cd frontend
npm install
npm run dev
```

Review the generated package versions and update dependencies deliberately.

### 8.3 Suggested frontend structure

```text
frontend/src/
├── app/
│   ├── router/
│   ├── providers/
│   └── layouts/
├── features/
│   ├── auth/
│   ├── citizen/
│   ├── complaints/
│   ├── officer/
│   ├── manager/
│   ├── administration/
│   └── notifications/
├── components/
│   ├── common/
│   └── forms/
├── services/
│   ├── api-client.ts
│   └── endpoints/
├── hooks/
├── types/
├── utils/
└── tests/
```

### 8.4 Build the base UI

- Application shell and navigation.
- Responsive page layout.
- Form controls and validation display.
- Data table/list conventions.
- Loading indicators.
- Empty states.
- Error and success messages.
- Confirmation dialogs for consequential actions.
- Accessible labels and keyboard navigation.

### 8.5 API integration foundation

- Configure API base URL through environment variables.
- Create a shared API client.
- Define TypeScript request/response types.
- Handle loading and errors consistently.
- Avoid duplicating raw fetch logic throughout components.
- Do not put secrets in frontend environment variables; browser-delivered variables are public.

### 8.6 Frontend tests

- Verify app renders.
- Verify navigation.
- Verify form validation.
- Verify loading and error states.
- Verify protected routes after authentication is implemented.

### 8.7 Phase verification

**Deliverable:** Running React application foundation.

**Exit criteria:** Frontend starts locally, routes render, shared UI patterns exist, and a test API call can reach the backend.

---

## Phase 9 — Authentication and authorisation

### 9.1 Objective

Secure user identity and ensure each role can access only permitted functions and records.

### 9.2 Design decisions

**Decision (FD-17):** a 15-minute access JWT kept in memory only, plus a 7-day rotating refresh token in an `HttpOnly; Secure; SameSite` cookie, stored hashed server-side so it can be revoked. Nothing sensitive goes in localStorage or sessionStorage. `/auth/refresh` and `/auth/logout` require a CSRF header and origin check. The simplest deployment that keeps cookies same-origin is one deployable that serves the built SPA (FD-32); in local development use the Vite dev-server proxy so the browser still sees one origin.

Other decisions to implement: email is the login identifier (FD-14); passwords are at least 10 characters, checked against a small common-password list, stored with BCrypt (cost 10 or higher) or Argon2id; 5 failed logins per account and IP within 15 minutes cause a 15-minute lock; login errors are generic; disabling an account or changing its role revokes refresh tokens.

### 9.3 Backend tasks

- Create user registration rules.
- Hash passwords with a recognised adaptive password encoder.
- Implement login and logout.
- Implement account status and lockout/rate-limiting policy as appropriate.
- Implement current-user endpoint.
- Implement role checks.
- Implement record-level ownership and department/assignment checks.
- Protect administration endpoints.
- Ensure disabled users cannot authenticate.
- Avoid exposing password hashes or sensitive account fields.

### 9.4 Frontend tasks

- Registration and login forms.
- Logout action.
- Current-user loading.
- Role-aware navigation.
- Protected routes for usability.
- Expired-session handling.
- Friendly authentication and permission errors.

Frontend protection is not a substitute for backend authorisation.

### 9.5 Authorisation matrix

Create a detailed matrix for every action. Example:

| Action | Citizen | Officer | Manager | Super Admin |
|---|---:|---:|---:|---:|
| Submit complaint | Own | No | No | No |
| View own complaint | Yes | No | No | By approved admin policy |
| Work assigned complaint | No | Yes | As manager policy | By approved admin policy |
| Assign officer | No | No | Department scope | System configuration |
| Manage catalogue | No | No | No | Yes |

The final matrix must align with the SRS and privacy policy. **v2.2:** use SRS section 3.5 and Blueprint section 2.2 (final), which implement FD-24 to FD-26.

### 9.6 Security tests

- Anonymous user cannot access protected APIs.
- Citizen A cannot read Citizen B's complaint.
- Officer cannot access an unrelated officer's assignment if restricted.
- Manager cannot manage another department unless explicitly authorised.
- Citizen cannot invoke staff-only status transitions.
- Disabled account cannot sign in.
- Logout/session expiry behaves as designed.

**Deliverable:** Authentication and role/record-level authorisation.

**Exit criteria:** All role and ownership tests pass on the backend.

---

## Phase 10 — Administration and master-data management

### 10.1 Objective

Allow authorised administrators to configure departments, categories, subcategories, routing, form requirements, and SLA policies without code changes.

### 10.2 Backend tasks

Implement management for:

- Departments.
- Service areas, wards, or zones if included in the approved model.
- Staff accounts and department memberships.
- Complaint categories.
- Complaint subcategories.
- Category-to-department mappings.
- Dynamic field definitions.
- Attachment rules.
- Priority rules.
- SLA policies.
- Active/inactive status.

### 10.3 Configuration rules

- Do not hardcode the category catalogue in frontend source code.
- Return active catalogue values through APIs.
- Prevent deletion of a category already referenced by complaints; use inactive status or a safe archival policy.
- Validate that each active subcategory has a valid routing target or a configured triage fallback.
- Version or snapshot important policy values where historical complaints must retain the original rule.
- Audit all configuration changes.

### 10.4 Frontend tasks

- Department list and detail.
- Category/subcategory management screens.
- Routing configuration screen.
- Form-field configuration screen.
- SLA policy screen.
- Staff membership screen.
- Validation and confirmation flows.

### 10.5 Tests

- Only authorised administrators can change master data.
- Inactive categories are not offered for new complaints.
- Existing complaints remain readable after a category is deactivated.
- Invalid routing configuration is rejected.
- Configuration changes create audit records.

**Deliverable:** Admin master-data module.

**Exit criteria:** An administrator can create and maintain the initial complaint catalogue and routing configuration without a code change.

---

## Phase 11 — Citizen complaint submission

### 11.1 Objective

Allow an authenticated citizen to submit a complete complaint and receive a traceable reference number.

### 11.2 User journey

1. Citizen signs in.
2. Opens Submit Complaint.
3. Selects category.
4. Selects subcategory.
5. Sees applicable dynamic fields.
6. Enters title and description.
7. Enters location details.
8. Adds permitted attachments if required.
9. Reviews and submits.
10. Receives reference number and confirmation.
11. Can view the complaint in My Complaints.

### 11.3 Backend tasks

- Load active catalogue values.
- Validate category/subcategory relationship.
- Validate required dynamic fields.
- Validate description/title length.
- Validate location fields.
- Validate attachment metadata and content.
- Generate a unique reference number.
- Persist complaint and initial status.
- Create initial status-history record.
- Resolve initial department/triage queue.
- Create notification.
- Ensure duplicate submission handling is considered.

Use a database uniqueness constraint for the reference number. Do not rely only on frontend generation.

### 11.3a Finalised submission rules (v2.2)

- `POST /complaints` requires an `Idempotency-Key` header; a retry with the same key returns the original complaint (FR-04.13).
- Reference number format `CSP-YYYY-XXXXXXXX` with 8 random characters from an unambiguous 31-character alphabet (digits 2-9, letters A-Z except I, L, O), unique constraint, retry on collision (FD-18). It never grants access by itself.
- The complaint is accepted first; attachments are uploaded in a second step and an upload failure never rolls back the complaint (FD-29, BR-26).
- The form shows emergency guidance and public-asset confirmation (FR-04.12). Intake risk questions (safety risk, multiple locations, essential facility out of service) appear only for subcategories that mark them relevant; answers feed the priority policy, never a citizen-set priority.
- Location: ward chosen from the seeded `areas` list plus free-text street or landmark; coordinates are optional and need explicit consent (FD-02).
- Submission writes the SUBMITTED history row and, in the same transaction, the system transition T01 to UNDER_REVIEW once routing resolves (see 12.2).

### 11.4 Frontend tasks

- Multi-section complaint form.
- Dynamic category/subcategory selection.
- Dynamic required fields.
- Client-side validation for usability.
- Attachment selection and progress feedback.
- Review/submit state.
- Success screen with reference number.
- My Complaints list and detail page.

### 11.5 Tests

- Valid complaint creates one record and one reference number.
- Invalid category/subcategory combination is rejected.
- Missing required field is rejected.
- Unsupported/oversized attachment is rejected.
- Citizen cannot submit on behalf of another account.
- Failed transaction does not leave partial complaint data.
- Repeated request behaviour is safe and documented.

**Deliverable:** Working citizen complaint submission journey.

**Exit criteria:** A citizen can submit, receive a reference number, and view only their own complaint.

---

## Phase 12 — Department routing, assignment, priority, and SLA

### 12.1 Objective

Route new complaints to the correct operational queue and manage responsibility and time targets.

### 12.2 Routing logic

Proposed sequence:

1. Read the selected active subcategory.
2. Find its active routing configuration.
3. Resolve the responsible department/service area.
4. If configuration is missing or ambiguous, route to central triage.
5. Create an assignment/queue event.
6. Record the routing reason and rule version.
7. Notify the relevant manager or queue.

Do not silently discard complaints when a routing rule is missing.

### 12.3 Manager assignment

- Manager views department queue.
- Manager checks category, location, and description.
- Manager assigns an eligible officer.
- System records who assigned it, when, and why.
- Manager can reassign with a reason.
- Workload visibility can support assignment but should not automatically assign work until the rule is approved.

### 12.4 Priority rules

Use configured factors such as:

- Immediate safety risk.
- Service outage or number of affected people.
- Severity of infrastructure issue.
- Category-specific impact.
- Repeated complaint or escalation context, if approved.

The system calculates priority. Staff override should require permission and a reason, with an audit record.

### 12.5 SLA calculation

Define separately:

- First-response target.
- Resolution target.
- Working days and hours.
- Holidays.
- Start event.
- Pause event and allowed reason.
- Resume event.
- Escalation thresholds.
- What happens when reassigned.
- Whether priority change recalculates targets.
- What happens when an SLA policy is updated.

Store enough information to explain why a complaint is on time or overdue.

### 12.6 Example SLA lifecycle

```text
Complaint accepted
      |
      v
SLA clock starts
      |
      v
Officer responds
      |
      v
First-response target satisfied
      |
      v
Investigation continues
      |
      +----> Waiting for citizen (pause only if policy permits)
      |                  |
      |                  v
      |             Citizen responds
      |                  |
      +------------------+
      |
      v
Resolved
      |
      v
Resolution target checked
```

### 12.6a Finalised priority, SLA and triage rules (v2.2)

Routing falls back to the seeded Central Triage department (FD-27); status stays UNDER_REVIEW. A manager designated for triage, or Super Admin, reroutes with a mandatory reason.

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

### 12.7 Tests

- Correct subcategory routes to configured department.
- Missing mapping routes to triage.
- Inactive department cannot receive new work.
- Assignment history is preserved.
- Unauthorised user cannot assign work.
- Priority calculation follows configured rules.
- SLA uses configured working calendar.
- Pause/resume and escalation are reproducible.
- Reassignment does not erase prior responsibility history.
- Business-calendar arithmetic skips weekends and holidays and respects 09:30 to 17:30.
- Priority change recalculates due dates from the original start time and audits both values.
- Warning at 80%, level 1 at breach and level 2 at 150% fire once each; a restarted job does not duplicate them.
- Reopening starts a linked SLA cycle and only one cycle is open at a time.
- Editing an SLA policy does not change existing complaints (policy snapshot).

**Deliverable:** Routing, assignment, priority, and SLA module.

**Exit criteria:** Every submitted complaint has a valid queue/owner path and explainable SLA state.

---

## Phase 13 — Internal officer workflow

### 13.1 Objective

Enable officers and managers to review, investigate, communicate, resolve, reject, and reopen complaints under controlled rules.

### 13.2 Officer worklist

Display only records permitted by the access model, with filters such as:

- Assigned to me.
- Status.
- Priority.
- Due date.
- Category.
- Submitted date.
- Complaint reference.

### 13.3 Complaint processing actions

- Open complaint details.
- Review citizen description and attachments.
- Add internal note.
- Send citizen-visible update.
- Request additional information.
- Mark investigation in progress.
- Record work performed.
- Add resolution details and evidence.
- Manager review of resolutions is not in the MVP (FD-30); a manager can reopen with a reason instead.
- Resolve or reject with reason.

### 13.4 Separate internal and public communication

Internal notes must never appear in the citizen-facing API response. Use separate data models, API response types, and authorisation rules. Do not simply hide internal notes in the frontend.

### 13.5 Workflow transition enforcement

Implement a central workflow service that checks:

- Current status.
- Requested next status.
- User role.
- Assignment/department scope.
- Required reason or resolution details.
- Reopening eligibility.
- Whether the action affects SLA.

Reject invalid transitions with a clear error response.

### 13.5a Final transition matrix (v2.2)

Authoritative copy: SRS FR-09. The workflow service implements exactly these transitions.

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

### 13.6 Resolution and closure

**Decision (FD-19, FD-20):** resolution does not close a complaint by itself. The citizen confirms closure (P0), or a scheduled auto-close runs after a configurable no-response period (P1; default 7 days, reminder on day 5, can be switched off), or a manager or Super Admin closes with a reason. The closure policy is shown to the citizen on the resolved screen. A citizen may reopen from RESOLVED or CLOSED within 14 days of `resolved_at`, with a reason, at most twice; a manager or Super Admin may reopen at any time with a reason.

### 13.7 Rejection and reopening

- Rejection requires an authorised role and reason.
- Rejection reason must be visible to the citizen where appropriate.
- Reopening requires an allowed reason and policy window.
- Reopened complaint should preserve prior resolution and history.
- Reassignment/escalation should preserve previous assignment records.

### 13.8 Tests

- Officer can update only permitted assignments.
- Internal notes are not exposed to citizens.
- Public updates are visible to the citizen.
- Invalid transitions are rejected.
- Resolve requires resolution details.
- Reject requires reason.
- Reopen follows policy.
- Every action creates an audit/history event.
- Every transition T01 to T14 has a positive test and a wrong-role or wrong-state negative test.
- Clarification resume (T08) returns to the status held before waiting, including UNDER_REVIEW when unassigned.
- Citizen reopening is refused after 14 days and after the second reopening.

**Deliverable:** Complete staff complaint-processing workflow.

**Exit criteria:** Complaint processing is controlled by role, assignment, valid transitions, and auditable history.

---

## Phase 14 — Citizen tracking, notifications, and feedback

### 14.1 Objective

Keep citizens informed without exposing internal staff information.

### 14.2 Citizen tracking

The complaint detail page should show:

- Reference number.
- Category and subcategory.
- Submission date.
- Current status.
- Public progress timeline.
- Citizen-visible updates.
- Clarification requests.
- Resolution summary when resolved.
- Feedback option when eligible.

### 14.3 Notifications

Start with in-app notifications. Email can be added through an adapter if a suitable provider and free-tier limits are verified.

Notification events may include:

- Complaint submitted.
- Complaint assigned or accepted for processing.
- Status changed.
- Clarification requested.
- Citizen response received.
- Complaint resolved.
- Complaint rejected.
- Complaint reopened.
- Important SLA escalation to staff.

Avoid sending internal notes or unnecessary personal data in notification content.

### 14.4 Notification design

- Store notification event and recipient.
- Track read/unread status.
- Avoid duplicate notifications for retried events.
- Keep notification creation reliable with the business transaction (consider an outbox pattern if asynchronous delivery is introduced).
- Do not make an external email provider a hard dependency for complaint submission.

### 14.4a Notification event catalogue (v2.2)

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

### 14.5 Feedback

Allow feedback only after the complaint reaches the approved eligible state. Define rating scale, optional comments, duplicate-submission policy, and visibility.

### 14.6 Tests

- Citizen sees only their own complaint timeline.
- Citizen cannot see internal notes.
- Notification recipient is correct.
- Duplicate event does not create duplicate notification.
- Feedback is allowed only in eligible states.
- Notification provider failure does not lose the complaint record.

**Deliverable:** Citizen tracking, in-app notifications, and feedback.

**Exit criteria:** Citizens can follow progress and receive relevant updates while internal information remains private.

---

## Phase 15 — Dashboards and reporting

### 15.1 Objective

Provide useful operational summaries to citizens, officers, managers, and administrators according to their permissions.

### 15.2 Dashboard views

**Citizen**
- Total complaints submitted.
- Open complaints.
- Resolved complaints.
- Recently updated complaints.

**Officer**
- Assigned workload.
- Due soon.
- Overdue.
- In-progress and waiting-for-citizen items.

**Department manager**
- Department queue size.
- Unassigned complaints.
- Workload by officer.
- SLA compliance and overdue cases.
- Category/status breakdown.

**Super admin**
- Overall complaint volume.
- Volume by department/category/status.
- SLA trends.
- Configuration health (for example, unmapped categories).
- Audit and system health summaries where appropriate.

### 15.3 Reporting rules

- Enforce role and department scope in backend queries.
- Use pagination for detailed lists.
- Avoid loading all complaint records into the browser.
- Use aggregate queries for dashboard counts.
- Define date range and timezone behaviour.
- Do not expose citizen contact details in aggregate reports unless needed and authorised.

### 15.4 Tests

- Citizen dashboard contains only own records.
- Officer dashboard contains only permitted work.
- Manager dashboard is department-scoped.
- Admin metrics are correctly aggregated.
- Counts match test fixtures and known query results.
- Large result sets are paginated.

**Deliverable:** Role-specific dashboards and basic reports.

**Exit criteria:** Dashboards show correct, permission-filtered information and remain responsive with representative synthetic data.

---

# Part C — Quality, release, and operations

## Phase 16 — Testing, security hardening, and release candidate

### 16.1 Objective

Verify the complete application and address defects before deployment.

### 16.2 Testing layers

| Test type | Main purpose | Tools |
|---|---|---|
| Unit tests | Test business logic in isolation | JUnit, Mockito, Vitest |
| Repository tests | Verify database queries and mappings | Spring Boot Test |
| Integration tests | Verify modules working together | Spring Boot Test |
| API tests | Verify contract, validation, and permissions | Bruno/Postman |
| Component tests | Verify UI behaviour | React Testing Library |
| End-to-end tests | Verify complete user journeys | Playwright (optional) |
| Security tests | Verify access boundaries and input handling | Automated tests + manual checks |
| Regression tests | Ensure old behaviour still works | Test suite |

### 16.3 Critical end-to-end journeys

1. Citizen registers/signs in.
2. Citizen submits a complaint.
3. System generates reference number and routes it.
4. Manager assigns an officer.
5. Officer reviews and updates the complaint.
6. Officer requests citizen clarification.
7. Citizen responds.
8. Officer resolves the complaint.
9. Citizen sees the resolution and submits feedback.
10. Manager dashboard reflects the correct final state.

Also test negative journeys:

- Citizen attempts to access another citizen's complaint.
- Officer attempts to update an unassigned complaint.
- Citizen attempts a staff-only operation.
- Invalid status transition is requested.
- Attachment is oversized or disallowed.
- Category has no routing rule.
- Notification provider is unavailable.
- Duplicate request is submitted.

### 16.4 Security checklist

- [ ] Passwords are hashed, never stored in plain text.
- [ ] Authentication and logout work correctly.
- [ ] Role checks are enforced on backend endpoints.
- [ ] Record ownership and department/assignment access are enforced.
- [ ] Internal notes are not exposed in public responses.
- [ ] Input validation is server-side.
- [ ] File type and size are checked.
- [ ] Download access is authorised.
- [ ] Secrets are not committed or logged.
- [ ] CORS is restricted to expected origins.
- [ ] Error responses do not expose stack traces.
- [ ] Audit events exist for privileged actions.
- [ ] Synthetic data is used in demos.

### 16.5 Release candidate

- Run all backend tests.
- Run all frontend tests.
- Run production builds.
- Apply migrations to a clean database.
- Execute critical end-to-end journeys.
- Review dependency vulnerabilities and update as appropriate.
- Record known defects and limitations.
- Tag a release candidate in Git.

**Deliverable:** Test report, resolved critical defects, release candidate.

**Exit criteria:** Critical user journeys pass and there are no unresolved critical/high-severity issues known to the project.

---

## Phase 17 — Deployment to a free-tier demonstration environment

### 17.1 Objective

Publish a demonstration version using services whose current free plans meet the project's modest portfolio needs.

### 17.2 Candidate deployment arrangement

| Component | Candidate | Cautions |
|---|---|---|
| Frontend | Render Static Site or GitHub Pages | Confirm SPA routing and build settings |
| Backend | Render Free Web Service or another suitable host | Free services may sleep or have quotas |
| PostgreSQL | Neon Free | Compute, storage, and usage limits apply |
| Source control | GitHub Free | Actions minutes and storage limits apply |

Provider pricing and terms change. Verify current limits, inactivity behaviour, database expiry/retention, outbound networking, and region availability immediately before deployment. Do not promise that the deployment will remain free indefinitely.

### 17.2a Deployment shape (v2.2, FD-32)

Because authentication uses a refresh-token cookie (FD-17), the preferred demo deployment is a single deployable: build the React app and let the Spring Boot application serve it, so the browser sees one origin and no CORS configuration is needed. A separate static host plus API host only works if both share a parent domain (same-site); on separate provider subdomains the cookie will not be sent. Docker is optional and not an MVP gate. The candidate-provider table above remains a list of candidates; verify current limits before choosing.

### 17.3 Deployment preparation

- Create separate demo environment configuration.
- Provision hosted PostgreSQL.
- Configure database connection using secrets.
- Configure backend CORS for the frontend domain.
- Configure frontend API base URL.
- Configure HTTPS.
- Configure allowed hosts and trusted origins.
- Apply Flyway migrations.
- Create synthetic demo accounts.
- Add health checks.
- Configure logs.
- Verify file storage persistence and access.
- Ensure no production secrets are in GitHub.

### 17.4 CI/CD

Start with a simple GitHub Actions workflow:

On pull request:
- Build backend.
- Run backend tests.
- Install frontend dependencies.
- Run frontend lint/tests.
- Build frontend.

On merge to `main`:
- Optionally deploy after tests pass.
- Keep deployment secrets in GitHub Actions secrets.
- Do not expose secrets in logs.

### 17.5 Post-deployment verification

- Open frontend URL.
- Sign in using synthetic demo accounts.
- Submit a synthetic complaint.
- Confirm it appears in the correct queue.
- Assign it to a demo officer.
- Update its status.
- Confirm citizen tracking updates.
- Confirm role boundaries.
- Verify logs and health endpoint.
- Check behaviour after backend sleep/restart.

### 17.6 Demo limitations

Free-tier hosting is for portfolio demonstration only. Do not use it for real citizen records, official government operations, sensitive documents, or guaranteed service delivery. Document sleep, quota, storage, and retention limitations in the README.

**Deliverable:** Public portfolio demo and deployment guide.

**Exit criteria:** The demo works using synthetic accounts and the known free-tier limitations are documented.

---

## Phase 18 — Documentation and portfolio readiness

### 18.1 Objective

Make the repository understandable to recruiters, reviewers, and other developers.

### 18.2 README sections

The root README should include:

1. Project title and short description.
2. Independent portfolio-project disclaimer.
3. Problem statement and goals.
4. Features by user role.
5. Technology stack.
6. Architecture diagram.
7. Screenshots.
8. Repository structure.
9. Prerequisites.
10. Local setup instructions.
11. Environment-variable reference.
12. Database migration instructions.
13. How to run backend.
14. How to run frontend.
15. How to run tests.
16. API documentation.
17. Demo URL, if deployed.
18. Synthetic demo accounts, if safe to publish.
19. Known limitations.
20. Future improvements.
21. License and attribution where applicable.

### 18.3 Supporting documents

Keep these under `docs/`:

- Approved SRS.
- Detailed development plan.
- Architecture diagram.
- ER diagram.
- Data dictionary.
- OpenAPI specification.
- Role/permission matrix.
- Status transition diagram.
- SLA rules.
- Test plan and test report.
- Deployment guide.
- Architecture Decision Records.

### 18.4 Screenshots

Capture screens using synthetic data:

- Login.
- Citizen dashboard.
- Complaint submission.
- Complaint tracking timeline.
- Officer worklist.
- Manager queue.
- Admin catalogue configuration.
- Dashboard/reporting.

Do not show real email addresses, credentials, personal information, or secrets.

### 18.5 Portfolio explanation

Be ready to explain:

- Why a modular monolith was chosen.
- How role and record-level authorisation work.
- How category-based routing works.
- How status transitions are enforced.
- How SLA clocks are calculated and audited.
- How internal notes are kept private.
- How database migrations are managed.
- How tests protect critical workflows.
- How the application is deployed and what free-tier limitations exist.

**Deliverable:** Complete portfolio repository and project walkthrough.

**Exit criteria:** A new developer can understand the architecture, run the application, execute tests, and follow the main complaint workflow using the documentation.

---

# Part D — Delivery management

## 19. Recommended MVP feature order

Implement one complete vertical slice at a time.

| Order | Feature slice | Includes |
|---:|---|---|
| 1 | Project skeleton | Repository, backend/frontend bootstrap, health check |
| 2 | Database foundation | PostgreSQL, Flyway, initial entities, `audit_events` and the audit service (audit is built from here on), seed data for departments, catalogue, areas, SLA calendar and demo users |
| 3 | Authentication | Login, registration, roles, access checks |
| 4 | Admin catalogue | Departments, categories, subcategories |
| 5 | Complaint submission | Dynamic form, validation, reference number |
| 6 | Routing and queue | Category routing, Central Triage fallback, initial priority and SLA due-date calculation |
| 7 | Assignment | Manager assignment and reassignment |
| 8 | Officer workflow | Notes, public updates, status transitions |
| 9 | Citizen tracking | Public timeline and complaint detail |
| 10 | Attachments | Secure upload and authorised download |
| 11 | Notifications | In-app notifications |
| 12 | SLA monitoring | Scheduled job: 80% warning, breach and 150% escalation, pause/resume, reopening cycles |
| 13 | Dashboards | Citizen, officer, manager, admin summaries |
| 14 | Feedback | Citizen feedback after resolution (one per resolution cycle) |
| 15 | Release | Regression, security review, deployment |

## 20. Definition of done for every feature

A feature is complete only when:

- [ ] Requirement and acceptance criteria are understood.
- [ ] Database change is versioned if needed.
- [ ] Backend logic and validation are implemented.
- [ ] Authorisation is enforced on the backend.
- [ ] Unit/integration tests are added.
- [ ] API contract is updated.
- [ ] Frontend is integrated.
- [ ] Loading, empty, success, and error states are handled.
- [ ] Relevant end-to-end path is tested.
- [ ] Documentation is updated.
- [ ] Changes are committed to a feature branch.
- [ ] Pull request is reviewed and merged.

## 21. Risk register

| Risk | Impact | Mitigation |
|---|---|---|
| Scope becomes too broad | Delays and unfinished modules | Keep MVP municipal/local; add other services later |
| 8 GB RAM limits local tooling | Slow builds and poor responsiveness | Run PostgreSQL natively; avoid many containers |
| Free hosting changes or sleeps | Demo availability is inconsistent | Document limits; keep local run instructions |
| Incorrect role checks | Unauthorised data access | Backend ownership/department tests |
| Hardcoded categories | Expensive future changes | Admin-managed catalogue and routing |
| Unclear SLA rules | Incorrect overdue calculations | Approve calendar, pause, and escalation rules first |
| Internal notes leak | Privacy breach | Separate models, APIs, and tests |
| File upload vulnerabilities | Unsafe content or data exposure | Validate content, size, storage, and download access |
| Untracked schema changes | Broken environments | Flyway migrations only |
| Secrets committed | Account compromise | `.gitignore`, environment variables, secret scanning |

## 22. Decision register (v2.2)

Business and product decisions are in SRS v0.3 section 19 (FD-01 to FD-36), which is authoritative. Technical decisions tracked here:

| Decision | Current value | State |
|---|---|---|
| First-release scope | Municipal/local public-service complaints | Selected |
| Architecture | Modular monolith; one Spring Boot deployment and one PostgreSQL database | Selected (ADR-001) |
| Backend | Java 21 + Spring Boot + Maven Wrapper | Proposed |
| Frontend | React + TypeScript + Vite | Proposed |
| Database | PostgreSQL | Proposed |
| Schema migrations | Flyway, plural snake_case tables, UUID keys, TIMESTAMPTZ in UTC | Proposed (FD-34) |
| Repository | GitHub monorepo | Proposed |
| Branching | `main` + short-lived feature branches | Proposed |
| Local database | Native PostgreSQL initially | Proposed |
| Authentication | Memory access JWT + rotating HttpOnly refresh cookie | Proposed (FD-17) |
| File storage | Local private storage behind an interface; hosted storage only if the demo needs it | Proposed (FD-08) |
| Email | `EmailSender` port with demo adapter writing to the outbox | Proposed (FD-07) |
| SLA calendar | Mon to Fri 09:30 to 17:30, Asia/Kolkata, configurable | Proposed (FD-21) |
| Hosting | One deployable serving the SPA; verify free-tier limits before deploying | Proposed (FD-32) |
| Data | Synthetic only | Required for demo (FD-33) |

## 23. First-week execution checklist

This is a suggested sequence, not a deadline commitment.

### Work session 1 — Tool verification
- [ ] Check Java.
- [ ] Check Node and npm.
- [ ] Check Git.
- [ ] Check PostgreSQL.
- [ ] Install missing tools.

### Work session 2 — GitHub
- [ ] Create repository.
- [ ] Clone repository.
- [ ] Add folder structure.
- [ ] Add `.gitignore`.
- [ ] Add README.
- [ ] Add SRS and this plan.
- [ ] Push initial documentation branch and merge.

### Work session 3 — Requirements review
- [ ] Review user roles.
- [ ] Review complaint categories.
- [ ] Review status transitions.
- [ ] Review routing.
- [ ] Review priority and SLA rules.
- [ ] Record unresolved decisions.

### Work session 4 — System design
- [ ] Draw architecture diagram.
- [ ] Draft ER diagram.
- [ ] Draft role/permission matrix.
- [ ] Draft first API contract.
- [ ] Review design before code generation.

### Work session 5 — Project bootstrap
- [ ] Generate Spring Boot backend.
- [ ] Generate React TypeScript frontend.
- [ ] Configure local PostgreSQL.
- [ ] Add baseline build and test commands.
- [ ] Push bootstrap feature branch.

---

# 24. Immediate next action

Do not start feature coding yet. First run the environment verification commands:

```powershell
java -version
javac -version
node -v
npm -v
git --version
psql --version
```

Record the outputs and identify missing tools. Then complete Phase 1, followed by Phase 2.

**Engineering principle:** Understand the requirement, design the smallest safe solution, implement one vertical slice, test it, document it, and push it. Build incrementally rather than generating the entire application in one step.


## 25. Fresh Session Implementation Handoff

Use this section when starting a new coding session or handing the project to another assistant/developer.

### Read these documents first

- `Citizen_Services_Grievance_Portal_Full_Requirements_SRS.md` -- product requirements and workflows.
- This file -- detailed technical execution plan, architecture diagrams, module boundaries, phase checklists, and ADR-001.
- `Citizen_Services_Grievance_Portal_System_Design_UIUX_Blueprint.md` -- system context, state machine, table catalogue, API blueprint, screens and wireframe guidance (version 1.1, aligned to SRS v0.3).
- `Citizen_Services_Grievance_Portal_Development_Plan.md` -- brief overview; this detailed plan takes precedence if there is any conflict.

### Confirmed baseline

- Portfolio project, not an official government system; synthetic demo data only.
- Option A: municipal/local public-service complaint management first.
- Modular monolith: React + TypeScript frontend, Java 21/Spring Boot backend, PostgreSQL, Flyway, Maven Wrapper. One backend deployment initially.
- Native PostgreSQL on Windows first; Docker is optional later.
- Modules: identity/access, citizen/user, department/admin, category catalogue, complaint, routing/assignment, workflow/communication, SLA/escalation, attachment, notification, feedback, reporting, audit, common technical infrastructure.
- Respect module boundaries: no cross-module repository access, shared-table writes, circular dependencies, or API exposure of persistence entities.
- Future microservice extraction is conditional on measurable operational/team/business need; do not build microservices now.

### Requirements status (v2.2)

Requirements are final in SRS v0.3 (decision register FD-01 to FD-36, conflict log R-01 to R-35). PROPOSED items await owner approval (checklist in 3.9). Do not reopen a decided item without recording a change under SRS section 21.

### Current status and next action (25 December 2026, V1003)

- Foundation, authentication, public website, catalogue, complaint creation/routing, citizen tracking, staff account creation, scoped queues and assignment/reassignment are implemented.
- Workflow/manual status actions now cover clarification request/reply/resume, reject, resolve, close and reopen; conversation, internal notes, resolution archives, feedback, in-app notifications, live role-dashboard counts, admin global complaint access and read-only audit logs are implemented.
- Current verification: 119 frontend and 59 backend tests pass, clean and existing V1002 upgrade on PostgreSQL 16.8 succeeded, live HTTP smoke passed for all four roles. See [V1003 verification](../verification/V1003-VERIFICATION.md).
- Read [UI coverage](../design/UI-COVERAGE.md) for exact frame progress and [update guide](../../UPDATE_GUIDE.md) before modifying the running local project.
- Next: implement SLA clocks/configuration/pause-resume/escalation and their notifications, then secure evidence storage/upload/download (persistent storage design needed before public deployment), full routing and priority policy administration, user account lifecycle/password reset/profile, reporting. Keep deployment untouched until the owner explicitly requests deployment changes.
- Never edit an applied Flyway script. Keep V1–V4, V1001–V1003; V1000 is dev-only. No V5 duplicate. Add new migrations only.

### Coding-session rules

1. Work phase-by-phase and report current phase, completed checks, blockers, and next small task.
2. Do not make unapproved product decisions; flag pending items and suggest demo defaults.
3. Provide exact Windows PowerShell commands, explain their purpose, and warn before destructive operations.
4. Verify generated code by running builds/tests; never state a test passed unless it was executed and passed.
5. Keep secrets and real personal data out of Git.
6. Update SRS, API docs, diagrams, and this plan when a decision or implemented behaviour changes.

**Handoff readiness:** Ready for the next verified vertical slice, subject to local testing and outstanding SRS decisions. Not a claim of complete production readiness.


## Revision history

| Version | Date | Change |
|---|---|---|
| 2.1 | Earlier | Detailed execution guide with ADR-001 modular monolith |
| 2.2 | 18 Dec 2026 | Aligned to SRS v0.3: final decisions, auth, SLA, transitions, notifications, endpoint names, data additions, deployment shape; added approval checklist (3.9), corrected catalogue names, retired illustrative IDs, added Blueprint to the document set |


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
