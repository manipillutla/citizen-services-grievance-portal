# Database

PostgreSQL is the only database. The schema is owned by Flyway; migrations live in
`backend/src/main/resources/db/migration` and are applied automatically when the backend starts.

| Migration | Content |
|---|---|
| `V1__identity_and_organisation.sql` | roles, users, citizen profiles, departments (incl. single triage department), areas, role assignments, department memberships |
| `V2__catalogue_and_policies.sql` | SLA calendars and holidays, priority and SLA policies, categories, subcategories, routing rules |
| `V3__audit_and_auth_tokens.sql` | append-only `audit_events`, `refresh_tokens`, `password_reset_tokens` |
| `V4__seed_reference_data.sql` | roles, 8 departments, 8 wards, default calendar and holidays, 4 SLA policies, 7 categories, 35 subcategories, 7 routing rules |
| `db/demo/V1000__demo_users.sql` | synthetic demo accounts (loaded only with the `dev` profile) |

Complaint, assignment, history, message, attachment, SLA-instance, notification and feedback tables are added by later
migrations together with the slices that use them (Detailed Plan Phases 11 to 14).

## Create the local database (Windows PowerShell)

```powershell
# edit the password in database/init/create-local-db.sql first
psql -U postgres -f database/init/create-local-db.sql
```

## Test database (for the database-backed integration tests)

```powershell
psql -U postgres -c "CREATE DATABASE grievance_portal_test OWNER grievance_app;"
cd backend
$env:RUN_DB_TESTS = "true"
$env:TEST_DB_PASSWORD = "the-grievance_app-password"
mvn -B verify
```

Without `RUN_DB_TESTS=true` the integration tests are skipped and only the plain unit tests run.

## Reset the local database (destructive: deletes all local data)

```powershell
psql -U postgres -c "DROP DATABASE IF EXISTS grievance_portal;"
psql -U postgres -c "CREATE DATABASE grievance_portal OWNER grievance_app;"
```

Then start the backend with the `dev` profile; Flyway recreates everything.
