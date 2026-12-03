# Etapa 05.1.3 — Refinamento da hierarquia visual da Sidebar

- **Worktree:** `C:\Users\lucas\IdeaProjects\novexa-erp-ux-evolution\argon`
- **Branch:** `audit/ux-review`
- **Commit-base aprovado (Etapa 05.1.2):** `24745f2a`
- **Ambiente isolado ativo:** Frontend `http://127.0.0.1:5175` | Backend `http://127.0.0.1:8082` | Banco `novexa_ux_argon_v82`
- **Observação de contexto:** Os anexos visuais do Athom ERP mencionados no enunciado não estavam disponíveis nesta sessão; toda a entrega foi estruturada com base nos requisitos explícitos das seções 1–4 da Etapa 05.1.3, preservando integralmente a identidade visual da Novexa aprovada na Etapa 05.1.2 (azul-marinho `#0F1D2E` claro / `#0E1A2B` escuro, acento teal `#0B6E5B` / `#4DD0B5` / `#5EEAD4` e símbolo geométrico `N`).

---

## 1. Escopo alterado

Apenas arquivos estritamente ligados à hierarquia, iconografia, tokens de estado e comportamento operacional da Sidebar foram modificados:

| Arquivo | Finalidade da alteração |
| --- | --- |
| `frontend/src/routes/navigation.tsx` | Atribuição de ícones semânticos individuais (`@mui/icons-material/*Rounded`) para cada módulo pai e todas as rotinas secundárias |
| `frontend/src/theme/tokens.ts` | Adição dos tokens semânticos de estado da Sidebar (`bg.sidebarGroupOpen`, `bg.sidebarActiveParent`, `sidebarText.submenu`, `sidebarText.guide`) para claro e escuro |
| `frontend/src/components/layout/Sidebar.tsx` | Estrutura em árvore com linha vertical guia, ícones secundários `16px`, diferenciador de 6 estados visuais, barra vertical de seleção (`3px`), expansão simultânea persistente, scroll independente da lista e popovers flutuantes hierárquicos |

Nenhuma tela de negócio (`Login`, `Dashboard`, `PDV`, cadastros, estoque, vendas ou financeiro), rota, permissão, dependência de pacote ou suíte de testes existente foi alterada.

---

## 2. Alterações e justificativas de produto/UX

### 2.1 Iconografia semântica dos submenus (`navigation.tsx`)
- **Módulos principais:** `Cadastros` (`AppsRoundedIcon`), `Estoque` (`WarehouseRoundedIcon`), `Vendas` (`ShoppingBagRoundedIcon`), `Financeiro` (`AccountBalanceWalletRoundedIcon`).
- **Rotinas secundárias (todas com ícones `16px`, discretos e semanticamente alinhados):**
  - *Cadastros:* `Produtos` (`Inventory2RoundedIcon`), `Minha Loja Virtual` (`StorefrontRoundedIcon`), `Clientes` (`PeopleAltRoundedIcon`), `Fornecedores` (`LocalShippingRoundedIcon`).
  - *Estoque:* `Saldo` (`FactCheckRoundedIcon`), `Entradas de mercadoria` (`MoveToInboxRoundedIcon`).
  - *Vendas:* `PDV` (`PointOfSaleRoundedIcon`), `Central de Vendas` (`ReceiptLongRoundedIcon`), `Devoluções` (`AssignmentReturnRoundedIcon`).
  - *Financeiro:* `Caixas` (`PaymentsRoundedIcon`), `Contas e saldos` (`SavingsRoundedIcon`), `Contas a Pagar` (`ArrowCircleUpRoundedIcon`), `Contas a Receber` (`ArrowCircleDownRoundedIcon`), `Recebimentos de cartão` (`CreditCardRoundedIcon`).
- **Motivo e benefício:** Reduz a leitura linear baseada apenas em texto, acelera o reconhecimento periférico no dia a dia de balcão e mantém peso visual subordinado ao módulo pai (`16px` em `sidebarText.submenu` vs. `20px` nos módulos principais).

### 2.2 Hierarquia em árvore e alinhamento (`Sidebar.tsx` + `tokens.ts`)
- **Conector vertical discreto:** Container dos submenus estilizado com `ml: "19px"`, `pl: "10px"` e `borderLeft: "1.5px solid"` utilizando `tokens.sidebarText.guide`.
- **Recuo e densidade:** Subitens mais compactos verticalmente sem comprometer área clicável nem acessibilidade por teclado, mantendo alinhamento consistente entre ícone, rótulo e chevron.
- **Popovers flutuantes:** No modo recolhido (sem hover expandido), o popover herdado da Etapa 05.1.2 passou a exibir o ícone do módulo no cabeçalho, a mesma guia vertical conectora, os ícones `16px` das rotinas e o indicador vertical ativo.

### 2.3 Diferenciação clara dos 6 estados de navegação
1. **Padrão (repouso):** Tipografia discreta sobre fundo azul-marinho Novexa, com distinção clara de peso e cor entre módulos principais e rotinas secundárias.
2. **Hover:** Realce sutil coerente entre módulos, rotinas e popovers sem deslocar o conteúdo.
3. **Foco por teclado (`:focus-visible`):** Anel de foco nítido e preservado na navegação por setas, `Enter`/`Space` e `Escape`.
4. **Grupo expandido (não ativo):** Fundo tonal discreto (`tokens.bg.sidebarGroupOpen`) mantendo o cabeçalho do grupo agrupado à sua subárvore.
5. **Grupo contendo a rota ativa:** Superfície diferenciada (`tokens.bg.sidebarActiveParent`), ícone em acento e ponto indicador decorativo `6px` com `aria-hidden="true"` (garantindo que o nome acessível do botão permaneça exatamente o título do módulo, ex.: `"Cadastros"`).
6. **Rotina selecionada:** Fundo de seleção + tipografia destacada + barra vertical discreta (`3px` via `renderizarIndicadorVerticalAtivo`) alinhada sobre a linha guia vertical.

