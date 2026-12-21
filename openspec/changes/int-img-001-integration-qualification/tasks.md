# Tasks

## 1. Composition and database consistency

- [x] 1.1 Confirm live `origin/main` and compose PROD-IMG-001/002 in `integration/prod-img-galeria`; verify source branches remain unchanged.
- [x] 1.2 Add the provisional V86 product-row lock, ownership immutability, legacy synchronization, and backfill lock; verify the full migration applies from V85 on PostgreSQL 17.6.
- [x] 1.3 Exercise concurrent inserts, cap rejection, promotions, substitutions, removals, contiguity, legacy writes, tenant FK, and cascade in isolated PostgreSQL 17.6; verify `ProductionPostgresTest` passes.

## 2. Regression and browser qualification

- [x] 2.1 Compare complete frontend suites on base/candidate; document three shared preexisting failures, the full-suite-only category pagination instability (isolated candidate rerun 7/7), historical count discrepancy, and fix the gallery GET mock; verify `entrada-mercadoria.test.mjs` 39/39.
- [x] 2.2 Run candidate image browser tests and gallery Playwright; verify 8 browser checks and 9 E2E checks pass.
- [x] 2.3 Record five-run synthetic navigation timing/request measurements and desktop/mobile light/dark screenshots; verify no gallery GET occurs in listing and one occurs on candidate product edit.
- [x] 2.4 Run frontend build and lint; record the two existing lint warnings and do not change unrelated finance forms.

## 3. Rollback, evidence, and records

- [x] 3.1 Verify the release-manifest JAR hash, then run that exact JAR over synthetic V86; verify readiness, Hibernate/Flyway compatibility, the empty cleanup queue, scheduler interval, unchanged references, and new-backend restart.
- [ ] 3.2 Repeat the rollback with real OCI objects in an authorized isolated bucket; verify byte preservation and safe cleanup.
- [x] 3.3 Update PROD-IMG-002 OpenSpec status and add INT-IMG-001 qualification records; verify strict OpenSpec validation.
- [x] 3.4 Recheck all 15 live remote branches, local refs, GitHub issues and pull requests for V86 collisions; formally record the final gallery V86 reservation and SHA-256 `E2FF92C9E02623654EA10E027665C17C1B398099EB8D432AD2E3BEB76CE15C8F` in [the migration reservation register](../../../docs/development/MIGRATION_RESERVATIONS.md). Local source branches retain older, divergent V86 drafts and are not integration inputs; the single active reservation is the final migration selected by `integration/prod-img-galeria` and inherited by `release/0.5.0`. Production remains at the documented V85 baseline.
- [x] 3.5 Run `git diff --check`, create local implementation and qualification commits, and verify no push, merge, or deploy occurred.

## Workflow follow-up

- Task 3.2 remains pending. By final PO direction, do not run OCI bucket or real-byte rollback tests in release 0.5.0.
- Keep rollback and publication NO-GO until real object preservation, shared reservation synchronization, and final PO approval are complete.

## RC-050-OCI-001 final direction — 2026-12-20

- The PO closed the OCI investigation for this release: do not request additional compartment, runtime, identity, or policy inventory and do not provision resources. The bucket `novexa-image-test-v80-20261127` was identified, but test identity and denial of production-bucket writes/deletes remain unverified.
- Exact bucket/namespace/region guards compile and fail closed before OCI client creation on a mismatch. No OCI storage/API or real-byte rollback test ran. Keep these risks visible as unhomologated/NO-GO for the PO's express publication decision.
