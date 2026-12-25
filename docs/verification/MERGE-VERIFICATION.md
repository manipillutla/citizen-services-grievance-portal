# Combined release verification — 25 December 2026

## Scope

Previous workflow build + newly supplied public website ZIP + supplied UI coverage document. Existing requirements and visual design pack retained.

| Conflict / area | Resolution |
|---|---|
| App router | Merged public HomeGate and eight information pages with citizen, officer, manager and admin routes. Signed-in home remains the role dashboard. |
| Security and SPA forwarding | Public GET catalogue explicitly allowlisted; public and private SPA paths return only the shell. Private APIs retain JWT and service/role guards. |
| CSS | Both public website and complaint workspace styles retained. |
| Flyway | Incoming V5 SQL byte-identical to V1001. Keep original V1001 and V1002, with V1–V4 and optional dev V1000. No change to existing migration bytes. |
| Deployment | Dockerfile, Render YAML, deployment documentation and .dockerignore byte-identical to original. Retained PORT environment override. |
| Local configuration | Retained Neon/dependency ignores. Replaced local database password literal with supplied placeholder. Preserved example test settings; secure cookies default to true outside dev. |
| Public content | Unsupported clarifications, reopening, conversation, feedback and SLA promises corrected. Contact remains demonstration details only. |
| Docs | Combined all 110 frame statuses. 30 implemented, 24 partial, 40 not started, 16 reference frames; ~45% weighted UI coverage, not completion of all requirements. |

## Executed validation

| Check | Result | Method |
|---|---|---|
| Frontend typecheck/build | PASS | npm run build |
| Frontend lint | PASS | npm run lint |
| Frontend tests | PASS — 114 / 114, 19 suites | npm test; HTTP mocked. Includes public navigation, registration links, all four routed workspaces, access denied, catalogue, complaint wizard and workflow forms. |
| Java compilation | PASS | ECJ Java 21, main and test sources; project Spring Boot 3.5.0 dependency jars. Existing unused-import/serialVersionUID warnings only. |
| All Java tests | PASS — 56 / 56, zero skipped | JUnit Console standalone with RUN_DB_TESTS=true and separate PostgreSQL 16.8 cluster, actual Spring Boot/MockMvc/JDBC/Flyway. 26 non-DB tests and 30 DB integration tests. |
| Clean database migration | PASS | Flyway applied V1–V4, V1001 and V1002 against an empty DB using test profile (no demo accounts). |
| Upgrade | PASS | Separate real PostgreSQL 16.8 dev DB migrated to V1001 including V1000; one synthetic existing complaint inserted; boot applied only V1002, record remained accessible. |
| Live same-origin HTTP | PASS | Actual embedded Tomcat/Spring Boot started with built frontend on classpath; /actuator/health UP; 16 SPA URLs return shell; JS asset served; public catalogue available; unauthenticated private API checks return 401; all four demo roles log in and see appropriate API queue; /v3/api-docs includes public catalogue. |
| Archive | Checked | ZIP integrity, expected files, original deployment files and migration byte hashes, excluded local secrets and build artefacts. |

## Not verified / not implemented

- Maven's exact packaging lifecycle and Docker image build were not executed; Java compiled directly, and all project tests ran successfully using resolved dependencies. No actual push, Render deploy or Neon database changes.
- No visual comparison of rendered screens against Figma or manual browser end-to-end session. HTTP smoke checks and frontend mocked tests are complementary, not a substitute for a manual browser pass.
- Pending product features: contact form, password reset, profile edit, conversation/clarifications, attachments/evidence, rejection/reopening, SLA and escalations, notifications, live metrics, feedback, past-assignment views, user deactivation/role editing, global admin complaint-search UI, complete routing/priority policy administration.

## Next action

Follow root UPDATE_GUIDE.md. Confirm Flyway history on the owner's databases before local upgrade; never reset or manually edit deployed history. Run Maven verify with the disposable test database and test the full local role workflow before pushing to main.
