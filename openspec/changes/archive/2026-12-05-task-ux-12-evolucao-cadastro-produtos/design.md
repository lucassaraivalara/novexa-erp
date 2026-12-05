# Design

## Context

See `proposal.md` and the two delta specs for the expected behavior. The baseline already has a tabbed product form, remote classification and supplier search, quick supplier registration, image retry support, versioned component composition, three-decimal stock consumption and the V83 safeguards. The change is limited to the authorized integration worktree and synthetic database clone. Production schema is V83; no migration is authorized.

## Goals / Non-Goals

**Goals:**
- Improve the existing form in place and preserve its API contracts, theme tokens and quick-entry path.
- Make data ownership and field conditions clear while keeping the current registration sections.
- Reuse the current supplier and classification services for contextual creation.
- Configure supported fractional sales through the existing composition record and current exact-consumption validation.

**Non-Goals:**
- Add a persisted composition purpose, product type, fiscal field, stock model or manufacturing workflow.
- Change inventory precision, ledger semantics, sales snapshots, product prices or production infrastructure.
- Redesign other modules or modify permanent V83 specifications.

## Decisions

1. **Keep ProductForm as the orchestration boundary and extract only focused controls.** Reuse `CadastroDialog`, the existing tabs, form actions, field components, theme tokens and product services. Add semantic tab panels and error focus at the form boundary. Avoid a full rewrite of the large form.

2. **Create classifications through existing endpoints in a small contextual dialog.** Categories, subcategories and brands already have tenant-scoped save services and validation contracts. The dialog returns the saved object directly to the selector; cancelling or failing does not change the product state. A subcategory requires the selected category. A new brand/category is active by the existing create contract.

3. **Reuse the existing quick supplier form.** Open it for the principal or additional supplier field and keep the product dialog mounted. On successful create, select the returned supplier in the initiating field. Preserve duplicate-vendor validation for additional links.

4. **Represent a supported fractional product as one existing component line.** For an UN source and UN derived product, write the exact consumption as `quantidade = 1/N`, `unidade = UN`, `fator = 1`. This respects the backend invariant that the factor is 1 when the input and stock units match. Compute with integer thousandths; save only if `1000 % N = 0`. Thus N=10 and N=20 are exact, while N=6 and N=12 are rejected. Do not use floating-point rounding.

5. **Infer the fractional presentation from the stored composition.** When the saved composition contains exactly one UN component, factor 1, and a positive sub-unit quantity whose reciprocal is an integer, reopen it as an equivalence. Other compositions retain the Kit/Combo presentation. No additional type is persisted.

6. **Keep price and cost authorities unchanged.** The existing backend calculates composed cost and virtual availability. The UI explains the derived cost, leaves sale price user-controlled and describes availability in equivalent sellable units. It does not imply that sealed source packages have been physically opened.

7. **Keep fiscal values as optional metadata.** Continue using existing NCM/CEST validation and persistence. Do not infer origin or tax rules and do not add fiscal persistence.

## Risks / Trade-offs

- [A fractional ratio may be semantically ambiguous in legacy compositions] → Infer it only from the narrow one-component UN/UN, factor-1, exact-integer reciprocal pattern; leave other records as Kit/Combo.
- [Nested dialogs can disrupt keyboard focus] → Reuse the existing quick form and verify return focus, Escape/cancel and save-failure behavior in the browser.
- [Return flow is not active in this environment] → The sale and cancellation path passed against PostgreSQL 18.6 and restored the exact source balance. The return eligibility route responds HTTP 423 because fiscal validation and commercial activation are globally disabled. Preserve that gate and disclose the existing limit in the form; this change does not claim a return was validated.
- [No synthetic Loja Virtual exists in the clone] → Do not create or publish online records to simulate coverage. Preserve the existing composed-product eligibility rule, disclose it in the form and verify the decision when an isolated synthetic store is available.
- [PostgreSQL 17.6 is unavailable locally] → Validate against the isolated V83 clone on PostgreSQL 18.6 and record the version difference; production remains untouched.
- [A contextual create may succeed while the later product save fails] → Keep the created related record available in the active form, clearly report the product save result, and never claim the product was saved.

## Migration Plan

No database migration or production change. Develop and validate on `feat/task-ux-12-produtos` using the isolated V83 clone and preview services. Retain the baseline and recovery ref. The owner reviews the local candidate before any baseline promotion.

## Open Questions

- The owner may separately review the global return activation and composed-product return policy after its pending fiscal/commercial validation; do not change it as part of this UX change.
- Publishing composed products to Loja Virtual remains outside the current eligibility rule; any future change needs an explicit product decision and synthetic end-to-end coverage.
