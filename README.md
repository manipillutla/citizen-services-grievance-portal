# CivicConnect — Citizen Services & Grievance Management Portal

**A full-stack grievance management system for municipal and local public services.**

CivicConnect demonstrates how citizens can report civic problems, how departments can route and resolve those complaints, and how administrators can monitor service delivery, accountability and response times. It models the complete grievance lifecycle rather than just providing a complaint registration form.

Developed as an independent software portfolio project by **Manikanta Pillutla**. It is a demonstration of digital public-service workflows, not an official government portal or a system commissioned, adopted or endorsed by APCRDA or any municipal authority. Use synthetic information only.

## Live application

| Resource | Link |
|---|---|
| Live application | [Open CivicConnect](https://citizen-services-grievance-portal.onrender.com/) |
| Citizen registration | [Create a citizen account](https://citizen-services-grievance-portal.onrender.com/register) |
| Sign in | [Open sign-in page](https://citizen-services-grievance-portal.onrender.com/login) |
| Source code | [GitHub repository](https://github.com/manipillutla/citizen-services-grievance-portal) |
| Service health | [Spring Boot Actuator health](https://citizen-services-grievance-portal.onrender.com/actuator/health) |

**Release:** V1014 database schema · UI V2.2 · deployed and owner-tested on 26 December 2026.

The application uses a free Render instance, so the first request after inactivity may take longer. Reload once the service has started. Public registration is available to citizens; staff and administrator accounts are provisioned separately. Privileged demo access can be arranged by the project owner, but no hosted credentials are published.

## Problem and solution

| Civic-service challenge | CivicConnect implementation |
|---|---|
| Citizens have limited visibility into reported problems | Complaint reference numbers, status tracking, timelines, messages and notifications |
| Complaints reach the wrong department or are processed inconsistently | Configurable category/subcategory routing rules, priority policies and a Central Triage fallback |
| Responsibility for resolving complaints is unclear | Department-scoped queues, officer assignment and reassignment, workflow history |
| Service targets and delays are difficult to monitor | SLA cycles, response/resolution monitoring and escalation |
| Accountability and access control are important | Server-enforced roles, scoped record access, transactional history and audit logs |
| Administrators need operational insights | Role-specific dashboards, period-based summaries, workload reports and aggregate CSV export |

Example civic-service use cases include road damage, water supply, sanitation, drainage and streetlights. Categories, departments, routing and service policies can be configured by an authorized administrator.

## Key functionality

| Role | Workspace and capabilities |
|---|---|
| **Citizen** | Register and sign in; browse services; submit a complaint with category, location and supporting evidence; track progress; respond to requests for clarification; communicate with staff; confirm closure or reopen an eligible complaint; provide feedback; manage notifications, profile and sessions; request support. |
| **Officer** | View assigned complaints within the authorized department; start work, update progress, request clarification, add evidence and internal notes, resolve or reject eligible complaints; monitor SLA deadlines and view assignment history. |
| **Department Manager** | View the department complaint register; assign or reassign eligible officers; manage priority, escalation and authorized workflow actions; monitor team workload, SLA performance and department reports. |
| **Super Admin** | Manage user/staff accounts, departments, categories/subcategories, routing, priority and SLA policies, notification templates and closure settings; inspect complaints, reroute when authorized, view global reports, audit logs and support requests. |

### Complaint lifecycle

```mermaid
flowchart LR
    A[Citizen submits complaint] --> B[Category and priority validation]
    B --> C[Automatic routing or Central Triage]
    C --> D[UNDER_REVIEW]
    D --> E[Manager assigns officer]
    E --> F[ASSIGNED]
    F --> G[IN_PROGRESS]
    G --> H[RESOLVED]
    H --> I[CLOSED]
    G --> J[WAITING_FOR_CITIZEN]
    J --> G
    H --> K[REOPENED]
    I --> K
```

This is the main workflow, with illustrative clarification and reopen branches. The backend enforces the full role/state transition matrix, eligibility rules and alternative rejection path. History, assignment, communication and audit records support traceability. A configurable automatic closure policy can close eligible resolved complaints following its reminder/grace period.

### Engineering highlights

- **Rule-based routing and priority:** category, subcategory and optional geographic area determine routing; structured risk/impact answers affect priority within configurable limits. Unmatched complaints route to Central Triage.
- **Reliable submission and updates:** per-citizen idempotency keys, unique reference numbers, validation, transactional writes and optimistic version checks help prevent duplicates, partial writes and stale updates.
- **SLA engine:** service calendars, response and resolution targets, pause/resume behavior, reminders and escalation monitoring. Scheduled processing depends on the running service.
- **Evidence and privacy:** database-backed attachments survive application redeploys; visibility rules separate citizen-visible from staff-internal evidence. File-size/type checks, stored-byte SHA-256 and new-image metadata cleanup are implemented; malware scanning is not.
- **Identity and security:** BCrypt password hashing, short-lived JWT access tokens, rotating HttpOnly refresh cookies, origin/header CSRF protection for cookie-authenticated endpoints, role and department checks, login protections, session revocation and audit logging. Staff cannot self-register through the citizen registration endpoint.
- **Responsive interface:** distinct role-based navigation, collapsible admin groups, accessible labels, compact filters/pagination, status indicators, dashboards and account settings.
- **Communication:** in-app notifications, private complaint conversations, internal notes, clarification requests, feedback and authenticated support. Optional browser alerts work while a permitted signed-in portal is open; they are not SMS or background push.

## Architecture and technology

The system uses a **modular monolith** to keep deployment and transactions simple while organizing capabilities into distinct business modules. Spring Boot serves both the REST API and the compiled React frontend from the same origin in the hosted environment.

```mermaid
flowchart TB
    U[Citizen / Officer / Manager / Super Admin] -->|HTTPS| R
    subgraph R[Render web service - Docker]
        UI[React + TypeScript frontend served by Spring Boot]
        API[Spring Boot REST API + Spring Security]
        M[Identity / complaints / workflow / routing / SLA / reporting]
        UI --> API
        API --> M
    end
    M -->|JDBC / PostgreSQL| DB[(Neon PostgreSQL)]
    F[Flyway versioned migrations] --> DB
    G[GitHub source + CI workflow] -->|Docker build and deployment| R
```

| Layer | Technologies |
|---|---|
| Frontend | React 19, TypeScript 5.9, Vite 7, React Router, responsive CSS |
| Backend | Java 21, Spring Boot 3.5, Spring MVC, Spring Security, Jakarta Validation |
| Authentication | JWT, BCrypt, HttpOnly refresh-token cookie and persisted session revocation |
| Data access | PostgreSQL, Spring JDBC/JdbcClient, JPA/Hibernate validation, Flyway |
| REST API | Versioned JSON endpoints, OpenAPI/Swagger, structured error responses |
| Testing | JUnit 5, Spring Boot Test, Spring Security Test, PostgreSQL integration tests, Vitest, React Testing Library, jsdom |
| Build and CI | Maven, npm, Git, GitHub Actions |
| Hosting | Multi-stage Docker image, Render web service, Neon PostgreSQL |

The modular-monolith choice and possible future extraction of modules are documented in [ADR-001](docs/decisions/ADR-001-modular-monolith.md). The [system design blueprint](docs/requirements/Citizen_Services_Grievance_Portal_System_Design_UIUX_Blueprint.md) covers architecture, relationships, API contracts, workflows and UI design in more depth.

### Representative REST APIs

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/v1/auth/register` | Citizen registration |
| POST | `/api/v1/auth/login` | Authentication |
| POST | `/api/v1/complaints` | Idempotent complaint submission |
| GET | `/api/v1/complaints/mine` | Citizen complaint list |
| GET | `/api/v1/work-queue/mine` | Officer's authorized work queue |
| POST | `/api/v1/complaints/{id}/assignments` | Assign an officer |
| POST | `/api/v1/complaints/{id}/resolve` | Resolve a complaint |
| GET | `/api/v1/dashboard` | Role-scoped dashboard |
| POST | `/api/v1/admin/staff` | Super Admin staff provisioning |
| GET | `/api/v1/admin/audit` | Privileged audit viewer |

Swagger UI is available locally at [localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html) when the backend is running. See the [workflow API reference](docs/api/complaint-workflow.md) and the checked-in [authentication](docs/api/openapi-auth.yaml), [complaints](docs/api/openapi-complaints.yaml) and [admin catalogue](docs/api/openapi-admin-catalogue.yaml) OpenAPI definitions. Protected APIs require authorization and the appropriate record/department scope.

## Verification and deployment status

| Check | Recorded result |
|---|---|
| Backend JUnit suite (V1014 baseline) | **78/78 passed**, including PostgreSQL integration tests |
| Frontend Vitest suite (UI V2.2) | **155/155 passed**, across 28 test files |
| TypeScript/Vite production build and ESLint (UI V2.2) | Passed |
| Clean standard migration path and earlier-schema upgrade tests | Passed in disposable databases |
| Hosted Flyway history (Neon) | **18/18 successful**; versions V1–V4 and V1001–V1014 |
| GitHub → Render | Owner confirmed successful deployment |
| Hosted initial administrator | Owner verified an active Super Admin using the guarded bootstrap |
| Local and hosted acceptance | Owner reported successful functional testing |

The backend test count is from the V1014 verification record; the UI V2.2 check did not rerun that suite. Hosted results are owner-reported/confirmed through database output, not an independent production certification. See [backend/release verification](docs/verification/V1014-VERIFICATION.md), [UI V2.2 verification](docs/verification/UI-V2.2-VERIFICATION.md) and [UI coverage](docs/design/UI-COVERAGE.md).

V1000 demo users are loaded only in the local development profile and are absent from the hosted schema. Flyway owns the schema; Hibernate validates it. Existing migrations must not be renamed, edited or reapplied to live databases.

### Suggested five-minute portfolio demonstration

1. Open the live home page and briefly explain the municipal grievance problem and role model.
2. Register or sign in as a citizen. Submit a synthetic complaint, inspect its reference number, automatically routed department, priority and status.
3. Sign in as an authorized manager in that department and assign the complaint to an officer.
4. Sign in as that officer, move the complaint to In Progress, add an update and resolve it.
5. Return as the citizen to view history, confirm closure and give feedback.
6. Show a Super Admin's scoped configuration, reports, SLA monitoring and audit history using privately provisioned demo accounts.

The [HTML UI design pack](docs/design/CivicConnect_Figma_Design_Pack.html) illustrates the agreed screens, and the [UI V2.2 polish addendum](docs/design/UI-V2.2-POLISH.md) describes later refinements. These are design references, not screenshots of the running service.

## Run locally

Prerequisites: Git, JDK 21, Maven 3.9+, Node.js 20.19+ (22 recommended), npm and PostgreSQL 16+.

### 1. Clone the repository

```powershell
git clone https://github.com/manipillutla/citizen-services-grievance-portal.git
cd citizen-services-grievance-portal
```

### 2. Set up a fresh local development database

Only perform this step for a new local environment. If the role/database already exists, retain it and use its correct credentials. Never connect tests or development setup to the public Neon database.

Connect to your **local** PostgreSQL server:

```powershell
psql -h localhost -U postgres -W -d postgres
```

At the psql prompt, run the following one-time setup:

```sql
CREATE ROLE grievance_app LOGIN;
\password grievance_app
CREATE DATABASE grievance_portal OWNER grievance_app;
\q
```

Choose a local database password when prompted. The equivalent optional initialization script is [database/init/create-local-db.sql](database/init/create-local-db.sql); it contains a placeholder, not hosted credentials. Do not commit a populated password into that file.

### 3. Start the backend (PowerShell terminal 1)

```powershell
cd backend
$env:DB_URL = "jdbc:postgresql://localhost:5432/grievance_portal"
$env:DB_USERNAME = "grievance_app"
$pw = Read-Host "Local PostgreSQL password" -AsSecureString
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new("", $pw).Password
mvn spring-boot:run "-Dspring-boot.run.profiles=dev"
```

The `dev` profile enables local synthetic accounts. For an existing database, preserve its compatible profile and follow [UPDATE_GUIDE.md](UPDATE_GUIDE.md) if Flyway history differs. Use the default/non-dev profile and secure external configuration for a hosted environment.

### 4. Start the frontend (PowerShell terminal 2, from repository root)

```powershell
cd frontend
npm ci
npm run dev
```

Open the [local portal](http://localhost:5173). The Vite proxy forwards API requests to the local backend at port 8080. Backend health: [localhost:8080/actuator/health](http://localhost:8080/actuator/health).

### Local synthetic demo accounts

The following seeded test credentials are deliberately limited to a fresh local **dev** profile. They are not live accounts and must never be deployed to a public server.

**Local-only demo password:** `DemoPass#2026`

| Login | Role |
|---|---|
| citizen1@demo.example, citizen2@demo.example | Citizen |
| officer.roads@demo.example | Roads and Engineering Officer |
| manager.roads@demo.example | Roads and Engineering Manager |
| manager.triage@demo.example | Central Triage Manager |
| admin@demo.example | Super Admin |

Hosted staff accounts must instead be created by the authorized Super Admin. First-admin setup for a new hosted database is documented in [UPDATE_GUIDE.md](UPDATE_GUIDE.md); do not run it again if an administrator already exists.

## Run automated tests

Create a separate, disposable local PostgreSQL database called `grievance_portal_test`, owned by `grievance_app`. Do not use an application database or Neon for integration tests.

From the backend directory:

```powershell
$env:RUN_DB_TESTS = "true"
$env:TEST_DB_URL = "jdbc:postgresql://localhost:5432/grievance_portal_test"
$env:TEST_DB_USERNAME = "grievance_app"
$pw = Read-Host "Local test database password" -AsSecureString
$env:TEST_DB_PASSWORD = [System.Net.NetworkCredential]::new("", $pw).Password
mvn clean verify
```

From the frontend directory:

```powershell
npm ci
npm run lint
npm test
npm run build
```

The [GitHub Actions CI definition](.github/workflows/ci.yml) configures a disposable PostgreSQL service and backend/frontend checks for pull requests and pushes to main. Review workflow results in GitHub rather than treating this document as a live CI status.

## Deployment

A multi-stage [Dockerfile](deployment/Dockerfile) builds the React frontend, packages its static assets with Spring Boot and runs the application as a non-root user on Java 21. [render.yaml](render.yaml) describes the web service and health check; the database is managed by Neon.

Runtime configuration is supplied through environment variables: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET` and `APP_SECURITY_ALLOWEDORIGINS`. Keep secrets outside Git. The [deployment guide](deployment/DEPLOYMENT.md) and [update guide](UPDATE_GUIDE.md) explain safe upgrades and rollback considerations.

Before deploying, run tests on disposable local data, back up hosted data if a database change is planned, review staged files and preserve existing migration history. No dev profile, synthetic seeded passwords or development JWT secret may be used on the hosted service.

## Repository and documentation

```text
citizen-services-grievance-portal/
├── backend/             Spring Boot modules, tests and Flyway SQL
├── frontend/            React application, test suites and Vite config
├── database/            Local PostgreSQL initialization and notes
├── deployment/          Dockerfile and hosting guidance
├── docs/
│   ├── requirements/    SRS, development plan and system design
│   ├── decisions/       Architecture decision records
│   ├── api/             API contracts and workflow documentation
│   ├── design/          HTML design pack and UI coverage
│   └── verification/    Recorded build and regression-test evidence
├── .github/workflows/   CI configuration
├── render.yaml          Hosting blueprint
└── UPDATE_GUIDE.md      Upgrade and initial administrator procedures
```

| Document | Purpose |
|---|---|
| [Software Requirements Specification (SRS v0.3)](docs/requirements/Citizen_Services_Grievance_Portal_Full_Requirements_SRS.md) | Functional and non-functional scope, role matrix, business rules and acceptance criteria |
| [Detailed Development Plan v2.2](docs/requirements/Citizen_Services_Grievance_Portal_Detailed_Development_Plan.md) | Implementation stages, technical decisions and test plans |
| [System Design & UI/UX Blueprint v1.1](docs/requirements/Citizen_Services_Grievance_Portal_System_Design_UIUX_Blueprint.md) | Architecture, database relationships, APIs, screen designs and wireframes |
| [UI coverage](docs/design/UI-COVERAGE.md) | Implemented, partial and remaining functional frames |
| [UI V2.2 verification](docs/verification/UI-V2.2-VERIFICATION.md) | Latest UI test results and browser acceptance checklist |
| [Backend/release verification](docs/verification/V1014-VERIFICATION.md) | Integration checks, migration verification and limitations |
| [Update guide](UPDATE_GUIDE.md) | Safe overlay, local verification, migration and administrator bootstrap steps |
| [Contributing](CONTRIBUTING.md) | Development and contribution conventions |

For maintainers, the three requirements documents are the active planning sources. Read SRS → Detailed Development Plan → Blueprint. SRS governs business requirements; the implementation plan governs execution within those requirements, and the blueprint governs design. Owner approval is required for proposed decisions or policy changes. Document changes before implementing them, preserve credentials and existing migration history, and report actual checks separately from expected results.

## Scope boundaries and future improvements

This is a deployed, functional portfolio MVP, not a production-certified government service. The core grievance lifecycle is implemented; the coverage documents track partially implemented and deferred screens and requirements.

- Integrate verified outbound email/SMS and phone verification; the current production notification path is in-app, with optional foreground browser alerts. Password-reset delivery is only simulated locally.
- Add malware scanning/PDF sanitization, retention policy, private object storage and more comprehensive privacy controls before handling real citizens' evidence.
- Complete advanced SLA/policy authoring, analytics, manager resolution-review decisions and further accessibility, mobile/browser, security and performance testing.
- Introduce always-on infrastructure, monitoring and disaster-recovery procedures if moving beyond the free portfolio hosting environment. Render suspension can interrupt scheduled jobs and browser alerts are not guaranteed when the portal is sleeping or closed.

No real citizen data, Aadhaar, government credentials or sensitive personal attachments should be entered into the public demonstration. No actual government system or messaging provider is integrated.

---

**Manikanta Pillutla** · [GitHub profile](https://github.com/manipillutla) · [Live CivicConnect](https://citizen-services-grievance-portal.onrender.com/)
