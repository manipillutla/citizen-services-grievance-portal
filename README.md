# Citizen Services & Grievance Management Portal
## Project Documentation Index & Session Handoff

**Project type:** Independent portfolio/demo project — not an official government application  
**Current baseline:** SRS v0.3 · Detailed Development Plan v2.2 · System Design & UI/UX Blueprint v1.1  
**Purpose of this file:** Give the owner or a fresh Claude/coding-assistant session one simple starting point and identify the three active project documents.

---

## 1. The only three active planning documents

Keep these three documents as the main project references:

| File | Source of truth for | Read when |
|---|---|---|
| `Citizen_Services_Grievance_Portal_Full_Requirements_SRS.md` | Product scope, functional/non-functional requirements, roles, complaint categories, business rules, workflows, validation, acceptance criteria, decisions | Understanding or changing what the application must do |
| `Citizen_Services_Grievance_Portal_Detailed_Development_Plan.md` | Phase-by-phase implementation, setup, technical execution, module boundaries, tests, deliverables, exit criteria | Planning and carrying out development tasks |
| `Citizen_Services_Grievance_Portal_System_Design_UIUX_Blueprint.md` | Architecture and diagrams, database/table design, API blueprint, screens, wireframes, UI guidance | Designing or implementing a feature |

**Suggested reading order:** SRS → Detailed Development Plan → System Design & UI/UX Blueprint.

The short `Citizen_Services_Grievance_Portal_Development_Plan.md` is a high-level overview only. It is not an active source of truth; archive it to reduce duplication. The Detailed Development Plan v2.2 is the implementation guide.

## 2. Which document wins if something conflicts?

1. **SRS v0.3** is the requirements and business-rule authority.
2. **Detailed Development Plan v2.2** is the execution and implementation authority, subject to the SRS.
3. **Blueprint v1.1** is the design reference, subject to the SRS and the approved implementation plan.

Do not silently change agreed decisions. If a requirement or decision changes, update the SRS decision/change record and the affected plan or blueprint before coding.

Items marked `PROPOSED` in SRS section 19 still need owner approval.

## 3. Project baseline

- Portfolio/demo project only; do not imply government, APCRDA, or municipal endorsement.
- Initial scope: municipal and local public-service complaints.
- Architecture: **Modular Monolith** — one Java/Spring Boot backend and one PostgreSQL database initially.
- Frontend: React + TypeScript + Vite.
- Backend: Java 21 + Spring Boot + Spring Security + Maven Wrapper.
- Database migrations: Flyway.
- API documentation: OpenAPI.
- Use synthetic demo data only; do not use real citizen sensitive information or Aadhaar.
- No microservices, Kafka, native mobile app, or real government integration in the MVP unless separately approved.
- Develop one small feature at a time: requirements → design → backend → tests → frontend → integration → documentation → commit.

## 4. Current project status and next step

**V1014 / UI V2.2 — 26 December 2026 (UI-only polish release candidate).** Refines V2.1 with consistent navigation icons, simplified account dropdown, compact filters/actions/pagination, centered empty states, grouped report metrics, support and dashboard alignment, and responsive shared styling. The V2.1 HTML remains the approved historical frame reference; the [V2.2 polish addendum](docs/design/UI-V2.2-POLISH.md) describes the current refinements. Backend, database, migrations, deployment and dependencies remain unchanged. [Current UI verification](docs/verification/UI-V2.2-VERIFICATION.md).

**Previous V1014 backend baseline.** Retains the complete V1010 source and deployment configuration. Adds V1011–V1014: automatic closure and notifications settings, individually revocable authenticated sessions, evidence privacy/integrity and image metadata cleanup, and authenticated support requests. The citizen wizard selects evidence before review and uploads only after acceptance; reports export scoped summary CSV; phone-browser alert opt-in uses the notification inbox while the portal remains open, with no SMS/email provider.

Read [UPDATE_GUIDE.md](UPDATE_GUIDE.md) before overlaying source. Run local owner tests before deploying. The core complaint MVP is implemented; production email/SMS, malware scanning, advanced policies/analytics and owner-decision/post-MVP features are not represented as complete. [Verification](docs/verification/V1014-VERIFICATION.md) and [UI coverage](docs/design/UI-COVERAGE.md) enumerate evidence and limits.

## 5. Fresh coding-assistant session instructions

At the beginning of a new session:

1. Read this README.
2. Read the SRS v0.3 for requirements and pending owner decisions.
3. Read the Detailed Development Plan v2.2 and identify the current phase/checklist.
4. Consult Blueprint v1.1 for architecture, data, API, and UI design.
5. Ask the owner for any missing approval; do not invent policy decisions.
6. Work only on the current phase or the specifically approved task.
7. Explain Windows PowerShell commands before asking the owner to run them; warn before destructive or overwrite operations.
8. Verify generated code with builds and tests; clearly distinguish verified results from expected results.
9. Keep secrets in ignored local configuration/environment variables. Never commit credentials or real citizen data.
10. At task end, report: completed work, files changed, tests/checks actually run, blockers, next task, and any documentation updates needed.

