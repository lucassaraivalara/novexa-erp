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
- [x] Revisar independentemente os commits do Codex e integrar localmente sobre a base oficial, preservando a branch/worktree de origem.
- [x] Reproduzir a matriz PostgreSQL, comparar a falha global com a base oficial e empacotar a candidata final.

## Resultado

Revisão concluída na branch local `integration/postgres-audit-v82`, baseada em `06582d0d7b6a87d39d7722e1b96a2df66532996b`; a branch/worktree original do Codex foi preservada. PostgreSQL 17.6 descartável: 511 aprovações em 514 casos, três skips identificados; os dois fluxos concorrentes herdados foram exercitados separadamente na suíte PostgreSQL de vendas. Baseline global: 3.225 testes, 1 falha, 136 erros de fixtures H2 e 1.233 skips. Candidata: 3.235 testes, a mesma falha preexistente em `LojaVirtualRedeTest:52`, zero erros e 1.243 skips. O empacotamento final passou; SHA-256 do JAR local `dcfbca19c528d7a86de8ac4a045897bd4ce095cead5b4ed266eacca554e1dd85`.

Não foram encontradas regressões funcionais na auditoria. A reserva V82 foi reconfirmada, mas a publicação permanece **NO-GO** até preflight autorizado de dados e qualificação de duração/locks em ambiente representativo. V82 não foi executada em produção; push, merge na main e deploy não ocorreram. Relatório e evidências: `docs/audits/postgres-audit-2026-12-01.md`.
