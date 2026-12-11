# Design

## Context

The integration worktree is based on live-confirmed `origin/main` `eff40463`, with PROD-IMG-001 (`de6f15df`) and PROD-IMG-002 (`24125354`) composed at `bc335f98`. Production remains 0.4.1/V85. After a live scan of 15 remote branches and local refs, the integrator recorded a local reservation for the hardened V86 gallery candidate, SHA-256 `E2FF92C9E02623654EA10E027665C17C1B398099EB8D432AD2E3BEB76CE15C8F`; shared synchronization remains pending. PostgreSQL 17.6 qualification is complete in a disposable Docker database. A JAR with the exact SHA-256 recorded in the release manifest is available; the published container image digest is not locally matched. No authorized OCI test bucket or identity is available.

## Goals / Non-Goals

**Goals:** close technically verifiable integration gaps, protect direct SQL writers, reproduce inherited test failures, validate the exact prior JAR against V86, and publish precise GO/NO-GO evidence.

**Non-Goals:** merge or push, publish, run OCI tests without an authorized isolated bucket, change CONTRACT READY, migrate Supabase objects, or take ownership of SITE-IMG-001/UX-LOJA-001.

## Decisions

1. Keep all composition and V86 work in `integration/prod-img-galeria`. The original implementation branches and concurrent worktrees remain untouched.
2. Serialize every gallery row mutation in V86 with a `FOR UPDATE` lock on its owning product; keep ownership immutable, constraints deferred, and position-zero synchronization bidirectional with `imagem_path`. A table lock protects the initial backfill from legacy writers. The integrator recorded a local reservation after scanning remote/local migration refs and reviewing the tested candidate; synchronization is still pending.
3. Run true PostgreSQL transactions for writer races. Unit mocks and H2 are not evidence for the database invariant.
4. Run the exact manifest-hash JAR directly, without claiming the local container image is digest-exact. Freeze writes, keep the cleanup queue empty, validate legacy scheduler behavior, and leave V86 intact. This proves schema/reference compatibility only; synthetic paths do not prove OCI byte survival.
5. Compare the named base and candidate frontend failures. Retain the three failures reproduced on both sides, fix only the gallery-related test mock, and leave two unnamed historical failures unclassified because their original test names were not retained.
6. Use the existing API mocks for gallery Playwright tests. Preserve CONTRACT READY and record that real OCI and Site-Loja online integration are separate gates.

## Risks / Trade-offs

- [The V86 reservation is local but not shared] → do not merge or renumber the candidate; obtain approval to synchronize the reservation and recheck the final base.
- [The 0.4.1 cleaner does not inspect complementary gallery references] → during a real rollback freeze image writes and drain/verify its cleanup queue empty before starting the old JAR; abort if the queue cannot be controlled.
- [The rollback rehearsal contains database references but no real bytes] → full rollback and publication remain NO-GO until OCI testing proves object behavior.
- [Two failures in the earlier frontend report are unnamed] → preserve them as unresolved rather than attributing them without equivalent tests.
- [The E2E base lacks gallery behavior] → baseline feature-specific E2E failures are expected capability absence; candidate E2E is the functional pass evidence.

## Migration Plan

1. Refresh the live main hash and inspect candidate migration refs before integration.
2. Preserve the local V86 reservation/checksum record and obtain approval to synchronize it; recheck the migration on the final integration base before any merge.
3. Re-run the PostgreSQL 17.6 migration/concurrency suite on the reserved candidate and the latest composition.
4. Provision an isolated OCI bucket and least-privilege identity; run upload, replacement, removal, retry, signed URL expiry/cache, and orphan reconciliation.
5. Repeat the exact-JAR rollback with OCI objects present, empty cleanup queue, and writes frozen. Preserve V86; reconcile `imagem_path`; restart the new backend and verify all references and bytes.
6. Integrator performs the eventual main merge. This change itself does not merge or publish.

## Open Questions

- When may the local V86 reservation be synchronized into shared documentation?
- When will an isolated non-production OCI bucket and identity be authorized?
- The PROD-IMG-002 report listed five frontend failures but retained only aggregate counts; two names remain unavailable for individual comparison.
