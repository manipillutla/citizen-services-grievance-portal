# V1014 / UI V2.2 — local testing and deployment checklist (26 December 2026)

**This is a presentation-only update to the existing V1014 project.** The full archive includes V1014 backend, database scripts and deployment configuration unchanged. No new Flyway version, environment variable, dependency, database reset or hosting change is required if you already run V1014. No push or deployment has been performed for you.

## Already running V1014? Follow this shorter path.

1. Stop Vite/Spring Boot. Back up and check your working tree. Extract to a *separate* directory. Do not overwrite your working .git, .env, .neon or any credentials. Do not use robocopy /MIR.
2. From the existing project root in **PowerShell**, overlay only changed frontend source and documentation if you have exactly the tested V1014 baseline. Adjust the source path if extraction created an extra folder.

```powershell
$source = "$env:USERPROFILE\Downloads\citizen-services-grievance-portal-v1014-ui-v2.2-20261226"
$project = "$env:USERPROFILE\Downloads\project\citizen-services-grievance-portal"
Set-Location $project
git status --short
robocopy "$source\frontend\src" "$project\frontend\src" /E /XJ /R:1 /W:1
if ($LASTEXITCODE -ge 8) { throw "Frontend copy failed" }
robocopy "$source\docs" "$project\docs" /E /XJ /R:1 /W:1
if ($LASTEXITCODE -ge 8) { throw "Documentation copy failed" }
Copy-Item "$source\README.md","$source\UPDATE_GUIDE.md" $project
Copy-Item "$source\frontend\README.md" "$project\frontend\README.md"
git status --short
git diff --check
git diff -- backend database deployment render.yaml .dockerignore .github
```

The last command should show **no new changes from this UI release**; preserve any intentional local work rather than blindly reverting it. The complete archive can also be extracted into a fresh folder, but an overlay is preferable if retaining your existing deployment/database setup.

3. Run frontend checks using the existing dependencies:

```powershell
Set-Location "$project\frontend"
npm ci
npm run lint
npm test
npm run build
```

4. Run backend tests in your existing compatible **test** database if desired; do not point tests at your application or Neon production database. See section 3 below. Start your normal backend with the same existing local environment and profile, then run `npm run dev` in a second frontend terminal. Visit http://localhost:5173. Do not change the production environment variables.
5. Test each role using the [UI acceptance checklist](docs/verification/UI-V2.2-VERIFICATION.md). Specifically expand/collapse both admin menus, check the three-option header dropdown and all four Account settings tabs, verify compact filters and pagination, empty and populated notifications/support/SLA, grouped report metrics and mobile table scrolling, complaint flow, role scope and sign out. Test phone browser notifications only on a compatible device; no SMS/email provider is included.
6. Check Flyway history **read-only** if you want to confirm it is already V1014. Keep any existing V1000 dev profile as appropriate. There is no migration work in this UI revision. If history is inconsistent, stop and reconcile rather than attempting repair/reset.
7. After testing:

```powershell
Set-Location $project
git add frontend/src frontend/README.md docs README.md UPDATE_GUIDE.md
git diff --cached --check
git diff --cached --stat
git status --short
git commit -m "Polish CivicConnect UI V2.2 across all roles"
git push origin main
```

Review staged files and ensure no credentials are included before commit. If Render auto-deploy is enabled, the push triggers the existing Docker build; otherwise deploy latest commit from the existing Render service. Check health and sign in. No changes to Render's settings or Neon schema are needed for an already-V1014 environment.

---

## Historical V1014 first-install/upgrade guide

The instructions below apply **only** if you still run an older schema or are creating a fresh disposable environment. If already V1014, skip the migration and admin-bootstrap instructions. Do not re-bootstrap an existing administrator or recreate any real database.

## 1. Overlay the ZIP safely (Windows PowerShell, not cmd.exe)

1. Stop local Spring Boot/Vite. Check `git status`, back up any local work plus both databases. Extract this ZIP to a separate folder. The extracted root contains backend, frontend, deployment and render.yaml.
2. In **PowerShell**, adjust the extracted folder path if necessary; copy without deleting any existing files. Review differences if your local files were changed after V1010. Do not use /MIR or delete .git, .env, .neon, databases, or local credentials.

