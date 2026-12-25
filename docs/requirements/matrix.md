I'll create this as our master development document, not just a checklist. It will connect every screen and user action to the frontend, API, backend, database, security rules and test cases.

It is designed so that another development session—or another developer—can continue the project without having to guess what we intended.

The document below is the complete Markdown draft. The actual downloadable .md file has not been generated in this session.

# Citizen Services & Grievance Management Portal
# End-to-End Functional Coverage Matrix

**Document ID:** CSP-QA-TRACE-001  
**Version:** 0.1  
**Status:** Development Baseline  
**Created:** 19 December 2026  
**Project:** Citizen Services & Grievance Management Portal  
**Document Type:** Functional Specification, Traceability Matrix, Development and QA Handoff

---

# 1. Purpose of This Document

This document defines the complete end-to-end functionality of the Citizen Services & Grievance Management Portal.

The objective is to ensure that every functionality is identified before implementation and can be traced through the entire development lifecycle.

We will use this document to:

1. Identify every page and screen required by the application.
2. Define what each user role can view and perform.
3. Define every action from opening the application through logout.
4. Connect frontend screens to backend APIs.
5. Connect backend functionality to database tables.
6. Identify validation, error, loading and success scenarios.
7. Define security and role-based access requirements.
8. Define test cases for every important functionality.
9. Track development progress.
10. Verify that nothing important is missed before declaring a module complete.

**Important:** This is the specification and tracking baseline. A requirement being documented does not mean it has already been designed in Figma, implemented in code or tested.

---

# 2. Project Overview

## 2.1 Application Objective

The application provides a digital platform through which citizens can register complaints about municipal and local public services.

Citizens can submit complaints, upload supporting documents, track progress and communicate with the responsible department.

Municipal staff can review, assign, investigate and resolve complaints.

Department managers can manage departmental workloads, monitor service-level agreements and handle escalations.

Super administrators can configure and manage the application.

## 2.2 Application Type

- Portfolio and demonstration project.
- Citizen-facing web application.
- Internal municipal staff management portal.
- Role-based access control.
- Complaint and grievance lifecycle management.
- Modular monolithic backend architecture.

This is a demonstration application, not an official government service. We must not use official government branding or suggest government endorsement.

## 2.3 Technology Stack

| Layer | Technology |
|---|---|
| Frontend | React + TypeScript |
| Frontend tooling | Vite |
| Styling | Tailwind CSS |
| Backend | Java 21 |
| Backend framework | Spring Boot |
| Build | Maven Wrapper |
| Database | PostgreSQL |
| Database migrations | Flyway |
| API | REST API |
| API documentation | OpenAPI / Swagger |
| Authentication | Spring Security + JWT |
| Backend testing | JUnit + Mockito |
| Frontend testing | Vitest + React Testing Library |
| E2E testing | Playwright |
| Version control | Git |
| Design | Figma |

### Architecture decisions

- Use a modular monolith for the MVP.
- Keep frontend and backend separately organized.
- Use PostgreSQL as the primary database.
- Use Flyway for all database schema changes.
- Use REST APIs with consistent response formats.
- Do not introduce microservices or Kafka into the MVP.
- Do not use Docker as a requirement for initial local development.
- Keep business rules in backend services, not in frontend components.

---

# 3. User Roles and Permissions

The application has four primary roles.

| Role | Purpose | Main access |
|---|---|---|
| CITIZEN | Register and track complaints | Own complaints and profile |
| OFFICER | Process assigned complaints | Assigned complaint workspace |
| DEPARTMENT_MANAGER | Manage department operations | Department-wide complaints and staff |
| SUPER_ADMIN | Configure and administer the application | Global administration |

## 3.1 Citizen

A citizen should be able to:

- Register an account.
- Log in and log out.
- Recover a forgotten password.
- View the public landing page.
- View available complaint categories.
- Create a complaint.
- Upload supporting attachments.
- View complaint reference number.
- View their own complaints.
- Track complaint status.
- View complaint history.
- Send public messages.
- Respond to requests for clarification.
- Reopen eligible complaints.
- Submit feedback after resolution.
- Manage their profile.
- View notifications.

A citizen must never access another citizen's private complaint information.

## 3.2 Officer

An officer should be able to:

- Log in.
- View the officer dashboard.
- View complaints assigned to them.
- Open complaint details.
- Review complaint information.
- Start work on an assigned complaint.
- Add internal notes.
- Send public updates.
- Request clarification from a citizen.
- Resume work after clarification.
- Add resolution details.
- Upload resolution evidence.
- Submit a complaint for resolution.
- View previous assignments according to policy.
- View notifications.
- Manage their profile.
- Log out.

An officer must not access complaints outside their permitted assignment scope.

## 3.3 Department Manager

A department manager should be able to:

- Log in.
- View department dashboard.
- View department complaint queues.
- Review incoming complaints.
- Assign complaints to officers in the department.
- Reassign complaints.
- Record assignment reasons.
- Monitor officer workloads.
- Override priority with a reason.
- Monitor SLA deadlines.
- Identify overdue complaints.
- Escalate complaints.
- Review resolution information.
- View department reports.
- View notifications.
- Manage their profile.
- Log out.

A manager should only manage departments and records within their authorized scope, unless an explicitly audited administrative permission is granted.

## 3.4 Super Admin

A super administrator should be able to:

- Log in.
- View the global dashboard.
- Manage staff accounts.
- Provision officer and manager accounts.
- Activate and deactivate accounts.
- Assign and remove roles.
- Manage departments.
- Manage complaint categories and subcategories.
- Configure routing rules.
- Configure priority rules.
- Configure SLA policies.
- View global complaint statistics.
- Access authorized complaint records.
- View audit logs.
- Configure notification templates.
- View system activity.
- Log out.

Sensitive administrative operations must be recorded in the audit log.

A super administrator must not be able to view passwords or secret authentication tokens.

Citizen impersonation is not part of the default MVP.

---

# 4. Application End-to-End Journey

## 4.1 Main Application Flow

```mermaid
flowchart TD
    A[Open Application] --> B[Public Landing Page]
    B --> C{User Action}
    C -->|Register| D[Citizen Registration]
    C -->|Login| E[Login Page]
    C -->|Explore Services| F[Public Service Information]
    D --> G[Registration Success]
    G --> E
    E --> H[Validate Credentials]
    H -->|Invalid| E
    H -->|Valid| I[Resolve User Roles]
    I --> J{Role}
    J -->|Citizen| K[Citizen Dashboard]
    J -->|Officer| L[Officer Dashboard]
    J -->|Manager| M[Manager Dashboard]
    J -->|Super Admin| N[Admin Dashboard]
    K --> O[Citizen Workflows]
    L --> P[Officer Workflows]
    M --> Q[Manager Workflows]
    N --> R[Admin Workflows]
    O --> S[Logout]
    P --> S
    Q --> S
    R --> S
    S --> T[Revoke Session and Clear Client State]
    T --> B
```

## 4.2 Standard Authentication Rules

1. All users use the common login mechanism.
2. Citizens can self-register.
3. Staff accounts are provisioned through an authorized administrative process.
4. The backend determines the user's roles and permissions.
5. The frontend must not trust a role value supplied by the browser.
6. A user with multiple roles must be able to switch between authorized workspaces.
7. The backend must verify authorization on every protected API.
8. Logout must clear the active client session and revoke or invalidate the refresh session according to the chosen token design.

---

# 5. Requirement Status and Tracking Rules

Use the following statuses in all coverage tables.

| Status | Meaning |
|---|---|
| NOT_STARTED | Not yet analyzed or developed |
| SPECIFIED | Functional requirement documented |
| DECISION_REQUIRED | An important business or technical decision remains |
| DESIGNED | Actual Figma screen or design exists and has been reviewed |
| API_DEFINED | API contract documented in OpenAPI |
| IMPLEMENTED | Code exists and implementation has been inspected |
| TESTED | Relevant automated tests have passed |
| VERIFIED | End-to-end behavior has been manually or automatically verified |
| BLOCKED | Work cannot continue due to a dependency |
| OUT_OF_MVP | Explicitly excluded from the initial release |

**Rules:**

- Do not mark a screen as DESIGNED based only on a written description.
- Do not mark a feature as IMPLEMENTED just because a button exists.
- Do not mark a feature as TESTED without running the relevant tests.
- Do not mark a feature as VERIFIED without checking the actual end-to-end workflow.
- A completed backend API does not mean the frontend feature is complete.

---

# 6. Public Website and Landing Page Coverage

## 6.1 Public Page Inventory

