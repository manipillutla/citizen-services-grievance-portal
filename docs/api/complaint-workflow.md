# Complaint workflow API (V1003)

All paths have prefix `/api/v1`. Send a valid bearer access token; role and active department are checked against current database records. UUIDs are complaint, officer and department IDs; the authenticated actor ID is not accepted in request bodies. Error responses follow the existing problem+json contract.

| Method | Path | Role / scope | Result |
|---|---|---|---|
| GET | /complaints/mine | Citizen, own complaints | QueuePage |
| GET | /work-queue/mine | Officer, current assignments in active department | QueuePage |
| GET | /departments/{id}/queue | Manager, own active department | QueuePage |
| GET | /complaints/{id} | Citizen owner, current officer, department manager, audited Super Admin | Detail |
| GET | /complaints/by-reference/{reference} | Same as details | Detail |
| GET | /complaints/{id}/history | Same as details; public timeline | HistoryItem[] |
| GET | /departments/{id}/officers | Own-department manager or Super Admin | Officer[] |
| POST | /complaints/{id}/assignments | Own-department manager or Super Admin | Detail |
| POST | /complaints/{id}/assign | Alias of assignments | Detail |
| POST | /complaints/{id}/transitions | Current officer or citizen owner, restricted transitions | Detail |
| POST | /complaints/{id}/resolve | Current officer | Detail |
| GET | /admin/staff | Super Admin | StaffPage |
| POST | /admin/staff | Super Admin | Staff (201) |

Queue query parameters: `page` (0-based, default 0), `size` (1–100, default 20), `q` (up to 100 chars, case-insensitive substring reference or title), `status`, `categoryId`. Officer and manager queues also accept `priority` (LOW, NORMAL, HIGH, URGENT); manager queue accepts `unassigned=true/false`. Results return `items, page, size, hasNext`. Status is the existing complaint-status enum. Complaint detail/history/assign/transition and officer list accept `view` to select an authorized role, such as MANAGER, without granting a role.

Queue item: `id, referenceNumber, title, status, priority, categoryId, categoryName, departmentName, submittedAt, updatedAt, version`. Staff views additionally return `assigneeId, assigneeEmail, assignedAt` when available. Citizen responses omit staff identifiers. Detail adds `complaint` (queue item), `description, serviceLocation, subcategoryName, priorityReason, resolutionSummary, resolutionAction, resolvedAt`. History item: `fromStatus, toStatus, publicNote, createdAt`; absent optional values are omitted. Eligible officer: `id, email`.

## Mutation examples

Assignment: `{"officerId":"<officer UUID>","version":0,"reason":"Optional for initial manager assignment"}`.
Reassignment requires a reason of up to 500 characters; every Super Admin assignment requires one. Existing assignment is ended rather than deleted. Reassignment valid from ASSIGNED or IN_PROGRESS; the new status is ASSIGNED. Initial assignment normally follows UNDER_REVIEW. SLA reset is not performed.

Start work: `{"version":1,"status":"IN_PROGRESS","publicNote":"Optional update"}`.

Resolve: `{"version":2,"summary":"Pothole repaired","actionTaken":"Filled and resurfaced damaged road section."}`. Both fields are required (500 and 1000 characters maximum).

Citizen confirmation: `{"version":3,"status":"CLOSED"}` after RESOLVED.

Always use the version returned by latest detail. Stale versions, invalid transitions and same-officer reassignment produce 409. Unauthenticated access returns 401; missing role/active department returns 403; an inaccessible complaint returns 404 to prevent existence disclosure. Invalid inputs or ineligible officers return 400. Complaint writes, status history, assignment history and audit are transactional.

## Staff provisioning

Admin creates a staff account using `{"email":"officer@example.test","password":"<unique strong password>","role":"OFFICER","departmentId":"<active department UUID>"}`. Role can only be OFFICER or MANAGER. Email is normalized and unique. Password uses the existing BCrypt and password policy; no password or hash is returned. Staff role and membership, user creation, and audit occur together. GET accepts page and size with the same bounds. Staff records contain id, email, role, departmentId, departmentName, accountStatus. Duplicate email returns 409. Citizen registration still creates only citizens, and a Super Admin is never created through this endpoint.

## Communication, clarification and follow-up

