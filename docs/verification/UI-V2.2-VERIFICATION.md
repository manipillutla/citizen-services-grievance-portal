# V1014 / UI V2.2 verification — 26 December 2026

## Scope and results

This release is a presentation-only polish of V1014 / UI V2.1. No backend/API code, database schema, Flyway migration, seeding, initialization or hosting configuration changes were made; no user database or hosting account was accessed.

| Check | Actual result |
|---|---|
| TypeScript + Vite production build | Passed (114 transformed modules) |
| ESLint | Passed |
| Frontend Vitest / jsdom | **155 of 155 passed across 28 test files** |
| Source SHA-256 checks | **161 of 161 match**: protected backend/database/deployment/CI files, configuration/manifests, existing V2.1 HTML |
| Flyway and database SQL | **20 SQL files unchanged** |
| Existing role-specific frontend regression suites | Passed, including login/logout, role navigation and access, complaint workflow and sessions |
| New UI-specific regression coverage | Passed — account menu for each of four roles, compact pagination and refresh, empty notifications, grouped report outcomes for both report roles, admin support filtering |

The earlier [V2.1 verification](UI-V2.1-VERIFICATION.md) recorded 78 backend tests passing and live local backend role smoke checks. They are historical results, not tests rerun in this UI-only revision. Backend code is byte-identical to the prior working copy. The current build did not execute the Maven lifecycle, Docker rebuild, Render deployment, Neon database changes or real-browser pixel checks. A browser executable was not available in the local build environment; jsdom tests verify behavior, accessibility names and DOM structure, not computed screen geometry.

The approved V2.1 HTML remains unmodified; [UI-V2.2-POLISH.md](../design/UI-V2.2-POLISH.md) documents the superseding presentation details. No new dependency is required. Existing authorization, warnings, and unsupported service limitations are retained.

## Local browser acceptance checklist

Use your existing local configuration and synthetic accounts. Stop existing running instances before overlaying the new files. See [UPDATE_GUIDE.md](../../UPDATE_GUIDE.md) for commands. Existing V1014 databases do not require a reset, repair or migration.

| Role / screen | Verify in real browser |
|---|---|
| All roles | Header icons, avatar and role; three dropdown items; outside click / Escape; Profile, Change password, Active sessions, Browser alerts tabs; sign out. |
| All roles / inbox | Mark all as read when unread exists; Mark read on individual entries; compact Refresh; centered empty state; page arrows only if needed. |
| Citizen | Dashboard, complaint wizard, queue and details, attachments, support, profile; empty and populated lists. |
| Officer | Dashboard, assigned queue, details, work history, SLA watch; compact controls and role-scoped data. |
| Manager | Dashboard, register, team workload, SLA monitor, escalations, reports; dates/actions align and category/department/workload numbers remain correct. |
| Super Admin | Dashboard, independent Administration and Operations accordion chevrons, staff/accounts, departments/categories/subcategories/routing, priority/SLA configuration, notification settings, complaints, support, reports, SLA monitoring, audit and notifications. |
| Reports | Nine existing metrics in three groups; average rating displays an em dash when unavailable; export CSV and filter period still work. |
| Support | Checkbox and Refresh aligned with inbox heading; open/answered status; empty messages; reply and close action. |
| Public/auth | Home, service directory, About, How it works, FAQ, Contact, privacy/terms, login/register, recovery and signed-out pages. |
| Responsive | Desktop 1366×768, tablet 768px, phone 390px: no page-wide horizontal overflow; scroll inside wide tables with headers visible; side navigation/account areas accessible; focus visible. |

Use the existing deployment workflow only after owner testing. No deployment or database configuration edits should be introduced by this package.
