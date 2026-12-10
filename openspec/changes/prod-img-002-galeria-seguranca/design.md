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
6. **Do not claim database-wide concurrency protection yet.** The current V86 trigger validates deferred state but does not serialize direct SQL writers. A constraint-trigger/lock change must be prepared only after the integrator reserves V86; no renumbering or edit of a published migration is allowed. PostgreSQL 17.6 concurrency qualification remains a gate until performed on an isolated database.
7. **Keep Supabase references as legacy URLs.** Do not assign expiry metadata or run storage migration. The future OCI migration proposal uses an inventory, per-object tenant/product mapping, checksums, idempotent copy, resumable state, conditional reference switch, audit, and reversible cutover before old-object cleanup.

## Risks / Trade-offs

- [Rechecking database state adds queries to public gallery reads] → keep the object bytes and signed link contract unchanged; verify request cost and retain only the short response cache after authorization.
- [Emergency audit markers are monotonic and object-path scoped] → replacement may reuse the row ID but receives a new object path; the retired path remains blocked. Re-upload through the existing gallery workflow if reactivation is needed.
- [A shared public Supabase URL cannot be revoked by the ERP marker] → an emergency withdrawal stops further ERP issuance, but an already emitted direct Supabase URL remains under external storage controls; report the limitation and require origin-side action for urgent takedown.
- [Emergency withdrawal cannot erase bytes already downloaded or invalidate a compliant private cache immediately] → the server blocks future reads; byte cache is at most 300 seconds and also bounded by signature expiry. Previously downloaded copies are outside ERP control.
- [Holding a product-row lock during Object Storage deletion increases transaction duration] → this path runs only for cleanup; retain retry state on remote/database failure and test contention before qualification.
- [Application locks do not serialize arbitrary direct SQL writers] → keep integration/publication NO-GO until V86 has an approved database-level protocol and real PostgreSQL 17.6 race tests.
- [Exact 0.4.1 rollback artifact and isolated OCI may not be available] → no approximate build or production resource is accepted as substitute; those gates remain NO-GO.
- [Public third-party Supabase URLs have no ERP signature or expiry] → preserve the legacy contract, explicitly document its independent access lifetime, and do not represent it as revocable under the 900-second signed-link policy.

## Migration Plan

1. Implement and test application changes on this isolated branch, retaining existing V86 unchanged until its official reservation is recorded.
2. After reservation, coordinate any V86 amendment with the integrator and test from the V85 baseline on an isolated PostgreSQL 17.6 instance. The database protocol must lock the product row before cross-row validation and keep constraints/indexes compatible with legacy image paths.
3. Qualify current application and the exact published 0.4.1 artifact over V86. During rollback, pause image writes and cleanup, preserve V86 and objects, reconcile `imagem_path` to the principal gallery row, then resume the new application only after consistency checks pass.
4. Use OCI only with an isolated authorized bucket and non-production identity. Otherwise retain the reproducible test script/steps and report OCI as blocked.

## Open Questions

None about the approved behavior. Integrator ownership/reservation of V86 and availability of the exact release artifact are operational dependencies tracked outside the design.