### 2.4 Comportamento operacional e ergonomia em `1366×768`
- **Expansão simultânea persistente:** Substituição de estado de acordeão único pelo mapa `gruposManuais`, permitindo expandir múltiplos módulos ao mesmo tempo e preservando os grupos abertos mesmo após navegar para outra rotina ou módulo.
- **Scroll independente sem corte de controles essenciais:** A lista `<List aria-label="Áreas do sistema">` rola de forma independente (`scrollbarGutter: "stable"` e scrollbar discreta), mantendo fixos no topo a marca Novexa + botão de fixação + CTA `Abrir PDV`, e no rodapé o atalho `Configurações` + switch `Expandir ao passar o mouse` dentro de `1366×768` sem overflow horizontal.
- **Preservação integral da Etapa 05.1.2:** Sidebar fixa, recolhida, expansão temporária por hover sem deslocar `<main>`, persistência em storage local, atalhos de teclado e drawer/barra inferior responsivos em dispositivos móveis mantidos.

---

## 3. Evidências comparativas (Antes vs. Depois)

| Cenário | Evidência |
| --- | --- |
| Antes (Etapa 05.1.2, `1366×768`) | [antes-05.1.2-sidebar-expandida-1366.png](screenshots/antes-05.1.2-sidebar-expandida-1366.png) |
| Depois — Hierarquia com múltiplos grupos (`1366×768`, claro) | [depois-05.1.3-sidebar-expandida-1366.png](screenshots/depois-05.1.3-sidebar-expandida-1366.png) |
| Depois — Todos os grupos abertos e scroll interno (`1366×768`, claro) | [depois-05.1.3-multi-grupos-scroll-1366.png](screenshots/depois-05.1.3-multi-grupos-scroll-1366.png) |
| Depois — Tema escuro (`1366×768`) | [depois-05.1.3-sidebar-dark-1366.png](screenshots/depois-05.1.3-sidebar-dark-1366.png) |
| Depois — Popover recolhido claro (`1440×900`) | [depois-05.1.3-popover-light-1440.png](screenshots/depois-05.1.3-popover-light-1440.png) |
| Depois — Popover recolhido escuro (`1440×900`) | [depois-05.1.3-popover-dark-1440.png](screenshots/depois-05.1.3-popover-dark-1440.png) |
| Depois — Drawer móvel (`390×844`) | [depois-05.1.3-mobile-drawer-390.png](screenshots/depois-05.1.3-mobile-drawer-390.png) |

---

## 4. Skills e diretrizes aplicadas

- **`impeccable` (`operate`, `polish`, `critique`, `detect`):** Refino de hierarquia de navegação, alinhamento subpixel de conectores e barras indicadoras, ajuste de acessibilidade semântica (`aria-hidden="true"` no ponto decorativo para não poluir o nome acessível) e verificação automática `impeccable detect --json` sem achados.
- **`frontend-design` / `web-design-guidelines`:** Contraste de estados em claro/escuro, foco visível de teclado, área clicável confortável e ausência de deslocamento de layout no modo hover.
- **`vercel-react-best-practices` / `vercel-composition-patterns`:** Cálculo derivado para expansão simultânea (`gruposManuais[id] ?? (id === grupoAtivoAtual)`) sem efeitos colaterais desnecessários compatível com React Compiler.
- **`webapp-testing`:** Validação automatizada via Playwright em `1366×768`, `1440×900` e `390×844` (claro e escuro), incluindo navegação por teclado e scroll interno.

---

## 5. Validações executadas após a última edição

| Verificação | Resultado |
| --- | --- |
| `npm run build` (`tsc -b && vite build`) | **Passou** (código `0`, 1892 módulos transformados) |
| `npm run lint` | **Passou** (código `0`, `0` erros; `2` warnings pré-existentes em `ConfiguracaoFormaPagamentoForm.tsx` e `ContaBancariaForm.tsx`) |
| `node --test tests/dark-mode.test.mjs tests/dashboard.test.mjs tests/app-table.test.mjs` | **Passou** (**15/15** testes aprovados, `0` falhas, `TESTS_EXIT=0`) |
| Validação Playwright específica da Etapa 05.1.3 (`validate_etapa_05_1_3.py`) | **Passou** (`PW0513_EXIT=0`, `0` console errors, `0` page errors; `expandedCount: 4`, `guidesOk: true`, `subIconsOk: true`, `subItemCount: 13`, `listScrollsIndependently: true`, `headerPinnedTop: true`, `footerPinnedInside768: true`, `overflowX: false`, `nav_list_scrolled: true`, `multi_groups_persist_across_nav: true`, `hover_expands_no_shift: true`, `floating_popover_hierarchy: { hasGuide: true, iconCount: 4, allIcons16: true }`, navegação por teclado em popover e acordeão validada) |
| `npx.cmd --yes impeccable detect --json` nos 3 arquivos alterados | **Passou** (`[]`, `IMPECCABLE_EXIT=0`) |
