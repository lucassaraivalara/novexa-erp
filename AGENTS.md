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
- Flyway controla o schema. A release-base 0.2.0 está em produção até V82; novas migrations devem ser posteriores a V82 e coordenadas pelo integrador. V64–V70 continuam fora da sequência produtiva. Não altere migrations aplicadas nem use `repair`, `clean` ou `outOfOrder` automaticamente.
- Produção (01/12/2026): backend `4e21908bd39d87b7fe894651d89359d941d63973`, imagem ARM64 `novexa-api:postgres-audit-v82-4e21908` (Image ID `sha256:0d66d3cbb0706cdfbf8c221ebd86150b917d50281424ee7c7c15d32a5940e284`), PostgreSQL 17.6/Flyway V82; frontend ERP funcionalmente preservado no commit `06582d0d`. A sincronização oficial inclui esta base na `main` e cria `release/0.2.0-v82`, preservando `release/0.2.0-v81`. O deployment ERP anterior `dpl_3TRTuXiBzXNr5mzM7eS1x1tMnyJM` foi READY e é preservado para rollback; o Site-Loja `dpl_4j1o8nSbh1z3WcC1bPKeY7jcUm9f` também estava READY, mas seu metadado não expôs o SHA de origem.
- Upload híbrido: navegador codifica WebP quando válido e dentro de 2 MiB; caso contrário, envia JPG/JPEG/PNG original para conversão no backend. Backend aceita entrada de até 10 MiB (multipart até 11 MiB), aceita JPG/JPEG/PNG/WebP e armazena somente WebP final de até 2 MiB. Nginx produtivo aplica `client_max_body_size 11m` apenas à rota de imagem.
- Gates da V82: backup restaurável e restore isolado validados; 74 migrations Flyway bem-sucedidas, 11 FKs tenant validadas, readiness/liveness 200, imagem ARM64 qualificada e probes/logs saudáveis. Rollback preservado para `novexa-api:hybrid-upload-f94584df`, mantendo V82; sem downgrade/restauração automática do banco. O deployment Vercel anterior e a configuração Nginx permanecem referências de rollback. Detalhes em [CURRENT_STATE.md](docs/architecture/CURRENT_STATE.md) e [histórico de publicação](docs/deploy/producao.md).
- Catálogo público: o resultado vazio anterior era correto naquele momento, antes de haver produto publicado. A leitura final retornou HTTP 200, ETag e um produto publicado elegível; a URL assinada da imagem retornou HTTP 200/WebP. O item aparece sem estoque e não pode ser pedido. Não altere produtos nem regras comerciais para gerar evidência.
- Base oficial compartilhada: use `main`/`origin/main` após a sincronização V82 e a referência `release/0.2.0-v82`; a `release/0.2.0-v81`, a branch original do Codex e as worktrees paralelas permanecem preservadas. Não use a worktree `preserve/main-local-20261130`.
- Em trabalho individual, use o worktree autorizado. Uma segunda frente paralela usa branch/worktree, portas, banco e builds próprios, criados apenas quando necessários e a partir de base autorizada. Consulte o [fluxo de colaboração](docs/architecture/agent-workflow.md) e o [padrão local](docs/development/AMBIENTES_PARALELOS.md).
- Entregue implementação em commits e PRs quando autorizados. O revisor valida regras, contratos, testes e impactos; o integrador incorpora na base autorizada. Testada, integrada e publicada são estados distintos. Toda release informa funcionalidades incluídas/excluídas e artefatos identificados.

## Conclusão

Use o [template de tarefa](docs/development/TASK_TEMPLATE.md). Para sessão incompleta, deixe um [handoff curto](docs/development/HANDOFF_TEMPLATE.md). Valide o que mudou, registre a branch/commit e pare ao concluir o escopo. Regras específicas de ownership, coordenação de arquivos compartilhados, testes e publicação estão no [workflow](docs/architecture/agent-workflow.md) e nos [princípios completos](docs/architecture/PROJECT_RULES.md).