```powershell
$source = "$env:USERPROFILE\Downloads\citizen-services-grievance-portal-v1014-ui-v2.2-20261226"
$project = "$env:USERPROFILE\Downloads\project\citizen-services-grievance-portal"
robocopy $source $project /E /XJ /R:1 /W:1
if ($LASTEXITCODE -ge 8) { throw "Copy failed" }
Set-Location $project
git status --short
```

The archive excludes installed dependencies, generated outputs, local secrets and Git history; .env.example retains placeholders. Do not replace your working environment variables.

## 2. Inspect Flyway history before startup

In pgAdmin/Neon SQL editor, verify which DB you are querying:

```sql
SELECT current_database(), current_schema();
SELECT installed_rank, version, description, script, checksum, success
FROM flyway_schema_history ORDER BY installed_rank;
```

V1–V4, V1001–V1010 and the optional V1000 demo migration are unchanged. New versions:

| Version | New schema |
|---|---|
| V1011 | Default closure policy, per-resolution schedule, notification templates |
| V1012 | Session-family revocation |
| V1013 | Attachment visibility/context, stored-byte SHA-256, scan state |
| V1014 | Private support requests and admin replies |

A database already on V1010 upgrades automatically to V1014. Databases on earlier standard migrations can apply the missing versions in order **provided history matches**. If V1000 demo users was already applied to your local app DB, continue using the dev profile. **If the database records V5 rather than V1001, or reports a checksum/history mismatch, stop and reconcile that specific DB with a backup before deployment.** Do not rename/checksum-edit migrations, delete schema history or enable out-of-order or ignore validation to bypass this.

Existing files keep their original bytes, with hash backfilled. Existing resolved complaints will not be automatically closed due to the upgrade. Existing JWTs without a session-family claim refresh automatically; a fresh sign-in may be required. SLA upgrade-time baselines from V1004 remain unchanged.

## 3. Run tests in a disposable local test DB

Check Maven uses Java 21 (`mvn -v`) and Node/npm versions. If grievance_portal_test has incompatible legacy migrations, create a **new disposable database**, not the application DB. In pgAdmin, connected to local postgres, create it using the existing grievance_app user:

```sql
CREATE DATABASE grievance_portal_test_v1014 OWNER grievance_app;
```

Set your existing test DB password in the current PowerShell environment (do not commit it). If the test DB is already clean/compatible, you can keep its existing name.

```powershell
cd "$env:USERPROFILE\Downloads\project\citizen-services-grievance-portal\backend"
$env:RUN_DB_TESTS = "true"
$env:TEST_DB_URL = "jdbc:postgresql://localhost:5432/grievance_portal_test_v1014"
$env:TEST_DB_USERNAME = "grievance_app"
# Ensure TEST_DB_PASSWORD contains your local test database password.
mvn clean verify
```

Never use Neon or your real app database for integration tests. Tests use the test profile without demo migrations.

Second terminal:

```powershell
cd "$env:USERPROFILE\Downloads\project\citizen-services-grievance-portal\frontend"
npm ci
npm run lint
npm test
npm run build
```

If your 8 GB laptop is slow, run the backend and frontend tests sequentially, and use `npm test -- --maxWorkers=2 --testTimeout=20000`.

## 4. Run locally

In backend directory using your existing local development DB credentials:

```powershell
mvn spring-boot:run "-Dspring-boot.run.profiles=dev"
```

Use dev only on a synthetic local demo DB (V1000). In a second PowerShell terminal, from frontend directory:

```powershell
npm run dev
```

Open http://localhost:5173 and verify backend health at http://localhost:8080/actuator/health.

## 5. Local owner acceptance — run through all roles before pushing

Use README's synthetic demo logins only on the local dev DB.

