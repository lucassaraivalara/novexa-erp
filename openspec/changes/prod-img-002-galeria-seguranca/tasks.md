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
- [x] 3.3 Add product-row locking and legacy/gallery synchronization to the isolated V86 candidate; verify simultaneous insert, cap, promotion, replacement, removal, contiguity, tenant FK, cascade, and `imagem_path` synchronization with real PostgreSQL 17.6 connections. The final V86 reservation is recorded for `release/0.5.0`; its production application remains pending.

## 4. Compatibility, documentation, and qualification

- [x] 4.1 Document Supabase inventory/copy/checksum/idempotency/retry/audit/rollback plan and legacy URLs with `expiresAt: null`; verify contract shape is unchanged.
- [x] 4.2 Maintain the reproducible OCI isolation runbook; no authorized test bucket or identity is present, so the actual OCI run remains NO-GO.
- [x] 4.3 Run the manifest-exact 0.4.1 JAR (SHA-256 matches the release manifest) over PostgreSQL 17.6/V86 with writes frozen and an empty cleanup queue; validate V86 warning/no downgrade, Hibernate validation, HTTP readiness, legacy scheduler for over one minute, DB references, and candidate reactivation. This does not validate real OCI bytes.
- [ ] 4.3.1 Prove Object Storage byte preservation and cleanup under rollback using an authorized isolated OCI bucket; keep complete rollback and publication NO-GO until this evidence exists.
- [x] 4.4 Backend Maven Wrapper package and frontend build/lint passed; focused backend tests, PG17.6 concurrency (5/5 twice), browser (8/8), gallery Playwright (9/9), strict OpenSpec, and diff check passed. Full frontend comparison: baseline 862/854/3/5, candidate 862/853/4/5; three shared failures are preexisting and the additional category pagination failure passed isolated 7/7, classified as test instability. Full backend suite was not repeated; remaining OCI/V86/rollback gates stay open.
- [x] 4.5 Validate composition on the isolated integration branch against live-confirmed `origin/main` `eff40463`; the merge is clean and no source branch changed. A formal V86 reservation is not present.
- [x] 4.6 Create the INT-IMG-001 OpenSpec and Novexa Brain records with current evidence, dependencies, and blocked gates; preserve all pre-existing Vault edits.

## Workflow follow-up

- Record the official V86 reservation and integrator review before merging the candidate schema.
- Provision an isolated OCI bucket/identity and test real object read, delete, retry, and rollback behavior.
- For operational rollback, freeze image writes, drain and verify the cleanup queue empty before starting 0.4.1; the legacy cleanup scheduler does not query complementary gallery references.
- Obtain an authorized OCI test identity and isolated bucket before OCI homologation.
- RC-050 final PO direction (2026-12-20): do not execute the real OCI object or rollback test in release 0.5.0 and do not request more compartment/runtime/identity/policy inventory. The bucket `novexa-image-test-v80-20261127` is known, but the test identity and production write/delete denial are unverified. Tasks 4.3.1 and real-byte rollback remain pending/NO-GO for the PO's express publication risk decision.

## Qualification record — 2026-12-10

- Focused backend coverage: 144 tests (including startup smoke) before the final cache/status deltas; 143 tests after the catalog-cache expiry correction; the final regression for the emergency response change passed 73 tests, 0 failures/errors/skips, including HTTP assertions for ERP `204` and external Supabase `202`. These runs overlap and are not additive.
- Final full backend suite: 3,350 tests, 2 known `EstoqueConcorrenciaTest` barrier failures, 0 errors, 1,264 skipped. Gallery and emergency withdrawal tests passed; only the known stock barrier cases failed.
- Frontend build and lint passed; lint retained two baseline warnings. Frontend `npm test`: 862 tests, 852 passed, 5 failed, 5 skipped; frontend was unchanged in this task. `test:e2e` was not run.
- PostgreSQL 17.6 concurrent-writer qualification, exact 0.4.1 rollback, and OCI test remain gates. The Vault note is created as a new file on its existing dirty branch; checklist items above remain unchecked where prerequisites are missing.
- Composition worktree `qual/prod-img-002-origin-main` at `6aa8db1b2c3db1b52fc1ea19d32619322fdbe4d5` merged `086fa5f5` into local `origin/main` `eff40463` without conflicts. Its focused backend suite passed 143 tests, no failures/errors/skips; no source branch or concurrent worktree was changed.

## INT-IMG-001 qualification addendum â€” 2026-12-11

- Live `git ls-remote origin refs/heads/main` returned `eff40463bd1c847010504de8b92959b228b4d77a`. Local relevant refs show PROD-IMG-001 `de6f15df`, PROD-IMG-002 `24125354`, and integration base `bc335f98`; the official V86 reservation is still absent.
- Candidate V86 now locks the `produtos` table during backfill, locks the owning product row for every gallery row write, prohibits owner transfer, and synchronizes direct gallery/legacy `imagem_path` writes. The integration branch alone carries this provisional migration edit; no published migration or main branch changed.
- PostgreSQL 17.6 on isolated Docker container `novexa-int-img-001-pg176-20261210` applied V1â€“V86. `ProductionPostgresTest`: 5 passed, 0 failed/errors/skipped, including actual concurrent insert, promotion, substitution, and removal transactions plus legacy path and tenant/limit invariants. The suite was invoked through Surefire against a compiled single test class after Maven test compilation exceeded the command runtime while recompiling 188 test sources.
- Rollback used the JAR whose SHA-256 exactly matches the 0.4.1 release manifest; local container image digest did not match the published image digest, so the JAR was run directly. On V86 the old artifact warned that schema 86 is newer than its latest migration 85, left Flyway unchanged, passed Hibernate validation/readiness, and ran over two minutes with an empty queue; gallery rows and `imagem_path` remained unchanged. The new candidate restarted successfully. No Object Storage bytes were configured, so full rollback remains NO-GO.
- Backend focused tests: 38 run, 0 failures/errors, 1 skipped. Frontend build succeeded; lint had 0 errors and 2 existing finance form warnings. Product image browser tests: 8/8. Playwright gallery E2E: candidate 9/9; baseline 2 passed and 7 feature-specific checks failed because the published base has no gallery. Five synthetic navigation samples measured list median 601 ms baseline / 581 ms candidate and edit median 222 ms / 239 ms; `/produtos/42/imagens` is not requested in listing and adds one request only on candidate edit.
- Frontend `npm test` on baseline `eff40463`: 862 tests, 854 passed, 3 failed, 5 skipped. The same three named failures were reproduced in candidate focused runs: `minha-loja-virtual.test.mjs:520` undefined `.trim`, `produto-fornecedor.test.mjs:201` outdated saldo label, and `produto-fornecedor.test.mjs:422` supplier/layout timeout. Candidate `entrada-mercadoria.test.mjs` surfaced a gallery GET missing from its mock; fixture was corrected and that file passed 39/39. The two remaining unnamed failures from the PROD-IMG-002 count of five were not identified in its saved report and remain unclassified; candidate full `npm test` was not run.
- Four responsive gallery screenshots were refreshed by candidate Playwright. OCI remains NO-GO; public CONTRACT READY is unchanged. Two past frontend full-suite reports differ in failure counts; this addendum records direct comparable evidence and does not overwrite historical results.
