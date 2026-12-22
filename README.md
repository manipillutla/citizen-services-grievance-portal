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

The planning documents are prepared, but source-code implementation is **not verified as started or completed**.

**Start at Detailed Development Plan v2.2, Phase 1 — Development Environment Setup.**

First inspect installed tools and machine resources (JDK 21, Git, Node.js/npm, PostgreSQL, editor, disk space and available RAM). Report what is already installed and install only what is missing or needed.

Before feature coding, complete and review the relevant design artefacts called out in the SRS and plan, including:
- Physical PostgreSQL schema and first Flyway migration
- OpenAPI contract for the first implementation slice
- First-slice UI wireframes
- Requirement-to-test traceability and acceptance checks

Follow the phase exit criteria. Do not claim a build or test passed unless it was actually run and passed.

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

These accounts can sign in through `POST /api/v1/auth/login` once the backend is running with the `dev` profile (the sign-in screen is not built yet).

## 8. Implementation log

| Slice (Detailed Plan section 19) | Status | What was actually verified |
|---|---|---|
| 1. Project skeleton | Done | Backend started on the owner's machine and `/actuator/health` returned `UP` (so it compiled and connected to PostgreSQL). Frontend lint, type-check, production build and unit tests pass (see slice 3). |
| 2. Database foundation | Done | Migrations V1 to V4 and the demo seed applied to PostgreSQL 16 with `psql` (row counts and constraints checked) and, on the owner's machine, through Flyway when the backend started. |
| 3. Authentication, backend | Done: tests pass on the owner's machine | Contract in `docs/api/openapi-auth.yaml`. Register, login, refresh with rotation and reuse detection, logout, `GET /me`, account lock after 5 failures, problem+json errors, audit events. The owner ran `mvn -B verify` with the database tests enabled: the code compiled and all unit and sign-in integration tests passed. |
| 3. Authentication, frontend | Written and tested with a faked server | Sign-in, registration and a protected home page; in-memory access token, silent session restore via the refresh cookie, one automatic retry after a 401. Lint, type-check, production build and unit tests pass (57 tests across the whole frontend). **Not yet tried against the real backend.** The toolchain avoids native files; see `frontend/README.md`. |
| 3. Remaining | Not started | Password reset (needs the email outbox), profile update. |
| 4. Admin catalogue, backend | Done, pending one re-run | Contract in `docs/api/openapi-admin-catalogue.yaml`. Departments, categories and subcategories (create, edit, deactivate; nothing is deleted), category default department (managed as the category-level routing rule), read-only priority policies, citizen-facing catalogue and wards, Super Admin only (URL rule plus `@PreAuthorize`), every change audited. Guards: Central Triage cannot be deactivated; a department still used by routing or staff cannot be deactivated. On the owner's machine the code compiled and 5 of its 7 database tests passed; the other 2 failed because of a test-code bug (a JSONPath filter returns a list), now fixed and waiting for a re-run. |
| 4. Admin catalogue, frontend | Written and tested with a faked server | Role guard and the Administration area: Departments, Categories and Subcategories as tables with modal editors. **Not yet tried against the real backend.** |
| UI aligned to the design pack | Written and tested with a faked server | App shell with role sidebar, split sign-in layout, registration success, signed-out and access-denied frames, design tokens ported from the HTML pack. Lint, type-check, production build and 57 unit tests pass. **Not yet compared with the frames in a browser.** Frame-by-frame status: `docs/design/UI-COVERAGE.md`. |

Also implemented and verified with plain Java: `ReferenceNumberGenerator` (FD-18, format `CSP-YYYY-XXXXXXXX`); its JUnit test class has not been run through Maven.

## 9. UI coverage against the design pack

The visual reference is `docs/design/CivicConnect_Figma_Design_Pack.html` (110 frames). `docs/design/UI-COVERAGE.md` lists every frame with its status (implemented, partial, API ready, not started), the MVP slice it belongs to and where the code differs from the frame. At the time of writing: 12 frames implemented, 12 partial (placeholder dashboards and CSS foundations), 3 with a ready API but no UI, and 68 not started, out of 95 screens and components.
#   c i t i z e n - s e r v i c e s - g r i e v a n c e - p o r t a l  
 #   c i t i z e n - s e r v i c e s - g r i e v a n c e - p o r t a l  
 #   c i t i z e n - s e r v i c e s - g r i e v a n c e - p o r t a l  
 #   c i t i z e n - s e r v i c e s - g r i e v a n c e - p o r t a l  
 