# Proposal

## Why

PROD-IMG-001 and PROD-IMG-002 are implemented, but their final integration gates require a current composition, real PostgreSQL concurrency evidence, comparison of inherited frontend failures, and an exact 0.4.1 rollback rehearsal. This change records that qualification without adding product behavior or changing the public gallery contract.

## What Changes

- Compose the current remote main with the two gallery branches in a separate integration worktree, preserving source branch history.
- Qualify the V86 gallery candidate on an isolated PostgreSQL 17.6 instance, including direct SQL and legacy writers under concurrency.
- Compare frontend regressions on the published base and candidate; run gallery browser and Playwright coverage and keep test-generated measurements and screenshots.
- Rehearse the exact manifest-matching 0.4.1 JAR over V86 with image writes frozen and cleanup queue empty.
- Record remaining OCI, official V86 reservation, and full rollback gates for the integrator and PO.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None. Gallery behavior and acceptance criteria already exist in PROD-IMG-001/002. This change implements and qualifies those accepted requirements; it does not introduce a separate product requirement.

## Impact

The isolated ERP integration branch, provisional V86 candidate, PostgreSQL integration tests, emergency-withdrawal audit logging, a frontend test mock, OpenSpec records, Novexa Brain, and a qualification report. CONTRACT READY is preserved. No Site-Loja or UX-LOJA-001 repository/worktree, published migration, production database, cloud resource, or release is changed.
