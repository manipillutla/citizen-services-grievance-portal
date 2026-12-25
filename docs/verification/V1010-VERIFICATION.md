# V1010 release verification — 25 December 2026

## Result

Core development release passed the checks below. This is a tested source release, not a claim that every SRS requirement, browser layout or production operational control is complete.

| Check | Result | Evidence / scope |
|---|---|---|
| Java source and test compilation | PASS | Java 21, Eclipse ECJ compiler targeting 21, actual Spring Boot 3.5.0 dependencies |
| Backend JUnit | PASS | 72 tests total; 29 non-database and 43 real Spring/PostgreSQL integration tests; 0 failed/skipped |
| Clean schema | PASS | PostgreSQL 16.8 disposable database, Flyway through V1010 (standard migrations only) |
| Existing local dev schema upgrade | PASS | V1003 + V1000 demo users, migrate to V1010, Flyway validate, all 15 migrations successful |
| Frontend build | PASS | TypeScript typecheck + Vite production build |
| Frontend lint | PASS | ESLint |
| Frontend tests | PASS | 124 tests across 23 test files; no failures |
| Live same-origin HTTP | PASS | Actual Spring Boot/Tomcat and built React assets using upgraded PostgreSQL DB; health UP, 17 SPA direct URLs, JS asset, login/API probes for all four roles, anonymous 401 and non-admin 403 |
| Deployment and old migrations | PASS | Byte-for-byte comparison with the actual previous V1003 archive: deployment folder including Dockerfile and docs, .dockerignore, render.yaml, all 8 previously released migrations including optional demo V1000 unchanged |
| Maven lifecycle / Docker / Render | NOT RUN | Compiled with ECJ + actual Java dependencies + JUnit Console because full Maven toolchain was not available in the execution environment. Run Maven verify locally; no deployment or push. |
| Manual browser/Figma visual acceptance | NOT RUN | Real HTTP checks were not a rendered-browser workflow test; frontend automated tests use mocked APIs. |

## What's covered by new backend tests

- SLA lifecycle, scope, response tracking, frozen policy, pause/resume, reopening and idempotent automatic breach escalation, plus business calendar unit tests.
- Own-profile edits and optimistic conflict; routing preview, overlap rejection, retirement and configuration history; priority cap/version checks and existing-priority preservation.
- Private upload/download, file type checks, duplicate retry and role scope.
- Account deactivation/reactivation and staff role/department changes invalidate existing tokens; password change requires current password and invalidates session.
- Department reroute retains SLA and restricts the old assignee, along with scoped reporting.
- Single-use local demo password reset, generic request response, session invalidation.
- Prior tests for registration, lockout, refresh rotation, CSRF header, scope, workflow, feedback, inbox, catalogue and complaint submission remain green.

## Upgrade check

Created a disposable PostgreSQL database with existing migrations up to V1003, including dev-only V1000. Inserted two synthetic legacy complaints (active and resolved). Applied V1004 through V1010 and ran Flyway validate. Checked all 15 migration records succeeded, the six demo users retained the initial session generation, both old complaints retained title, status and original submission timestamp, and the resolved timestamp remained present. Both are labelled legacy baseline, and migrations did not fabricate SLA cycles for historical records. The application started on the upgraded dev database for the live HTTP smoke.

A DB with an applied V5 instead of V1001 is a distinct history and was not upgraded in this check. Do not bypass Flyway validation; see UPDATE_GUIDE.md.

## New version inventory

- V1004__sla_tracking.sql
- V1005__staff_profiles.sql
- V1006__configuration_history.sql
- V1007__complaint_attachments.sql
- V1008__account_session_version.sql
- V1009__complaint_reroutes.sql
- V1010__demo_password_reset.sql

## Release assumptions and remaining work

The demo SLA defaults are not government commitments; migrated active cases use a labelled upgrade-time baseline and only a running service evaluates clock events. Policy/calendar edit controls are limited to the default configuration; not every settings path has a dedicated integration test. Evidence is private PostgreSQL byte storage, intentionally selected to avoid changing deployment or losing files on container restarts; it lacks malware scanning, EXIF cleanup, retention management and scalable external storage. The demo reset outbox is restricted to local dev/test; no real mail provider. Reporting uses submission period and current department, with current workload counted separately; it is not an immutable historical department attribution report. UI coverage is 64 implemented, 27 partial and 3 not started of 94 functional frames (16 reference frames). 82% is the weighted frame estimate only. Manual visual, accessibility, load and security acceptance and remaining product features are still open. No actual Neon/Render database or live server was modified.
