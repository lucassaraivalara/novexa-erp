# Design

## Context

See `proposal.md` and `decisions/PO-IMG-01-07.md`. The application has a product-scoped pessimistic lock used by gallery mutations, a signed ERP byte route, public gallery caching, an existing `produto_auditoria` table, and a durable Object Storage cleanup queue. V86 remains a candidate and requires integrator reservation before it is edited. The public response shape remains CONTRACT READY.

## Goals / Non-Goals

**Goals:** enforce signature and cache bounds in the backend; revalidate authorization before cache reuse; support an auditable emergency stop; serialize all application image writers and cleanup; prove compatibility without touching production.

**Non-Goals:** migrate Supabase objects, change the public response schema, alter Site-Loja or UX-LOJA-001, operate OCI infrastructure, downgrade V86, or publish.

## Decisions

1. **Fail closed on signer configuration.** Accept integer TTL values from 1 through 900 seconds. Reject zero, negative, and greater than 900 during startup. The verifier independently enforces the absolute 900-second ceiling and a strictly future expiration. This allows lower configured values without making the runtime ceiling dependent on deployment configuration.
2. **Compute byte cache age from the signed expiration.** Use `min(300, floor(expiration - now))`; when fewer than one whole second remains, use `private, no-store`. Image and public gallery routes default to no-store before dispatch so errors cannot acquire heuristic caching; successful responses replace that default with their explicit policy.
3. **Reauthorize before using the public response cache.** Resolve the active store, its company, the current published row, and current eligibility on every request, including conditional requests. Include company and store IDs in the gallery cache key. Public catalog snapshots expire at the earlier of their normal 60-second TTL and the earliest signed image URL expiry; this also supports valid signer configurations below 60 seconds. A valid old bearer URL remains usable until natural expiry for ordinary unpublication; byte delivery still checks the current reference.
4. **Persist emergency withdrawal in the existing audit log.** An ADMIN or GERENTE submits a reason for a tenant-owned image. A product-row lock serializes this operation with gallery and legacy mutations. The audit record is a monotonic withdrawal marker keyed by tenant, product, and exact object path. This permits a replacement that reuses the row UUID while keeping the retired bytes blocked. ERP URL emitters check the marker; ERP byte delivery checks before and after Object Storage reads. No physical deletion is required to block ERP-origin delivery. For legacy public Supabase URLs, the marker stops ERP from issuing the URL again but cannot revoke one already shared at Supabase. The API records the ERP block and returns `202 Accepted` to signal that a separately authorized takedown at the Supabase origin is still pending; it does not claim that the external URL is revoked.
5. **Use one product lock order for application writers.** Acquire the tenant-scoped product row before decoding/uploading in the legacy principal endpoints, then load/update `produto_imagem` and `imagem_path` in the same transaction. Gallery mutations already use this lock. Cleanup acquires the same lock, checks all DB references, and holds the transaction through remote deletion. The longer lock is a deliberate trade-off for preventing a concurrent authorized writer from referencing an object between check and delete.
6. **Serialize direct SQL writers in the V86 candidate.** The migration takes a `SHARE ROW EXCLUSIVE` lock on `produtos` during backfill. Its gallery row trigger then locks the owning product row `FOR UPDATE` before every insert, update, or delete; ownership cannot be transferred between products or companies. Deferred constraints validate a maximum of three contiguous positions, while deferred synchronization triggers keep position zero and `produtos.imagem_path` aligned for both legacy and gallery writers. One product-row lock order serializes direct SQL operations with backend writers and cleanup; immutable ownership avoids cross-product lock ordering. Actual PostgreSQL 17.6 tests now cover concurrent inserts, fourth-image rejection, tenant FK rejection, promotions, substitutions, removals, legacy path writes, cascade delete, and the principal pointer. The V86 change is provisional on `integration/prod-img-galeria`; live `origin/main` remains at V85, but the integrator has not formally reserved V86, so this migration must not be merged or renumbered unilaterally.
7. **Keep Supabase references as legacy URLs.** Do not assign expiry metadata or run storage migration. The future OCI migration proposal uses an inventory, per-object tenant/product mapping, checksums, idempotent copy, resumable state, conditional reference switch, audit, and reversible cutover before old-object cleanup.

## Risks / Trade-offs

- [Rechecking database state adds queries to public gallery reads] → keep the object bytes and signed link contract unchanged; verify request cost and retain only the short response cache after authorization.
- [Emergency audit markers are monotonic and object-path scoped] → replacement may reuse the row ID but receives a new object path; the retired path remains blocked. Re-upload through the existing gallery workflow if reactivation is needed.
- [A shared public Supabase URL cannot be revoked by the ERP marker] → an emergency withdrawal stops further ERP issuance, but an already emitted direct Supabase URL remains under external storage controls; report the limitation and require origin-side action for urgent takedown.
- [Emergency withdrawal cannot erase bytes already downloaded or invalidate a compliant private cache immediately] → the server blocks future reads; byte cache is at most 300 seconds and also bounded by signature expiry. Previously downloaded copies are outside ERP control.
- [Holding a product-row lock during Object Storage deletion increases transaction duration] → this path runs only for cleanup; retain retry state on remote/database failure and test contention before qualification.
- [V86 is not formally reserved] → keep the amended file confined to the integration branch; the integrator must reserve and review its checksum before any merge, and no published migration may change.
- [Rollback rehearsal has database references but no real OCI object bytes] → preserve the successful artifact/schema evidence but keep complete rollback and publication NO-GO until isolated Object Storage proves read/delete protection.
- [Public third-party Supabase URLs have no ERP signature or expiry] → preserve the legacy contract, explicitly document its independent access lifetime, and do not represent it as revocable under the 900-second signed-link policy.

## Migration Plan

1. Compose `origin/main` at live-confirmed `eff40463` with the PROD-IMG-001 and PROD-IMG-002 commits in the isolated `integration/prod-img-galeria` worktree; keep source branches untouched.
2. Qualify the amended local V86 candidate from V85 on PostgreSQL 17.6. Formal V86 reservation and integrator review remain prerequisites to integration; no published migration is changed.
3. Run the manifest-exact 0.4.1 JAR over synthetic V86 with image writes frozen and the cleanup queue empty; validate Flyway/Hibernate, health, legacy scheduler, database references, and reactivation of the candidate. A real Object Storage byte-preservation rehearsal remains outstanding.
4. Use OCI only with an isolated authorized bucket and non-production identity. Otherwise retain the reproducible runbook and report OCI and complete rollback as blocked.

## Open Questions

- The official V86 reservation and review are not present in the available Git or Novexa Brain records; the integrator must record the reservation before integration.
- No authorized OCI bucket or identity is available. The successful rollback rehearsal proves application/schema compatibility and database reference preservation only, not the survival or removal of real objects.
