# UI coverage against approved design V2.1 with V2.2 polish

Visual source: [CivicConnect_Figma_Design_Pack.html](CivicConnect_Figma_Design_Pack.html), approved 25 December 2026. The SRS and Detailed Plan remain requirements authorities.

**V1014 / UI V2.1 — UI-only revision.** Each screen ID is cross-checked against the approved HTML. Implemented means core functionality is wired to existing APIs or a shared screen; Partial means a visual or functional difference remains. Responsive/journey references are not separate routes. Counts are not a claim of pixel-perfect parity or production certification.

## V2.2 presentation revision — 26 December 2026

See [UI-V2.2-POLISH.md](UI-V2.2-POLISH.md) for the approved-in-chat UI refinements and [UI-V2.2-VERIFICATION.md](../verification/UI-V2.2-VERIFICATION.md) for current checks. The existing V2.1 HTML and frame-by-frame functional status are preserved; this revision changes presentation, not feature coverage, role scope or the V1014 schema. The top-right dropdown is reduced to Account settings, Help & support and Sign out; sessions/alerts stay in the settings tabs. Shared compact pagination, refresh/filter alignment, empty states, dashboard/report grouping and support layout apply across the relevant role screens.

## Summary

- 128 approved design frames: 110 functional/component frames and 18 responsive/journey references.
- Implemented: **85** · Partial: **24** · Not started: **1** · Reference: **18**.
- Legacy PUB-003 and CIT-000 are anchors, not additional frames. /categories still works via redirect. Index and coverage boards are excluded.

| Design group | Frames | Implemented | Partial | Not started | Reference |
|---|---:|---:|---:|---:|---:|
| 01 - Design Foundations | 4 | 1 | 3 | 0 | 0 |
| 02 - Shared Components | 9 | 6 | 3 | 0 | 0 |
| 03 - Public Website and Authentication | 23 | 18 | 5 | 0 | 0 |
| 04 - Citizen Portal | 24 | 23 | 1 | 0 | 0 |
| 05 - Officer Portal | 14 | 10 | 4 | 0 | 0 |
| 06 - Department Manager Portal | 14 | 9 | 4 | 1 | 0 |
| 07 - Super Admin Portal | 22 | 18 | 4 | 0 | 0 |
| 08 - Responsive Designs | 11 | 0 | 0 | 0 | 11 |
| 09 - Prototype User Journeys | 7 | 0 | 0 | 0 | 7 |

## Cross-role navigation and scope

| Role | Primary menu | Account |
|---|---|---|
| Citizen | Dashboard, New complaint, My complaints, Notifications, Service directory, Help & support | Profile, Change password, Active sessions, Browser alerts; Sign out pinned |
| Officer | Dashboard, Assigned complaints, SLA watch, Work history, Notifications | Same shared settings |
| Department Manager | Dashboard, Complaint register, Team workload, SLA monitoring, Escalations, Reports, Notifications | Same shared settings |
| Super Admin | Dashboard; Administration (User management, Departments, Categories & routing, Priority & SLA policies, Notification settings); Operations (Complaints, Support requests, Reports, SLA monitoring, Audit logs, Notifications) | Same shared settings |

Admin groups expand/collapse independently. Direct navigation reveals the active group; dashboard, branding and account region sit outside the scrollable middle menu. Other roles have no accordion or persistent scrollbar. On short viewports the central menu may overflow; mobile menu opens/closes separately. Role guard and server permissions remain intact.

## Verification and intentional differences

See [UI-V2.1-VERIFICATION.md](../verification/UI-V2.1-VERIFICATION.md) and historical [V1014-VERIFICATION.md](../verification/V1014-VERIFICATION.md).

