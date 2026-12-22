# UI coverage against the design pack

Visual source of truth: [`CivicConnect_Figma_Design_Pack.html`](CivicConnect_Figma_Design_Pack.html) (frame IDs below). What to build and in which order: SRS, Detailed Development Plan section 19 and the Blueprint.

**What “Implemented” means here.** React code exists, follows the frame, and is covered by unit tests that fake the server. It has **not** yet been tried in a browser against the real backend and has not been compared pixel by pixel with the frame. “Verified” is reserved for that.

## Summary

- Frames in the pack: **110** (15 are responsive or journey references, so 95 are screens or components).
- **Implemented: 12** · Partial: 12 · API ready but UI not built: 3 · Not started: 68.
- Share of screens with working UI (partial counted as half): about **19%** of 95.

### By Figma page

| Figma page | Frames | Implemented | Partial | API ready | Not started | Reference |
|---|---:|---:|---:|---:|---:|---:|
| 01 - Design Foundations | 4 | 1 | 3 | 0 | 0 | 0 |
| 02 - Shared Components | 6 | 1 | 3 | 0 | 2 | 0 |
| 03 - Public Website and Authentication | 23 | 7 | 1 | 0 | 15 | 0 |
| 04 - Citizen Portal | 21 | 0 | 1 | 3 | 17 | 0 |
| 05 - Officer Portal | 13 | 0 | 1 | 0 | 12 | 0 |
| 06 - Department Manager Portal | 13 | 0 | 1 | 0 | 12 | 0 |
| 07 - Super Admin Portal | 15 | 3 | 2 | 0 | 10 | 0 |
| 08 - Responsive Designs | 9 | 0 | 0 | 0 | 0 | 9 |
| 09 - Prototype User Journeys | 6 | 0 | 0 | 0 | 0 | 6 |

### By MVP slice (Detailed Plan section 19)

| Slice | Frames | Implemented | Partial | API ready | Not started |
|---|---:|---:|---:|---:|---:|
| 3 Authentication | 7 | 7 | 0 | 0 | 0 |
| 3 Authentication (remainder) | 7 | 0 | 1 | 0 | 6 |
| 4 / 6 Catalogue and routing | 1 | 0 | 1 | 0 | 0 |
| 4 Admin catalogue | 3 | 3 | 0 | 0 | 0 |
| 5 Complaint submission | 8 | 0 | 0 | 3 | 5 |
| 6 Routing and queue | 2 | 0 | 0 | 0 | 2 |
| 7 Assignment | 5 | 0 | 0 | 0 | 5 |
| 8 Officer workflow | 8 | 0 | 0 | 0 | 8 |
| 8 Officer workflow (DEC-025, not in MVP) | 1 | 0 | 0 | 0 | 1 |
| 9 Citizen tracking | 8 | 0 | 0 | 0 | 8 |
| 10 Attachments | 2 | 0 | 0 | 0 | 2 |
| 11 Notifications | 5 | 0 | 0 | 0 | 5 |
| 12 SLA monitoring | 4 | 0 | 0 | 0 | 4 |
| 13 Dashboards | 5 | 0 | 4 | 0 | 1 |
| 14 Feedback | 1 | 0 | 0 | 0 | 1 |
| Audit and oversight (not in MVP slice list) | 2 | 0 | 0 | 0 | 2 |
| Profile pages (not scheduled) | 4 | 0 | 0 | 0 | 4 |
| Public website (not in MVP slice list) | 9 | 0 | 0 | 0 | 9 |
| Shared foundation | 8 | 2 | 6 | 0 | 0 |
| User and role management (not in MVP slice list) | 4 | 0 | 0 | 0 | 4 |
| Workspace selector (with multi-role) | 1 | 0 | 0 | 0 | 1 |

## Where the code differs from the frames

