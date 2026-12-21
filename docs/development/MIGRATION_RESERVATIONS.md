# Migration reservations

This register records active migration reservations across delivery branches. A reservation does not mean the migration is applied or authorize production deployment; the release manifest and Flyway history prove those states.

## Active reservations

| Version | Scope | Migration | SHA-256 | Responsible | Branch | Recorded | State |
|---|---|---|---|---|---|---|---|
| V86 | PROD-IMG-001, PROD-IMG-002, INT-IMG-001 — product image gallery | `backend/novexa-api/src/main/resources/db/migration/V86__galeria_imagens_produto.sql` | `E2FF92C9E02623654EA10E027665C17C1B398099EB8D432AD2E3BEB76CE15C8F` | Release integrator | `release/0.5.0` | 2026-12-11 | Reserved for the isolated release candidate; not applied in production |

### V86 conflict check

- Confirmed GitHub `main` at `eff40463bd1c847010504de8b92959b228b4d77a` and all 15 remote branches visible on 2026-12-11; no other V86-or-higher reservation was found.
- GitHub issue and pull request searches for `V86` returned no matches. Local source/qualification refs `feat/prod-img-001-galeria`, `feat/prod-img-002-seguranca-galeria`, and `qual/prod-img-002-origin-main` retain the historical draft blob `4b6046b9918b34892466e8808470ff3be9bb8945`. The final implementation blob `4b1afc0ac1e3a0e61179fc197fc94fbd1bcd0e44`, selected by `integration/prod-img-galeria` and inherited by `release/0.5.0`, is the single active reservation and has the SHA-256 above. The older snapshots are historical and must not be merged independently.
- The original reservation note (2026-12-12) used the documented 0.4.1 / PostgreSQL 17.6 / Flyway V85 baseline; the live database had not yet been queried at that time. OCI object-storage qualification and operational rollback with real object bytes remain pending.

## Formal confirmation requested — 2026-12-12

- Conflict check refreshed against all 15 GitHub branches returned for `lucassaraivalara/novexa-erp`, including remote `main` at `eff40463bd1c847010504de8b92959b228b4d77a`: none contains `V86__galeria_imagens_produto.sql`; no remote `release/0.5.0` exists yet. Local candidate `release/0.5.0` is isolated.
- Local historical worktrees still contain two non-final drafts at the same path (SHA-256 `542E9811FCBCCDA2B5653FD0383177EF33230A38C68FCEC19F275BCCF71BB612` and `EB2FB87BEBD05FACAA5CED5783A08FCE799E973AEE36A5A930F8BC40D49CC964`). They remain preserved and are not active reservations or merge inputs. The sole candidate file on `release/0.5.0` matches the reservation hash above.
- **Historical status (2026-12-12):** conflict result was clear; Product Owner confirmation was pending at that time. See the confirmation below. This reservation does not authorize applying V86 to production, running Flyway against production, or publishing the release.

## Formal reservation confirmed — 2026-12-14

- The Product Owner confirmed the V86 reservation in the `RELEASE-0.5.0` instruction dated 2026-12-14. The candidate file on `release/0.5.0` retains SHA-256 `E2FF92C9E02623654EA10E027665C17C1B398099EB8D432AD2E3BEB76CE15C8F`.
- The current GitHub API branch list contains 15 ERP branches. The migration directory of each branch was checked; none contains a `V86__*.sql` migration. GitHub issue and pull request searches for `V86` returned no matches. No remote `release/0.5.0` branch exists; the candidate remains local.
- Read-only production metadata confirms PostgreSQL 17.6, Flyway V85, 77/77 successful entries, zero failed entries, and no V86 entry. All 77 stored migration checksums match the corresponding candidate sources using the Flyway checksum algorithm. The local candidate V86 CRC-32 checksum is `772778434` and its SHA-256 matches this register.
- Schema prerequisites are present (`produtos.id` and `empresa_id` are `BIGINT`, `imagem_path` is `VARCHAR`, and `UNIQUE (id, empresa_id)` exists); the V86 table, index, functions, and triggers are absent, so no name collision was found in production metadata.
- **Reservation state: confirmed for the isolated 0.5.0 candidate.** This confirms version ownership only; it does not authorize applying V86 to production or publishing the release.
