# ADR-001: Modular monolith for the first release

**Status:** Accepted (see Detailed Development Plan, architecture phase and section 25)

## Context
Portfolio project built by one developer on a modest machine. The domain has clear modules (identity, catalogue, complaint, routing, workflow, SLA, attachment, notification, feedback, reporting, audit) but no measured need for independent scaling or separate team ownership.

## Decision
One Spring Boot application and one PostgreSQL database, organised as modules with enforced boundaries. A React + TypeScript single-page application is the only client. No microservices, message brokers or native mobile app in the MVP.

## Rules
- A module is used by others only through its public service interfaces.
- No cross-module repository access, no writes to another module's tables, no circular dependencies, no persistence entities in API responses.
- Extraction of a module into a separate service requires evidence of a real operational, team or business need.

## Consequences
Simple local development, deployment and testing; strong transactions across a complaint's data. Module discipline must be maintained by convention and tests (boundary tests are planned).
