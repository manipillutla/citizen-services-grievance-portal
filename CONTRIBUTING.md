# Contributing / working agreement

Portfolio project; the working rules are in `README.md` section 5 and the Detailed Development Plan section 20 (definition of done).

- `main` is always buildable. Work on short-lived branches: `feature/<slice>-<topic>`, `fix/<topic>`, `docs/<topic>`.
- Small commits with clear messages (for example `feat(identity): add login endpoint`).
- One vertical slice at a time: requirement, design, backend, tests, frontend, integration, documentation, commit.
- Database changes only through new Flyway migrations. Never edit a migration that has been applied or merged.
- No secrets, real citizen data or Aadhaar in the repository. Synthetic demo data only.
- Update the SRS decision register before changing an agreed decision.