| ID | Screen | Required functionality |
|---|---|---|
| PUB-001 | Landing page | Introduction and navigation |
| PUB-002 | About the portal | Explain application purpose |
| PUB-003 | Services page | Display supported service areas |
| PUB-004 | Complaint categories | Display categories and subcategories |
| PUB-005 | How it works | Explain complaint process |
| PUB-006 | Contact page | Demo contact information |
| PUB-007 | FAQ page | Frequently asked questions |
| PUB-008 | Privacy page | Explain demo data handling |
| PUB-009 | Terms page | Usage terms |
| PUB-010 | Login page | Shared authentication |
| PUB-011 | Registration page | Citizen registration |

## 6.2 Landing Page Components

The landing page should contain:

- Application logo and name.
- Main navigation.
- Hero section.
- Short description.
- Register complaint call-to-action.
- Track complaint call-to-action.
- Supported service categories.
- How the complaint process works.
- Service statistics using clearly identified demo data.
- Frequently asked questions.
- Contact information.
- Footer links.
- Login and registration links.

### User actions

| Action | Expected result |
|---|---|
| Click logo | Navigate to landing page |
| Click Services | Open services page |
| Click How It Works | Open process explanation |
| Click Login | Open login |
| Click Register | Open citizen registration |
| Click Track Complaint | Open login or authenticated tracking |
| Click FAQ | Open FAQ |
| Click Privacy | Open privacy page |

### Important rules

- Public pages must not expose private complaint information.
- Public statistics must use approved aggregate data.
- Demo data must be clearly labelled.
- Navigation must work on mobile and desktop.
- All links must have meaningful destinations.

---

# 7. Authentication and Account Management

Authentication should be completed before implementing the main complaint workflows.

## 7.1 Authentication Screen Inventory

| ID | Screen | Role | Priority |
|---|---|---|---|
| AUTH-001 | Citizen registration | Public | P0 |
| AUTH-002 | Registration success | Citizen | P0 |
| AUTH-003 | Login | All roles | P0 |
| AUTH-004 | Role/workspace resolution | Multi-role user | P1 |
| AUTH-005 | Forgot password | All roles | P1 |
| AUTH-006 | Reset password | All roles | P1 |
| AUTH-007 | Access denied | All roles | P0 |
| AUTH-008 | Session expired | All roles | P0 |
| AUTH-009 | Logout | All roles | P0 |
| AUTH-010 | Session/device management | All roles | Decision required |

## 7.2 Citizen Registration

### Required fields

The following are proposed fields. Final field requirements must be confirmed against the SRS before implementation.

- Full name.
- Email address.
- Mobile number.
- Password.
- Confirm password.
- Terms and privacy acknowledgement.

### Validation

- Name cannot be blank.
- Email must have valid format.
- Email uniqueness must be enforced.
- Mobile format must be validated.
- Password must satisfy the approved password policy.
- Confirm password must match.
- Terms acknowledgement must be provided.
- Duplicate registration must return a safe message.
- Backend validation must duplicate critical frontend validation.

### Flow

```mermaid
flowchart TD
    A[Open Registration] --> B[Enter Details]
    B --> C[Validate Fields]
    C -->|Invalid| B
    C -->|Valid| D[Submit Registration]
    D --> E[Backend Validation]
    E -->|Duplicate or Invalid| B
    E -->|Success| F[Create Citizen Account]
    F --> G[Registration Success]
    G --> H[Login]
```

### API candidates

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/v1/auth/register` | Register citizen |

### Database candidates

- `users`
- `citizen_profiles`
- `roles`
- `user_roles`

### Test cases

- AUTH-T001: Valid registration.
- AUTH-T002: Empty required fields.
- AUTH-T003: Invalid email.
- AUTH-T004: Duplicate email.
- AUTH-T005: Invalid mobile number.
- AUTH-T006: Weak password.
- AUTH-T007: Password mismatch.
- AUTH-T008: Terms not accepted.
- AUTH-T009: Duplicate request submission.
- AUTH-T010: Database failure during registration.

## 7.3 Login

### Screen elements

- Email or approved username.
- Password.
- Show/hide password.
- Remember-me option, if supported.
- Forgot password.
- Login button.
- Registration link for citizens.
- Loading state.
- Error message.

### Login flow

1. User opens login page.
2. User enters credentials.
3. Frontend performs basic validation.
4. Frontend submits credentials.
5. Backend validates credentials.
6. Backend loads account status.
7. Backend resolves roles and permissions.
8. Backend establishes authenticated session.
9. Frontend loads user information.
10. Frontend redirects to the correct workspace.

### API candidates

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/v1/auth/login` | Authenticate user |
| GET | `/api/v1/auth/me` | Get current user and permissions |
| POST | `/api/v1/auth/refresh` | Refresh session |
| POST | `/api/v1/auth/logout` | End current session |

### Login negative scenarios

- Incorrect email.
- Incorrect password.
- Inactive account.
- Locked account.
- Deleted or disabled account.
- Expired session.
- Network failure.
- Backend unavailable.
- Unauthorized role.
- Multiple roles requiring workspace selection.

Error messages must not reveal whether a particular email address is registered.

## 7.4 Forgot and Reset Password

### Forgot password

1. User enters registered email.
2. Backend generates a short-lived, single-use reset token.
3. System provides the reset mechanism.
4. User opens reset page.
5. User enters a new password.
6. Backend validates the token.
7. Password is updated.
8. Reset token becomes invalid.
9. User returns to login.

For the demo, email delivery may be replaced initially with a clearly identified development-only mechanism. Production-like credentials and tokens must never be exposed in ordinary logs.

### API candidates

| Method | Endpoint |
|---|---|
| POST | `/api/v1/auth/forgot-password` |
| POST | `/api/v1/auth/reset-password` |

### Test cases

- Valid reset request.
- Unknown email with generic response.
- Expired reset token.
- Reused reset token.
- Invalid reset token.
- Password policy failure.
- Successful reset.
- Old password no longer works.
- Session invalidation according to the agreed policy.

## 7.5 Logout

Logout must:

1. Call the logout endpoint when the session is active.
2. Revoke the relevant refresh session.
3. Clear in-memory authentication state.
4. Clear sensitive cached user data.
5. Prevent access to protected routes.
6. Redirect to the public landing page or login page.
7. Prevent back-navigation from exposing authenticated content.

Test logout for every role.

---

# 8. Shared Authenticated Application Shell

Every authenticated role should use a consistent application layout.

## 8.1 Shared components

- Sidebar.
- Top navigation.
- Application logo.
- Breadcrumbs.
- Page title.
- User profile menu.
- Notifications menu.
- Workspace selector, when applicable.
- Help/support link.
- Logout action.
- Responsive mobile navigation.

## 8.2 Shared component behavior

| Component | Expected behavior |
|---|---|
| Sidebar | Displays authorized navigation |
| Topbar | Displays page-level controls |
| Breadcrumb | Shows current location |
| Profile menu | Opens profile and account actions |
| Notifications | Shows relevant notifications |
| Workspace selector | Switches between authorized roles |
| Logout | Ends active session |
| Mobile menu | Opens and closes navigation |

The sidebar is only a user-interface convenience. Backend authorization must still protect every API and resource.

---

# 9. Citizen Module: Complete Functional Coverage

## 9.1 Citizen Screen Inventory

| ID | Screen | Function |
|---|---|---|
| CIT-001 | Citizen dashboard | Summary and recent activity |
| CIT-002 | New complaint - category | Select complaint category |
| CIT-003 | New complaint - details | Enter complaint information |
| CIT-004 | Location details | Identify complaint location |
| CIT-005 | Attachments | Upload supporting evidence |
| CIT-006 | Review complaint | Review before submission |
| CIT-007 | Submission success | Display reference number |
| CIT-008 | My complaints | List citizen's complaints |
| CIT-009 | Complaint details | View a complaint |
| CIT-010 | Complaint timeline | View status history |
| CIT-011 | Complaint conversation | Public messages |
| CIT-012 | Clarification response | Respond to officer |
| CIT-013 | Reopen complaint | Request reopening |
| CIT-014 | Feedback | Submit feedback |
| CIT-015 | Citizen profile | Manage personal information |
| CIT-016 | Notifications | View alerts |

## 9.2 Citizen Dashboard

Display:

- Total submitted complaints.
- Pending complaints.
- In-progress complaints.
- Resolved complaints.
- Complaints requiring citizen response.
- Recent complaint activity.
- New complaint button.
- Track complaint shortcut.
- Notifications.

### Dashboard actions

- Open new complaint.
- Open complaint list.
- View a complaint.
- Open notification.
- Open profile.
- Logout.

All dashboard statistics must be based on the authenticated citizen's own permitted records.

## 9.3 Complaint Submission

### Step 1: Select category

Proposed categories:

1. Roads and transportation.
2. Sanitation and waste management.
3. Water supply.
4. Street lighting.
5. Drainage and flooding.
6. Public facilities.
7. Public spaces and selected town-planning concerns.

