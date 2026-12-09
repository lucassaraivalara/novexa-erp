# Proposal

## Why

EVO-005 records direct product price changes, but a Kit/Combo's effective cost is derived from its component costs and composition. Without derived-cost events, the displayed kit cost can change without a corresponding audit entry.

## What Changes

- Record each effective calculated-cost change for affected Kits/Combos when component costs or composition change.
- Consolidate each originating operation to one before/after event per affected Kit/Combo, including responsible component identifiers.
- Reuse the existing product price history for manual/XML entries, product edits, composition changes, and direct kit sale-price changes.
- Preserve tenant isolation, transaction boundaries, existing conversion math, UI context, and the history behavior of simple products.

## Capabilities

### New Capabilities

- `produto-historico-preco`: audit persisted direct and calculated product price changes, including their source and responsible components.

### Modified Capabilities

- `produto-kit-combo-conversao`: calculated cost changes from component prices and versioned composition are auditable without changing the existing cost formula.

## Impact

- Backend: product updates, stock-entry confirmation, composition changes, price-history query/persistence, and Flyway V85.
- Frontend: additive display of responsible components in the existing contextual history drawer.
- V84 remains unchanged; it is already applied in the synthetic homologation database. No production data or deployment is involved.
