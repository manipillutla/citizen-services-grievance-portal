# Frontend

React 19 + TypeScript + Vite. Sign-in, registration and a protected home page are in place; complaint screens come in later slices.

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
  api/        http client (token renewal, problem+json errors), auth and admin calls, in-memory token store
  auth/       AuthContext (session restore, login, logout), ProtectedRoute and RoleRoute (access-denied frame)
  components/ Modal, PageHeader, RouteTabs, Pill, TextField, PasswordField, form controls
  forms/      useLoad (data loading) and API error helpers
  layout/     AppShell (role sidebar, breadcrumb), AuthLayout (split sign-in screen), navConfig (menus per role)
  pages/      Login, Register, RegisterSuccess, SignedOut, Dashboard, admin/ (departments, categories, subcategories)
  test/       test helpers
  index.css   design tokens and component styles, ported from docs/design/CivicConnect_Figma_Design_Pack.html
```

Design reference: `docs/design/CivicConnect_Figma_Design_Pack.html`. Build status per frame: `docs/design/UI-COVERAGE.md`.

## Session handling

- The access token (15 minutes) is kept only in memory (`api/tokenStore.ts`), never in localStorage or sessionStorage.
- After a page reload the app calls `/api/v1/auth/refresh`; the browser sends the HttpOnly refresh cookie and the server rotates it.
- Concurrent refresh calls share a single request, because the server treats a reused refresh token as theft and ends the session.
- A 401 on a normal request triggers one refresh and one retry; if that fails the user is returned to the sign-in page.
