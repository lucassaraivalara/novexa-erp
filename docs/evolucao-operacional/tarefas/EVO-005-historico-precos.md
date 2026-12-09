# EVO-005: Histórico de preços no cadastro de Produto

**Estado:** complemento de Kit/Combo implementado e em homologação local; a regra de custo calculado foi aprovada pelo Product Owner.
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
- Escritas de custo mapeadas: edição de Produto, confirmação de Entrada de Mercadoria manual/XML e alteração da composição. Custo de Kit/Combo = soma do custo médio unitário de cada componente multiplicado pela quantidade e pelo fator de conversão vigente; a aplicação continua usando a fórmula e o arredondamento existentes.
- Flyway da candidata: V84 mantém origem/motivo; V85 acrescenta snapshot dos componentes responsáveis e índice para custo calculado. Ambas são candidatas desta branch sobre a base publicada V83; não alterar migrations já publicadas e reconciliar a sequência no momento da integração.

## Interface

Seguir tema, tipografia e controles homologados na EVO-001. O drawer contextual preserva filtros/paginação e mostra o tipo Custo calculado e os componentes responsáveis nos eventos de Kit/Combo, mantendo a apresentação de produtos simples.

## Implementação

- Reuso de `produto_auditoria`: V84 registra origem/motivo; V85 adiciona snapshot de componentes e índice parcial. Não há conversão de linhas antigas nem backfill de custos calculados.
- Eventos na mesma transação: edição de produto e confirmação de entrada manual/XML. Valores decimais equivalentes não geram evento. Entradas com múltiplas linhas do mesmo produto registram o custo final persistido uma vez.
- Consulta: `GET /produtos/{id}/historico-precos?tipo=TODOS|CUSTO|VENDA&page=0&size=10`, escopada pela empresa autenticada. Retorna preços atuais separadamente, última alteração e eventos com valores, percentual aplicável, data/hora, usuário, origem e motivo.
- Interface em `ProdutoForm`: a ação e data da última alteração ficam junto aos campos de preço. O drawer consulta sem submeter o cadastro e preserva rascunhos não salvos.

## Homologação local

- Frontend: http://127.0.0.1:5285
- API: http://127.0.0.1:8086
- PostgreSQL 17.6 sintético: `127.0.0.1:5545`, banco `evo005_homolog`, usuário `evo005`, senha `Evo005-Homolog-Only-2026!`; Flyway aplicou `V84` no setup inicial e `V85` após o complemento. Nenhum banco produtivo foi acessado. O schema principal sintético está na V85 e a API atualizada responde em loopback; os testes de integração criam schemas descartáveis e também aplicam/validam V85.
- Login sintético: CPF `02360684663`, senha `Evo005-Homolog-Only-2026!`.
- Produto: `EVO-005-001` / Café especial sintético. O fluxo real alterou custo e venda, consultou o histórico e verificou que um nome ainda não salvo permaneceu no cadastro.
- Capturas do fluxo real: [desktop claro](../evidencias/EVO-005/historico-precos-desktop-light.png), [desktop escuro](../evidencias/EVO-005/historico-precos-desktop-dark.png), [mobile claro](../evidencias/EVO-005/historico-precos-mobile-light.png), [mobile escuro](../evidencias/EVO-005/historico-precos-mobile-dark.png).
- Capturas Playwright do drawer de Kit/Combo com fixture sintética: [desktop claro](../evidencias/EVO-005-kit-combo/kit-historico-desktop-light.png), [desktop escuro](../evidencias/EVO-005-kit-combo/kit-historico-desktop-dark.png), [mobile claro](../evidencias/EVO-005-kit-combo/kit-historico-mobile-light.png), [mobile escuro](../evidencias/EVO-005-kit-combo/kit-historico-mobile-dark.png).

## Validação e entrega

- Backend direcionado: 148 testes passaram (custo/venda simultâneos, escalas decimais equivalentes, anterior zero, rollback, concorrência, tenant, consulta autenticada, filtros/paginação, Kit/Combo e origens manual/XML).
- Frontend focado: 39 testes de Entrada Mercadoria/Produto passaram; cobre o carregamento da última alteração no formulário de edição.
- `npm run build` passou. Playwright ponta a ponta real confirmou login, gravação de custo e venda, filtro Custo, preservação de campo não salvo e capturas desktop/mobile em claro/escuro.
- A suíte frontend ampla foi interrompida após apontar a fixture antiga; a resposta sintética foi incluída e os 39 testes focados passaram na repetição. No complemento, `npm run build` e 11 testes focados de Produto passaram (2 skips previstos para API real/evidência opcional).
- `impeccable detect` sem achados. As capturas mobile foram realizadas após a animação de entrada do drawer.
- Commit candidato autorizado pela solicitação; sem push ou deploy.

## Validação do complemento Kit/Combo

- Backend H2: cinco cenários direcionados aprovados; o teste de composição foi repetido após incluir remoção explícita de componente.
- PostgreSQL sintético: oito testes direcionados passaram (cadastro, manual, XML, rollback, concorrência e schema V85); o cenário de composição foi repetido em PostgreSQL após a cobertura de remoção. Flyway V85 também está aplicada no schema principal sintético.
- Frontend: `npm run build` aprovado; 11 testes focados de Produto passaram, com dois skips previstos. Playwright verificou drawer, tipo Custo calculado, variação, componente responsável e as quatro combinações desktop/mobile e claro/escuro usando fixture visual sintética.
- Limite da homologação: a criação de um kit via requisição manual local retornou HTTP 400 genérico, sem criar o Kit/Combo; por isso, as capturas do complemento usam fixture. A preparação alterou somente o custo do produto simples sintético `EVO-005-001` de R$ 13,50 para R$ 14,25 e gerou o respectivo evento de teste no banco `evo005_homolog`; nenhum dado produtivo foi acessado.

## Decisão do Product Owner aprovada

O custo de Kit/Combo corresponde à soma dos custos médios unitários dos componentes multiplicados pelas quantidades da composição, respeitando os fatores de conversão já existentes. Custo calculado anterior e final são auditados uma vez por Kit/Combo afetado e operação, com variação percentual aplicável, usuário, origem e componentes responsáveis. Alterações sem diferença efetiva não geram evento; o histórico começa na implantação, sem registros retroativos.

A decisão está registrada em `openspec/changes/evo005-kit-combo-cost-history/`.
## Estado de integração

Baseada na release publicada `0.3.4`; commit candidato local nesta branch. Sem push, merge ou deploy. EVO-002/EVO-003 continuam em worktrees e branches separados para integração posterior.
