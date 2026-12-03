# Etapa 05.3 — Homologação conjunta

Data: 03/12/2026
Responsável: Codex 02 — Coordenação técnica
Worktree/branch: integration / integration/ux-evolution
Ambiente: Frontend 5173, Backend 8080, banco sintético novexa_ux_evolution_v82

## 1. Resumo executivo

A composição autorizada foi homologada no HEAD de código 9a97b23d15ef3656d8dd8e110a4d26d2406a7c32, sem novo merge. Os fluxos operacionais sintéticos prioritários exercitados passaram, incluindo autenticação ADMIN/OPERADOR, navegação, produto/imagem/estoque, vendas em dinheiro e cartão e conciliação financeira após cancelamento. A correção monetária TEC-013 permaneceu preservada.

A suíte integral frontend teve 16 falhas em 829 testes. O recorte diagnóstico repetiu 15 falhas em 276 testes. A análise aponta incompatibilidades de fixtures, seletores e tokens visuais antigos, mas algumas assertions encerram os respectivos testes antes de verificar a condição funcional. Uma falha adicional do run integral não se repetiu no recorte e sua causa não foi confirmada. Backend direcionado: 406 aprovados, 0 falhas/erros e 2 ignorados.

**Recomendação: NO-GO para estabelecer a nova baseline.** A execução operacional não demonstrou regressão nos fluxos exercitados, mas o gate frontend continua vermelho e há cenários cujas assertions não foram alcançadas. Não se alterou aplicação ou testes nesta homologação. A baseline e a sincronização das worktrees aguardam nova aprovação do proprietário.

## 2. Estado Git, entregas e escopo

- HEAD inicial e HEAD de código após os testes: 9a97b23d15ef3656d8dd8e110a4d26d2406a7c32, branch local integration/ux-evolution.
- Codex 01: commit aprovado 6a8e5f61730620e3cf001667f4d4ef3ad354af02, já incorporado pelo merge a7f9b465bb9297c5293ad4a11a74bd305af95647. Inclui saneamento do runner/testes e TEC-013.
- Argon: commit aprovado 5bdf97dd7f148c64dbc616f47353e44ad0ecb4ab, já incorporado pelo merge 40abf106a7aaef51d59dc49ca409286e79fd63fd. Inclui 05.1–05.1.3, aprovadas visualmente.
- A branch feat/ux-operator-auth, commit c39f6b13, permaneceu excluída.
- Nenhum merge, rebase, cherry-pick, alteração da aplicação/testes, migration, push, deploy ou sincronização de branches foi feito nesta etapa.
- O runner oficial foi reiniciado apenas para integration após erro de cache Vite 504 Outdated Optimize Dep em módulos MUI; a nova inicialização recuperou as rotas. Os processos de outras worktrees não foram encerrados.

### Worktrees observadas

| Worktree | Branch / HEAD observado | Estado |
|---|---|---|
| integration | integration/ux-evolution / 9a97b23d | Aplicação sem diff; este relatório, atualização documental e screenshots são os artefatos desta etapa. Diretórios não rastreados de testes/auditorias foram preservados. |
| codex | feat/ux-operator-auth / c39f6b13 | Branch excluída, não modificada; assets não rastreados preservados. O commit feat/ux-development 6a8e5f61 está integrado e permanece referenciado localmente sem worktree própria nesta lista. |
| argon | audit/ux-review / 5bdf97dd | Sem alterações, preservada. |
| copilot | chore/ux-quality / b0c2d01a | Suspensa, sem alterações, preservada. |

## 3. Ambientes e isolamento

O runner oficial scripts/ux-evolution-env.ps1 reportou integration-backend=True e integration-frontend=True. No encerramento da validação, Frontend 127.0.0.1:5173 respondeu HTTP 200 e Backend /actuator/health/readiness respondeu UP. O banco operacional era novexa_ux_evolution_v82; armazenamento de imagens local isolado conforme o runner.

Nenhuma migration foi executada. A validação backend direcionada usou H2 em memória, não banco de agente nem produção. Nenhuma chamada a gateway de pagamento ou recurso de produção foi observada; a navegação automatizada foi restrita a loopback. A origem externa fonts.googleapis.com foi bloqueada pelo navegador de teste. A consulta NPM ao registry foi uma tentativa controlada, sem dados de advisories utilizáveis.

## 4. Suíte automatizada

### Frontend integral

Executado pelo runner regularizado de frontend, via npm test. O pretest executou build/TypeScript e build Vite.

