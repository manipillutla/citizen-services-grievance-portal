# V1014 release verification — 25 December 2026

**Scope:** full source release candidate for local owner acceptance and a hosted synthetic-data portfolio demo. Not a production/security certification. Based on the V1010 handoff; no hosted service or Neon data was modified.

## Verified in the build workspace

| Check | Result |
|---|---|
| Java 21-target main and test compilation | Passed using Eclipse Java compiler and project dependencies |
| Backend JUnit suite | **78/78 passed**, 0 skipped, 0 failures; includes real PostgreSQL 16.8 integration tests |
| Clean standard Flyway migration path | **18 migrations** applied and validated (V1–V4, V1001–V1014); no demo seed on standard profile |
| Upgrade from V1010 + V1000 local demo | **Passed**; all 19 migrations valid; complaint/account/sample attachment bytes preserved, new SHA-256 correctly backfilled; no legacy closure schedules |
| React/TypeScript production build | **Passed**; `tsc -b && vite build` |
| Frontend ESLint | **Passed** |
| Frontend Vitest suite | **129/129 passed**, 24 test files |
| Live development-profile API / SPA smoke | **Passed**; all four roles (CITIZEN, OFFICER, MANAGER, SUPER_ADMIN), 21 SPA URLs, built JS asset, new API endpoints, anonymous 401 and non-admin 403 |
| Standard/production-profile live smoke | **Passed** on disposable DB; health, citizen-only registration, secure refresh cookie, no demo users, demo password reset unavailable; documented guarded first-admin bootstrap tested, previous citizen session invalidated, admin endpoints authorized |
| Source preservation | All 275 previous V1010 source archive files retained; 20 protected prior files (deployment, render.yaml, .dockerignore and older migrations) byte-identical |
| Full Maven lifecycle / Docker build / hosted rollout | **Not executed**: Maven and Docker executables unavailable in this workspace; run owner's `mvn clean verify`, Docker/Render build and smoke after local success |
| Visual browser and responsive testing | **Not executed**: Chromium launch failed because the installed wrapper had no browser engine. React component tests and HTTP SPA routes passed; real desktop/mobile rendering, keyboard navigation, accessibility and notifications still need owner testing |

## Regression coverage and behavior

- Automatic closure follows the plan's default day-five reminder and day-seven due date for newly resolved complaints, with at least two days after the actual reminder; disabling the policy stops the job. Tests cover scheduling, grace, closure, and audit/history. Existing resolved complaints are deliberately not retroactively scheduled.
- Notification template editing is versioned; fixed event types and recipients, safe text only. In-app notifications remain independent of any provider.
- Session-family revocation is persisted, and the JWT session generation and family are checked. Tests cover own-session listing/revocation, old token rejection and sign-out-all behavior; public registration remains citizen-only.
- Citizen-facing evidence never exposes staff-internal attachments via list or download. Stored-byte SHA-256, attachment metadata and aggregate storage constraints are in place. New JPEG/PNG images are decoded and re-encoded; original pre-upgrade bytes retained. No malware scanner or PDF sanitization. Existing files are marked NOT_SCANNED; do not treat the hash as malware detection.
- Authenticated contact/support messaging is private to the owner and admin, rate limited and reply-audited; anonymous contact form and email delivery not included.
- Frontend release tests cover closure/template settings, session revocation, signed-in support, and generic browser-alert behavior. Browser alerts depend on a supported secure context and permission, and can only notice updates while the portal can poll. They are **not SMS or reliable background push**. No automatic phone verification, SMS OTP, email or provider credentials included.

## Owner rollout gates

1. Follow root `UPDATE_GUIDE.md`: overlay source without removing `.git`, `.env`, `.neon`, database content or local credentials. Do not alter historical Flyway files. If the real database has legacy V5, inconsistent checksums, or a demo seed on hosted DB, stop and reconcile the exact database history before startup.
2. Run Maven Java 21 tests on a separate disposable PostgreSQL database and npm clean install/lint/test/build. Confirm every role journey in a real browser, including a phone screen and notification permission behavior.
3. Use only synthetic evidence/complaints and securely provisioned accounts. Do not turn on the dev profile or demo mail on Render. Back up Neon, check staged files for secrets and confirm the unchanged deployment configuration.
4. Push only after local verification succeeds, then inspect Render build/startup logs and recheck health, role access and basic workflows over HTTPS.

## Requirements status

At the time of this historical V1014 verification, the UI coverage file recorded 67 implemented, 26 partial, 1 not started among the 94 functional frames (16 additional references; 85% weighted coverage). It is not a percentage of all SRS requirements. Core complaint workflow is present; manager resolution review (DEC-025), advanced policies/analytics, real outbound email/SMS, anonymous support, actual device fingerprints, persisted drafts/map pins, dynamic permissions, malware screening, retention and complete browser/accessibility/security acceptance are not represented as finished. The remaining owner decisions are intentionally not silently invented. See the SRS/plan dated release appendices and `docs/design/UI-COVERAGE.md` for exact boundaries.

For the later V2.1 UI-only revision, refer to [UI-V2.1-VERIFICATION.md](UI-V2.1-VERIFICATION.md).