| Role | Check |
|---|---|
| Visitor | Home, services, catalogue, how it works, FAQ, contact page, privacy/terms, citizen registration, sign-in |
| Citizen | Select Roads/Pothole, fill details/location, choose small synthetic JPEG/PNG/PDF, review, accept, upload; retry an upload failure without resubmission. Track reference, SLA, public messages, clarification, evidence download and notification inbox. |
| Manager | Department queue, eligible officer assignment and reasoned reassignment, priority override, SLA warning/breach/escalation views, workload/report and CSV export. |
| Officer | Assigned queue, start work, public update, separate private note, clarification request/resume, citizen-visible and internal evidence, resolution summary/action, assignment history. |
| Citizen | Verify internal evidence/notes are not visible, reply to clarification, resolve/feedback/confirm closure, or reopen within 14 days (up to two citizen reopenings). Check resolution schedule on a newly resolved complaint. |
| Admin | Configure category/subcategory, routing preview and retirement, priority and default SLA/calendar, closure settings and notification template. Create staff, change permitted role/department, deactivate/reactivate disposable accounts, admin global complaint access/reroute, audit, reports. |
| All roles | Profile, password change, active sessions list; end another session and verify it cannot access APIs; sign out everywhere. |
| Citizen/Admin | Send synthetic message on Contact after signing in; admin Support requests replies; citizen refreshes Contact and reads response. |
| Demo admin | Request password reset for a disposable demo account; inspect Admin → Demo mail and complete reset. Hosted reset remains disabled. |
| Phone/browser | In secure HTTPS or localhost on a supported browser, open the account menu and enable browser alerts. Confirm permission; leave the portal open. Generate a new notification from a second role, wait up to a minute, confirm generic alert and inbox badge. Actual delivery can be suspended by the browser. |
| Responsive | Test desktop and phone widths, navigation menu, five-step wizard, notifications, queues, detail, dialogs and tables. Verify text/controls fit and scroll. |

Do not manipulate timestamps in your real DB merely to test closure. The automated test covers reminder, grace, disabled switch and auto-close using disposable data.

## 6. Phone messaging and no email setup

In-app notifications and optional generic phone/browser alerts are free of provider credentials and work with the current same-origin application. **Browser alerts are not SMS and are not guaranteed after the tab/browser closes or a phone suspends it.** The browser service worker just displays alerts while the page can poll. No external delivery, SMS OTP, phone verification, or provider API keys are bundled. Real SMS needs a provider account, supported sender/templates, verified recipient consent and applicable registration; avoid unverified phone numbers. The local demo password-reset mailbox is not exposed as a production delivery method. Do not enable the dev profile on Render to make reset work.

## 7. Prepare hosted portfolio demo safely

Before any push:
- Back up Neon and verify actual Flyway history, DB connection and account status. Production must not use dev profile, predictable demo passwords or local JWT secret. If V1000/demo users were applied to the public database previously, stop and make a deliberate account/migration reconciliation plan.
- Your existing Render settings remain: Dockerfile ./deployment/Dockerfile, Docker context ., health path /actuator/health, DB_URL, DB_USERNAME, DB_PASSWORD, JWT_SECRET, APP_SECURITY_ALLOWEDORIGINS. Keep the configured secure JWT secret and HTTPS origin. No provider or deployment configuration changes required.
- Your Git remote may trigger an automatic deployment when you push main. Review source and database compatibility before committing/pushing.
- If you have Docker resources locally you may optionally build `docker build -f deployment/Dockerfile -t civicconnect:v1014 .`. Full Docker packaging was not run in this environment.

### First hosted Super Admin (if none exists)

Public registration is citizen-only. Use a **separate new account that you personally control**, registered through the normal portal with a unique strong password. It must have no submitted complaints and only the CITIZEN role. Never promote an existing citizen who has filed complaints, an unknown user, or a demo account. First check if an admin already exists:

```sql
SELECT u.email,u.account_status FROM users u
JOIN user_role_assignments a ON a.user_id=u.id
JOIN roles r ON r.id=a.role_id WHERE r.code='SUPER_ADMIN';
```

If an admin already exists, use the authorized owner account. If one does not, after the latest Flyway migration has applied, the DB owner can perform a one-time audited bootstrap transaction in the **correct database**. Replace the placeholder on the first line of the block with your dedicated newly registered account email. The guard errors if the placeholder, demo email, non-citizen account, existing superadmin, or account with existing complaints is detected. Sign out and sign in again afterwards; session generation invalidates old access. Then create OFFICER/MANAGER accounts through the admin UI. This SQL is not a Flyway migration; do not commit personal email into source.

