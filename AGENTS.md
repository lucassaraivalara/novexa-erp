# AGENTS.md — Novexa ERP

## Produto e stack

ERP para pequenos comércios: operação rápida no PDV e gestão administrativa consistente. Java 21, Spring Boot, PostgreSQL/Flyway em `backend/novexa-api`; React, TypeScript, Vite e MUI em `frontend`. Leia os [princípios e a política completos](docs/architecture/PROJECT_RULES.md) quando a tarefa envolver regras de produto, segurança operacional, finanças, performance ou validação. As regras detalhadas existentes foram preservadas nesse documento.

## Entrada obrigatória por tarefa

1. Leia este arquivo e [SYSTEM_CONTEXT.md](docs/architecture/SYSTEM_CONTEXT.md).
2. Identifique domínio e natureza da tarefa no [índice de contexto](docs/architecture/CONTEXT_INDEX.md); consulte a seção pertinente de [CURRENT_STATE.md](docs/architecture/CURRENT_STATE.md), documentos de domínio e OpenSpec relacionado.
3. Confira `git status`, branch, commit, worktrees, staging e alterações locais. Confirme a base integrada autorizada e o manifesto da release; `main` não representa automaticamente produção.
4. Inspecione só o código e as migrations afetados. O código e o histórico Flyway aplicado comprovam implementação; registre divergência documental antes de mudar regra de negócio.
5. Execute a menor alteração necessária, valide o escopo, atualize a documentação afetada e informe resultado e pendências.

## Segurança e integração

- Preserve trabalho de outros desenvolvedores, segredos, dados e ambientes produtivos. Não descarte alterações locais. Commit, push, merge e deploy exigem autorização aplicável.
- Empresa vem da autenticação; preserve isolamento multiempresa, integridade financeira, estoque, Caixa, idempotência e rastreabilidade. Mantenha o fluxo operacional simples.
- Flyway controla o schema. Produção 0.2.0 está em V78; novas migrations produtivas devem ser superiores a V78 e coordenadas pelo integrador. Não altere migrations aplicadas, não aplique V64–V70 retroativamente e não use `repair`, `clean` ou `outOfOrder` automaticamente.
- Em trabalho individual, use o worktree autorizado. Uma segunda frente paralela usa branch/worktree, portas, banco e builds próprios, criados apenas quando necessários e a partir de base autorizada. Consulte o [fluxo de colaboração](docs/architecture/agent-workflow.md) e o [padrão local](docs/development/AMBIENTES_PARALELOS.md).
- Entregue implementação em commits e PRs quando autorizados. O revisor valida regras, contratos, testes e impactos; o integrador incorpora na base autorizada. Testada, integrada e publicada são estados distintos. Toda release informa funcionalidades incluídas/excluídas e artefatos identificados.

## Conclusão

Use o [template de tarefa](docs/development/TASK_TEMPLATE.md). Para sessão incompleta, deixe um [handoff curto](docs/development/HANDOFF_TEMPLATE.md). Valide o que mudou, registre a branch/commit e pare ao concluir o escopo. Regras específicas de ownership, coordenação de arquivos compartilhados, testes e publicação estão no [workflow](docs/architecture/agent-workflow.md) e nos [princípios completos](docs/architecture/PROJECT_RULES.md).