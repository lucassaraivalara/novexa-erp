# Tasks

- [x] Conferir base oficial atualizada, worktree, staging e alterações prévias.
- [x] Ler arquitetura, estado, roadmap, workflow, skill e referências pertinentes.
- [x] Preparar PostgreSQL 17.6 descartável e registrar reserva local V82.
- [x] Registrar baseline da suíte e reproduzir N+1 e vínculos cruzados em V81.
- [x] Corrigir consultas reproduzidas preservando contratos e locks.
- [x] Criar V82 com integridade tenant e índice sustentado por EXPLAIN.
- [x] Validar novo banco, upgrade V81, legado inválido, isolamento e regressões críticas.
- [x] Comparar consultas/planos antes e depois, registrando limites das medições locais.
- [x] Entregar relatório, estado atual, pendências de alto risco e instruções ao Copilot.
- [x] Revisar diff, criar commits rastreáveis e confirmar preservação do trabalho prévio.

## Resultado

PostgreSQL 17.6: 511 aprovações em 514 casos, três skips preexistentes explícitos. Global com defaults: 3.235 casos, uma falha preexistente em LojaVirtualRedeTest, zero erros e 1.243 skips. Empacotamento aprovado. Integração condicionada ao tratamento/aceite da falha global e à reconferência V82 pelo Copilot. Produção, push, merge e deploy fora da execução. Relatório: `docs/audits/postgres-audit-2026-12-01.md`.