```sql
DO $$
DECLARE
    admin_email text := 'REPLACE_WITH_YOUR_DEDICATED_NEW_ADMIN_EMAIL';
    target uuid;
BEGIN
    IF admin_email = 'REPLACE_WITH_YOUR_DEDICATED_NEW_ADMIN_EMAIL'
       OR lower(admin_email) LIKE '%@demo.example' THEN
        RAISE EXCEPTION 'Use your own new dedicated admin account';
    END IF;
    LOCK TABLE user_role_assignments IN SHARE ROW EXCLUSIVE MODE;
    IF EXISTS (SELECT 1 FROM user_role_assignments a JOIN roles r ON r.id=a.role_id WHERE r.code='SUPER_ADMIN') THEN
        RAISE EXCEPTION 'An administrator already exists';
    END IF;
    SELECT id INTO target FROM users
        WHERE email=lower(trim(admin_email)) AND account_status='ACTIVE' FOR UPDATE;
    IF target IS NULL THEN RAISE EXCEPTION 'Register and activate the dedicated account first'; END IF;
    IF (SELECT count(*) FROM user_role_assignments WHERE user_id=target) <> 1
        OR NOT EXISTS (SELECT 1 FROM user_role_assignments a JOIN roles r ON r.id=a.role_id
                      WHERE a.user_id=target AND r.code='CITIZEN')
        OR EXISTS (SELECT 1 FROM complaints WHERE citizen_id=target)
        OR EXISTS (SELECT 1 FROM department_memberships WHERE user_id=target) THEN
        RAISE EXCEPTION 'Account must be a fresh citizen-only account with no complaints or memberships';
    END IF;
    UPDATE user_role_assignments SET role_id=(SELECT id FROM roles WHERE code='SUPER_ADMIN'),department_id=NULL
        WHERE user_id=target;
    INSERT INTO staff_profiles(user_id,display_name)
        SELECT user_id,display_name FROM citizen_profiles WHERE user_id=target ON CONFLICT DO NOTHING;
    UPDATE users SET session_version=session_version+1,version=version+1,updated_at=now() WHERE id=target;
    INSERT INTO audit_events(actor_user_id,actor_role,event_type,resource_type,resource_id,outcome,reason)
        VALUES (NULL,'SYSTEM','INITIAL_SUPER_ADMIN_BOOTSTRAP','USER',target::text,'SUCCESS','Owner DB bootstrap');
END $$;
```

### Commit and push only after local checks

```powershell
cd "$env:USERPROFILE\Downloads\project\citizen-services-grievance-portal"
git status --short
git diff --check
git check-ignore -v .neon node_modules
git add .
git diff --cached --stat
git diff --cached --check
git diff --cached -- deployment render.yaml .dockerignore
git commit -m "Complete complaint MVP release and supporting workflows"
git push origin main
```

Inspect staged files for secrets and unexpectedly changed deployment settings before committing. In Render, inspect build and startup logs. Verify health UP and run the role demo with synthetic accounts you securely provision. Stop if Flyway reports mismatch; do not disable validation. If automatic deployment is disabled, use the existing Render Manual Deploy control after pushing. Do not add a dev profile or demo reset outbox to the public service.

## 8. What remains outside ready-to-test scope

This release is designed for portfolio/demo usage, not production with real citizens: no actual email/SMS delivery or verified phone ownership; no malware scanner, PDF sanitization, storage retention or external object storage; no guarantee of scheduler or browser alerts when service/tab sleeps; full browser and accessibility review still requires local testing. Image metadata cleanup applies to new images; prior attachments retain bytes. Default database evidence cap is 100 MiB (5 MiB/file, 10/complaint); image cap 12 megapixels. Advanced scoped SLA policy authoring, physical device tracking, persisted drafts/map pins, dynamic permission editor, advanced analytics and manager resolution-review decision remain outside the current tested core. See [UI coverage](docs/design/UI-COVERAGE.md) and [verification](docs/verification/V1014-VERIFICATION.md).