| Métrica | Resultado |
|---|---:|
| Total | 829 |
| Aprovados | 809 |
| Reprovados | 16 |
| Ignorados | 4 |
| Cancelados | 0 |
| Tempo informado pelo runner Node | 915.047 ms (15m15s) |
| Build + TypeScript | PASS |

### Recorte diagnóstico

Foram repetidos os arquivos que continham falhas para caracterização, com cache de Vite isolado.

| Métrica | Resultado |
|---|---:|
| Total | 276 |
| Aprovados | 261 |
| Reprovados | 15 |
| Ignorados | 0 |
| Tempo informado pelo runner Node | 375.917 ms (6m15.9s) |

Uma falha do primeiro run integral além das 15 reproduzidas não apareceu neste recorte. O detalhe individual dessa falha não foi preservado no log diagnóstico e precisa ser identificado em futura execução com TAP arquivado. Não se afirma que foi resolvida.

### Backend direcionado

Executadas as classes de vendas, caixa operacional, contas a pagar/receber, contas financeiras, isolamento de produto, movimentação de estoque e autenticação JWT.

- 408 testes; 406 aprovados, 0 falhas, 0 erros e 2 ignorados.
- Duração Maven: 1m43s; BUILD SUCCESS.
- Banco de teste H2 em memória; sem migration em banco persistente.
- A suíte backend integral não foi executada.

### Falhas repetidas e classificação

