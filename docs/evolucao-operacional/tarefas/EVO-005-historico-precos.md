# EVO-005: Histórico de preços no cadastro de Produto

**Estado:** implementação funcional em homologação; regra de custos derivados de Kit/Combo pendente do Product Owner.
**Product Owner:** Lucas Saraiva.
**Objetivo:** consultar, no cadastro completo, alterações efetivamente persistidas de custo e venda, sem criar módulo ou tela geral.

## Regras aprovadas

- Registrar alterações efetivas de preço na mesma transação e identificar empresa, usuário e origem.
- Não gerar eventos por salvamento sem alteração, não retroagir histórico e não permitir edição ou exclusão pela aplicação.
- Manter permissões, precisão monetária e regras de preço atuais; não introduzir permissões da EVO-004.
- O painel permanece no contexto da aba Preços e estoque e não salva os outros campos do formulário.

## Base e decisões técnicas

- Última base publicada: release/tag `0.3.4`, commit `ab6107d421890fa10ccabb330de75c1174bea61d` (EVO-001 homologada; backend/Flyway V83 preservados).
- Branch/worktree: `feat/evo-005-historico-precos` / `.worktrees/feat-evo-005-historico-precos`.
- EVO-002 e EVO-003 estão em branches/worktrees ainda não publicadas; permanecem intactas e serão preservadas na integração conforme a sequência de publicação.
- Fonte de auditoria existente: `produto_auditoria`, com tenant, produto, usuário, campo, valores e data/hora. Não há trilha completa anterior de preços nem origem estruturada; eventos legados não serão convertidos em histórico.
- Escritas de custo identificadas: edição de Produto e confirmação de Entrada de Mercadoria. Venda é alterada pela edição de Produto. O custo de Kit/Combo é calculado pelos componentes; a regra de eventos para esse custo derivado aguarda decisão do Product Owner.
- Migration proposta/reservada localmente: `V84`, após o backend publicado V83. Não há `V84` no baseline nem arquivo dessa versão nas worktrees conferidas. Reserva limitada a esta branch; o integrador deve reconciliar a sequência antes de integrar.

## Interface

Seguir o tema, a tipografia e os controles já homologados na EVO-001. A ação fica junto aos campos de preço; o painel contextual mostra dados persistidos, filtros e eventos decrescentes, com estado vazio e paginação. Sem gráficos.

## Implementação

- Reuso de `produto_auditoria`: `V84` adiciona origem/motivo e índice parcial para consulta paginada; sem conversão de linhas antigas.
- Eventos na mesma transação: edição de produto e confirmação de entrada manual/XML. Valores decimais equivalentes não geram evento. Entradas com múltiplas linhas do mesmo produto registram o custo final persistido uma vez.
- Consulta: `GET /produtos/{id}/historico-precos?tipo=TODOS|CUSTO|VENDA&page=0&size=10`, escopada pela empresa autenticada. Retorna preços atuais separadamente, última alteração e eventos com valores, percentual aplicável, data/hora, usuário, origem e motivo.
- Interface em `ProdutoForm`: a ação e data da última alteração ficam junto aos campos de preço. O drawer consulta sem submeter o cadastro e preserva rascunhos não salvos.

## Homologação local

- Frontend: http://127.0.0.1:5285
- API: http://127.0.0.1:8086
- PostgreSQL 17.6 sintético: `127.0.0.1:5545`, banco `evo005_homolog`, usuário `evo005`, senha `Evo005-Homolog-Only-2026!`; Flyway aplicou `V84` em banco novo. Nenhum banco produtivo foi acessado.
- Login sintético: CPF `02360684663`, senha `Evo005-Homolog-Only-2026!`.
- Produto: `EVO-005-001` / Café especial sintético. O fluxo real alterou custo e venda, consultou o histórico e verificou que um nome ainda não salvo permaneceu no cadastro.
- Capturas do fluxo real: [desktop claro](../evidencias/EVO-005/historico-precos-desktop-light.png), [desktop escuro](../evidencias/EVO-005/historico-precos-desktop-dark.png), [mobile claro](../evidencias/EVO-005/historico-precos-mobile-light.png), [mobile escuro](../evidencias/EVO-005/historico-precos-mobile-dark.png).

## Validação e entrega

- Backend direcionado: 148 testes passaram (custo/venda simultâneos, escalas decimais equivalentes, anterior zero, rollback, concorrência, tenant, consulta autenticada, filtros/paginação, Kit/Combo e origens manual/XML).
- Frontend focado: 39 testes de Entrada Mercadoria/Produto passaram; cobre o carregamento da última alteração no formulário de edição.
- `npm run build` passou. Playwright ponta a ponta real confirmou login, gravação de custo e venda, filtro Custo, preservação de campo não salvo e capturas desktop/mobile em claro/escuro.
- A suíte frontend ampla foi interrompida após apontar a fixture antiga; a resposta sintética foi incluída e os 39 testes focados passaram na repetição.
- `impeccable detect` sem achados. As capturas mobile foram realizadas após a animação de entrada do drawer.
- Commit candidato autorizado pela solicitação; sem push ou deploy.

## Pendência de produto

O custo de Kit/Combo é calculado pelos componentes e a composição altera esse custo derivado. A regra para auditar custo calculado aguarda decisão do Product Owner; o cadastro não grava o campo bruto interno como evento de preço para Kits/Combos. Ainda é preciso decidir se mudanças de componentes geram eventos para o Kit/Combo.

## Estado de integração

Baseada na release publicada `0.3.4`; commit candidato local nesta branch. Sem push, merge ou deploy. EVO-002/EVO-003 continuam em worktrees e branches separados para integração posterior.
