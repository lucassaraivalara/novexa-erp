# Design

## Context

See `proposal.md`. Commit `70be933` already contains the dependency updates; this change qualifies that candidate. The production baseline has PostgreSQL 17.6 and Flyway V83. The candidate has no schema changes. Existing PostgreSQL integration tests are opt-in through JDBC system properties and create dedicated schemas.

## Goals / Non-Goals

**Goals:** compare the Java test result on the unchanged parent commit and candidate; validate existing PostgreSQL integration coverage against an isolated PostgreSQL 17.6 instance; distinguish frontend runner contention from dependency regressions; record known residual risks.

**Non-Goals:** update more dependencies, change production behavior or business rules, add migrations, access production data, push, or deploy.

## Decisions

- Reproduce `CatalogoPublicacaoManualTest` on parent `ab6107d` with the original dependency versions before deciding whether to edit its fixture. If the same failure occurs and the test stubs a different overload from the service call, correct only that stub, keep all assertions, and rerun the test on both dependency sets.
- Run PostgreSQL-gated tests with unique schemas on a disposable PostgreSQL 17.6 instance bound to loopback and an unused port. Use the existing test system properties; do not point tests at any existing development or production database. Check the Flyway history created by migration tests and remove the disposable instance after validation.
- Re-run the three frontend cases that failed in the complete suite as a small group with the suite's two-worker setting and sequentially. Do not change the runner unless a reproducible runner defect is demonstrated.
- Keep the existing JJWT version for this qualification. The current service builds and parses signed JWS with an HMAC key and does not configure JWE decryption. The known unbounded decompression advisory affects the JWE path through JJWT 0.13.0, and the advisory has no patched version listed. Record this as an upstream monitoring risk; do not add a speculative workaround.
- Keep Spring Boot 3.5.16 for this patch-only change. The 4.x line requires a separate compatibility assessment and is recorded as future work, not folded into SEC-001.

## Risks / Trade-offs

- [JJWT CVE-2026-142242 remains in the dependency graph] → The application uses signed JWS only; monitor the vendor advisory and reassess before introducing JWE.
- [Spring Boot 3.5.x reached end of OSS support on 2026-06-25] → Plan a separate Spring Boot 4 compatibility assessment; do not combine a major framework migration with this security patch.
- [PostgreSQL-specific tests may expose pre-existing failures] → Report each failure with its test class and isolated database state; do not weaken assertions or apply migrations to persistent databases.

## Migration Plan

No production migration or deployment is part of this qualification. Test databases and schemas are disposable; remove them after recording results. Keep candidate commit `70be933` as the dependency-change parent and commit only any proven test-fixture correction plus OpenSpec evidence.

## Qualification evidence (2026-12-09)

### `CatalogoPublicacaoManualTest`

- On parent `ab6107d` with its original POM, the focused test reproduced the same `NullPointerException`: the test stubbed `avaliar(produto)` while `CatalogoPublicoLojaService` called `avaliar(produto, vinculo.isPublicado())`.
- The candidate changes only the test stub to `avaliar(produto, true)` for a fixture with `publicado=true`. Assertions and service/business code are unchanged. The focused test passed on the candidate and on a temporary parent worktree after applying the same one-line fixture correction.

### PostgreSQL 17.6 integration

- Ran against a disposable `postgres:17.6-alpine` container bound to `127.0.0.1:55443`, with database files on tmpfs and no mounted volumes. Per-test UUID schemas were created and cleaned by the test fixtures. The container was stopped and removed after execution.
- Selected integration results: 1,292 cases; 1,275 passed, 6 failed assertions, 11 skipped, 0 execution errors. `ProductionPostgresTest` passed 3/3 and Flyway applied/validated the current chain through V83. Authentication, company isolation, stock, sales, transactions, receiving, PIX, mixed payment, financial pagination, statements, and installment scenarios ran against PostgreSQL 17.6.
- Six failures are version-pinned expectations, not dependency or runtime failures: `VendaEstoquePostgresTest` expects Flyway V44 and one migration from V43 (the current chain is V83 and runs 32 migrations from V43); `CancelamentoVendaMigrationTest` expects one migration from V14 (the current chain runs 61); `VendaPrazoPostgresTest`, `ContaReceberPostgresTest`, and `PagamentoMistoPostgresTest` explicitly expect PostgreSQL 18 although the requested production-compatible test server is 17.6. These assertions were left unchanged. Existing skips remain documented in Surefire reports.
- A test with a hard-coded release database guard (`TaxaEntregaConcorrenciaPostgresTest`) was run only after creating its expected database name inside this disposable cluster; it passed 143/143. No shared release database was contacted.
- The earlier full Maven result on the dependency candidate had 3,267 tests, zero assertion failures, one error in `CatalogoPublicacaoManualTest`, and 1,250 skips. The reproduced fixture error is now corrected and its focused test passes on both dependency sets. Earlier PostgreSQL audit results for payable-account and transfer scenarios were reused; no additional dependency updates were made.

### Frontend runner

- The three cases that failed in the earlier whole-suite run passed together with the configured two-worker concurrency: 33/33 in 37.4 seconds.
- The same cases passed sequentially: 33/33 in 59.9 seconds. The prior failures are not reproducible in focused runs; whole-suite contention/timing remains the likely runner-level cause. No frontend dependency, runner, or assertion changed.

### Residual dependency risks

- JJWT is still `0.12.6`. CVE-2026-142242 affects JJWT through `0.13.0` and describes unbounded decompression of highly compressed JWE payloads (CVSS 4.0 8.2). No fixed release is listed in the advisory/release information checked on this date. `JwtService` only signs and parses HMAC JWS (`signWith`, `verifyWith`, `parseSignedClaims`); it does not configure or invoke JWE decryption. Keep JWE disabled, monitor the upstream advisory, and reassess when a fix is published. [VulnCheck advisory](https://www.vulncheck.com/advisories/jjwt-through-0.13.0-memory-exhaustion-via-unbounded-jwe-payload-decompression), [JJWT releases](https://github.com/jwtk/jjwt/releases).
- Spring Boot 3.5.x ended open-source support on 2026-06-25; commercial support may differ. Evaluate a separate migration to a supported Spring Boot 4.x line. The official guide calls for review of Spring Framework 7, Jakarta EE 11 / Servlet 6.1, dependency modularization, removed deprecations, and renamed/removed configuration properties. [Spring Boot supported-version milestone](https://github.com/spring-projects/spring-boot/milestone/346), [Spring Boot 4 migration guide](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Migration-Guide).

### Decision

**GO for integration into the consolidation phase.** The dependency candidate builds and its relevant authentication, persistence, transaction, stock, sales, finance, and current Flyway paths ran on PostgreSQL 17.6. The six optional assertions tied to PostgreSQL 18 or older migration targets remain visible for separate test-maintenance work; they are not changed or presented as passing. This is not a publication or deployment approval.