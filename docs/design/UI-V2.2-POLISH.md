# CivicConnect UI V2.2 — presentation polish
**26 December 2026 · V1014 database schema unchanged**

This addendum supersedes the visual details below in the approved V2.1 HTML design pack, which remains intact as the historical frame reference. It does not change role permissions, complaint workflow, API contracts, data policy or deployment. The React implementation is the current working UI.

## Shared design standards

| Element | V2.2 decision |
|---|---|
| Sidebar | Existing pinned dashboard, branding and account zones; Super Admin Administration/Operations accordions remain independent. Use a right chevron when collapsed and a down chevron when expanded. All four roles use consistent line icons. |
| Header account dropdown | Avatar, name and role; Account settings, Help & support, Sign out. Active sessions and Browser alerts remain directly accessible through Account settings tabs. Escape/outside click dismisses the menu. |
| Buttons | Primary minimum 40px; secondary 36px; compact actions 32px; mobile touch controls at least 44px where rule applied. No vertical stretch alongside input labels. |
| Filter bars | Align inputs and controls at their bottom edge, with 8–12px gaps; wrap rather than overflow. Refresh icon buttons retain accessible names and tooltips. |
| Lists | Shared arrow pagination; current page number only, because the API returns hasNext, not total pages or total records. No pagination on a single first page; Previous remains available if a later page becomes empty. Refresh remains usable independently. Conversation paging retains newer/older labels. |
| Empty states | Center the empty message in the relevant content panel; use compact states inside small subsections. Do not center ordinary labels, paragraphs or field validation. |
| Cards | 20px desktop padding, 16px on narrow viewports; equal-height metric cards, meaningful spacing; avoid duplicate section margin. |
| Tables | Text left, quantitative reports/counts right, row actions right where marked. On small screens, keep headers visible and scroll the table itself instead of hiding column labels. |
| Forms | Compact predictable controls; narrower account forms, wrapped checkbox label, visible keyboard focus. |
| Public/auth | Consistent spacing, narrower prose in authenticated shell, compact recovery links, responsive service cards, flow diagram and navigation. Public independent-project disclosures retained. |

## Screen-level changes

- **Notifications (all roles):** All/Unread filters left; compact Mark all as read and Refresh right. Individual Mark read and View complaint actions together on the right. Empty inbox centered; pagination hidden for one page.
- **SLA watch/monitoring and Escalations:** compact Refresh beside the selected filter; equal-height centered metric cards; readable priority labels; centered empty result. Shared by Officer, Department Manager and Super Admin.
- **Reports:** date inputs aligned with Apply period; Export summary CSV beside report-period explanation. Three sections: SLA overview (tracked cycles, upgrade baselines, escalations), Service performance (response met/breached, resolution met/breached), Citizen feedback (responses, average rating). All nine original API metrics retained; zero remains zero, null rating remains an em dash. Upgrade baselines has a keyboard-accessible explanation. Department/category and workload counts align right.
- **Support:** Inbox title, Open requests only and compact Refresh in a shared toolbar. Subject/status separated; response visually grouped; reply/close aligned right. Existing message submission/reply logic unchanged.
- **Dashboard:** equal-height counts, compact SLA summary, centered empty recent/workload/group results, separate Administration and Operations quick links.
- **Complaint queues, staff/accounts, audit, work history, communication:** compact pagination and centered empty results; shorter button sizes, consistent filters and table headers.
- **Departments/categories/subcategories/routing:** centered empty tables where applicable, smaller action buttons and right-aligned action or numeric columns where marked.
- **Profile, password, browser alerts, active sessions, sign-in and recovery:** shared control styles and readable settings width; compact refresh, recognizable destructive sign-out action. All account tabs remain.
- **Other functional screens:** benefit from common header, button, card, field, label, modal and responsive rules. No removal of contextual warnings, validation messages, security controls or unsupported feature limitations.

## Acceptance criteria

1. All existing role-scoped paths and actions still work; no new account role can be selected during public registration.
2. Verify the account dropdown has exactly three destinations/actions and the settings tabs expose all four sections.
3. Check 1366 × 768 desktop, 768px tablet and 390px phone, including empty and populated states, long titles/emails and keyboard navigation.
4. Date filters and Refresh fit without stretched controls. Report values and CSV data remain sourced from existing APIs.
5. Pagination appears only when the previous or next page is available, and row actions remain readable.
6. No database or deployment changes; see the current release verification for the automated checks and their limits.
