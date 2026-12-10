# Tasks

## 1. URL security and public cache

- [x] 1.1 Enforce configured and verified URL TTL of 1–900 seconds; verify with signer tests for invalid settings, tampering, and expiry.
- [x] 1.2 Clamp byte response cache age to the remaining signed lifetime and set no-store by default for image errors; verify response headers and signer boundary tests.
- [x] 1.3 Revalidate store, tenant, publication, and eligibility before public gallery cache hits and conditional responses; expire the legacy catalog snapshot no later than its earliest signed image URL; verify stale-cache denial tests.
- [x] 1.4 Reconcile both public catalog endpoints with emergency withdrawal: HTTP requires revalidation, cache hits revalidate the active store/tenant/publication/eligibility and image reference, and retired objects receive no new URL.

## 2. Emergency withdrawal and audit

- [x] 2.1 Add tenant-scoped ADMIN/GERENTE emergency withdrawal with a required reason in the existing audit table; verify authorization, idempotency, and audit fields.
- [x] 2.2 Block URL issuance at storage and gallery emitters and reject previously issued signed byte reads by tenant/product/object-path marker before and after Object Storage access.
- [x] 2.3 Verify two isolated in-process gallery caches revalidate the shared audit marker; production uses database-backed per-request checks so correctness does not depend on local cache invalidation. No multi-JVM/cluster was available for integration testing.

## 3. Application writer consistency and object cleanup

- [x] 3.1 Route legacy primary-image upload/removal through the product row lock and synchronize `imagem_path` with the gallery while preserving complements; verify targeted product service and gallery tests.
- [x] 3.2 Hold the same product lock while checking references and deleting a queued object; verify referenced objects remain and failures keep retry state.
- [ ] 3.3 After V86 reservation, implement the database-level serialization/invariant protocol and verify simultaneous writers against PostgreSQL 17.6.

## 4. Compatibility, documentation, and qualification

- [x] 4.1 Document Supabase inventory/copy/checksum/idempotency/retry/audit/rollback plan and legacy URLs with `expiresAt: null`; verify contract shape is unchanged.
- [x] 4.2 Maintain the reproducible OCI isolation runbook; no authorized test bucket or identity is present, so the actual OCI run remains NO-GO.
- [ ] 4.3 Run exact release 0.4.1 rollback rehearsal over V86; if artifact or isolated database is unavailable, record failed gate and retain publication NO-GO.
- [ ] 4.4 Run backend/frontend builds, targeted and applicable regression suites, PostgreSQL concurrency, Playwright, strict OpenSpec validation, and `git diff --check`; report skipped tests and baseline regressions.
- [x] 4.5 Validate composition against the local `origin/main` reference in a temporary worktree and report conflicts without changing source branches. The merge was clean and the focused suite passed; online refetch was unavailable.
- [x] 4.6 Update Novexa Brain with decisions, evidence, risks, branches, commits, and remaining gates; create only the new PROD-IMG-002 note and preserve all existing Vault edits.

## Workflow follow-up

- Reserve V86 with the integrator before editing any candidate migration.
- Obtain the exact published 0.4.1 artifact and an isolated PostgreSQL 17.6 rollback environment before qualifying rollback.
- Obtain an authorized OCI test identity and isolated bucket before OCI homologation.

## Qualification record — 2026-12-10

- Focused backend coverage: 144 tests (including startup smoke) before the final cache/status deltas; 143 tests after the catalog-cache expiry correction; the final regression for the emergency response change passed 73 tests, 0 failures/errors/skips, including HTTP assertions for ERP `204` and external Supabase `202`. These runs overlap and are not additive.
- Final full backend suite: 3,350 tests, 2 known `EstoqueConcorrenciaTest` barrier failures, 0 errors, 1,264 skipped. Gallery and emergency withdrawal tests passed; only the known stock barrier cases failed.
- Frontend build and lint passed; lint retained two baseline warnings. Frontend `npm test`: 862 tests, 852 passed, 5 failed, 5 skipped; frontend was unchanged in this task. `test:e2e` was not run.
- PostgreSQL 17.6 concurrent-writer qualification, exact 0.4.1 rollback, and OCI test remain gates. The Vault note is created as a new file on its existing dirty branch; checklist items above remain unchecked where prerequisites are missing.
- Composition worktree `qual/prod-img-002-origin-main` at `6aa8db1b2c3db1b52fc1ea19d32619322fdbe4d5` merged `086fa5f5` into local `origin/main` `eff40463` without conflicts. Its focused backend suite passed 143 tests, no failures/errors/skips; no source branch or concurrent worktree was changed.
