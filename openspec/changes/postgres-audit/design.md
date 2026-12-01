# Design

## Context

Base conferida em 01/12/2026: HEAD, main e origin/main em `06582d0d7b6a87d39d7722e1b96a2df66532996b`, após fetch. Worktree exclusivo `novexa-erp-postgres-audit`, branch `feat/postgres-audit`. Instalação prévia da skill e skills-lock.json preservados. Documentos de arquitetura ainda descrevem a consolidação Git como pendente; o Git atual comprova sua conclusão, sem implicar mudança em produção.

PostgreSQL 17.6 descartável, loopback 55483; builds próprios do worktree. Skill `supabase-postgres-best-practices` e referências query, conn, security, schema, lock, data e monitor consultadas. Nenhum diagnóstico depende de conexão produtiva.

## Decisions

1. Clientes: preservar as duas coleções do DTO e a paginação SQL. Usar batch de coleções limitado a 100, o máximo da página, sem fetch join de coleção nem paginação em memória.
2. Transferências: projetar diretamente o DTO da página, com joins para nomes e left join para estornador opcional. Evitar carregar saldos, Empresa/logomarca e referências bancárias que o DTO não utiliza. Escritas e locks não mudam.
3. FKs: reutilizar chaves únicas `(id,empresa_id)` já presentes em onze vínculos de Venda, Estoque, lançamento, lotes, auditoria de Produto, consumos/reversões de kits e revisor. Adicionar e validar constraints sem excluir/reparar dados. Inconsistência histórica ou timeout deve abortar a migration transacional. Preservar a cascata existente de Produto para sua auditoria; nenhum novo comportamento de exclusão.
4. Índices: medir o filtro empresa/produto e ordem data_hora/id do histórico. Não remover índices por aparente redundância sem uso produtivo disponível.
5. RLS e separação de roles não serão ativadas automaticamente: o JWT do Spring não é um JWT Supabase e não há contexto tenant transacional no pool. Projetar implantação separada, incluindo jobs globais, catálogo público e migração/runtime.
6. Conexões: manter defaults existentes até haver evidência de saturação. Documentar direct/session versus transaction pooling, prepared statements e timezone. Não alterar Supabase/Oracle.

## Migration Plan

Reserva local única **V82**, responsável Codex, branch `feat/postgres-audit`, objetivo integridade tenant e índice comprovado. Antes da criação foram conferidos origin/main, branches Git e arquivos V8x dos worktrees registrados; nenhuma V82 foi encontrada. Não há confirmação de ambientes externos: Copilot deve reconferir a reserva imediatamente antes da integração. V54 e V64-V70 permanecem ausentes; nenhuma migration histórica será alterada.

Testar banco novo, V81 com dados sintéticos, dados inválidos, rollback e validação Flyway/Hibernate. DDL transacional com timeouts locais limitados; criação de índice convencional exige janela de escrita no futuro rollout. Sem execução operacional nesta tarefa.

## Risks / Approval Required

- Não inventariamos ACLs, autovacuum, limites ou latências produtivas; conclusões sobre eles são condicionais.
- Itens de venda sem empresa própria exigiriam mudança de modelagem para FK tenant completa. RLS, triggers, nova coluna tenant, troca de identidade/precisão/data e alterações de regras ficam para aprovação separada.
- Publicação da V82 depende de preflight de dados, tempo/lock e reserva pelo integrador. Nenhum reparo automático de inconsistências.