Subcategories must be configurable.

Examples:

**Roads and transportation**
- Potholes.
- Damaged roads.
- Broken footpaths.
- Road obstruction.
- Damaged public signage.

**Sanitation and waste**
- Garbage not collected.
- Overflowing bins.
- Illegal dumping.
- Public-area cleanliness.
- Drain blockage caused by waste.

**Water supply**
- Water leakage.
- No water supply.
- Low water pressure.
- Contaminated water report.
- Damaged public water infrastructure.

**Street lighting**
- Non-functional streetlight.
- Damaged lighting pole.
- Dark public area.

**Drainage and flooding**
- Blocked drainage.
- Overflowing drains.
- Waterlogging.
- Damaged stormwater infrastructure.

**Public facilities**
- Damaged public toilet.
- Damaged public park equipment.
- Public facility maintenance.
- Other supported public infrastructure issue.

**Public spaces and town planning**
- Public-space obstruction.
- Damaged public property.
- Other approved local public-space issue.

Categories and subcategories must be maintained in the database rather than hardcoded into React components.

### Step 2: Enter complaint details

Fields:

- Complaint title.
- Complaint description.
- Category.
- Subcategory.
- Incident date, where relevant.
- Location.
- Optional additional information.

Validation:

- Category is required.
- Subcategory is required where applicable.
- Title is required.
- Description is required.
- Description must meet minimum and maximum length.
- Location must meet the selected location policy.
- Incident date must not be invalid or in the future where prohibited.

### Step 3: Location

Possible fields:

- District.
- Municipality or local body.
- Ward.
- Area/locality.
- Street or landmark.
- Postal code.
- Optional map location, if implemented.

Use only synthetic addresses and demo coordinates for demonstration data.

### Step 4: Attachments

Supported file types must be explicitly configured.

Proposed MVP support:

- PDF.
- JPG/JPEG.
- PNG.

Rules:

- Enforce maximum file size.
- Enforce maximum attachment count.
- Validate file type and content.
- Generate server-side file names.
- Prevent executable file uploads.
- Store files outside public web access.
- Authorize every download.
- Record upload metadata.
- Define retention and deletion behavior.

Do not treat file extensions alone as sufficient validation.

### Step 5: Review

Display:

- Category.
- Subcategory.
- Title.
- Description.
- Location.
- Attachments.
- Submission confirmation.

Allow the citizen to navigate back and correct information.

### Step 6: Submit

Backend responsibilities:

1. Validate all submitted data.
2. Confirm the citizen is authenticated.
3. Generate a unique complaint reference.
4. Save complaint.
5. Save attachment metadata.
6. Determine initial priority and routing information.
7. Record the initial status-history entry.
8. Create applicable notifications.
9. Return the complaint reference.

The complaint must not be duplicated if the user retries after a network timeout. Use an appropriate idempotency strategy.

