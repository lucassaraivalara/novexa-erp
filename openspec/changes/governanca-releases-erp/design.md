# Design

## Context

Fase 02–05 autorizadas em 16/11/2026. A autorização permite preparar commits, qualificar e publicar somente se todos os gates forem atendidos.

## Decisions

Adotar 0.1.0-rc.1, branch release/0.1.0 e manifesto. Primeira composição é taxa de entrega, selecionada de 20 arquivos da candidata isolada; Devoluções e cadeia Loja ficam fora. Regras e rollback em docs/deploy/RELEASE_POLICY.md. Não publicar com baseline produtiva/backup/homologação não comprovados. Identificação do pacote nos metadados Maven/npm; sem endpoint novo.

## Risks

V71 isolada cria lacuna V64–V70 para futuras releases. Não resolver com outOfOrder permanente. Hibernate validate não substitui conferência das constraints e checksums. Aprovação técnica automatizada não equivale à aprovação operacional do PO.