- No backend, migration, initialization, deployment or dependency changes. V1014 remains the schema version.
- Repeated authenticated demonstration banners, duplicate dashboard account/technical cards, unsupported language selector, fictitious phone/email and duplicate wizard sidebar removed. A short independent-project disclosure remains on public footer, login/register, About/Privacy/Terms and the FAQ's explicit question.
- No anonymous support submissions, public lookup of private complaint data, or public staff registration.
- Actual counts from dashboard/SLA/report APIs replace sample figures; no fabricated monthly/due-today figures, maps or charts. Aggregate CSV excludes officer email/team rows; team workload stays in authorized manager view.
- Optional browser alerts remain generic and session-local; no real SMS/email or background delivery. Password reset delivery is dev/test only. Profile saves preserve existing language preference.
- No malware scanning, scalable storage, persisted complaint draft, map pin, scoped SLA authoring, dynamic permissions, advanced analytics, or DEC-025 manager resolution-review approval. Existing attachment and closure behavior unchanged.
- Actual rendering on Windows/mobile and final owner acceptance are still required; jsdom interaction tests are not a visual-browser certification.

## Frame-by-frame status

| Frame | Title | Status | Slice | Notes |
|---|---|---|---|---|
| **01 - Design Foundations** | | | | |
| FND-01 | Design system — colours, type, shell | Implemented | Shared foundation | Design tokens and component styles ported to `src/index.css` |
| FND-02 | Spacing, radius, shadows, icons, breakpoints | Partial | Shared foundation | Tokens are in CSS; no separate token documentation page |
| FND-03 | Buttons, inputs, status and priority | Partial | Shared foundation | Buttons, fields, pills and status styling are in CSS |
| FND-04 | Tables, modals, toasts, tabs, pagination | Partial | Shared foundation | Tables, modal, banners and tabs are in CSS and components |
| **02 - Shared Components** | | | | |
| SHR-01 | Application shell anatomy | Implemented | Shared foundation | Pinned brand/dashboard and account; central overflow, independent admin groups, mobile menu, one persistent shell. |
| SHR-02 | Notifications and profile menus | Implemented | 11 Notifications | Topbar unread badge, accessible avatar menu and shared account tabs. |
| SHR-03 | Workspace selector | Implemented | Workspace selector (with multi-role) | Workspace chooser for authorized multi-role accounts; server scope checks still apply. |
| SHR-04 | UI states · loading, empty, validation, upload | Partial | Shared foundation | UI-001/004/005 shown on real screens; no shared state components yet |
| SHR-05 | UI states · access, errors, session | Partial | Shared foundation | UI-007 (forbidden) and UI-009 (network) on real screens; no dedicated 401/404/500 pages |
| SHR-06 | UI states · success, confirmation, concurrent update | Partial | Shared foundation | Success banners, confirmation dialogs and version-conflict refresh; not all screens use these patterns. |
| SHR-07 | Browser alerts — all roles | Implemented | Shared account | Explicit opt-in and generic lock-screen notice while portal open; no SMS/email/background push. |
| SHR-08 | Change password — all roles | Implemented | Shared account | Current/new/confirm validation; existing API invalidates sessions; signs out. |
| SHR-09 | Session revocation confirmation | Implemented | Shared account | Explicit confirmation for one/all sessions; current revocation signs out. |
| **03 - Public Website and Authentication** | | | | |
| PUB-001 | Landing page | Implemented | Public website (added after slice 5) | Live catalogue preview, one tracking action, submit/login and registration links; disclosure in public footer. |
| PUB-002 | About the portal | Implemented | Public website (added after slice 5) | `AboutPage` |
| PUB-004 | Combined service directory (PUB-003 alias) | Implemented | Public website (added after slice 5) | Combined service directory at /services; /categories redirects to same page. |
| PUB-005 | How it works | Implemented | Public website (added after slice 5) | Describes complaint lifecycle, evidence and business-hour SLA tracking. |
| PUB-006 | Help & support | Implemented | Public website (added after slice 5) | Help & support with signed-in tickets and replies; no fictitious contacts or anonymous form. |
| PUB-007 | FAQ page | Implemented | Public website (added after slice 5) | `FaqPage` (expandable answers) |
| PUB-008 | Privacy page | Implemented | Public website (added after slice 5) | `PrivacyPage` |
| PUB-009 | Terms page | Implemented | Public website (added after slice 5) | `TermsPage` |
| AUTH-001 | Citizen registration (PUB-011) | Implemented | 3 Authentication | `RegisterPage`. Mobile number optional (backend decision); Terms and Privacy links are wired; acceptance is not stored server-side |
| AUTH-001B | Registration — validation states | Implemented | 3 Authentication | Client and server validation states |
| AUTH-002 | Registration success | Implemented | 3 Authentication | `RegisterSuccessPage` |
| AUTH-003 | Login (PUB-010) | Implemented | 3 Authentication | Login with password visibility and Forgot password link; fixed-length sessions. |
| AUTH-003B | Login — error and loading states | Implemented | 3 Authentication | Invalid, locked, loading, network and field-error states |
| AUTH-004 | Role / workspace resolution | Implemented | 3 Authentication (remainder) | Select one of the roles returned by the authenticated account; no role elevation. |
| AUTH-005 | Forgot password | Partial | 3 Authentication (remainder) | Local demo/test reset request; hosted delivery intentionally disabled until real email adapter. |
| AUTH-005B | Forgot password — request sent | Partial | 3 Authentication (remainder) | Generic accepted response for local demo; production delivery remains pending. |
| AUTH-006 | Reset password | Partial | 3 Authentication (remainder) | Single-use 30-minute reset token, password policy and invalidation of sessions; local demo/test only. |
| AUTH-006B | Reset password — invalid or expired link | Partial | 3 Authentication (remainder) | Invalid/expired token error; reset delivery is local demo/test only. |
| AUTH-007 | Access denied | Implemented | 3 Authentication | `RoleRoute` access-denied card inside the shell |
| AUTH-008 | Session expired | Partial | 3 Authentication (remainder) | Session end redirects to Log in; the dedicated “session ended” frame is not built |
| AUTH-009 | Logout / signed out | Implemented | 3 Authentication | `SignedOutPage` |
| AUTH-010 | Session and device management (decision required) | Implemented | 3 Authentication (remainder) | Account settings > Active sessions; revoke individual/all sessions with confirmation. No device fingerprint/name. |
| AUTH-011 | Password recovery unavailable — hosted | Implemented | Authentication | Disabled delivery state and return to sign-in; local demo outbox unchanged. |
| **04 - Citizen Portal** | | | | |
| CIT-001 | Citizen dashboard | Partial | 13 Dashboards | Live owner-scoped counts, recent complaints, quick actions and support; sample KPI breakdown not fabricated. |
| CIT-002 | New complaint · 1 Category | Implemented | 5 Complaint submission | `CategoryStep`: category cards with sample subcategories from the live catalogue |
| CIT-003 | New complaint · 2 Details | Implemented | 5 Complaint submission | `DetailsStep`: subcategory-driven questions, guidance text and emergency guidance |
| CIT-003B | New complaint · 2 Details — validation | Implemented | 5 Complaint submission | Client validation; server field errors send the user back to the right step |
| CIT-004 | New complaint · 3 Location | Implemented | 5 Complaint submission | `LocationStep`: ward, locality, street or landmark, postal code. District and municipality omitted (one demo district); no map pin |
| CIT-005 | New complaint · 4 Attachments | Implemented | 10 Attachments | Optional multi-file selection before review; upload begins only after complaint acceptance, within limits. |
| CIT-006 | New complaint · 5 Review | Implemented | 5 Complaint submission | Review confirmation, edit links and selected evidence count. Draft persistence not included. |
| CIT-007 | Submission success | Implemented | 5 Complaint submission | Reference copy/fallback, department, status, evidence and Track this complaint link. |
| CIT-007B | Submission success — attachment failed | Implemented | 5 Complaint submission | Per-file failure/readable status and independent idempotent retry; successful complaint is preserved. |
| CIT-008 | My complaints | Implemented | 9 Citizen tracking | Paginated owner-scoped list; reference/title search, status and category filters. |
| CIT-008B | My complaints — empty and no results | Implemented | 9 Citizen tracking | Empty list, no search results, error and retry states. |
| CIT-009 | Complaint details and tracking | Implemented | 9 Citizen tracking | Tracking, SLA, managed attachments, conversation, formal clarification, resolution, feedback, closure schedule and reopen. |
| CIT-010 | Complaint timeline | Implemented | 9 Citizen tracking | Chronological public status history; actor IDs and private reasons omitted. |
| CIT-011 | Complaint conversation | Implemented | 9 Citizen tracking | Owner-scoped public conversation, paginated messages and send form. Private staff notes never included. |
| CIT-012 | Clarification response | Implemented | 9 Citizen tracking | Citizen replies to open clarification; due date and question shown; status restored by the server. |
| CIT-013 | Reopen complaint | Implemented | 9 Citizen tracking | Reason dialog, version check, 14-day/two-citizen-reopening policy, new resolution cycle. |
| CIT-013B | Reopen — not eligible | Implemented | 9 Citizen tracking | Ineligible reopening hidden with explanatory text and server-side conflict response. |
| CIT-014 | Feedback | Implemented | 14 Feedback | Rating 1–5 and optional comment, once per resolution cycle. |
| CIT-015 | Citizen profile | Implemented | Profile pages (not scheduled) | Account settings > Profile, password, sessions, alerts. Unsupported language selector removed; stored preference preserved. |
| CIT-016 | Notifications | Implemented | 11 Notifications | Shared role inbox with unread filter, mark read and mark all read. |
| CIT-017 | Review resolution and confirm closure | Implemented | Citizen closure | Resolution evidence, feedback/reopen eligibility, real schedule/paused/no-schedule. |
| CIT-019 | Confirm closure — confirmation and result | Implemented | Citizen closure | Versioned closure confirmation within complaint detail; refresh and success state. |
| CIT-020 | Complaint closed — success | Implemented | Citizen closure | Closed status and feedback/reopen eligibility in detail; not separate route. |
| CIT-018 | Private support requests | Implemented | Support | Signed-in support form, ticket history, private reply. |
| **05 - Officer Portal** | | | | |
| OFF-001 | Officer dashboard and work queue | Partial | 13 Dashboards | Assigned counts, recent complaints, live SLA warning/breach/escalation counts and queue actions; no invented due-today/monthly counts. |
| OFF-002 | Assigned complaints queue | Partial | 6 Routing and queue | Current-assignee queue, priority, filters and pagination; separate SLA watch, date filters pending. |
| OFF-003 | Complaint workspace | Implemented | 8 Officer workflow | Workspace with conversation, notes, clarification, rejection, resolution, SLA and private evidence. |
| OFF-003B | Complaint workspace — citizen replied (resume work) | Implemented | 8 Officer workflow | Formal citizen reply restores the prior assigned/in-progress status; conversation and notification show the reply. |
| OFF-004 | Start work (confirmation) | Implemented | 8 Officer workflow | Start-work confirmation, version conflict handling and role-restricted transition. |
| OFF-005 | Public update (conversation) | Implemented | 8 Officer workflow | Public message posting with citizen-visible conversation and in-app notice. |
| OFF-006 | Internal notes | Implemented | 8 Officer workflow | Separate staff-only notes; citizen reads and writes blocked. |
| OFF-007 | Request clarification | Implemented | 8 Officer workflow | Versioned clarification request/reply or reasoned resume; configured resolution clock pause. |
| OFF-008 | Resolution form | Partial | 8 Officer workflow | Summary/action resolution form and SLA outcome; evidence in separate workspace panel. |
| OFF-009 | Resolution evidence upload | Implemented | 10 Attachments | Staff evidence with citizen-visible/internal choice, context, private download, SHA-256 and image metadata cleanup. |
| OFF-010 | Work history | Partial | 8 Officer workflow | Paginated past assignment metadata; no former-assignee access to current complaint detail. |
| OFF-011 | Officer notifications | Implemented | 11 Notifications | Shared paginated role inbox, read controls and complaint links. |
| OFF-012 | Officer profile | Implemented | Profile pages (not scheduled) | Shared account tabs; own profile and password; managed role/department read-only. |
| OFF-SLA | Officer SLA watch | Implemented | SLA monitoring | Assigned-only state filters, deadlines and links. |
| **06 - Department Manager Portal** | | | | |
| MGR-001 | Manager dashboard | Partial | 13 Dashboards | Department totals, workload and real SLA counts; separate reports and workload; no invented chart or percentages. |
| MGR-002 | Department queue | Partial | 6 Routing and queue | Department-scoped status, priority, category and assignment filters; separate SLA watch; date filters pending. |
| MGR-003 | Complaint review | Implemented | 7 Assignment | Review, reject, request clarification, inspect SLA and evidence; scoped audit. |
| MGR-004 | Assign complaint | Partial | 7 Assignment | Eligible officer choice and transactional assignment; dedicated assignment dialog lacks full workload/SLA context. |
| MGR-005 | Reassign complaint | Partial | 7 Assignment | Reasoned reassignment and preserved history; separate SLA view. |
| MGR-006 | Priority override | Implemented | 7 Assignment | Versioned, reasoned priority override recalculates from frozen policy and original cycle start. |
| MGR-007 | SLA monitoring | Implemented | 12 SLA monitoring | Department-scoped response/resolution states, deadlines, warning/breach filters and escalation level. |
| MGR-008 | Escalation management | Implemented | 12 SLA monitoring | Automatic escalation plus reasoned manual escalation to next level; duplicate events prevented. |
| MGR-009 | Resolution review (DEC-025 · decision required) | Not started | 8 Officer workflow (DEC-025, not in MVP) |  |
| MGR-010 | Officer workload | Implemented | 7 Assignment | Dedicated Team workload at /manager/reports?view=team, active/waiting/resolved counts across all dates, complaint register link. |
| MGR-011 | Department reports | Implemented | 13 Dashboards | Dedicated period-filtered reports and summary CSV; no personal data in aggregate export. |
| MGR-012 | Manager notifications | Implemented | 11 Notifications | Shared department role inbox, unread filter and read controls. |
| MGR-013 | Manager profile | Implemented | Profile pages (not scheduled) | Shared account settings tabs, own profile, password, sessions and browser alerts. |
| MGR-014 | Manager conditional workflow actions | Implemented | Assignment | Role/state-appropriate clarification, reject, resume, priority, allocation, escalation. |
| **07 - Super Admin Portal** | | | | |
| ADM-001 | Admin dashboard | Partial | 13 Dashboards | Live global counts and categories, SLA monitoring and admin quick links; no mock stats or developer diagnostics. |
| ADM-002 | User management | Implemented | User and role management (not in MVP slice list) | Paginated/searchable account list including citizens, staff creation, activation and deactivation. |
| ADM-003 | Create staff account | Partial | User and role management (not in MVP slice list) | Officer/manager creation and department checks; display name via profile, demo-only reset delivery. |
| ADM-004 | Edit user (activate / deactivate) | Implemented | User and role management (not in MVP slice list) | Activation/deactivation with protected superadmin and active-assignment guards; session invalidation. |
| ADM-005 | Role management | Partial | User and role management (not in MVP slice list) | Change single-role officer/manager role and department; fixed role definitions, not arbitrary permissions. |
| ADM-006 | Department management | Implemented | 4 Admin catalogue | `AdminDepartmentsPage`. STAFF and ROUTING columns omitted (API does not return counts) |
| ADM-007 | Category management | Implemented | 4 Admin catalogue | `AdminCategoriesPage` with default department |
| ADM-008 | Subcategory management | Implemented | 4 Admin catalogue | `AdminSubcategoriesPage`. Edit opens in a modal instead of a side panel |
| ADM-009 | Routing configuration | Implemented | 4 / 6 Catalogue and routing | Category default, effective-dated subcategory/area rules, overlap checks, retire and preview route. |
| ADM-010 | Priority policy configuration | Implemented | 12 SLA monitoring | Versioned configuration of priority baseline, answers/uplifts and cap; audit/history. |
| ADM-011 | SLA policy configuration | Partial | 12 SLA monitoring | Versioned default SLA policies and business calendar/holidays; scoped/future policy authoring pending. |
| ADM-012 | Audit logs | Implemented | Audit and oversight (not in MVP slice list) | Read-only audit list with event, outcome and resource-ID filters, pagination and trace IDs; no sensitive details. |
| ADM-013 | Notification settings — templates | Implemented | 11 Notifications | Notification settings > Templates and Automatic closure tabs; versioned labels and fixed in-app recipients. |
| ADM-014 | Global complaint access (audited) | Implemented | Audit and oversight (not in MVP slice list) | Audited global list/detail, exceptional actions and departmental reroute with reason and optimistic version. |
| ADM-015 | Admin profile | Implemented | Profile pages (not scheduled) | Shared account settings tabs, own profile, password, sessions and alerts. |
| ADM-016 | Automatic closure settings | Implemented | Notification settings | Separate settings tab; versioned save, validated review gap and pause switch. |
| ADM-017 | Support request management | Implemented | Support | Admin open/all ticket views and private replies. |
| ADM-018 | Audited department reroute | Implemented | Oversight | Required reason, versioned reroute; history and scope preserved. |
| ADM-019 | Platform reports and SLA monitoring | Implemented | Reporting | Aggregate CSV without staff emails, period filter and authorized summaries. |
| ADM-020 | Platform SLA watch | Implemented | SLA monitoring | Cross-department SLA states, escalation and audited detail flow. |
| ADM-021 | Admin notifications | Implemented | Notifications | Own admin in-app inbox; shared unread count. |
| ADM-022 | Audited admin complaint detail | Implemented | Oversight | Existing reason-gated global details and exceptional role/state-restricted actions. |
| **08 - Responsive Designs** | | | | |
| RSP-01 | Public website — mobile | Reference | Design reference | Responsive or journey reference — no screen of its own |
| RSP-02 | Authentication — mobile | Reference | Design reference | Responsive or journey reference — no screen of its own |
| RSP-03 | Citizen complaint wizard — mobile | Reference | Design reference | Responsive or journey reference — no screen of its own |
| RSP-04 | Citizen portal — mobile | Reference | Design reference | Responsive or journey reference — no screen of its own |
| RSP-05 | Notifications and menus — mobile | Reference | Design reference | Responsive or journey reference — no screen of its own |
| RSP-06 | Officer portal — mobile | Reference | Design reference | Responsive or journey reference — no screen of its own |
| RSP-07 | Department manager — mobile | Reference | Design reference | Responsive or journey reference — no screen of its own |
| RSP-08 | Super admin — mobile | Reference | Design reference | Responsive or journey reference — no screen of its own |
| RSP-09 | Tablet layouts (768 px) | Reference | Design reference | Responsive or journey reference — no screen of its own |
| RSP-10 | Mobile evidence, review and receipt | Reference | Design reference | Responsive reference; needs real-browser viewport review. |
| RSP-11 | Mobile support, alerts and session security | Reference | Design reference | Responsive reference; phone permission behavior needs device review. |
| **09 - Prototype User Journeys** | | | | |
| JRN-00 | Main application flow | Reference | Design reference | Responsive or journey reference — no screen of its own |
| JRN-A | Journey A · Citizen submits and tracks a complaint | Reference | Design reference | Responsive or journey reference — no screen of its own |
| JRN-B | Journey B · Officer resolves a complaint | Reference | Design reference | Responsive or journey reference — no screen of its own |
| JRN-C | Journey C · Department manager assigns and monitors | Reference | Design reference | Responsive or journey reference — no screen of its own |
| JRN-D | Journey D · Super admin configures the platform | Reference | Design reference | Responsive or journey reference — no screen of its own |
| JRN-L | Complaint lifecycle and status ownership | Reference | Design reference | Responsive or journey reference — no screen of its own |
| JRN-CHECK | Login-to-logout design acceptance | Reference | Design reference | Four-role API smoke and frontend role journey tests; manual browser/device acceptance still needed. |