### API candidates

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/v1/categories` | Get categories |
| GET | `/api/v1/categories/{id}/subcategories` | Get subcategories |
| POST | `/api/v1/complaints` | Submit complaint |
| POST | `/api/v1/complaints/{id}/attachments` | Upload attachment |
| GET | `/api/v1/complaints/{id}` | Get complaint details |

### Test cases

- Valid complaint submission.
- Missing category.
- Invalid subcategory.
- Missing title.
- Empty description.
- Invalid location.
- Unsupported file.
- Oversized file.
- Unauthorized attachment download.
- Duplicate submission.
- Database failure.
- Routing failure.
- Complaint created but attachment upload failed.

Attachment failure should not silently delete an already-created complaint. The UI must explain the attachment failure and allow retry.

## 9.4 My Complaints

Display a table or responsive list with:

- Complaint reference.
- Title.
- Category.
- Submission date.
- Current status.
- Priority, where appropriate.
- Last updated date.
- Action to view details.

Filters:

- Status.
- Category.
- Submission date.
- Search by reference or title.

Pagination must be server-side for larger datasets.

Only the authenticated citizen's own complaints may be returned.

## 9.5 Complaint Details

Display:

- Reference number.
- Complaint information.
- Location.
- Attachments.
- Current status.
- Assigned department, where appropriate.
- Public status timeline.
- Public messages.
- Resolution summary when available.
- Reopen eligibility.
- Feedback eligibility.

Do not expose internal notes, private staff discussions or restricted administrative information.

## 9.6 Complaint Communication

Citizen actions:

- Send a public message.
- Upload an additional permitted attachment.
- Respond to clarification.
- View previous public messages.

Officer and manager internal notes must never be returned through citizen-facing APIs.

## 9.7 Reopen Complaint

Proposed existing policy:

- Citizen may request reopening within 14 days of closure/resolution, according to the agreed final transition rules.
- Maximum two citizen-initiated reopenings.
- Citizen must provide a reason.
- Manager or administrator may perform an exceptional reopening with a recorded reason.

The exact start point for the 14-day window must be confirmed before implementation.

## 9.8 Feedback

After resolution or closure, depending on the final policy:

- Rating.
- Optional comment.
- Submission timestamp.
- Complaint reference.

Prevent duplicate feedback unless editing is explicitly allowed.

## 9.9 Citizen Profile

Proposed functionality:

- View profile.
- Edit permitted profile details.
- Change password.
- View account status.
- Manage notification preferences, if supported.

Sensitive profile changes may require re-authentication.

---

# 10. Officer Module: Complete Functional Coverage

## 10.1 Officer Screen Inventory

| ID | Screen | Function |
|---|---|---|
| OFF-001 | Officer dashboard | Work summary |
| OFF-002 | Assigned complaints | Assigned queue |
| OFF-003 | Complaint details | Complaint workspace |
| OFF-004 | Start work | Move to in-progress |
| OFF-005 | Public update | Communicate with citizen |
| OFF-006 | Internal notes | Staff-only notes |
| OFF-007 | Request clarification | Ask citizen for information |
| OFF-008 | Resolution form | Record completed work |
| OFF-009 | Evidence upload | Upload resolution evidence |
| OFF-010 | Work history | Previous assignments |
| OFF-011 | Officer notifications | Work alerts |
| OFF-012 | Officer profile | Profile management |

## 10.2 Officer Dashboard

Display:

- Total active assignments.
- New assignments.
- In-progress complaints.
- Waiting-for-citizen complaints.
- Overdue assignments.
- Recently updated complaints.

Actions:

- Open assigned queue.
- Open complaint.
- Start work.
- View notifications.
- Open profile.
- Logout.

## 10.3 Assigned Complaint Queue

Display:

- Complaint reference.
- Title.
- Category.
- Priority.
- Assignment date.
- SLA deadline.
- Current status.
- Last updated date.

Filters:

- Status.
- Priority.
- Category.
- SLA status.
- Date.

The officer must not be able to access another officer's private work queue without the appropriate permission.

## 10.4 Complaint Workspace

Display:

- Complaint information.
- Citizen-provided details.
- Location.
- Citizen attachments.
- Public conversation.
- Internal notes.
- Assignment history, where permitted.
- SLA information.
- Available actions.

## 10.5 Start Work

Preconditions:

- Complaint is assigned to the officer.
- Officer account is active.
- Current status allows transition.

Action:

- Start work.

Result:

- Status changes from ASSIGNED to IN_PROGRESS.
- Status history is created.
- Relevant notification is generated.
- Updated timestamp is recorded.

## 10.6 Add Internal Note

Fields:

- Note content.
- Optional permitted attachment.
- Created by.
- Created timestamp.

Rules:

- Only authorized staff may view internal notes.
- Citizens must never see internal notes.
- Notes must be associated with the correct complaint.
- Sensitive information should not be placed in notes unnecessarily.

## 10.7 Request Clarification

Fields:

- Clarification request.
- Optional public attachment.
- Request timestamp.

Result:

- Status changes to WAITING_FOR_CITIZEN.
- Citizen is notified.
- Current working state is preserved.

When the citizen responds, the complaint should return to its previous valid working state or the agreed reassignment/review state.

## 10.8 Resolution

Fields:

- Resolution summary.
- Action taken.
- Resolution date.
- Supporting evidence, where required.

Validation:

- Resolution summary required.
- Action taken required.
- Required evidence must be present according to policy.
- Officer must be authorized.
- Current status must allow resolution.

Result:

- Status changes to RESOLVED.
- Resolution details are saved.
- Status history is recorded.
- Citizen notification is created.

## 10.9 Officer Restrictions

An officer must not:

- Assign complaints to themselves outside authorized rules.
- Reassign other officers' complaints without permission.
- Change SLA policy.
- Change global routing rules.
- Access unrelated departments.
- View internal information from unauthorized complaints.
- Modify historical audit entries.

---

# 11. Department Manager Module

## 11.1 Manager Screen Inventory

| ID | Screen | Function |
|---|---|---|
| MGR-001 | Manager dashboard | Department summary |
| MGR-002 | Department queue | Department complaints |
| MGR-003 | Complaint review | Review incoming complaint |
| MGR-004 | Assign complaint | Assign to officer |
| MGR-005 | Reassign complaint | Change assignment |
| MGR-006 | Priority management | Change priority with reason |
| MGR-007 | SLA monitoring | Monitor deadlines |
| MGR-008 | Escalation management | Handle escalations |
| MGR-009 | Resolution review | Review resolution |
| MGR-010 | Officer workload | Workload overview |
| MGR-011 | Department reports | Reporting |
| MGR-012 | Manager notifications | Alerts |
| MGR-013 | Manager profile | Profile |

## 11.2 Manager Dashboard

Display:

- Total department complaints.
- Unassigned complaints.
- Assigned complaints.
- In-progress complaints.
- Waiting-for-citizen complaints.
- Overdue complaints.
- Escalated complaints.
- Resolved complaints.
- Officer workload.

All metrics must respect the manager's department scope.

## 11.3 Department Queue

Filters:

- Status.
- Category.
- Priority.
- Assigned officer.
- SLA condition.
- Date range.

Actions:

- Open complaint.
- Review.
- Assign.
- Reassign.
- Escalate.
- Review resolution.

## 11.4 Assignment

Preconditions:

- Complaint is eligible for assignment.
- Manager has access to the complaint's department.
- Officer belongs to the department.
- Officer account is active.

Fields:

- Officer.
- Assignment reason.
- Optional internal note.

Result:

- Assignment record created.
- Complaint transitions to ASSIGNED.
- Status history recorded.
- Officer notification created.

## 11.5 Reassignment

Rules:

- Only authorized managers or administrators can reassign.
- Reassignment reason is required.
- Previous assignment must be preserved in history.
- New assignment must be valid.
- Reassignment must not silently reset the original SLA clock.

## 11.6 Priority Override

Possible priority values:

- LOW.
- MEDIUM.
- HIGH.
- CRITICAL.

A manager may override calculated priority only with an authorized reason.

Store:

- Previous priority.
- New priority.
- Changed by.
- Reason.
- Timestamp.

## 11.7 SLA Monitoring

Display:

- SLA start.
- SLA due date.
- Remaining time.
- Breached/overdue status.
- Escalation state.

The SLA calculation must be centralized in backend policy logic.

Do not calculate authoritative deadlines only in React.

The final policy must define:

- Business hours versus calendar hours.
- Holidays.
- Department-specific SLA.
- Priority-specific SLA.
- Whether waiting-for-citizen time is paused.
- Reassignment behavior.
- Escalation thresholds.

## 11.8 Escalation

Possible triggers:

- SLA breach.
- Critical priority.
- Manager-initiated escalation.
- Repeated unresolved complaint.
- Other configured conditions.

Escalation must create a traceable record.

The application should distinguish an escalation flag/record from the complaint's primary status unless a separate status transition is explicitly approved.

## 11.9 Reports

Proposed reports:

- Complaints by status.
- Complaints by category.
- Complaints by priority.
- Complaints by ward/locality.
- SLA compliance.
- Officer workload.
- Resolution time.
- Reopened complaints.
- Escalated complaints.

Export formats and permissions must be decided before implementation.

---

# 12. Super Admin Module

## 12.1 Admin Screen Inventory

| ID | Screen | Function |
|---|---|---|
| ADM-001 | Global dashboard | System-wide summary |
| ADM-002 | User list | Search and view accounts |
| ADM-003 | Create staff account | Provision staff |
| ADM-004 | Edit user | Update permitted information |
| ADM-005 | Role management | Manage role assignments |
| ADM-006 | Department management | Manage departments |
| ADM-007 | Category management | Manage categories |
| ADM-008 | Subcategory management | Manage subcategories |
| ADM-009 | Routing configuration | Configure complaint routing |
| ADM-010 | Priority policy | Configure priority rules |
| ADM-011 | SLA policy | Configure SLA |
| ADM-012 | Audit logs | View administrative activity |
| ADM-013 | Notification templates | Configure templates |
| ADM-014 | Global complaint access | Authorized global access |
| ADM-015 | Admin profile | Account settings |

## 12.2 Global Dashboard

Display:

- Total complaints.
- Complaints by status.
- Complaints by department.
- Complaints by priority.
- SLA breaches.
- Active staff.
- Active citizens.
- Recent administrative events.

Use aggregate queries and pagination for detailed records.

## 12.3 User Management

Functions:

- Search users.
- Filter by role.
- Filter by account status.
- View user details.
- Create staff accounts.
- Edit permitted fields.
- Activate accounts.
- Deactivate accounts.
- Lock/unlock accounts according to policy.
- Assign roles.
- Remove roles.

Staff account creation must use a secure onboarding method, such as an invitation or short-lived setup link. Do not expose permanent plaintext passwords.

Deactivating a user must have a defined policy for active sessions and assigned complaints.

## 12.4 Department Management

Fields:

- Department name.
- Department code.
- Description.
- Active status.
- Supported categories.

Rules:

- Department code must be unique.
- Inactive departments cannot receive new assignments.
- Existing complaint history must remain intact.
- Department deletion should be restricted where referenced records exist.

## 12.5 Category Management

Functions:

- Create category.
- Edit category.
- Activate/deactivate category.
- Create subcategory.
- Edit subcategory.
- Link category to department.
- Configure default routing.
- Configure default priority, where appropriate.

Existing complaint records must preserve historical category references even when categories are later deactivated.

## 12.6 Routing Configuration

Routing rules may use:

- Category.
- Subcategory.
- Municipality.
- Ward.
- Department.
- Priority.

If no routing rule matches, the complaint must enter a defined fallback triage queue.

Routing must be deterministic, testable and auditable.

## 12.7 Audit Logs

Record important events:

- Login and failed login events according to retention policy.
- User creation.
- Role changes.
- User activation/deactivation.
- Department changes.
- Category changes.
- Routing changes.
- SLA changes.
- Priority overrides.
- Complaint assignment/reassignment.
- Administrative complaint actions.
- Exceptional reopening.
- Export actions, if enabled.

Audit records must not be editable through ordinary application functions.

Do not log passwords, reset tokens, access tokens or other secrets.

---

# 13. Complaint Lifecycle and Status Transitions

## 13.1 Primary Statuses

| Status | Meaning |
|---|---|
| SUBMITTED | Complaint submitted |
| UNDER_REVIEW | Awaiting review or triage |
| ASSIGNED | Assigned to an officer |
| IN_PROGRESS | Officer is working |
| WAITING_FOR_CITIZEN | Citizen information required |
| RESOLVED | Resolution recorded |
| CLOSED | Complaint closed |
| REJECTED | Complaint rejected with reason |

Additional lifecycle concepts:

- REOPENED: a reopened complaint state or event, according to the final model.
- ESCALATED: escalation flag/record unless a separate status is approved.
- TRIAGE_REQUIRED: internal routing/queue indicator, not necessarily a primary status.

## 13.2 Proposed Transition Matrix

| From | To | Authorized actor |
|---|---|---|
| SUBMITTED | UNDER_REVIEW | System |
| UNDER_REVIEW | ASSIGNED | Manager/admin |
| UNDER_REVIEW | WAITING_FOR_CITIZEN | Authorized manager |
| UNDER_REVIEW | REJECTED | Authorized manager |
| ASSIGNED | IN_PROGRESS | Assigned officer |
| ASSIGNED | WAITING_FOR_CITIZEN | Assigned officer |
| IN_PROGRESS | WAITING_FOR_CITIZEN | Assigned officer |
| WAITING_FOR_CITIZEN | Previous valid working state | System/authorized workflow |
| IN_PROGRESS | RESOLVED | Assigned officer |
| RESOLVED | CLOSED | Citizen/system/authorized staff per policy |
| RESOLVED/CLOSED | REOPENED | Citizen within policy or authorized staff |
| REOPENED | ASSIGNED | Manager |
| ASSIGNED/IN_PROGRESS | ASSIGNED | Manager/admin through reassignment |

## 13.3 Workflow Diagram

```mermaid
stateDiagram-v2
    [*] --> SUBMITTED
    SUBMITTED --> UNDER_REVIEW
    UNDER_REVIEW --> ASSIGNED
    UNDER_REVIEW --> WAITING_FOR_CITIZEN
    UNDER_REVIEW --> REJECTED
    ASSIGNED --> IN_PROGRESS
    ASSIGNED --> WAITING_FOR_CITIZEN
    IN_PROGRESS --> WAITING_FOR_CITIZEN
    WAITING_FOR_CITIZEN --> ASSIGNED
    WAITING_FOR_CITIZEN --> IN_PROGRESS
    IN_PROGRESS --> RESOLVED
    RESOLVED --> CLOSED
    RESOLVED --> REOPENED
    CLOSED --> REOPENED
    REOPENED --> ASSIGNED
