/**
 * Status transitions T01-T14, resolution, rejection, reopening and communication (SRS FR-09).
 *
 * <p>Module boundary rule (Detailed Plan ADR-001): other modules use this module only through its public
 * service interfaces. No cross-module repository access, no writes to another module's tables, no exposing
 * persistence entities in API responses, no circular dependencies.
 */
package com.civicportal.grievance.workflow;