| Arquivo / teste | Falha observada | Classificação e alcance |
|---|---|---|
| analise-vendas.test.mjs — período inválido; perfil operacional; destaques em 22,5 dias | Contagens esperavam 0/3 chamadas e receberam 1/4. | Fixture conta toda chamada interceptada; o shell autenticado consulta sessões abertas de caixa pelo AppHeader. Os dados/destaques esperados passaram antes da assertion final no teste de 22,5 dias. |
| categorias-produtos.test.mjs — acesso pela central | Locator genérico de navegação resolveu dois links “Configurações”. | Seletor antigo após a existência de landmarks distintos para menu principal e breadcrumbs. |
| central-vendas-cliente.test.mjs — layout gerencial | Assertion esperava que toda chamada fosse /vendas; falhou por uma chamada adicional do AppHeader para caixa. | Fixture precisa filtrar pelo endpoint funcional; as assertions posteriores de overflow/layout não foram alcançadas. |
| central-vendas-cliente.test.mjs — seleção e limpeza; ClienteAutocomplete | Timeout procurando botão Clear. | O tema usa localização pt-BR do MUI; o nome acessível é localizado, enquanto o teste exige nome inglês. O fluxo de limpeza não foi concluído por este teste e permanece a confirmar. |
| contas-receber.test.mjs — desktop/mobile | Timeout procurando botão “Financeiro (ícone)” antes das assertions da página. | Seletor de nome antigo da Sidebar; layout/overflow desse cenário não foi verificado por esse teste. |
| correcoes-criticas.test.mjs — AppHeader | Assertion regex espera a forma JSX mostrarLogomarca ? ( e não encontra. | Teste estático acoplado à estrutura do componente, refatorada no shell integrado. A marca foi observada nas telas/evidências, mas o teste comportamental estático precisa ser alinhado sem relaxar a expectativa de fallback. |
| empresa-listagem.test.mjs — query inicial | O teste leu requests[0] e encontrou parâmetros vazios em vez da consulta de empresas. | A primeira chamada observada é a consulta de caixa do AppHeader; o fixture deve selecionar a chamada pelo endpoint. Assertions seguintes não foram alcançadas. |
| empresa-listagem.test.mjs — tema | Esperava rgb(247, 249, 251); recebeu rgb(245, 247, 249). | Expectativa de token anterior à evolução visual aprovada; sem falha funcional demonstrada. |
| marcas.test.mjs — central/acesso direto | Locator genérico de navegação resolveu dois links “Configurações”. | Mesmo problema de escopo de landmark observado no teste de categorias. |
| minha-loja-virtual.test.mjs — erro recuperável | Não exibiu o alerta 503 esperado. | Handler incrementa contador para qualquer requisição; a consulta de caixa do AppHeader consome a primeira resposta 503 antes da chamada de lojas. O retry esperado não foi exercitado. |
| pdv-buscas.test.mjs — cliente opcional | Timeout procurando botão Clear. | Expectativa de acessibilidade em inglês, incompatível com o locale pt-BR. A busca de produto e finalização de vendas passaram, mas a busca/limpeza do cliente opcional ainda requer confirmação. |
| rotas-lazy.test.mjs — navegação e cache | Timeout procurando link “Vender” após abrir Estoque. | Seletor pressupõe link visível no estado atual da Sidebar; o teste não aciona a expansão/hover necessária. O fluxo de navegação lazy/cache não foi concluído por este caso. |

Estas causas explicam as 15 falhas repetidas por incompatibilidade de testes/fixtures/seletores ou tokens; não provam que todo comportamento associado está correto. Nenhum teste foi alterado ou removido, e nenhuma falha foi mascarada. A falha adicional não reproduzida mantém o gate integral aberto.

Lint não foi reexecutado nesta etapa. Não houve atualização de dependências nem npm audit fix.

## 5. Homologação operacional

Dados e contas eram sintéticos. ADMIN e OPERADOR foram autenticados; nenhum segredo é registrado neste relatório.

| Fluxo | Resultado | Limites/evidência |
|---|---|---|
| Login/logout | PASS | Login de ADMIN e OPERADOR; logout do OPERADOR retornou a /login. |
| Sidebar desktop | PASS | Fixar/recolher, hover temporário e abertura simultânea de Cadastros/Financeiro observados. |
| Preferências e teclado | PASS | Persistência após reload, Escape, clique externo/foco e navegação por teclado cobertos pelos testes direcionados da Sidebar. |
| Submenus flutuantes | PASS | Menu observado; conteúdo não deslocou o canvas. Testes direcionados cobrem overlay. |
| Navegação mobile e temas | PASS | Drawer/barra inferior e temas cobertos por testes; telas representativas em 390×844 registradas. |
| Dashboard | PASS | Indicadores e situação/titularidade do caixa exibidos. ADMIN viu caixa aberto por outro operador; OPERADOR viu sua sessão. |
| Dashboard loading/erro | PARCIAL | Estados normais observados; erro deliberado de serviço não foi injetado neste fluxo. |
| Produtos | PASS | Pesquisa e cadastro de produto sintético HML 05.3 20261203-012716, ID 8. |
| Imagem local | PASS | PNG sintético enviado; endpoint local da imagem respondeu HTTP 200. |
| Estoque | PASS / PARCIAL | Consulta e movimentação de entrada para 10 UN; após as duas vendas mostrou 8 UN e após cancelar a venda em dinheiro mostrou 9 UN. A quantidade final depois do cancelamento da venda de cartão não foi consultada novamente. |
| PDV / caixa | PASS / PARCIAL | Sessão sintética preexistente #1 foi usada. Abrir outro caixa estava desabilitado porque já havia sessão aberta. Caminho de venda usado; inventário completo dos atalhos existentes não foi refeito. |
| Venda em dinheiro | PASS | Venda sintética #6 de R$ 12,34; caixa passou de R$ 48,50 para R$ 60,84; estoque baixado. Cancelamento autorizado retornou caixa a R$ 48,50 e repôs uma unidade. |
| Venda no cartão | PASS | Venda sintética #5 de R$ 12,34; recebível registrou bruto R$ 12,34, taxa R$ 0,19, líquido R$ 12,15. Sem gateway externo. |
| Financeiro / TEC-013 | PASS | Valores brasileiros e centavos conferidos. Parser e regressões monetárias aprovados no frontend; conta financeira reconciliada após baixa e estorno/cancelamento. |
| Recebível e cancelamento | PASS | ADMIN liquidou o recebível por R$ 12,15; cancelamento posterior da venda preservou registro histórico da liquidação e reverteu o total financeiro. Vendas #5/#6 ficaram canceladas. |
| Contas a Pagar | PARCIAL | Tela carregou para ADMIN; não foi efetuada baixa/estorno operacional de fornecedor nesta etapa. |
| Permissões observadas | PASS PARCIAL | OPERADOR não recebeu ação “Liquidar” na tela de recebíveis; ADMIN recebeu. Não equivale à investigação completa de permissões UX-ARG-005. |
| Isolamento multiempresa | PASS direcionado | ProdutoIsolamentoTest e testes JWT/contratos do backend passaram em H2; não se realizou auditoria ampla de autorização. |
| Recursos externos/produção | PASS | Nenhum recurso de produção acessado, nenhum gateway chamado e nenhuma chamada externa de pagamento realizada. |

A sessão de caixa preexistente #1 permanece aberta para inspeção; saldo conferido ao fim dos fluxos: R$ 48,50. O recebível relacionado à venda #5 foi cancelado após liquidação, mantendo o histórico. Registros sintéticos e histórico de cancelamentos permanecem no banco local.

## 6. Validação visual e evidências

As telas observadas preservaram o símbolo original da Novexa, identidade azul-marinho/verde-petróleo e estrutura aprovada. Foram capturadas somente telas representativas:

- [Dashboard ADMIN claro — 1366×768](./etapa-05.3-evidencias/dashboard-admin-light-1366x768.png)
- [Dashboard ADMIN escuro — 1366×768](./etapa-05.3-evidencias/dashboard-admin-dark-1366x768.png)
- [Dashboard ADMIN claro — 390×844](./etapa-05.3-evidencias/dashboard-admin-light-390x844.png)
- [Dashboard ADMIN escuro — 390×844](./etapa-05.3-evidencias/dashboard-admin-dark-390x844.png)
- [Sidebar com grupos abertos](./etapa-05.3-evidencias/sidebar-grupos-abertos-admin-1366x768.png)
- [Sidebar com submenu por hover](./etapa-05.3-evidencias/sidebar-hover-submenu-admin-1366x768.png)
- [Caixa após vendas](./etapa-05.3-evidencias/caixa-operador-pos-vendas-1366x768.png)
- [Caixa após estorno/cancelamento](./etapa-05.3-evidencias/caixa-operador-apos-estorno-1366x768.png)

Agent-browser foi bloqueado pela política local do Windows; a navegação foi executada com Playwright disponível localmente, sem acessar hosts fora do loopback.

## 7. Vulnerabilidades e pendências

- TEC-009: uma consulta controlada ao registry NPM não retornou metadados de advisories utilizáveis; estado inconclusivo. Dependências e lockfiles não foram alterados.
- TEST-UX-FULL: corrigir fixtures/selectors somente após confirmar o comportamento aprovado; arquivar o output TAP em nova execução e explicar a falha adicional não reproduzida.
- Verificar os fluxos interrompidos de seleção/limpeza de cliente, Central de Vendas e retry de Minha Loja Virtual.
- TEC-001: risco de JWT em localStorage permanece sem decisão.
- UX-ARG-005: auditoria das permissões do OPERADOR permanece pendente; nenhuma política foi implementada.
- PROD-FRONTEND: versão efetivamente implantada não confirmada. Nenhum acesso a produção foi feito.
- BRANCH-BACKUP: estratégia futura de backup/restauração das branches permanece pendente.
- Não rodar novamente uma suíte extensa até as assertions/fixtures serem reconciliadas, exceto uma execução direcionada e justificada para diagnóstico.

## 8. Critérios e próxima decisão de baseline

Para reavaliar GO:

1. Revisar as 15 falhas repetidas e identificar a falha não reproduzida no run integral.
2. Ajustar apenas testes/fixtures com expectativa comprovadamente antiga; manter assertions funcionais e cobertura.
3. Executar as verificações funcionais que não passaram da primeira assertion.
4. Rodar novamente a suíte frontend integral e registrar TAP, contagens e duração; manter o gate backend direcionado ou ampliá-lo somente se as mudanças justificarem.
5. Reconfirmar ambiente integration e apresentar riscos TEC-009, TEC-001, UX-ARG-005, PROD-FRONTEND e BRANCH-BACKUP como decisões abertas.
6. Obter aprovação explícita do proprietário para estabelecer uma nova baseline na branch integration/ux-evolution.

Até lá, o SHA 9a97b23d é a composição integrada candidata, não baseline compartilhada aprovada. Não sincronizar Codex, Argon ou Copilot sem aprovação posterior, backup aprovado e worktree limpa.

## 9. Resultado final

- HEAD de código antes/depois da homologação: 9a97b23d15ef3656d8dd8e110a4d26d2406a7c32.
- Build/TypeScript: PASS.
- Frontend integral: 809 PASS, 16 FAIL, 4 SKIP.
- Backend direcionado: 406 PASS, 0 FAIL/ERROR, 2 SKIP.
- Regressões funcionais confirmadas: nenhuma nos fluxos operacionais exercitados.
- Falhas de testes: 15 repetidas com causas preliminares classificadas; uma falha adicional não reproduzida, ainda sem causa confirmada.
- Recomendação: NO-GO para estabelecer nova baseline.
- Serviços integration permaneceram ativos para inspeção do proprietário.
