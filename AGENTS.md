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
- Flyway controla o schema. A release-base 0.2.0 foi estendida em produção até V81; novas migrations devem ser posteriores a V81 e coordenadas pelo integrador. V64–V70 continuam fora da sequência produtiva. Não altere migrations aplicadas nem use `repair`, `clean` ou `outOfOrder` automaticamente.
- Produção (30/11/2026): backend integrado `de9d6e87ecb0ccfeb0facacd7fd293d3bb5a437f`, imagem ARM64 `novexa-api:hybrid-upload-f94584df` (Image ID qualificado `sha256:0103e90d6b54f5b9c6ef350e31aa1d3fe81612f4b85455d27cc75c94a3cc941b`); frontend no HEAD documental `dbaf015092252a9d5606a962bba129fc79a0e645`, deployment Vercel `dpl_DwfYXw6Huzryy6beM9dKEw7pjA1u` READY em `https://novexa-erp.vercel.app`.
- Upload híbrido: navegador codifica WebP quando válido e dentro de 2 MiB; caso contrário, envia JPG/JPEG/PNG original para conversão no backend. Backend aceita entrada de até 10 MiB (multipart até 11 MiB), aceita JPG/JPEG/PNG/WebP e armazena somente WebP final de até 2 MiB. Nginx produtivo aplica `client_max_body_size 11m` apenas à rota de imagem.
- Gates da publicação: Flyway V81, 73 migrations validadas e nenhuma executada; readiness/liveness 200; qualificação ARM64, 52 testes backend de integração, 16 testes frontend e build de produção aprovados. O usuário confirmou o sucesso em teste prático após a publicação. Rollback preservado: imagem `novexa-api:v81-c6a4409`, deployment Vercel anterior `dpl_6ZCNGe7gmcN57xcTnAGSMDozQkid` e configuração Nginx arquivada; sem downgrade do banco. Detalhes em [CURRENT_STATE.md](docs/architecture/CURRENT_STATE.md) e [histórico de publicação](docs/deploy/producao.md).
- Pendência: investigar por que o catálogo público retornou zero produtos elegíveis. A resposta usou a estrutura correta `{"produtos":[...]}`; não alterar produtos nem regras de publicação para investigar.
- A importação da base de produção para o repositório principal/GitHub continua pendente de consolidação aprovada. Não use `main` automaticamente como base de produção.
- Em trabalho individual, use o worktree autorizado. Uma segunda frente paralela usa branch/worktree, portas, banco e builds próprios, criados apenas quando necessários e a partir de base autorizada. Consulte o [fluxo de colaboração](docs/architecture/agent-workflow.md) e o [padrão local](docs/development/AMBIENTES_PARALELOS.md).
- Entregue implementação em commits e PRs quando autorizados. O revisor valida regras, contratos, testes e impactos; o integrador incorpora na base autorizada. Testada, integrada e publicada são estados distintos. Toda release informa funcionalidades incluídas/excluídas e artefatos identificados.

## Conclusão

Use o [template de tarefa](docs/development/TASK_TEMPLATE.md). Para sessão incompleta, deixe um [handoff curto](docs/development/HANDOFF_TEMPLATE.md). Valide o que mudou, registre a branch/commit e pare ao concluir o escopo. Regras específicas de ownership, coordenação de arquivos compartilhados, testes e publicação estão no [workflow](docs/architecture/agent-workflow.md) e nos [princípios completos](docs/architecture/PROJECT_RULES.md).