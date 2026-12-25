# V1003 development and verification — 25 December 2026

## Delivered

Full merged project plus the following vertical slices. Requirements remain in SRS v0.3; this is a progress record, not a rewrite of product scope.

| Area | Implemented behavior | Remaining |
|---|---|---|
| FR-04F / FR-09 | Public conversation, separate staff notes, request clarification, formal reply or resume, status restoration, rejection, manual closure, reopening, preserved resolution cycles | SLA pause/resume, evidence, auto-close, past assignment history UI |
| FR-10 | Transactional recipient-owned in-app notices for submission, triage, assignment/reassignment, status, clarification, public messages, resolution, reopen; read/all/unread inbox | Exact preview wording/status/priority details, SLA/auto-close events, external email outbox, unread badge, retention policies |
| FR-12 | Live scoped status counts and recent activity; manager active workload/unassigned; admin global active-account/department/category summaries | SLA and escalation, richer report filters, export, team drill-down |
| FR-13 | Owner rating 1–5 and optional comment once per resolved/closed resolution cycle | Manager aggregate feedback report |
| FR-14 | Audited admin global complaint listing/detail/history/messaging/notes/resolutions; read-only metadata audit viewer | Full failed-auth audit coverage and broader filtering/export policy |

Super Admin can view all complaints but does not write public messages/internal notes; exceptional assignment, close and reopening require reasons. Public registration remains citizen-only. Citizen reopening policy is 14 days and at most two citizen reopenings; staff override uses a reason. Reopening creates a new numbered resolution cycle but not an SLA timer.

## Verification executed

| Check | Result |
|---|---|
| Frontend build and TypeScript | PASS, npm run build |
| Frontend lint | PASS, npm run lint |
| Frontend tests | PASS — 119/119 in 20 suites (HTTP mocked); new clarification, reply/access, feedback, ineligible reopen and inbox tests |
| Java compilation | PASS — main and test classes compiled using Eclipse Java 21 compiler and resolved Spring Boot 3.5.0 project dependencies |
| JUnit | PASS — 59/59, none skipped; 26 unit/non-DB and 33 Spring Boot/PostgreSQL integration tests |
| PostgreSQL / Flyway fresh | PASS — PostgreSQL 16.8, V1–V4, V1001–V1003, no demo profile |
| Existing data upgrade | PASS — separate dev DB seeded to V1002 (including V1000), inserted existing resolved synthetic complaint; only V1003 applied, checksum validation passed, original complaint, resolution archive and cycle preserved |
| Live HTTP | PASS — actual Spring Boot/Tomcat plus built React assets; health UP, 9 shell paths including notifications, global complaint access and audit, JS served, anonymous protected APIs 401, all four demo roles signed in and inbox/dashboard 200; citizen could retrieve existing resolution; non-admin audit blocked |
| Deployment | No changes or deployment. Compare original Dockerfile, Render config, .dockerignore, deployment documentation and applied migration bytes. |
| Frontend visual/manual browser | Not performed. Mocked UI tests plus live HTTP are complementary; manual browser user journey and Figma visual comparison required before claiming visual verification. |

The expanded real DB scenarios prove manager and officer clarification transitions, restoration of UNDER_REVIEW/ASSIGNED/IN_PROGRESS, denied scope and role access, private note isolation, stale version checks, notification ownership and read-all, resolution-cycle feedback uniqueness, citizen reopening count, exceptional admin/manager actions, audited access and terminal rejection. Existing 56 Java and 114 frontend tests retained and rerun. The elapsed-time 14-day boundary is enforced by code; the new DB scenario specifically tests the two-reopening limit, not an elapsed-time boundary fixture.

## Implementation decisions and known limitations

- Rejection reason codes chosen as proposed demo options: OUTSIDE_JURISDICTION, DUPLICATE, INSUFFICIENT_INFORMATION, INVALID_COMPLAINT, OTHER. Owner should review taxonomy and SRS decision register before production use.
- Inbox uses generic event labels and reference numbers for privacy rather than exact SRS preview wording, does not backfill historical notifications and does not send email. Messages and notes are append-only through exposed API. Admin audit display deliberately excludes arbitrary details/reasons and sensitive content.
- Dashboard workload only includes officers with active assigned cases; global aggregates limited to top 50 groups. No fabricated SLA values.
- V1003 preserves all applied migrations and adds a separate citizen reopening count, resolution-cycle history, messages/notes/clarification/feedback and notifications. No existing database or deployment was modified.
- Remaining highest-priority slices: SLA/escalation, safe attachment/evidence storage, priority/routing policies, account lifecycle/profile/password recovery, extended reporting; no deployment changes needed for this source handoff. Persistent object storage for public evidence requires a separate decision. The exact Maven build and Docker/Render/Neon deployment have not been run in this environment.

See [UI coverage](../design/UI-COVERAGE.md) and [upgrade guide](../../UPDATE_GUIDE.md).