All endpoints are under /api/v1; specify view=CITIZEN, OFFICER, MANAGER or SUPER_ADMIN where supported. Current database membership and complaint scope are checked even when JWT contains the role. Public conversation and internal notes have separate tables and endpoints.

| Method | Path | Scope / body |
|---|---|---|
| GET | /complaints/{id}/messages?page=0 | Scoped roles; up to 50 newest messages and the open clarification |
| POST | /complaints/{id}/messages | Citizen owner / current officer / department manager; body (1–2000 chars), open complaint |
| GET | /complaints/{id}/internal-notes?page=0 | Current officer, department manager, audited Super Admin; never citizen |
| POST | /complaints/{id}/internal-notes | Current officer / department manager; body |
| POST | /complaints/{id}/clarification | Manager UNDER_REVIEW or officer ASSIGNED/IN_PROGRESS; version, body, optional dueDate (ISO date) |
| POST | /complaints/{id}/clarification/reply | Owner citizen, WAITING_FOR_CITIZEN; version, body |
| POST | /complaints/{id}/clarification/resume | Scoped officer/manager, WAITING_FOR_CITIZEN; version, public reason in body |
| POST | /complaints/{id}/reject | Manager UNDER_REVIEW or assigned officer IN_PROGRESS; version, reasonCode, explanation (max 500) |
| POST | /complaints/{id}/reopen | Owner citizen or scoped manager/Super Admin; version, reason (max 500) |
| GET | /complaints/{id}/resolutions | Scoped roles; previous completed resolution cycles |
| GET | /complaints/{id}/feedback | Citizen owner; current cycle and eligibility |
| POST | /complaints/{id}/feedback | Citizen owner; version, rating 1–5, optional comment (max 1000) |
| GET | /notifications?unread=false&page=0&size=20 | Current active account inbox; no other recipient input |
| POST | /notifications/{id}/read | Recipient only, idempotent; 204 |
| POST | /notifications/read-all | Current account; 204 |
| GET | /dashboard?view=ROLE | Role-derived counts, recent records and applicable workload/account/department/category summaries |
| GET | /admin/complaints | Super Admin; paginated audited global search |
| GET | /admin/audit?page=0 | Active Super Admin; optional exact event, outcome and resourceId filters, metadata only |

Manager/Super Admin can also POST /complaints/{id}/transitions?view=ROLE with status CLOSED and nonblank publicNote as the closing reason when RESOLVED. Citizen confirmation still needs only the expected version/status.

Rejection reason-code choices (demo defaults for owner review): OUTSIDE_JURISDICTION, DUPLICATE, INSUFFICIENT_INFORMATION, INVALID_COMPLAINT, OTHER. Rejection is terminal. Clarification records preserve previous status and restore it, or UNDER_REVIEW when unassigned. Formal transitions lock complaint row and require matching version. Reopening increments resolution cycle, archives prior resolution, ends active assignment, clears current assignee and resets current resolution fields; citizen policy is 14 days from resolution, max two citizen reopenings. Exceptional staff reopening needs a reason. SLA timers are implemented beginning with V1004; clarification pause and reopening create the configured SLA behavior.

Notifications are in-app only: writes occur in the business transaction; previews contain event/reference, not complaint content. A user who loses complaint access may still have an old notification, but following its link returns access-denied/not-found. Audit list omits reasons/details and sensitive payloads.

## V1004–V1010 API extensions

All paths below are relative to /api/v1. Existing endpoints remain unchanged except new response fields and tightened security checks.