```

The exact return state after clarification must be stored so the system does not guess where work should resume.

## 13.4 Workflow Invariants

1. Every transition must be authorized.
2. Every transition must validate the current status.
3. Every transition must create history.
4. Every rejection must have a reason.
5. Every reassignment must have a reason.
6. Every priority override must have a reason.
7. Every exceptional administrative action must be audited.
8. Reassignment must preserve the original SLA policy.
9. Internal notes must remain private.
10. Citizen messages must be distinguishable from internal notes.
11. Historical records must not be overwritten to hide previous actions.
12. Concurrent updates must not silently overwrite another user's changes.

---

# 14. API Coverage and Backend Module Mapping

The following are proposed API contracts, not confirmation that endpoints already exist.

## 14.1 API conventions

Base path:

`/api/v1`

Use:

- HTTP methods consistently.
- DTOs instead of exposing database entities.
- Request validation.
- Standard error responses.
- Pagination for list endpoints.
- Authorization on every protected endpoint.
- OpenAPI documentation.
- Consistent timestamps and timezone handling.
- Idempotency where repeated submission could create duplicates.

## 14.2 Proposed API inventory

### Authentication

| Method | Endpoint |
|---|---|
| POST | `/auth/register` |
| POST | `/auth/login` |
| GET | `/auth/me` |
| POST | `/auth/refresh` |
| POST | `/auth/logout` |
| POST | `/auth/forgot-password` |
| POST | `/auth/reset-password` |

### Citizen

| Method | Endpoint |
|---|---|
| GET | `/citizens/me` |
| PUT | `/citizens/me` |
| GET | `/citizens/me/complaints` |
| POST | `/complaints` |
| GET | `/complaints/{id}` |
| POST | `/complaints/{id}/messages` |
| POST | `/complaints/{id}/clarification-response` |
| POST | `/complaints/{id}/reopen` |
| POST | `/complaints/{id}/feedback` |

### Officer

| Method | Endpoint |
|---|---|
| GET | `/officer/dashboard` |
| GET | `/officer/complaints` |
| POST | `/complaints/{id}/start-work` |
| POST | `/complaints/{id}/internal-notes` |
| POST | `/complaints/{id}/clarification-requests` |
| POST | `/complaints/{id}/resolve` |

### Department Manager

| Method | Endpoint |
|---|---|
| GET | `/manager/dashboard` |
| GET | `/manager/complaints` |
| POST | `/complaints/{id}/assign` |
| POST | `/complaints/{id}/reassign` |
| POST | `/complaints/{id}/priority` |
| POST | `/complaints/{id}/escalate` |
| GET | `/manager/reports` |

### Super Admin

| Method | Endpoint |
|---|---|
| GET | `/admin/dashboard` |
| GET | `/admin/users` |
| POST | `/admin/users` |
| PUT | `/admin/users/{id}` |
| POST | `/admin/users/{id}/roles` |
| POST | `/admin/users/{id}/activate` |
| POST | `/admin/users/{id}/deactivate` |
| GET | `/admin/departments` |
| POST | `/admin/departments` |
| PUT | `/admin/departments/{id}` |
| GET | `/admin/categories` |
| POST | `/admin/categories` |
| PUT | `/admin/categories/{id}` |
| GET | `/admin/routing-rules` |
| POST | `/admin/routing-rules` |
| GET | `/admin/sla-policies` |
| POST | `/admin/sla-policies` |
| GET | `/admin/audit-logs` |

Final endpoint names, payloads and response schemas must be documented in OpenAPI before frontend integration.

---

# 15. Database Coverage

## 15.1 Proposed Core Tables

| Table | Purpose |
|---|---|
| users | Authentication and account details |
| roles | Application roles |
| user_roles | User-role mapping |
| citizen_profiles | Citizen-specific profile |
| staff_profiles | Staff-specific profile |
| departments | Department master |
| categories | Complaint categories |
| subcategories | Complaint subcategories |
| department_categories | Department-category mapping |
| complaints | Main complaint records |
| complaint_attachments | Attachment metadata |
| complaint_assignments | Assignment history |
| complaint_status_history | Status transitions |
| complaint_messages | Public conversation |
| complaint_internal_notes | Private staff notes |
| complaint_resolutions | Resolution information |
| complaint_feedback | Citizen feedback |
| complaint_escalations | Escalation history |
| routing_rules | Complaint routing |
| priority_policies | Priority configuration |
| sla_policies | SLA configuration |
| notifications | User notifications |
| audit_logs | Administrative and security audit |
| refresh_sessions | Refresh-session tracking |
| password_reset_tokens | Password reset records |

## 15.2 Entity Relationship Diagram

This is a conceptual model. Final relationships, keys, optionality and constraints must be verified against the actual SQL migrations.

```mermaid
erDiagram
    USERS ||--o{ USER_ROLES : has
    ROLES ||--o{ USER_ROLES : assigned
    USERS ||--o| CITIZEN_PROFILES : owns
    USERS ||--o| STAFF_PROFILES : owns
    DEPARTMENTS ||--o{ STAFF_PROFILES : contains
    DEPARTMENTS ||--o{ COMPLAINTS : handles
    CATEGORIES ||--o{ SUBCATEGORIES : contains
    COMPLAINTS }o--|| CATEGORIES : classified_as
    COMPLAINTS }o--o| SUBCATEGORIES : classified_as
    USERS ||--o{ COMPLAINTS : submits
    COMPLAINTS ||--o{ COMPLAINT_ATTACHMENTS : has
    COMPLAINTS ||--o{ COMPLAINT_ASSIGNMENTS : assigned_history
    COMPLAINTS ||--o{ COMPLAINT_STATUS_HISTORY : tracks
    COMPLAINTS ||--o{ COMPLAINT_MESSAGES : contains
    COMPLAINTS ||--o{ COMPLAINT_INTERNAL_NOTES : contains
    COMPLAINTS ||--o{ COMPLAINT_RESOLUTIONS : resolved_by
    COMPLAINTS ||--o{ COMPLAINT_FEEDBACK : receives
    COMPLAINTS ||--o{ COMPLAINT_ESCALATIONS : escalates
    USERS ||--o{ NOTIFICATIONS : receives
    USERS ||--o{ AUDIT_LOGS : performs
```

## 15.3 Database rules

- Use primary keys for all entities.
- Use foreign keys for relationships.
- Add indexes for frequent filters.
- Use unique constraints for user identifiers and complaint references.
- Use transactions for complaint creation and status transitions.
- Preserve assignment and status history.
- Use Flyway migrations for every schema change.
- Store password hashes only.
- Never store access tokens in ordinary application logs.
- Define retention rules for audit records and attachments.
- Avoid unnecessary storage of sensitive citizen information.

---

# 16. Security and Authorization Coverage

## 16.1 Authentication security

- Passwords must be securely hashed.
- Access tokens must be short-lived.
- Refresh sessions must be protected and revocable.
- Reset tokens must be single-use and expire.
- Login attempts should be rate-limited.
- Account lockout policy must be defined.
- Sensitive responses must not reveal account existence.
- Secrets must not be committed to Git.

A preferred browser design is to keep access credentials out of persistent browser storage and use an appropriately protected refresh-session mechanism, such as a Secure, HttpOnly cookie with CSRF protections where applicable.

Final token lifetime and refresh rotation policy must be documented before implementation.

## 16.2 Authorization security

| Resource | Citizen | Officer | Manager | Admin |
|---|---|---|---|---|
| Own profile | Own | Own | Own | Own |
| Own complaints | Yes | No by default | Department scope | Authorized global access |
| Assigned complaints | No | Assigned only | Department scope | Authorized global access |
| Internal notes | No | Authorized assigned records | Authorized department records | Authorized audited access |
| Department configuration | No | No | Limited if approved | Yes |
| User management | No | No | No by default | Yes |
| Global audit logs | No | No | No by default | Yes |

## 16.3 Security test cases

- Unauthorized user cannot open protected page.
- Citizen cannot access another citizen's complaint.
- Officer cannot access unassigned complaints.
- Manager cannot access another department without permission.
- Citizen cannot read internal notes.
- Inactive account cannot authenticate.
- Expired token cannot access protected API.
- Revoked session cannot refresh.
- Invalid role cannot execute protected action.
- Attachment access checks authorization.
- Direct API requests cannot bypass frontend permissions.
- User cannot modify another user's ID to access records.
- Administrative changes are audited.

---

# 17. Notifications

## 17.1 Proposed notification events

| Event | Recipient |
|---|---|
| Complaint submitted | Citizen |
| Complaint routed | Relevant staff queue |
| Complaint assigned | Officer |
| Complaint reassigned | Relevant staff |
| Work started | Citizen, if policy requires |
| Clarification requested | Citizen |
| Clarification received | Assigned officer |
| Complaint resolved | Citizen |
| Complaint reopened | Responsible department |
| Complaint escalated | Manager |
| SLA approaching deadline | Responsible staff |
| SLA breached | Manager |
| Account created | New staff member |
| Account role changed | Affected user |

## 17.2 Notification features

- Unread count.
- Notification list.
- Read/unread state.
- Click-through navigation.
- Notification timestamp.
- Pagination.
- Mark as read.
- Mark all as read.

Email/SMS/push delivery is a separate decision. The MVP may initially use in-app notifications.

---

# 18. Global UI States and Error Scenarios

Every screen must be designed and tested for the states applicable to it.

| State ID | State | Expected behavior |
|---|---|---|
| UI-001 | Loading | Show progress indicator |
| UI-002 | Empty | Explain no data is available |
| UI-003 | No results | Explain filters returned no results |
| UI-004 | Field validation | Show errors beside fields |
| UI-005 | Server validation | Show useful server response |
| UI-006 | Unauthorized | Redirect or show access denied |
| UI-007 | Forbidden | Explain insufficient permission |
| UI-008 | Not found | Show appropriate not-found screen |
| UI-009 | Network failure | Show retry option |
| UI-010 | Server error | Show safe error message |
| UI-011 | Session expired | Ask user to sign in again |
| UI-012 | Success | Show completion feedback |
| UI-013 | Confirmation | Confirm destructive actions |
| UI-014 | Concurrent update | Ask user to refresh/reconcile |
| UI-015 | Upload failure | Explain failure and allow retry |

## 18.1 Important scenarios

- Double-clicking submit.
- Browser refresh during submission.
- Back button after logout.
- Session expiry during a form.
- Network loss during file upload.
- Two officers updating the same complaint.
- Manager reassigning while an officer is working.
- Complaint status changing while another user views it.
- User changing filters while pagination is active.
- Unauthorized deep link.
- Invalid or expired attachment download link.

---

# 19. Figma Screen and Prototype Coverage

## 19.1 Required Figma Pages

Create the following page structure in the existing Figma file:

1. `00 - Cover and Project Overview`
2. `01 - Design Foundations`
3. `02 - Shared Components`
4. `03 - Public Website and Authentication`
5. `04 - Citizen Portal`
6. `05 - Officer Portal`
7. `06 - Department Manager Portal`
8. `07 - Super Admin Portal`
9. `08 - Responsive Designs`
10. `09 - Prototype User Journeys`

## 19.2 Shared Design Foundations

Define:

- Primary and secondary colors.
- Background and surface colors.
- Typography scale.
- Spacing system.
- Border radius.
- Shadows.
- Icons.
- Button variants.
- Input variants.
- Status colors.
- Priority indicators.
- Table styles.
- Modal styles.
- Toast styles.

## 19.3 Prototype Journeys

Create working prototype connections for:

### Journey A: Citizen

Landing → Register → Registration success → Login → Dashboard → New complaint → Category → Details → Location → Attachment → Review → Submit → Confirmation → My complaints → Complaint details → Logout.

### Journey B: Officer

Login → Officer dashboard → Assigned queue → Complaint details → Start work → Add note → Request clarification → Citizen responds → Resume work → Resolve → Logout.

### Journey C: Manager

Login → Manager dashboard → Department queue → Review complaint → Assign officer → Monitor SLA → Reassign or escalate → Review resolution → Logout.

### Journey D: Super Admin

Login → Admin dashboard → Users → Create staff account → Assign role → Departments → Categories → Routing rules → SLA policies → Audit logs → Logout.

## 19.4 Figma verification

For every screen, record:

- Figma page.
- Frame name.
- Desktop layout.
- Mobile layout.
- Main user action.
- Navigation destination.
- Error state.
- Empty state.
- Loading state.
- Related requirement ID.

**Current Figma status:** The design specification exists, but the actual Figma canvas must be inspected and populated. Do not mark screens as DESIGNED until they exist in the Figma file.

---

# 20. Traceability Matrix

This is the most important tracking mechanism in the project.

Every feature must have a complete trace from requirement to verification.

| Requirement ID | Screen ID | User action | API | Backend module | Database | Test ID | Status |
|---|---|---|---|---|---|---|---|
| AUTH-REG-001 | AUTH-001 | Register citizen | POST /auth/register | Auth | users | AUTH-T001 | NOT_STARTED |
| AUTH-LOG-001 | AUTH-003 | Login | POST /auth/login | Auth | users, refresh_sessions | AUTH-T011 | NOT_STARTED |
| CIT-CMP-001 | CIT-002 to 007 | Submit complaint | POST /complaints | Complaint | complaints | CIT-T001 | NOT_STARTED |
| CIT-LIST-001 | CIT-008 | View own complaints | GET /citizens/me/complaints | Complaint | complaints | CIT-T020 | NOT_STARTED |
| OFF-WRK-001 | OFF-004 | Start work | POST /complaints/{id}/start-work | Workflow | complaints, complaint_status_history | OFF-T001 | NOT_STARTED |
| MGR-ASG-001 | MGR-004 | Assign complaint | POST /complaints/{id}/assign | Assignment | complaint_assignments | MGR-T001 | NOT_STARTED |
| ADM-USR-001 | ADM-003 | Create staff | POST /admin/users | User Management | users, staff_profiles | ADM-T001 | NOT_STARTED |

Expand this table as individual requirements are approved.

For actual implementation, add these fields:

- SRS reference.
- Figma frame link.
- Frontend route.
- Frontend component.
- OpenAPI operation ID.
- Backend controller.
- Backend service.
- Authorization rule.
- Database migration.
- Database tables/columns.
- Unit test.
- Integration test.
- E2E test.
- Manual QA evidence.
- Git commit or pull request.
- Verification date.

No feature should be considered complete while critical traceability fields are missing.

---

# 21. Testing Strategy

## 21.1 Backend tests

Use JUnit and Mockito.

Test:

- Service business rules.
- Validation.
- Workflow transitions.
- Assignment rules.
- Priority calculations.
- SLA calculations.
- Authorization decisions.
- Repository behavior.
- Transaction handling.
- Error handling.

## 21.2 Database integration tests

Use a dedicated test database.

Verify:

- Flyway migrations.
- Constraints.
- Relationships.
- Indexes where relevant.
- Transaction rollback.
- Duplicate prevention.
- Historical record preservation.

Do not run destructive tests against the development database.

## 21.3 Frontend tests

Use Vitest and React Testing Library.

Verify:

- Component rendering.
- Form validation.
- Button actions.
- Navigation.
- Loading state.
- Error state.
- Empty state.
- Role-based menu rendering.
- API failure handling.

## 21.4 End-to-end tests

Use Playwright.

Minimum E2E scenarios:

1. Citizen registers and logs in.
2. Citizen submits a complaint.
3. Citizen views complaint details.
4. Manager assigns the complaint.
5. Officer starts work.
6. Officer requests clarification.
7. Citizen responds.
8. Officer resolves complaint.
9. Citizen views resolution.
10. Citizen reopens an eligible complaint.
11. Manager reviews escalation.
12. Super Admin provisions a staff account.
13. Unauthorized access is denied.
14. Every role logs out successfully.

## 21.5 Negative testing

Test:

- Missing fields.
- Invalid IDs.
- Invalid status transitions.
- Unauthorized actions.
- Duplicate submissions.
- Expired sessions.
- Invalid tokens.
- Unsupported attachments.
- Oversized files.
- Concurrent updates.
- Database failures.
- Network timeouts.

---

# 22. Accessibility and Responsive Design

## 22.1 Responsive breakpoints

Use a consistent responsive strategy for:

- Mobile.
- Tablet.
- Desktop.
- Wide desktop.

The exact breakpoint values should be defined in the design system.

## 22.2 Accessibility requirements

- Keyboard navigation.
- Visible focus states.
- Accessible labels.
- Form error association.
- Sufficient color contrast.
- Semantic headings.
- Accessible dialogs.
- Screen-reader-friendly status labels.
- Do not use color as the only status indicator.
- Respect reduced-motion preferences.

## 22.3 Responsive verification

Every primary screen must be checked for:

- No horizontal overflow.
- Usable navigation.
- Readable tables or alternative mobile layouts.
- Usable forms.
- Accessible action buttons.
- Appropriate modal sizing.
- Correct content hierarchy.

---

# 23. Development Roadmap

Development should proceed in controlled phases.

## Phase 00 - Repository and Environment Audit

Tasks:

- Inspect repository structure.
- Inspect frontend setup.
- Inspect backend setup.
- Inspect Maven configuration.
- Inspect Java version.
- Inspect Node and npm versions.
- Inspect PostgreSQL connection.
- Inspect existing migrations.
- Inspect current database tables.
- Inspect existing tests.
- Identify incomplete or duplicate implementations.

Deliverables:

- Repository audit.
- Environment confirmation.
- Existing functionality inventory.
- Gap report.

**Exit condition:** We know exactly what already exists and what still needs development.

## Phase 01 - Requirements and Decisions

Tasks:

- Compare SRS with this matrix.
- Resolve missing business rules.
- Confirm authentication policy.
- Confirm user onboarding.
- Confirm role permissions.
- Confirm workflow transitions.
- Confirm SLA policy.
- Confirm attachment rules.

Deliverables:

- Approved requirements.
- Open-decision register.
- Updated SRS.

**Exit condition:** No unresolved P0 decision blocks the first implementation slice.

## Phase 02 - Design Foundations

Tasks:

- Create Figma foundations.
- Define color system.
- Define typography.
- Define spacing.
- Define shared components.
- Define navigation.
- Design responsive layouts.

Deliverables:

- Design system.
- Shared components.
- Figma page structure.

## Phase 03 - Public Website and Authentication Design

Tasks:

- Landing page.
- Login.
- Registration.
- Forgot password.
- Reset password.
- Access denied.
- Session expired.
- Logout.

Deliverable:

- Reviewed authentication Figma flow.

## Phase 04 - Authentication Backend

Tasks:

- User entity.
- Role entity.
- User-role relationship.
- Password hashing.
- Registration API.
- Login API.
- Current-user API.
- Session refresh.
- Logout.
- Password recovery.
- Authentication tests.

**Exit condition:** Authentication backend works with automated tests.

## Phase 05 - Authentication Frontend

Tasks:

- Registration page.
- Login page.
- Form validation.
- Auth state.
- Protected routes.
- Role resolution.
- Session handling.
- Logout.
- Error states.

**Exit condition:** Every role can log in and is redirected to the correct authorized workspace.

## Phase 06 - Shared Application Shell

Tasks:

- Sidebar.
- Topbar.
- Breadcrumbs.
- Profile menu.
- Notifications menu.
- Role-based navigation.
- Workspace switching if required.
- Responsive navigation.

## Phase 07 - Administration Foundation

Tasks:

- Staff account management.
- Role management.
- Department management.
- Category management.
- Subcategory management.
- Routing configuration.

## Phase 08 - Citizen Complaint Vertical Slice

Tasks:

- Citizen dashboard.
- Category selection.
- Complaint form.
- Location.
- Attachment upload.
- Review.
- Submission.
- Reference number.
- Complaint list.
- Complaint details.

**Exit condition:** A citizen can create and track a complaint from start to finish.

## Phase 09 - Manager Workflow

Tasks:

- Department dashboard.
- Department queue.
- Review.
- Assignment.
- Reassignment.
- Priority management.
- SLA monitoring.
- Escalation.

## Phase 10 - Officer Workflow

Tasks:

- Officer dashboard.
- Assigned queue.
- Complaint workspace.
- Start work.
- Internal notes.
- Public messages.
- Clarification.
- Resolution.
- Evidence upload.

## Phase 11 - Citizen Follow-up

Tasks:

- Clarification response.
- Public conversation.
- Timeline.
- Reopening.
- Feedback.
- Notifications.

## Phase 12 - Super Admin Completion

Tasks:

- Global dashboard.
- Audit logs.
- SLA configuration.
- Priority configuration.
- Routing configuration.
- Administrative complaint access.
- Notification templates.

## Phase 13 - Reports

Tasks:

- Department reports.
- Global reports.
- SLA reports.
- Officer workload.
- Complaint trend reports.
- Export permissions.

## Phase 14 - Security and Data Integrity

Tasks:

- Authorization testing.
- IDOR testing.
- Session revocation.
- Attachment security.
- Audit verification.
- Workflow integrity.
- Concurrent update handling.
- Input validation.

## Phase 15 - Responsive and Accessibility Testing

Tasks:

- Mobile testing.
- Tablet testing.
- Desktop testing.
- Keyboard navigation.
- Screen-reader checks.
- Contrast checks.

## Phase 16 - Final End-to-End Regression

Tasks:

- Run backend tests.
- Run frontend tests.
- Run integration tests.
- Run E2E tests.
- Verify every role.
- Verify every workflow.
- Verify logout.
- Verify error handling.
- Update documentation.
- Record remaining known limitations.

---

# 24. Open Decisions Register

These decisions must be confirmed rather than silently assumed.

| ID | Decision | Proposed direction | Status |
|---|---|---|---|
| DEC-001 | Citizen registration fields | Name, email, mobile, password | TO_CONFIRM |
| DEC-002 | Citizen email verification | Not required in initial MVP if SRS confirms | TO_CONFIRM |
| DEC-003 | Staff onboarding | Invitation/setup link | TO_CONFIRM |
| DEC-004 | Multiple roles per user | Support if required by business rules | TO_CONFIRM |
| DEC-005 | Login identifier | Email | TO_CONFIRM |
| DEC-006 | Access token lifetime | Short-lived | TO_CONFIRM |
| DEC-007 | Refresh token policy | Rotation and revocation | TO_CONFIRM |
| DEC-008 | Logout behavior | Revoke current session | TO_CONFIRM |
| DEC-009 | Logout all devices | Decide whether MVP supports it | TO_CONFIRM |
| DEC-010 | Password reset delivery | Email or development-only mechanism | TO_CONFIRM |
| DEC-011 | Account lockout | Configure attempt limit and duration | TO_CONFIRM |
| DEC-012 | Attachment maximum size | Define numeric limit | TO_CONFIRM |
| DEC-013 | Attachment maximum count | Define numeric limit | TO_CONFIRM |
| DEC-014 | File storage | Local/private storage for MVP | TO_CONFIRM |
| DEC-015 | SLA calculation | Define calendar/business hours | TO_CONFIRM |
| DEC-016 | SLA pause | Define waiting-for-citizen behavior | TO_CONFIRM |
| DEC-017 | Reopen period | 14 days, with exact start point defined | TO_CONFIRM |
| DEC-018 | Reopen maximum | Two citizen-initiated reopenings | TO_CONFIRM |
| DEC-019 | Resolution auto-close | Define whether and when automatic closure occurs | TO_CONFIRM |
| DEC-020 | Rejection | Define terminal behavior and appeal policy | TO_CONFIRM |
| DEC-021 | Reports | Define export formats and permissions | TO_CONFIRM |
| DEC-022 | Notification delivery | In-app first; external channels later | TO_CONFIRM |
| DEC-023 | User deactivation | Define active-session and assignment behavior | TO_CONFIRM |
| DEC-024 | Clarification return state | Restore previous valid working state | TO_CONFIRM |
| DEC-025 | Manager resolution review | Decide whether approval is required | TO_CONFIRM |

---

# 25. Definition of Done

A feature is complete only when all applicable items are satisfied.

- [ ] Requirement documented.
- [ ] Business rules confirmed.
- [ ] Permission rules documented.
- [ ] Figma screen created.
- [ ] Loading state designed.
- [ ] Empty state designed.
- [ ] Error state designed.
- [ ] Success state designed.
- [ ] Responsive behavior checked.
- [ ] API contract documented.
- [ ] Backend implementation completed.
- [ ] Database migration completed.
- [ ] Backend authorization implemented.
- [ ] Input validation implemented.
- [ ] Frontend integration completed.
- [ ] Unit tests passed.
- [ ] Integration tests passed.
- [ ] E2E tests passed where applicable.
- [ ] Negative scenarios tested.
- [ ] Security checks passed.
- [ ] Documentation updated.
- [ ] Traceability matrix updated.
- [ ] Actual verification evidence recorded.

A feature must not be marked VERIFIED if a critical security or workflow test is failing.

---

# 26. Development Progress Tracker

Use this table to maintain the overall status.

| Phase | Description | Status |
|---|---|---|
| 00 | Repository and environment audit | NOT_STARTED |
| 01 | Requirements and decisions | NOT_STARTED |
| 02 | Design foundations | NOT_STARTED |
| 03 | Authentication design | NOT_STARTED |
| 04 | Authentication backend | NOT_STARTED |
| 05 | Authentication frontend | NOT_STARTED |
| 06 | Shared application shell | NOT_STARTED |
| 07 | Administration foundation | NOT_STARTED |
| 08 | Citizen complaint workflow | NOT_STARTED |
| 09 | Manager workflow | NOT_STARTED |
| 10 | Officer workflow | NOT_STARTED |
| 11 | Citizen follow-up | NOT_STARTED |
| 12 | Super Admin completion | NOT_STARTED |
| 13 | Reports | NOT_STARTED |
| 14 | Security and data integrity | NOT_STARTED |
| 15 | Responsive and accessibility | NOT_STARTED |
| 16 | Final E2E regression | NOT_STARTED |

Update the status only after checking the actual code, design and tests.

---

# 27. Rules for Future Development Sessions

Any future developer or AI coding session must follow these rules.

1. Read this document before implementing a new module.
2. Read the SRS and detailed development plan.
3. Inspect the actual repository before modifying code.
4. Do not assume that a documented feature already exists.
5. Do not create duplicate API endpoints or database tables without checking existing implementation.
6. Do not modify existing migrations that have already been applied; create a new migration instead.
7. Keep business logic in backend services.
8. Enforce authorization in the backend.
9. Do not expose internal notes to citizens.
10. Use synthetic demonstration data.
11. Do not introduce unnecessary microservices.
12. Add tests with each important feature.
13. Update OpenAPI when APIs change.
14. Update the database documentation when relationships change.
15. Update Figma when screen behavior changes.
16. Update this matrix after implementation.
17. Never mark a feature VERIFIED without running the relevant checks.
18. Keep the README and handoff instructions current.

## Required handoff update after every development phase

Record:

- What was implemented.
- Files created.
- Files modified.
- Database migrations added.
- API endpoints added or changed.
- Tests added.
- Tests executed and results.
- Screens created or modified in Figma.
- Known bugs.
- Remaining decisions.
- Exact next development task.

---

# 28. First Development Target

We should not attempt to build all modules simultaneously.

The first target should be a complete authentication vertical slice.

### Authentication implementation order

1. Inspect existing repository.
2. Inspect current database schema.
3. Confirm the authentication requirements.
4. Design login and registration in Figma.
5. Define the authentication API.
6. Implement user and role database entities.
7. Create Flyway migrations.
8. Implement registration.
9. Implement login.
10. Implement role resolution.
11. Implement protected APIs and routes.
12. Implement forgot/reset password according to the agreed policy.
13. Implement logout and session revocation.
14. Add backend tests.
15. Add frontend tests.
16. Run end-to-end authentication tests for all four roles.

### Authentication completion criteria

- Citizen can register.
- Staff accounts can be provisioned securely.
- All four roles can authenticate.
- Users receive only authorized access.
- Users are redirected to the correct workspace.
- Invalid credentials are handled safely.
- Inactive users cannot log in.
- Protected endpoints enforce permissions.
- Session expiry works.
- Logout works.
- Automated tests pass.

Only after this vertical slice is verified should we move to the next module.

---

# 29. Final Project Completion Criteria

The application is considered functionally complete for the MVP when:

1. All public pages work.
2. Authentication works for all four roles.
3. Every role sees the correct dashboard and navigation.
4. Citizens can create and track complaints.
5. Officers can process assigned complaints.
6. Managers can assign, monitor and escalate complaints.
7. Super Admin can manage application configuration.
8. The complaint lifecycle works with valid transitions.
9. Notifications work for approved events.
10. Attachments are protected.
11. Internal notes remain private.
12. SLA and priority rules work.
13. Audit logs record sensitive administrative actions.
14. All protected APIs enforce authorization.
15. All primary screens have responsive layouts.
16. Automated tests cover the critical workflows.
17. The complete application can be run using documented setup instructions.
18. The SRS, development plan, UI/UX blueprint and this matrix agree with the implemented behavior.

---

# 30. Master Traceability Principle

For every feature in this application, we must be able to answer these questions:

1. Why does this feature exist?
2. Which requirement describes it?
3. Which user role needs it?
4. Which Figma screen represents it?
5. What action does the user perform?
6. Which API handles the action?
7. Which backend service implements the business logic?
8. Which database tables store the data?
9. Which security rules protect it?
10. Which test cases verify it?
11. Has the feature actually been implemented?
12. Has it actually been tested?
13. Has it been verified end to end?

If we cannot answer these questions, the feature is not fully traced.

**This document is the master functional coverage and development handoff baseline for the Citizen Services & Grievance Management Portal.**

How we should use this document
I recommend keeping three documents as our primary project references:
Document	Responsibility
Full Requirements SRS	What the application must do
Detailed Development Plan	How and in what order we build it
End-to-End Functional Coverage Matrix	Whether every requirement has been designed, implemented and tested
Our immediate next step
We should begin with Phase 00 – Repository and Environment Audit. Before writing new code, we need to inspect the existing project so we don't duplicate the PostgreSQL schema, APIs, components or migrations that we've already created.

Please provide the current project folder as a ZIP or make its files available here. Then we can compare the actual implementation against this matrix and identify exactly what is missing.

---

## Implementation snapshot — V1010 (25 December 2026)

The earlier requirement/design text remains the source of truth; this dated appendix records implementation rather than approving unresolved decisions. See [UI coverage](../design/UI-COVERAGE.md), [verification](../verification/V1010-VERIFICATION.md) and [update guide](../../UPDATE_GUIDE.md).

Implemented core: business-hour SLA cycles, warning/breach/escalation, reasoned priority override, frozen configuration snapshots, versioned routing and default-policy administration, private evidence after submission, role profiles/password change, guarded staff/account administration with immediate session-generation checks, exceptional department reroute, scoped summary reports, past-officer history metadata and local demo reset. All previous catalogue, workflow, conversation, feedback and notification functions remain.

Implementation choices requiring operational review before production: PostgreSQL byte storage (5 MiB/file, ten files per complaint) avoids losing files without a deployment change, but needs scanning, retention and/or an object-storage adapter before real use. Existing active cases use a clearly labelled SLA upgrade-time baseline; no historic outcomes are fabricated. Reset uses an inspectable dev/test outbox only; hosted delivery stays disabled. Default calendars/targets are synthetic demo settings, not statutory or service guarantees. The scheduler requires a live process. No arbitrary user-created permissions or new roles, no deployment change.

Remaining: pre-submit evidence, real mail and notification templates, contact workflow, device/session management, auto-close/reminder policy, additional scoped SLA authoring, reporting/export and responsive/visual acceptance. Manager resolution review still needs owner decision. No requirement marked proposed is automatically approved by this implementation record.

---

## Release acceptance update — V1014 (25 December 2026)

The V1010 snapshot above is historical. V1014 adds the planned P1 closure/reminder working defaults (FD-19), editable in-app notification labels, session list and immediate individual/all revocation, evidence selection before complaint acceptance (actual upload afterwards), staff evidence visibility/context, SHA-256 of stored bytes, new JPEG/PNG image metadata stripping, aggregate CSV, and authenticated support tickets with private admin reply. Notification previews remain generic and contain no complaint body. Optional permission-based phone/browser alerts use the portal's unread count while signed in and the page is running; no external SMS/email delivery, no service credentials.

The closure switch starts enabled with seven calendar-day closure and day-five reminder on **new resolutions only**, with at least two days after actual reminder. Existing resolved rows are not retrospectively scheduled. If hosting sleeps, evaluation resumes later. The explicit switch pauses future checks; changed day values apply to newly scheduled resolutions. These remain demo defaults, not government commitments.

For a same-day portfolio release, retain the complaint MVP scope and run the local test/release steps in [UPDATE_GUIDE.md](../../UPDATE_GUIDE.md). [UI coverage](../design/UI-COVERAGE.md) marks actual implemented/partial frames. [Verification](../verification/V1014-VERIFICATION.md) distinguishes test evidence from pending owner acceptance. The original decision register is not rewritten. No real email/SMS or verified phone ownership, malware scanning, scalable storage, persisted draft, map pin, scoped SLA authoring, dynamic permissions or advanced analytics has been added. DEC-025 resolution review remains an explicit owner decision outside MVP; service-application module and additional workflow automation remain post-MVP. No deployment-file modifications.


## UI V2.1 implementation — 25 December 2026

Owner-approved presentation revision layered on the V1014 schema. The [approved HTML](../design/CivicConnect_Figma_Design_Pack.html) is the current visual reference. Both Super Admin navigation groups are independent accordions; dashboard and account are pinned and only the central menu may overflow. The remaining three roles use direct, deduplicated links. Account settings consolidates profile, password, sessions and browser alerts. Service directory merges Services/Categories; old URL redirects. Signed-in help uses the existing private support API; fictitious contact information and repeated authenticated disclaimers are removed. Meaningful public/registration disclosure remains. Manager workload and aggregate reporting are separate views; aggregate CSV omits personal identifiers. Dashboards use live scoped data rather than illustrative metrics. No new schema, migration, API, deployment, environment or business-rule change; role and record-scope checks remain server-enforced. No approval of previously deferred decisions is implied. See [frame coverage](../design/UI-COVERAGE.md), [verification](../verification/UI-V2.1-VERIFICATION.md) and [update guide](../../UPDATE_GUIDE.md).
