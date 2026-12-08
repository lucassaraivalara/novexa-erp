# Design

## Context

See `proposal.md` and `specs/publicacao-loja-virtual/spec.md`. The current decision service covers operational blockers, restricted NCMs and historical `RESTRITO`, but treats `AUTOMATICA` as publishable. The product already persists `AUTOMATICA`, `PERMITIDO` and `RESTRITO`, reviewer/date fields and product audit rows; the public DTOs do not yet expose eligibility.

## Goals / Non-Goals

**Goals:**
- Make the existing eligibility service the single source for online status and operational blockers.
- Let the existing publishing user explicitly resolve an indeterminate product through the persisted `PERMITIDO` state, without adding a required reason or ADMIN-only workflow.
- Keep publication a separate explicit action; confirming eligibility never changes a store link.
- Keep the catalog and cart contract authoritative and compatible with the Site-Loja candidate.

**Non-Goals:**
- Infer legal status from text, category, brand, stock, or missing NCM.
- Rewrite historical classifications or links in bulk.
- Change the Site-Loja repository, its fallback, database schema, or production data.

## Decisions

1. **Derive status from existing facts.** `RESTRITO` or a currently covered restricted NCM yields `RESTRICTED`; `PERMITIDO` yields `APPROVED`; `AUTOMATICA` without sufficient explicit evidence yields `INDETERMINATE`. Known restrictions override a positive record. Existing operational blockers remain a separate part of the same result and still prevent publishing/exposure.
2. **Resolve indeterminate status only by explicit user action.** Add a narrow operation to set `PERMITIDO` for an `AUTOMATICA` product after a deliberate user action on the Loja Virtual screen. Reuse the same authentication and permission scope as publication, product row lock, existing reviewer/date fields and product audit table. Do not require a justification, create a new status/model, or permit overriding `RESTRITO` or a covered NCM.
3. **Keep confirmation separate from publication.** The action only records the eligibility declaration. It does not create, activate, or alter the product-store link. Existing published links are not bulk changed; non-approved items are omitted from the public catalog and rejected by cart validation until their status is resolved.
4. **Expose one contract field.** Add `elegibilidadeOnline` with the three agreed uppercase values. Catalog items are emitted only after the shared decision returns `APPROVED`; the field is consequently explicit on every returned product. Cart validation returns the same field plus a stable reason and the existing-compatible divergence codes. Do not send non-approved product details to the catalog consumer.
5. **Reuse the shared result.** Administrative list/detail, single and batch publication, summary filters, public catalog and cart validation read the same `Resultado`; stock availability remains a separate value. Keep the existing 0.3.2 filters and compact warnings.
6. **Preserve old clients and coordinate both applications.** Added JSON properties do not remove or rename existing fields. The Site-Loja candidate already accepts `elegibilidadeOnline`; its fallback remains usable before the ERP upgrade. Deploy Site-Loja first and the ERP contract second in one coordinated release; roll back ERP first, then Site-Loja if required.

## Risks / Trade-offs

- **Existing automatic records become indeterminate at runtime.** Do not rewrite or unpublish them automatically. The public catalog will omit them until the user resolves eligibility explicitly; the administrative response must distinguish an active store link from actual exposure so it cannot report false exposure success.
- **User declaration is not legal advice.** Keep known NCM restrictions and historical `RESTRITO` authoritative; do not label `APPROVED` as a legal certification.
- **Cache could retain an old catalog snapshot.** Invalidate the company catalog cache after the eligibility transaction commits; preserve TTL/ETag behavior.
- **Database qualification runtime is environment-dependent.** Tests must use an isolated PostgreSQL 17.6 database with V83; no production connection or schema change is allowed.

## Migration Plan

No migration. Use the existing persisted enum and audit columns. Publish the Site-Loja candidate that understands the contract, then the ERP backend/frontend as a coordinated 0.3.3 release. If rollback is required, return ERP to 0.3.2 first (the Site-Loja fallback handles the absent field), then revert the Site-Loja candidate. Keep Flyway at V83 throughout.

## Definitive API contract

`elegibilidadeOnline` is the sole authoritative eligibility field. It is a JSON string enum with the exact uppercase values `APPROVED`, `RESTRICTED`, and `INDETERMINATE`. The ERP does not emit the redundant `elegivelOnline` boolean. `motivoElegibilidade` is an optional stable reason code for technical handling; it is not a legal opinion or customer-facing product description.

### `GET /v1/public/lojas/{publicId}/catalogo`

The endpoint returns only products whose store link is active and whose shared ERP decision is `APPROVED` with operational requirements met. Every returned item carries `elegibilidadeOnline: "APPROVED"`. Products that are `RESTRICTED` or `INDETERMINATE` are omitted entirely, so the Site-Loja does not receive their commercial data to make its own filtering decision.

Synthetic response:

```json
{
  "produtos": [{
    "productRef": "ref-sintetica-001",
    "nome": "Produto de demonstração",
    "preco": 10.0,
    "unidadeMedida": "UN",
    "disponibilidade": "AVAILABLE",
    "quantidadeMaxima": 2,
    "elegibilidadeOnline": "APPROVED",
    "motivoElegibilidade": "PERMITIDO_EXPLICITO"
  }]
}
```

### `POST /v1/public/lojas/{publicId}/validacao-sacola`

When a `productRef` resolves to a store link, the response carries the same eligibility status and reason. `APPROVED` can still have other divergences such as price or quantity; eligibility does not replace those checks. A resolved `RESTRICTED` item returns `PRODUTO_RESTRITO`; an `INDETERMINATE` item returns `ELEGIBILIDADE_INDETERMINADA`. An unknown `productRef` is reported with the existing `PRODUTO_NAO_ENCONTRADO` divergence; no status is inferred for a missing product.

Synthetic responses:

```json
{
  "podeProsseguir": false,
  "itens": [{
    "productRef": "ref-sintetica-002",
    "quantidadeSolicitada": 1,
    "valido": false,
    "elegibilidadeOnline": "INDETERMINATE",
    "motivoElegibilidade": "CONFIRMACAO_NECESSARIA",
    "divergencias": ["ELEGIBILIDADE_INDETERMINADA"]
  }]
}
```

### Absence and compatibility

- In the 0.3.3 contract, catalog items always carry the enum. A cart item carries it whenever its product resolves; an unknown reference has no product decision and uses the existing not-found divergence.
- A 0.3.2 ERP response does not have this field. The Site-Loja candidate retains its legacy defensive fallback only for that older response shape; when this field is present, its decision is authoritative and keyword fallback is not used.
- The new response fields are additive, so older clients that ignore unknown JSON fields keep their existing contract. The ERP does not remove or rename existing response fields.
- `motivoElegibilidade` is a stable machine reason, such as `PERMITIDO_EXPLICITO`, `NCM_RESTRITO`, `RESTRICAO_HISTORICA`, or `CONFIRMACAO_NECESSARIA`. Clients must branch on `elegibilidadeOnline`, not the reason code.