- **Login:** no “Forgot password?” link and no “Keep me signed in” (password reset needs the email outbox; sessions are fixed-length). Show/Hide password is included.
- **Registration:** mobile number is optional (the frame marks it required) because the backend treats it as optional and unverified. The terms checkbox is required in the form but the acceptance is not stored.
- **Sidebar:** every menu item from the frames is present. Items whose screens are not built are dimmed with a “Soon” tag instead of linking.
- **Top bar:** the notifications bell is shown disabled; there is no profile dropdown or workspace selector yet.
- **Departments:** the STAFF and ROUTING columns are omitted because the API does not return those counts.
- **Subcategories:** editing opens in a modal rather than the side panel shown in ADM-008.
- **Dashboards:** CIT-001, OFF-001, MGR-001 and ADM-001 are one placeholder page until complaint data and reports exist.
- **Mobile:** the sidebar becomes a slide-in menu under 900 px and the sign-in split screen collapses to the card. The mobile frames (RSP-01…08) were not matched in detail.

## Frame-by-frame status

| Frame | Title | Status | Slice | Notes |
|---|---|---|---|---|
| **01 - Design Foundations** | | | | |
| FND-01 | Design system — colours, type, shell | Implemented | Shared foundation | Design tokens and component styles ported to `src/index.css` |
| FND-02 | Spacing, radius, shadows, icons, breakpoints | Partial | Shared foundation | Tokens are in CSS; no separate token documentation page |
| FND-03 | Buttons, inputs, status and priority | Partial | Shared foundation | Buttons, fields, pills and status styling are in CSS |
| FND-04 | Tables, modals, toasts, tabs, pagination | Partial | Shared foundation | Tables, modal, banners and tabs are in CSS and components |
| **02 - Shared Components** | | | | |
| SHR-01 | Application shell anatomy | Implemented | Shared foundation | `layout/AppShell.tsx`: role sidebar, breadcrumb, user chip. No profile menu or workspace selector yet |
| SHR-02 | Notifications and profile menus | Not started | 11 Notifications |  |
| SHR-03 | Workspace selector | Not started | Workspace selector (with multi-role) |  |
| SHR-04 | UI states · loading, empty, validation, upload | Partial | Shared foundation | UI-001/004/005 shown on real screens; no shared state components yet |
| SHR-05 | UI states · access, errors, session | Partial | Shared foundation | UI-007 (forbidden) and UI-009 (network) on real screens; no dedicated 401/404/500 pages |
| SHR-06 | UI states · success, confirmation, concurrent update | Partial | Shared foundation | UI-012 success banners; no confirmation dialogs or concurrent-update handling yet |
| **03 - Public Website and Authentication** | | | | |
| PUB-001 | Landing page | Not started | Public website (not in MVP slice list) |  |
| PUB-002 | About the portal | Not started | Public website (not in MVP slice list) |  |
| PUB-003 | Services page | Not started | Public website (not in MVP slice list) |  |
| PUB-004 | Complaint categories | Not started | Public website (not in MVP slice list) |  |
| PUB-005 | How it works | Not started | Public website (not in MVP slice list) |  |
| PUB-006 | Contact page | Not started | Public website (not in MVP slice list) |  |
| PUB-007 | FAQ page | Not started | Public website (not in MVP slice list) |  |
| PUB-008 | Privacy page | Not started | Public website (not in MVP slice list) |  |
| PUB-009 | Terms page | Not started | Public website (not in MVP slice list) |  |
| AUTH-001 | Citizen registration (PUB-011) | Implemented | 3 Authentication | `RegisterPage`. Mobile number optional (backend decision); terms checkbox is not stored server-side |
| AUTH-001B | Registration — validation states | Implemented | 3 Authentication | Client and server validation states |
| AUTH-002 | Registration success | Implemented | 3 Authentication | `RegisterSuccessPage` |
| AUTH-003 | Login (PUB-010) | Implemented | 3 Authentication | `LoginPage`. No “Forgot password?” link or “Keep me signed in” yet; Show/Hide password included |
| AUTH-003B | Login — error and loading states | Implemented | 3 Authentication | Invalid, locked, loading, network and field-error states |
| AUTH-004 | Role / workspace resolution | Not started | 3 Authentication (remainder) |  |
| AUTH-005 | Forgot password | Not started | 3 Authentication (remainder) |  |
| AUTH-005B | Forgot password — request sent | Not started | 3 Authentication (remainder) |  |
| AUTH-006 | Reset password | Not started | 3 Authentication (remainder) |  |
| AUTH-006B | Reset password — invalid or expired link | Not started | 3 Authentication (remainder) |  |
| AUTH-007 | Access denied | Implemented | 3 Authentication | `RoleRoute` access-denied card inside the shell |
| AUTH-008 | Session expired | Partial | 3 Authentication (remainder) | Session end redirects to Log in; the dedicated “session ended” frame is not built |
| AUTH-009 | Logout / signed out | Implemented | 3 Authentication | `SignedOutPage` |
| AUTH-010 | Session and device management (decision required) | Not started | 3 Authentication (remainder) |  |
| **04 - Citizen Portal** | | | | |
| CIT-001 | Citizen dashboard | Partial | 13 Dashboards | Placeholder dashboard (account, available features, backend status) |
| CIT-000 | Submit a complaint — single-page overview | Not started | 5 Complaint submission |  |
| CIT-002 | New complaint · 1 Category | API ready, UI not built | 5 Complaint submission | GET /catalogue/categories |
| CIT-003 | New complaint · 2 Details | API ready, UI not built | 5 Complaint submission | GET /catalogue/categories (subcategory questions) |
| CIT-003B | New complaint · 2 Details — validation | Not started | 5 Complaint submission |  |
| CIT-004 | New complaint · 3 Location | API ready, UI not built | 5 Complaint submission | GET /catalogue/areas |
| CIT-005 | New complaint · 4 Attachments | Not started | 10 Attachments |  |
| CIT-006 | New complaint · 5 Review | Not started | 5 Complaint submission |  |
| CIT-007 | Submission success | Not started | 5 Complaint submission |  |
| CIT-007B | Submission success — attachment failed | Not started | 5 Complaint submission |  |
| CIT-008 | My complaints | Not started | 9 Citizen tracking |  |
| CIT-008B | My complaints — empty and no results | Not started | 9 Citizen tracking |  |
| CIT-009 | Complaint details and tracking | Not started | 9 Citizen tracking |  |
| CIT-010 | Complaint timeline | Not started | 9 Citizen tracking |  |
| CIT-011 | Complaint conversation | Not started | 9 Citizen tracking |  |
| CIT-012 | Clarification response | Not started | 9 Citizen tracking |  |
| CIT-013 | Reopen complaint | Not started | 9 Citizen tracking |  |
| CIT-013B | Reopen — not eligible | Not started | 9 Citizen tracking |  |
| CIT-014 | Feedback | Not started | 14 Feedback |  |
| CIT-015 | Citizen profile | Not started | Profile pages (not scheduled) |  |
| CIT-016 | Notifications | Not started | 11 Notifications |  |
| **05 - Officer Portal** | | | | |
| OFF-001 | Officer dashboard and work queue | Partial | 13 Dashboards | Placeholder dashboard |
| OFF-002 | Assigned complaints queue | Not started | 6 Routing and queue |  |
| OFF-003 | Complaint workspace | Not started | 8 Officer workflow |  |
| OFF-003B | Complaint workspace — citizen replied (resume work) | Not started | 8 Officer workflow |  |
| OFF-004 | Start work (confirmation) | Not started | 8 Officer workflow |  |
| OFF-005 | Public update (conversation) | Not started | 8 Officer workflow |  |
| OFF-006 | Internal notes | Not started | 8 Officer workflow |  |
| OFF-007 | Request clarification | Not started | 8 Officer workflow |  |
| OFF-008 | Resolution form | Not started | 8 Officer workflow |  |
| OFF-009 | Resolution evidence upload | Not started | 10 Attachments |  |
| OFF-010 | Work history | Not started | 8 Officer workflow |  |
| OFF-011 | Officer notifications | Not started | 11 Notifications |  |
| OFF-012 | Officer profile | Not started | Profile pages (not scheduled) |  |
| **06 - Department Manager Portal** | | | | |
| MGR-001 | Manager dashboard | Partial | 13 Dashboards | Placeholder dashboard |
| MGR-002 | Department queue | Not started | 6 Routing and queue |  |
| MGR-003 | Complaint review | Not started | 7 Assignment |  |
| MGR-004 | Assign complaint | Not started | 7 Assignment |  |
| MGR-005 | Reassign complaint | Not started | 7 Assignment |  |
| MGR-006 | Priority override | Not started | 7 Assignment |  |
| MGR-007 | SLA monitoring | Not started | 12 SLA monitoring |  |
| MGR-008 | Escalation management | Not started | 12 SLA monitoring |  |
| MGR-009 | Resolution review (DEC-025 · decision required) | Not started | 8 Officer workflow (DEC-025, not in MVP) |  |
| MGR-010 | Officer workload | Not started | 7 Assignment |  |
| MGR-011 | Department reports | Not started | 13 Dashboards |  |
| MGR-012 | Manager notifications | Not started | 11 Notifications |  |
| MGR-013 | Manager profile | Not started | Profile pages (not scheduled) |  |
| **07 - Super Admin Portal** | | | | |
| ADM-001 | Admin dashboard | Partial | 13 Dashboards | Placeholder dashboard with links to Departments and Categories |
| ADM-002 | User management | Not started | User and role management (not in MVP slice list) |  |
| ADM-003 | Create staff account | Not started | User and role management (not in MVP slice list) |  |
| ADM-004 | Edit user (activate / deactivate) | Not started | User and role management (not in MVP slice list) |  |
| ADM-005 | Role management | Not started | User and role management (not in MVP slice list) |  |
| ADM-006 | Department management | Implemented | 4 Admin catalogue | `AdminDepartmentsPage`. STAFF and ROUTING columns omitted (API does not return counts) |
| ADM-007 | Category management | Implemented | 4 Admin catalogue | `AdminCategoriesPage` with default department |
| ADM-008 | Subcategory management | Implemented | 4 Admin catalogue | `AdminSubcategoriesPage`. Edit opens in a modal instead of a side panel |
| ADM-009 | Routing configuration | Partial | 4 / 6 Catalogue and routing | Category default department is editable in the category form; no rule list or “test a routing” yet |
| ADM-010 | Priority policy configuration | Not started | 12 SLA monitoring |  |
| ADM-011 | SLA policy configuration | Not started | 12 SLA monitoring |  |
| ADM-012 | Audit logs | Not started | Audit and oversight (not in MVP slice list) |  |
| ADM-013 | Notification templates | Not started | 11 Notifications |  |
| ADM-014 | Global complaint access (audited) | Not started | Audit and oversight (not in MVP slice list) |  |
| ADM-015 | Admin profile | Not started | Profile pages (not scheduled) |  |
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
| **09 - Prototype User Journeys** | | | | |
| JRN-00 | Main application flow | Reference | Design reference | Responsive or journey reference — no screen of its own |
| JRN-A | Journey A · Citizen submits and tracks a complaint | Reference | Design reference | Responsive or journey reference — no screen of its own |
| JRN-B | Journey B · Officer resolves a complaint | Reference | Design reference | Responsive or journey reference — no screen of its own |
| JRN-C | Journey C · Department manager assigns and monitors | Reference | Design reference | Responsive or journey reference — no screen of its own |
| JRN-D | Journey D · Super admin configures the platform | Reference | Design reference | Responsive or journey reference — no screen of its own |
| JRN-L | Complaint lifecycle and status ownership | Reference | Design reference | Responsive or journey reference — no screen of its own |
