# V1014 / UI V2.1 release verification — 25 December 2026

## Release boundary

This is the full V1014 application with the approved V2.1 presentation revision applied. The approved HTML is included byte-for-byte. No backend source, Flyway migration, SQL setup, deployment file, environment configuration, dependency manifest or lockfile has been modified. Tests used isolated local PostgreSQL instances in the build workspace; no owner database or hosting account was accessed.

## Automated checks actually run

| Check | Result |
|---|---|
| Baseline source inventory | 294 original source files recorded; every original path retained |
| Protected file SHA-256 comparisons | **155/155 match**, including all backend, database, deployment and CI files, root/frontend dependency manifests, render.yaml, .dockerignore and neon.ts |
| SQL script comparison | **20/20 match** (all migration/demo SQL and local DB initialization scripts) |
| Approved HTML and coverage | **128/128 screen IDs matched** against the new coverage table, excluding the nine index/coverage boards and two legacy anchors; HTML included unmodified |
| Frontend lint | **Passed** (ESLint) |
| Frontend TypeScript and Vite production build | **Passed** |
| Frontend Vitest / jsdom | **144/144 passed** across 25 test files |
| Backend Java 21-target main and test compilation | **Passed** using Eclipse Java compiler and existing project dependencies |
| Backend JUnit | **78/78 passed**, zero failures or skips, against disposable PostgreSQL |
| Live Spring Boot dev-profile smoke using final compiled frontend | **Passed**: 46 direct SPA paths/query variants and compiled JS/CSS assets, health UP, four real role logins, role-appropriate endpoints, unauthenticated 401, non-admin 403, role logouts and rejected refresh after logout |

The actual Maven lifecycle, Docker build, hosted Render service and Neon database were not exercised for this revision. The previous [V1014 verification](V1014-VERIFICATION.md) is retained as historical evidence. Desktop/mobile visual layout and real device notification behavior are **pending owner testing**; the local environment has no working browser engine. The interactive tests verify DOM state and route behavior, not real viewport scrolling or pixel parity.

## New frontend regression coverage

- Admin Administration/Operations groups independently open and close; a direct nested route expands its own group; dashboard/account are outside the groups. Citizen, Officer and Manager exact link sets have no repeated destination. Account links, active route, query-specific manager view, mobile-menu toggle/Escape and sign-out covered.
- Each of the four roles completes a mocked React login → dashboard → profile → password → sessions → alerts → sign-out journey using the real AuthProvider. Separate live HTTP smoke exercises actual backend auth, role endpoints and logout.
- Public merged directory, legacy alias, signed-in shell, live catalogue error handling, support authentication and absence of invented contact information tested.
- Profile saving preserves the stored language preference. Team workload and period-filtered reports are distinct. Existing session revocation, support, notification permission, evidence, workflow and scope tests retained.

## Owner's local browser checklist

Use synthetic accounts and examples only. Do not alter the existing deployment or database for these checks. A local test account with each role is required; do not enable demo seed/profile on the hosted service.

| Role | Workflow to test | Scope / exception to check |
|---|---|---|
| Citizen | Sign in → new complaint (all five steps) → copy reference → My complaints → evidence / reply → review resolution / feedback / closure / reopen if eligible → Help & support | Own complaints only; no staff endpoints; invalid field, file retry, empty list and eligibility states |
| Officer | Sign in → Assigned complaints → start work → public update and private note → request clarification → resume → evidence → resolve → SLA watch → Work history | Own current assignments; internal evidence private; stale version and former-assignee access |
| Manager | Sign in → Complaint register → assign/reassign → review priority → SLA monitoring → escalation → Team workload → Reports → aggregate CSV | Own department; ineligible officer and cross-department denial; team workload separate from summary |
| Super Admin | Sign in → expand Administration → Users, Departments, Categories/routing, Priority/SLA, Notification settings (both tabs) → expand Operations → Complaints (audited), Support replies, Reports, SLA monitoring, Audit logs, Notifications | Collapse either group independently, open deep links/reload, ensure dashboard and Account stay accessible; audited access and reason checks |
| All roles | Account settings → Profile / Change password / Active sessions / Browser alerts; Notifications → Sign out | Browser alert opt-in and generic content; revoke other session, sign out; check back button and direct protected URL; confirm menu at 1440/768/390 px and short height |

Confirm that the central sidebar scrolls only on overflow, that brand/dashboard and bottom Account/Sign out remain visible, that mobile menu closes on navigation/Escape/backdrop, and that the public disclosure stays limited to intended pages. Check keyboard tab order and actual screen-reader/contrast behavior on your local browser.

## Scope and known limits

The new design is a visual/interaction revision, not a new business-policy release. Sample chart statistics are not recreated: the application displays actual existing API counts, with separate SLA/report views. Manager workload is an existing report endpoint view; no new backend route. Browser alerts are not SMS or off-session push. Production reset mail remains disabled. The 128-frame coverage table reports 85 implemented, 24 partial, 1 not started (DEC-025 outside approved scope), and 18 responsive/journey references. Remaining items and explicit differences are in [UI coverage](../design/UI-COVERAGE.md).

Follow the short already-V1014 procedure in [UPDATE_GUIDE.md](../../UPDATE_GUIDE.md) before deployment. No migration is required for an existing compatible V1014 database, and do not recreate or repair it merely for this UI update.
