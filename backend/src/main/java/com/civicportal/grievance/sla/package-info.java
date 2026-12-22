/**
 * SLA calendars, clocks, warnings and escalation (SRS FR-04E, FR-04G).
 *
 * <p>Module boundary rule (Detailed Plan ADR-001): other modules use this module only through its public
 * service interfaces. No cross-module repository access, no writes to another module's tables, no exposing
 * persistence entities in API responses, no circular dependencies.
 */
package com.civicportal.grievance.sla;