| Method | Path | Scope / input |
|---|---|---|
| GET | /complaints/{id}/sla?view=ROLE | Scoped current-cycle deadlines, states, pauses and escalation level; legacy tracking flagged |
| GET | /sla/monitor?view=ROLE&filter=ALL&page=0 | Officer/current assignment, manager/department, Super Admin/global; APPROACHING, BREACHED, ESCALATED, PAUSED filters |
| POST | /complaints/{id}/priority | Manager; version, priority, reason |
| POST | /complaints/{id}/sla/escalate | Manager; version, reason |
| GET | /admin/sla/config | Admin; default SLA policies and current calendar |
| PUT | /admin/sla/policies/{id} | Admin; version, responseMinutes, resolutionMinutes, pauseOnWaiting, warningPercent, level2Percent |
| PUT | /admin/sla/calendar | Admin; version, zone, workingDays, opening, closing, holidays |
| GET/POST | /complaints/{id}/attachments?view=ROLE | Scoped list; multipart file and Idempotency-Key for eligible citizen/assigned officer |
| GET | /complaints/{id}/attachments/{attachment}/download?view=ROLE | Scoped private binary download, no cache |
| GET/PUT | /me/profile | Current account; editable display name, phone and citizen address/language |
| POST | /me/password | Current account; currentPassword, newPassword; invalidates existing sessions |
| GET | /admin/accounts | Admin; paginated/searchable account list |
| POST | /admin/accounts/{id}/status | Admin; activate/deactivate with protected-account and active-assignment rules |
| POST | /admin/accounts/{id}/staff-role | Admin; change single-role officer/manager and active department |
| GET | /admin/priority-policies/config | Admin configuration list |
| PUT | /admin/priority-policies/config/{id} | Admin; optimistic version and policy fields |
| GET/POST | /admin/routing-rules | Admin list/create effective-dated scoped routing |
| POST | /admin/routing-rules/{id}/retire | Admin; retire instead of delete |
| GET | /admin/routing-rules/test | Admin; category/subcategory and optional area preview |
| POST | /complaints/{id}/reroute | Admin; version, departmentId, reason |
| GET | /reports/summary?view=ROLE | Manager/department or admin/global date-period aggregate and current workload |
| GET | /work-queue/history?page=0 | Officer's previous assignment metadata |
| GET | /auth/password-reset/status | Public; whether demo reset available |
| POST | /auth/password-reset/request | Public; email, generic response when enabled |
| POST | /auth/password-reset/confirm | Public; reset token and new password |
| GET | /admin/demo-mail | Admin local demo/test only; reset outbox |

Use current OpenAPI generated at /v3/api-docs for exact method/payload schemas. Policy and calendar snapshots are frozen per complaint; priority override recalculates against the frozen target and original cycle start. Department reroute ends assignment and returns eligible active complaint to UNDER_REVIEW, without resetting SLA. Current account generation and active role membership are checked on each JWT-authenticated request.

## Pending / operational scope

Real mail delivery and template management, pre-submission attachment step, malware scanning and retention, automatic closure/reminders, advanced report export, device management, public contact form, arbitrary scoped SLA configuration and visual parity. See the release verification and UI coverage documents.


## V1011–V1014 additions

All paths below relative to /api/v1.

| Method | Path | Scope / purpose |
|---|---|---|
| GET | /complaints/{id}/closure-schedule?view=ROLE | Scoped resolution schedule, 204 if none; effective earliest close and current switch |
| GET | /admin/notification-settings | Admin only; templates and closure policy |
| PUT | /admin/notification-settings/templates/{event} | Admin; version, label (max 100, single-line) |
| PUT | /admin/notification-settings/closure | Admin; version, enabled, reminderDays, closureDays |
| GET | /notifications/unread-count | Current signed-in user; only unread count |
| GET | /me/sessions | Own active session families, timestamps and current flag |
| DELETE | /me/sessions/{family} | Own session only, immediately invalidates access/refresh |
| POST | /me/sessions/sign-out-all | Increments session generation, invalidates all own sessions |
| GET/POST | /support | Signed-in own paginated requests; create with subject/body, max three/day |
| GET | /admin/support?open=true&page=0 | Audited Super Admin-only inbox |
| POST | /admin/support/{ticket}/reply | Admin only, version and response; closes ticket exactly once |

Existing attachment POST multipart accepts optional visibility (CITIZEN_VISIBLE or INTERNAL, INTERNAL only for assigned officer) and context (SUBMISSION/MESSAGE/RESOLUTION, role appropriate). Citizen cannot list/download internal evidence. Stored bytes are hashed and new images decoded/re-encoded with a pixel cap. PDF scanned status is NOT_SCANNED. A default 100 MiB global demo payload limit supplements the per-file/per-complaint limits.

Automatic closure uses new resolution schedule, actual in-app reminder plus at least two days' review, row locking, version/status history and audit. Manual close and reopen cancel the prior schedule. Access JWTs carry family ID and session generation; previous JWTs without family ID must refresh. The browser notification worker is not a push subscription or SMS service. CSV export operates client-side on already authorized aggregate report data.

Generated OpenAPI at /v3/api-docs provides exact schemas.
