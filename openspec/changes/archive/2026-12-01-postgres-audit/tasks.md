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
- [x] Concluir o preflight e publicar V82 com a imagem ARM64 aprovada, preservando a migration aditiva e o rollback da aplicação.
- [x] Confirmar catálogo público, leitura da imagem assinada e renderização no Site-Loja sem alterar produtos ou imagens reais.
- [x] Sincronizar a especificação principal, atualizar os registros de produção e arquivar esta mudança OpenSpec.
- [x] Consolidar a base V82 na main e na referência de release, preservando main remota concorrente, release V81 e worktrees paralelas.

## Resultado

Revisão concluída sobre a base oficial, preservando a branch/worktree original do Codex. PostgreSQL 17.6 descartável: 511 aprovações em 514 casos, três skips identificados; os dois fluxos concorrentes herdados foram exercitados separadamente na suíte PostgreSQL de vendas. Baseline global: 3.225 testes, uma falha, 136 erros de fixtures H2 e 1.233 skips. Candidata: 3.235 testes, a mesma falha preexistente em `LojaVirtualRedeTest:52`, zero erros e 1.243 skips. O empacotamento aprovado tem SHA-256 `dcfbca19c528d7a86de8ac4a045897bd4ce095cead5b4ed266eacca554e1dd85`.

O preflight aprovado foi seguido pela publicação da imagem ARM64 `novexa-api:postgres-audit-v82-4e21908`; PostgreSQL 17.6 registra Flyway V82. O rollback da aplicação mantém o schema V82 e usa `novexa-api:hybrid-upload-f94584df`, sem downgrade ou restore automático. A leitura final do catálogo público retornou um item e sua imagem assinada com HTTP 200; o Site-Loja exibiu ambos. O item está sem estoque, com compra desabilitada. A sincronização da especificação principal e o arquivamento desta mudança preservam os requisitos concluídos; o backend funcional publicado está na main e na referência `release/0.2.0-v82`, mantendo a referência V81 e as worktrees originais. A falha global conhecida em `LojaVirtualRedeTest:52` segue preexistente e não foi mascarada nem alterada. O teste OCI real de CRUD requer bucket isolado indisponível nesta rodada; não foi executada escrita em imagens reais. Relatório e limites: `docs/audits/postgres-audit-2026-12-01.md`.
