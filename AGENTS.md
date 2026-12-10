# AGENTS.md — Novexa ERP

## Produto e stack

ERP para pequenos comércios: operação rápida no PDV e gestão administrativa consistente. Java 21, Spring Boot, PostgreSQL/Flyway em `backend/novexa-api`; React, TypeScript, Vite e MUI em `frontend`. Leia os [princípios e a política completos](docs/architecture/PROJECT_RULES.md) quando a tarefa envolver regras de produto, segurança operacional, finanças, performance ou validação. As regras detalhadas existentes foram preservadas nesse documento.

## Entrada obrigatória por tarefa

O Vault `novexa-brain` é a base de contexto compartilhada. Inicie em `Home.md` e em `Novexa ERP/13 - Protocolo de integração de agentes.md`; depois leia seletivamente o estado atual e as notas relacionadas ao identificador da tarefa. O caminho padrão deste ambiente é `C:\Users\lucas\IdeaProjects\novexa-brain`. Respeite os limites de acesso da ferramenta: se o Vault não estiver disponível, não contorne o sandbox; informe a limitação e use as fontes do repositório.

OpenSpec é obrigatório para mudanças funcionais: requisitos e aceite de escopo devem estar registrados e aprovados pelo Product Owner antes da implementação. O Vault é contexto, não substitui OpenSpec nem o Git. Verifique o estado publicado no manifesto/registro de release e a implementação na `main` remota atual; não presuma que `main` está em produção. Registre no Vault decisões somente após aprovação explícita do PO e atualize marcos com evidência. Para notas compartilhadas, releia antes de gravar e coordene conflitos sem sobrescrever alterações alheias.

1. Leia este arquivo e [SYSTEM_CONTEXT.md](docs/architecture/SYSTEM_CONTEXT.md).
2. Identifique domínio e natureza da tarefa no [índice de contexto](docs/architecture/CONTEXT_INDEX.md); consulte a seção pertinente de [CURRENT_STATE.md](docs/architecture/CURRENT_STATE.md), documentos de domínio e OpenSpec relacionado.
3. Confira `git status`, branch, commit, worktrees, staging e alterações locais. Confirme a base integrada autorizada e o manifesto da release; `main` não representa automaticamente produção.
4. Inspecione só o código e as migrations afetados. O código e o histórico Flyway aplicado comprovam implementação; registre divergência documental antes de mudar regra de negócio.
5. Execute a menor alteração necessária, valide o escopo, atualize a documentação afetada e informe resultado e pendências.

## Segurança e integração

- Preserve trabalho de outros desenvolvedores, segredos, dados e ambientes produtivos. Não descarte alterações locais. Commit, push, merge e deploy exigem autorização aplicável.
- Empresa vem da autenticação; preserve isolamento multiempresa, integridade financeira, estoque, Caixa, idempotência e rastreabilidade. Mantenha o fluxo operacional simples.
- Flyway controla o schema. Antes de propor migration, verifique a versão aplicada no estado de produção mais recente documentado e no manifesto da release, não apenas o maior arquivo local. Novas migrations devem avançar a partir da versão produtiva confirmada e ser coordenadas pelo integrador. Não altere migrations aplicadas nem use `repair`, `clean` ou `outOfOrder` automaticamente.
- Estado produtivo e artefatos publicados são variáveis e não devem ser fixados nestas instruções. Consulte [CURRENT_STATE.md](docs/architecture/CURRENT_STATE.md), o [registro de produção](docs/deploy/producao.md) e o manifesto da release pertinente; confirme os refs remotos acessíveis e a data/evidência antes de agir. Histórico de release não comprova o estado atual.
- Use a `main` remota atual como referência integrada somente após confirmar que é a base autorizada para a tarefa. Preserve worktrees, branches e alterações locais existentes; não restaure nem sincronize descartando trabalho.
- Em trabalho individual, use o worktree autorizado. Uma segunda frente paralela usa branch/worktree, portas, banco e builds próprios, criados apenas quando necessários e a partir de base autorizada. Consulte o [fluxo de colaboração](docs/architecture/agent-workflow.md) e o [padrão local](docs/development/AMBIENTES_PARALELOS.md).
- Entregue implementação em commits e PRs quando autorizados. O revisor valida regras, contratos, testes e impactos; o integrador incorpora na base autorizada. Testada, integrada e publicada são estados distintos. Toda release informa funcionalidades incluídas/excluídas e artefatos identificados.

## Conclusão

Use o [template de tarefa](docs/development/TASK_TEMPLATE.md). Para sessão incompleta, deixe um [handoff curto](docs/development/HANDOFF_TEMPLATE.md). Valide o que mudou, registre a branch/commit e pare ao concluir o escopo. Regras específicas de ownership, coordenação de arquivos compartilhados, testes e publicação estão no [workflow](docs/architecture/agent-workflow.md) e nos [princípios completos](docs/architecture/PROJECT_RULES.md).
