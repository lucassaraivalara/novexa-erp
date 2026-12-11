# Proposal

## Why

PROD-IMG-001 currently defaults signed image links to 900 seconds, but accepts configuration up to 86,400 seconds, serves image bytes with a fixed 300-second cache, and can return cached gallery links without rechecking current store publication and eligibility. The database candidate also validates gallery invariants without serializing every writer, while the exact 0.4.1 rollback artifact has not yet been exercised over V86.

## What Changes

- Enforce a backend maximum signed URL lifetime of 900 seconds, fail startup on invalid TTL configuration, and validate expiry and signature before reading bytes.
- Cap private byte caching at the remaining signature lifetime and prevent caching of expired responses and errors.
- Revalidate the active store, tenant, publication, and eligibility before serving a gallery response from cache; expire public catalog snapshots no later than their earliest signed image URL; preserve legitimate bearer URL sharing for public images during their validity.
- Add an ADMIN/GERENTE emergency withdrawal with a required reason, persisted in the existing product audit log; block new URL issuance and future server reads without relying on irreversible object deletion.
- Serialize gallery, legacy image-path, and cleanup writers through the product row lock; add a provisional database-level serialization protocol to the local V86 candidate and qualify it with concurrent SQL transactions.
- Keep legacy Supabase URLs readable with `expiresAt: null`; document a separate, idempotent migration plan to OCI without copying production data in this task.
- Test the exact published 0.4.1 artifact over V86 when it is available. If it cannot be obtained, keep rollback qualification and publication as explicit NO-GO gates.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `produto-cadastro`: signed image URL lifetime and cache, store-scoped public authorization, emergency withdrawal, multi-writer consistency, legacy compatibility, and exact rollback qualification.

## Impact

Backend signer and image-byte controller; public gallery service and cache; legacy image-path writers, emergency-withdrawal audit, cleanup service, candidate V86, and targeted backend/PostgreSQL tests; OpenSpec and Novexa Brain documentation. The V86 edit exists only on the isolated integration branch for qualification; official reservation and integrator review remain pending. No published migration, public contract response shape, Site-Loja repository, or UX-LOJA-001 worktree was modified.
