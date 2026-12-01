# Design

## Context

Base conferida em 01/12/2026: `main`, `origin/main` e `release/0.2.0-v81` em `06582d0d7b6a87d39d7722e1b96a2df66532996b`. A branch/worktree original do Codex `feat/postgres-audit` está preservada em `97f65b32`; a revisão e integração local estão em `integration/postgres-audit-v82`, com histórico original como ancestral. A regularização Git foi concluída e não alterou a versão produtiva V81.

PostgreSQL 17.6 descartável, loopback 55483; builds próprios do worktree. Skill `supabase-postgres-best-practices` e referências query, conn, security, schema, lock, data e monitor consultadas. Nenhum diagnóstico depende de conexão produtiva.

## Decisions

1. Clientes: preservar as duas coleções do DTO e a paginação SQL. Usar batch de coleções limitado a 100, o máximo da página, sem fetch join de coleção nem paginação em memória.
2. Transferências: projetar diretamente o DTO da página, com joins para nomes e left join para estornador opcional. Evitar carregar saldos, Empresa/logomarca e referências bancárias que o DTO não utiliza. Escritas e locks não mudam.
3. FKs: reutilizar chaves únicas `(id,empresa_id)` já presentes em onze vínculos de Venda, Estoque, lançamento, lotes, auditoria de Produto, consumos/reversões de kits e revisor. Adicionar e validar constraints sem excluir/reparar dados. Inconsistência histórica ou timeout deve abortar a migration transacional. Preservar a cascata existente de Produto para sua auditoria; nenhum novo comportamento de exclusão.
4. Índices: medir o filtro empresa/produto e ordem data_hora/id do histórico. Não remover índices por aparente redundância sem uso produtivo disponível.
5. RLS e separação de roles não serão ativadas automaticamente: o JWT do Spring não é um JWT Supabase e não há contexto tenant transacional no pool. Projetar implantação separada, incluindo jobs globais, catálogo público e migração/runtime.
6. Conexões: manter defaults existentes até haver evidência de saturação. Documentar direct/session versus transaction pooling, prepared statements e timezone. Não alterar Supabase/Oracle.

## Migration Plan

Reserva local única **V82**, responsável Codex, branch original `feat/postgres-audit`, objetivo integridade tenant e índice comprovado. A revisão reconfirmou V82 como a única migration nova de versão 82 nas branches/worktrees registradas; não há colisão local conhecida. V54 e V64-V70 permanecem ausentes; nenhuma migration histórica foi alterada ou reintroduzida.

Testados banco novo, V81 com dados sintéticos, dados inválidos, rollback e validação Flyway/Hibernate em PostgreSQL 17.6 descartável. DDL transacional usa timeouts de 5 s para lock e 60 s para statement; a criação do índice é convencional e exige janela de escrita. Os dados produtivos e o custo/lock em volume representativo não foram verificados; V82 não foi executada em produção.

## Risks / Approval Required

- Não inventariamos ACLs, autovacuum, limites ou latências produtivas; conclusões sobre eles são condicionais.
- Itens de venda sem empresa própria exigiriam mudança de modelagem para FK tenant completa. RLS, triggers, nova coluna tenant, troca de identidade/precisão/data e alterações de regras ficam para aprovação separada.
- Publicação da V82 permanece NO-GO até preflight somente leitura autorizado, compatibilidade dos dados e avaliação de duração/locks em ambiente representativo. Nenhum reparo automático de inconsistências.
