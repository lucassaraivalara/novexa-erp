# Tasks

## 1. Reproduce the Java test error

- [x] 1.1 Reproduced the same `NullPointerException` at parent `ab6107d` with the original POM.
- [x] 1.2 Confirmed the test stub called the obsolete one-argument overload while the service calls `avaliar(produto, vinculo.isPublicado())`; changed only the test stub to `avaliar(produto, true)`, preserved assertions, and passed the focused test on both the original and updated dependency sets.

## 2. Validate PostgreSQL 17.6 integration

- [x] 2.1 Provisioned loopback-only PostgreSQL 17.6 with ephemeral storage, verified the version and dedicated databases, and exercised unique per-test schemas.
- [x] 2.2 Ran and recorded relevant PostgreSQL-opt-in suites (1,292 cases: 1,275 pass, 6 version-pinned assertion failures, 11 skips, 0 errors); stopped and removed the isolated instance.

## 3. Reconcile frontend runner results

- [x] 3.1 Re-ran all three together with concurrency 2 and sequentially: both 33/33 passed (37.4 s and 59.9 s); no dependency, runner, or assertion changes.

## 4. Record qualification and risks

- [x] 4.1 Recorded PostgreSQL and frontend results plus JJWT and Spring Boot 4 follow-up risks in this OpenSpec change; validated status and task tracking.
- [x] 4.2 Committed the qualification on `fix/sec-001-dependencias`; verified the clean branch and parent `70be933`. No push or deployment was performed.

## Consolidated publication

Included in the PO-approved 0.4.0 release on 2026-12-09, functional commit/tag `b6d046a`/`0.4.0`. ARM64 image, full backup restore and previous-backend compatibility with V85 passed. The six version-pinned assertions and residual JJWT/Spring Boot risks remain documented and unchanged. Final evidence: `docs/deploy/RELEASE_MANIFEST_0.4.0.json`.
