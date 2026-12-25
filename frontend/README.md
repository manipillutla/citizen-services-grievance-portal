# Frontend

**UI V2.2 (V1014 schema):** Builds on the approved V2.1 menus and role workspaces with shared Icon, Pagination, RefreshButton and EmptyState components, compact filters, three-item account dropdown, readable report groupings, support/dashboard alignment and responsive styles. No new packages. See [polish addendum](../docs/design/UI-V2.2-POLISH.md), [coverage](../docs/design/UI-COVERAGE.md) and [verification](../docs/verification/UI-V2.2-VERIFICATION.md).

React 19 + TypeScript + Vite. Public pages, sign-in/registration, all role workspaces, complaint submission/tracking, manual workflow, communications/feedback, inbox, oversight, SLA, evidence, profiles, routing and policies, account administration, reports and local demo reset screens are in place.

## Run (Windows PowerShell)

```powershell
cd frontend
npm install          # first time, and after pulling package changes
npm run dev          # http://localhost:5173 (the backend must be running on port 8080)
npm run lint
npm test
npm run build
```

In development the browser talks only to the Vite server, which forwards `/api` and `/actuator` to `http://localhost:8080`. That keeps the refresh-token cookie same-origin.

## Why the toolchain looks unusual

Some Windows machines run an Application Control policy (for example Smart App Control) that refuses to load unsigned native files. The newest Vite (8) depends on a native Rolldown binary, and the first scaffold failed on such a machine with "An Application Control policy has blocked this file".

This project therefore avoids native files completely:

| Need | Choice | Why |
|---|---|---|
| Bundler | Vite 7 with `rollup` replaced by `@rollup/wasm-node` | WebAssembly instead of a native binary (see `overrides` in `package.json`) |
| Transpiler | `esbuild` replaced by `esbuild-wasm` | same reason |
| Type checking | TypeScript 5.9 | pure JavaScript (TypeScript 7 ships a native compiler) |
| Linting | ESLint 9 + typescript-eslint | pure JavaScript (Oxlint is a native binary) |
| Tests | Vitest 4 + jsdom | pure JavaScript |

`.npmrc` sets `legacy-peer-deps=true` because npm 10 can fail while resolving this dependency set otherwise.

Builds are a little slower than with native tools. If your machine has no such policy you can move to the native toolchain later; nothing in `src/` depends on this choice.

## Structure

```
src/
  api/        http client (token renewal, problem+json errors), auth, admin, public catalogue, complaints, workflow and staff calls, in-memory token store
  auth/       AuthContext (session restore, login, logout), ProtectedRoute and RoleRoute (access-denied frame)
  components/ Icon, ListControls, Modal, PageHeader, RouteTabs, Pill, TextField, PasswordField, form controls
  forms/      useLoad (data loading) and API error helpers
  layout/     AppShell (role sidebar), PublicLayout (visitor header tabs and footer), HomeGate ("/" is the public home or the workspace), AuthLayout, navConfig
  pages/      Login, Register, RegisterSuccess, SignedOut, Dashboard, public/ (landing and info pages), complaint/ (wizard), workflow/ (queues, details, timeline, actions, communication and feedback), NotificationsPage, admin/ (departments, categories, subcategories, staff, global complaint access and audit)
  test/       test helpers
  index.css   design tokens and component styles, ported from docs/design/CivicConnect_Figma_Design_Pack.html
```

Design reference: `docs/design/CivicConnect_Figma_Design_Pack.html`. Build status per frame: `docs/design/UI-COVERAGE.md`.

## Session handling

- The access token (15 minutes) is kept only in memory (`api/tokenStore.ts`), never in localStorage or sessionStorage.
- After a page reload the app calls `/api/v1/auth/refresh`; the browser sends the HttpOnly refresh cookie and the server rotates it.
- Concurrent refresh calls share a single request, because the server treats a reused refresh token as theft and ends the session.
- A 401 on a normal request triggers one refresh and one retry; if that fails the user is returned to the sign-in page.

## V1010 release checks

See [verification](../docs/verification/V1010-VERIFICATION.md) for exact build, lint and test results. The frontend adds SLA monitor/configuration, attachment upload/download, profile/password change, workspace selector, account management, routing and priority configuration, scoped reporting and reset screens. The production password-reset delivery adapter is not configured; the local demo outbox is only for dev/test.

The access and refresh tokens are invalidated on account status, staff role/department or password changes. Workspace selection changes navigation, not the server-side authorization.


## V1014 release candidate

New screens: notification templates/closure policy, active sessions, support inbox. The complaint wizard now has five steps and files are queued in memory, then uploaded after acceptance. Officer evidence has visibility/context controls; reporting can export a local CSV of already authorized aggregate responses. The account menu allows optional secure-context browser alerts; permission must be granted, a small service worker only displays notifications (no request caching), and the signed-in portal must remain open. Actual SMS or email requires a separate provider; no external configuration needed for core workflows.

See [V1014 verification](../docs/verification/V1014-VERIFICATION.md).