## 6. Simple project map

```text
citizen-services-grievance-portal/
├── README.md                                      # This index and handoff guide
├── docs/
│   ├── requirements/
│   │   ├── Citizen_Services_Grievance_Portal_Full_Requirements_SRS.md
│   │   ├── Citizen_Services_Grievance_Portal_Detailed_Development_Plan.md
│   │   └── Citizen_Services_Grievance_Portal_System_Design_UIUX_Blueprint.md
│   ├── architecture/
│   ├── database/
│   ├── api/
│   └── decisions/
├── backend/
├── frontend/
├── database/
├── deployment/
└── .gitignore
```

This is a target structure; folders and code should be created as the development plan reaches those phases.

---
**Quick reminder:** SRS = what to build · Detailed Plan = how and when to build it · Blueprint = how it is designed.

---

## 7. Developer quick start (Windows PowerShell)

Prerequisites: JDK 21, Maven 3.9+, Node.js 20.19+ (22 LTS recommended), PostgreSQL 16+, Git.

```powershell
# 1. Database (once). Edit the password in database/init/create-local-db.sql first.
psql -U postgres -f database/init/create-local-db.sql

# 2. Backend
cd backend
mvn -N wrapper:wrapper          # one-time: generates mvnw / mvnw.cmd (Maven Wrapper)
$env:DB_USERNAME = "grievance_app"
$env:DB_PASSWORD = "choose-a-local-password"
.\mvnw spring-boot:run "-Dspring-boot.run.profiles=dev"

# 3. Frontend (second terminal)
cd frontend
npm install
npm run dev
```

Open http://localhost:5173 (frontend) and http://localhost:8080/swagger-ui.html (API docs).
Health check: http://localhost:8080/actuator/health.

### Synthetic demo accounts (profile `dev` only)

Password for all: `DemoPass#2026`

| Email | Role | Department |
|---|---|---|
| citizen1@demo.example, citizen2@demo.example | Citizen | - |
| officer.roads@demo.example | Officer | Roads and Engineering |
| manager.roads@demo.example | Department Manager | Roads and Engineering |
| manager.triage@demo.example | Department Manager | Central Triage |
| admin@demo.example | Super Admin (opens the Administration area) | - |

These synthetic accounts can sign in through the existing sign-in screen when the local backend is running with the `dev` profile. Never use this profile or its predictable demo credentials on a public server.

## 8. Implementation log

| Module | Current state |
|---|---|
| Identity and access | Public registration citizen-only; JWT and refresh rotation; active-account/current-role checks; local demo reset; own profile/password; multi-role selector. Production mail/SMS and device naming pending; active sessions are listed and revocable. |
| Administration | Catalogue, priority/routing rules, default SLA/calendar, staff provisioning and role/department management, account status, global audited complaint access and reroute, audit viewer. |
| Citizen | Public pages, submit/idempotency, tracking, messages, clarification, evidence selected before review and uploaded after acceptance, SLA, resolution/reopen, feedback, notifications and profile. |
| Officer | Scoped assigned queue, start work, updates/notes, clarification, evidence, resolution/rejection, SLA, assignment history metadata. |
| Manager | Department queue, assignment/reassignment, priority override, escalation, SLA watch, workload and date-period summaries. |
| Database | Existing V1–V4 and V1001–V1010 unchanged; V1000 demo separate. V1004–V1010 add SLA, profiles, configuration history, files, session generation, reroutes and demo reset; V1011–V1014 add closure, session revocation, evidence privacy and support. |
| Deployment | Existing Dockerfile, Render YAML, .dockerignore and deployment docs unchanged; application-level multipart limits and SPA routes updated. No push or deployment performed. |

## 9. UI coverage and verification

**67 implemented, 26 partial, 1 not started** among 94 functional frames (16 more are design references). Weighted UI coverage 85%; not a production-readiness score. See [UI-COVERAGE.md](docs/design/UI-COVERAGE.md) and [V1014-VERIFICATION.md](docs/verification/V1014-VERIFICATION.md).

## 10. Release engineering

- App roles remain CITIZEN, OFFICER, MANAGER, SUPER_ADMIN; registration must never create staff.
- Run a local disposable test database and frontend checks before pushing. Do not use public Neon for tests.
- Keep V1001 as the existing complaints version. Do not rename it to V5 or alter any applied checksum. See the migration guidance in [UPDATE_GUIDE.md](UPDATE_GUIDE.md).
- Demo password-reset mail is visible only in the local dev/test admin outbox; no SMTP integration or public email delivery. Browser notification alerts are opt-in, generic and work only while the signed-in portal is open; no SMS, no backend push.
- Evidence is database-backed to avoid ephemeral filesystem loss without changing deployment settings; object storage and malware scanning are recommended before public use.
- Publicly hosted environments must not run the dev profile, demo users, or dev secret. The portal is an independent demonstration, not an official government service.

[Workflow API](docs/api/complaint-workflow.md) · [Prior V1003 verification](docs/verification/V1003-VERIFICATION.md).
