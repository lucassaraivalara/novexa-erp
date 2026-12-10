# Publicação concluída — 10/12/2026

**GO publicado**, após autorização final do PO nesta sessão. Commit funcional/tag `640b97b0` / `0.4.1`, integração main `1d4666ea`, backend healthy e frontend READY. [Manifesto final](../../../docs/deploy/RELEASE_MANIFEST_0.4.1.json) e [evidências](evidence/publication.json). Backup fresco restaurado em clone privado na própria VM; candidata e imagem 0.4.0 responderam readiness 200 sobre V85. A revisão automática rejeitou restore na estação por risco de exposição dos dados; a alternativa restrita no próprio host foi aprovada e executada. Nenhum dado restaurado foi usado em testes comerciais ou versionado.

Smoke não destrutivo aprovado: probes, proteção, CORS, SPA, versão/API e mensagens do bundle. Zero erros na amostra do backend e checksums Flyway inalterados. Sem movimentos reais, downgrade ou restore automático. Registro de base integrada nas fontes de governança para demais frentes; não há outros agentes ativos nesta árvore de sessão para envio direto.

As seções abaixo preservam a qualificação anterior à publicação; pendências de homologação/publicação ali descritas foram atendidas acima.

﻿# BUG-EST-001 — Qualificação da candidata 0.4.1

Estado em 10/12/2026: **GO técnico para homologação do PO; não publicado**. Publicação depende da aprovação final solicitada no pedido. Commit funcional candidato: `640b97b0`. Branch `fix/bug-est-001-ajuste-saldo` atualizada por fast-forward até main remota `f2c4c72`, preservando documentação e funcionalidades 0.4.0. Sem UX-LOJA-001/PROD-IMG-001, sem migration, Flyway V85.

## Alteração

Backend: removida exclusivamente DecimalMin de saldoEsperado. Quantidade, precisão e demais validações preservadas, sem tocar serviço, lock, tenant, permissões, ID da última movimentação, transações ou handler global. Frontend: erro de vazio/negativo/formato junto ao novo saldo, motivo opcional com limite explícito; conflito sem instrução repetida, campos preservados e reconfirmação; sucesso contextual. Resumo duplicado reduzido e aviso de conflito antes do campo, após captura comprovar que ficava abaixo da dobra em mobile. Componentes globais preservados.

## Evidências

- HTTP/H2: 38 testes, zero falhas/erros/skips, incluindo 11 novas execuções de regressão (matriz, fração, precisão, saldo divergente e tenant).
- Concorrência/H2: 13/15 aprovados; 2 falhas de barreira em cadastroAntigoNaoSobrescreveEntradaCommitada. Reprodução com DTO original da 0.4.0: mesmas 2 falhas entre 4 casos. Não foram alterados testes existentes ou serviços para ocultar o problema. Limitação preexistente documentada, fora deste patch. Testes HTTP de conflito e A→B→A passaram.
- PostgreSQL 18.6 exclusivo, criado vazio por Flyway até V85, Hibernate validate: 12/12 HTTP reais aprovados. -3→0/1, 0→0, 5→0/8, negativo final, fração, precisão inválida, chamada sem referência, conflito por saldo/ID e outro tenant. Rejeições não alteraram saldo/histórico; sucesso gera um movimento. Resultados completos: [http-postgres.json](evidence/http-postgres.json).
- Frontend: 19 aprovados, zero falhas, 3 integrações opcionais ignoradas. Após ajuste visual final: 5 testes do diálogo aprovados, zero falhas, 1 captura opcional ignorada. Capturas reais independentes foram feitas nos quatro cenários. [Resultados](evidence/frontend-adjustment-final.txt).
- Navegador com frontend real → API real → PostgreSQL sintético: login, produto negativo, edição/aba/ajuste -3→0 com sucesso; operação concorrente 0→2, confirmação antiga retorna 409, mantém 1 e motivo; reconfirmação explícita gera somente ajuste 2→1, motivo persistido. Aviso e valores corretos vistos no navegador. Sem mock HTTP neste fluxo.
- Capturas inspecionadas em 1440×960 e 390×844, claro/escuro: sem corte de mensagem ou sobreposição no diálogo corrigido; quebra de texto e botão mobile legíveis. [Desktop claro](evidence/desktop-claro.png), [desktop escuro](evidence/desktop-escuro.png), [mobile claro](evidence/mobile-claro.png), [mobile escuro](evidence/mobile-escuro.png).
- Builds Maven package 0.4.1 e TypeScript/Vite aprovados; lint dos dois componentes aprovado; OpenSpec strict e git diff --check aprovados. Sem suíte geral.

## Homologação disponível

Frontend: http://127.0.0.1:5191/produtos — API: http://127.0.0.1:18091 — PostgreSQL sintético: 127.0.0.1:55491/novexa_bug_est_001. Credenciais exclusivamente sintéticas: CPF **02360684663**, senha **BugEst001!Local**. Produto reservado intacto: **BUG-EST-001 Reserva homologacao**, código **BUG-RESERVA**, ID 3, saldo **-3 KG**. Editar → Preços e estoque → Ajustar saldo → 0 ou 1. Demais dados são descartáveis. Processos e banco próprios mantidos para homologação; PIDs/logs em `.tmp` nesta worktree.

## Publicação pendente

[Manifesto candidato](../../../docs/deploy/RELEASE_MANIFEST_0.4.1.json) identifica versões e hashes do jar/dist locais. Artefato ARM64 produtivo e deployment frontend aguardam autorização. Não houve push, merge na main, tag, release ou deploy. O fast-forward ocorreu exclusivamente na branch do hotfix. Produção conhecida permanece 0.4.0.

Após aprovação: reconfirmar main/versão e ausência de publicação concorrente; gerar imagem ARM64 e frontend associados ao commit; comprovar backup restaurável e rollback de artefatos; publicar componentes afetados, verificar probes/rotas sem movimentação produtiva; integrar/tag/release/documentar e informar base aos responsáveis das frentes. Rollback por artefatos, sem downgrade V85 ou remoção de histórico. Os dois testes preexistentes com falha devem constar do aceite, sem declarar suíte totalmente verde.
