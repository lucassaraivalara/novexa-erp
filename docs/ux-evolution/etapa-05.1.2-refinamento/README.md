# Etapa 05.1.2 — Refinamento do Piloto V0 e Recuperação da Identidade Novexa

- **Agente executor:** Argon (`audit/ux-review`, worktree `C:\Users\lucas\IdeaProjects\novexa-erp-ux-evolution\argon`)
- **Data:** 02/12/2026
- **Base:** Piloto V0 (`1eebf456`) + Diagnóstico aprovado da Etapa 05.1.1
- **Ambiente isolado ativo para inspeção:**
  - Frontend: `http://127.0.0.1:5175`
  - Backend: `http://127.0.0.1:8082`
  - Banco sintético: `novexa_ux_argon_v82` (Flyway V82 intocado)

---

## 1. Refinamentos Implementados & Comportamentos Recuperados

### 1.1 Identidade Visual & Marca (`NovexaBrand.tsx`, `tokens.ts`, `Login.tsx`)
- **Restauração do símbolo N original:** criado o componente compartilhado [NovexaBrand.tsx](../../../frontend/src/components/ui/NovexaBrand.tsx) (`NovexaSymbol` + `NovexaBrand`), renderizando em SVG vetorial o polígono geométrico original de 10 vértices com gradiente verde-petróleo (`#6DE4D3` → `#18AA80`) em substituição à caixa tipográfica genérica usada no Piloto V0, aplicado tanto na `Sidebar` quanto no [Login.tsx](../../../frontend/src/pages/Login/Login.tsx) (preservando integralmente contraste, validação e responsividade já implementados no Login; `LOGIN-ID-01` permanece registrada como evolução futura).
- **Recuperação da identidade azul-escura da Sidebar:** em [tokens.ts](../../../frontend/src/theme/tokens.ts), adicionados tokens semânticos dedicados e opacos para a navegação (`bg.sidebar`: `#0F1D2E` no claro / `#0E1A2B` no escuro; `bg.sidebarHover`, `bg.sidebarSelected`, `bg.sidebarSelectedHover` e `sidebarText`), recuperando a ancoragem visual da marca nos dois temas com contraste garantido.

### 1.2 Sidebar Híbrida & Navegação (`Sidebar.tsx`)
- **Modelo de estados sem conflito:**
  - **Fixado (`244px`):** coluna completa integrada com acordeão inline de 1 clique; ícone de pino (`Fixar menu` / `Desafixar menu`, persistido em `novexa-menu-fixed`).
  - **Recolhido (`64px`):** rail azul-marinho compacto com o símbolo N no topo, atalho `Abrir PDV`, ícones de domínio e controle de fixação no rodapé.
  - **Expansão temporária por hover:** ativa após intenção de `240ms` e recolhe com tolerância de `300ms` ao sair, sobrepondo o conteúdo (`position: fixed`, `zIndex: drawer`) **sem deslocar `<main>`** (`mainX` permanece em `64px`).
  - **Submenus flutuantes ao clicar:** clicar em um grupo no rail recolhido cancela o temporizador de hover e abre o `Popover` elevado lateral sem disputa com a expansão temporária.
  - **Preferência explícita do usuário:** interruptor `"Expandir ao passar o mouse"` (padrão ativo, persistido em `novexa-menu-hover`) no rodapé da coluna expandida em dispositivos com mouse (`(hover: hover) and (pointer: fine)`).
- **Restauração de teclado e foco:** `ArrowRight`/`Enter`/`Espaço` abrem o submenu flutuante no rail ou expandem o grupo no acordeão focando o primeiro item; `ArrowUp`/`ArrowDown` navegam no submenu; `ArrowLeft`/`Escape` fecham e devolvem o foco ao gatilho de origem.
- **Correção da expansão do acordeão:** somente o grupo correspondente à rota ativa (`grupoAtivoAtual`) inicia expandido (eliminando a abertura forçada de `Cadastros` e `Vendas` em outras rotas que causava corte vertical de `Configurações` em `1366×768`).

### 1.3 Cabeçalho Global & Troca de Tema (`AppHeader.tsx`)
- **Status do caixa no cabeçalho:** consome `GET /financeiro/caixas/sessoes/abertas` (contrato REST existente, sem alteração de permissões) e exibe uma pílula discreta clicável com link para `/financeiro/caixas` (`● Caixa #N` quando a sessão pertence ao usuário autenticado, `● Caixa ocupado` quando aberta por outro operador, `○ Caixa fechado` quando vazia, e silenciosa em indisponibilidade).
- **Troca de tema em 1 clique:** substituído o menu dropdown de 2 cliques por um seletor compacto segmentado (`Tema claro` · `Tema escuro` · `Tema automático`) no desktop/tablet e botão direto de alternância no mobile.

### 1.4 Dashboard Operacional & Mobile (`Dashboard.tsx`, `Sidebar.tsx`)
- **Fim da redundância de `Abrir PDV`:** removido o botão duplicado de `Abrir PDV` do `PageHeader` do Dashboard e ajustado o subtexto de `Nova venda` (`Iniciar venda no balcão`), deixando `Abrir PDV` **1 única vez** visível na tela (CTA principal da Sidebar) além do botão contextual `Vender` em `Caixa operacional`.
- **Hierarquia clara entre indicadores:** destaque principal para **`Faturamento hoje`** (`30px`, superfície tonal primária) agrupado com **`Vendas hoje`** e **`Ticket médio hoje`**, separado dos 3 indicadores operacionais de apoio (**`Caixas abertos`**, **`Estoque baixo`** com microcopy sem truncamento `"No mínimo ou abaixo"`, e **`Clientes ativos`**), preservando cálculos, contratos REST e exibição da titularidade do caixa.
- **Navegação inferior mobile (`< 600px`):** barra fixa inferior atualizada para **`Início`** (`/dashboard`), **`PDV`** (`/pdv`), **`Vendas`** (`/vendas`) e **`Mais`** (abre o Drawer completo do perfil autenticado), com `hover` desabilitado em dispositivos touch.

### 1.5 Correção Documental da Etapa 05.1
- Corrigidos os caminhos quebrados de screenshots na seção 4.2 de [etapa-05.1-piloto-v0/README.md](../etapa-05.1-piloto-v0/README.md) para apontar aos arquivos reais em `../etapa-03.2-auditoria-argon/screenshots/`.

---

## 2. Arquivos Criados e Alterados nesta Etapa

| Arquivo | Tipo | Escopo |
|---|---|---|
| `frontend/src/components/ui/NovexaBrand.tsx` | Criado | Símbolo N SVG original e marca compartilhada |
| `frontend/src/theme/tokens.ts` | Alterado | Tokens opacos para Sidebar azul-marinho claro/escuro |
| `frontend/src/pages/Login/Login.tsx` | Alterado | Uso exclusivo do símbolo N restaurado via `NovexaBrand` |
| `frontend/src/components/layout/Sidebar.tsx` | Alterado | Modelo híbrido (fixado/recolhido/hover/popover/teclado/touch/mobile) |
| `frontend/src/components/layout/AppHeader.tsx` | Alterado | Pílula de status do caixa e troca de tema em 1 clique |
| `frontend/src/pages/Dashboard/Dashboard.tsx` | Alterado | Hierarquia de indicadores, remoção da redundância de `Abrir PDV` e ajuste de microcopy em `1024px`/`390px` |
| `docs/ux-evolution/etapa-05.1-piloto-v0/README.md` | Alterado | Correção das referências de screenshots "antes" |

---

## 3. Matriz de Aplicação das Skills

| Skill | Status | Diretriz / Recomendação Aplicada | Decisão de Design / Engenharia Resultante | Componente Afetado | Evidência da Implementação | Benefício Obtido |
|---|---|---|---|---|---|---|
| **`impeccable`** (`SKILL.md`, `operate.md`, `polish.md`, `craft-floor.md`) | Consultada e aplicada | Modo *Operate*: hierarquia sem achatar cartões em grade uniforme; evitar barras decorativas de borda lateral única; inspecionar renders reais em múltiplos tamanhos antes de fechar; rodar detector `impeccable detect` | Bloco de destaque tonal completo para `Faturamento hoje` no Dashboard; correção de truncamento `"No mínimo ou abaixo"` e quebra de `"Entrada de mercadoria"` após inspeção dos screenshots em `1024px`/`390px`; `0` achados no detector | `Dashboard.tsx`, `Sidebar.tsx`, `tokens.ts` | `impeccable detect --json` retornou `[]`; [dashboard-admin-light-1024.png](./screenshots/dashboard-admin-light-1024.png) e [dashboard-admin-light-390.png](./screenshots/dashboard-admin-light-390.png) | Hierarquia visual imediata para o faturamento do dia e layout limpo sem cortes nos breakpoints intermediários |
| **`frontend-design`** (`SKILL.md`) | Consultada e aplicada | Identidade própria sem genéricos; passar o foco para um único ponto de destaque; voz ativa e terminologia direta ao lojista | Recuperação da assinatura azul-marinho da Sidebar e do polígono N original da marca; eliminação da repetição 4× de `"Abrir PDV"` | `NovexaBrand.tsx`, `Sidebar.tsx`, `Dashboard.tsx` | [dashboard-admin-light-1440.png](./screenshots/dashboard-admin-light-1440.png) (`abrirPdvVisibleCount: 1`) | Interface imediatamente reconhecível como Novexa ERP com menor ruído operacional |
| **`web-design-guidelines`** (`SKILL.md` + `command.md`) | Consultada e aplicada | Semântica `<button>` vs `<Link>`, foco `:focus-visible`, `tabular-nums`, `prefers-reduced-motion`, `overscroll-behavior: contain` em drawers, `touch-action: manipulation`, `translate="no"` na marca e detecção `(hover: hover) and (pointer: fine)` | Retorno completo de navegação por setas/Esc com restauração de foco no rail/popover; `translate="no"` em `NOVEXA`; `overscrollBehavior: "contain"` no Drawer mobile; hover restrito a dispositivos com mouse | `Sidebar.tsx`, `AppHeader.tsx`, `NovexaBrand.tsx`, `Dashboard.tsx` | `keyboard_popover_focus_roundtrip: true`, `touch_tablet_disables_hover: true`, `h1Count: 1` | Acessibilidade plena por teclado e experiência segura em tablets/celulares touch |
| **`vercel-react-best-practices`** (`SKILL.md` + `rerender-use-ref-transient-values.md`) | Consultada e aplicada | `rerender-use-ref-transient-values` (refs para valores transitórios sem re-renders); paralelização (`async-parallel`); ausência de `setState` síncrono em `useEffect` (React Compiler) | Timers de intenção de hover (`240ms`) e tolerância de saída (`300ms`) e referências de foco gerenciados em `useRef`; override de grupo por chave de rota evitando `useEffect` | `Sidebar.tsx`, `Dashboard.tsx` | `npm run lint` (`0` erros React Compiler / `set-state-in-effect`) | Zero re-renders desnecessários em movimentação de ponteiro e conformidade com React 19 Compiler |
| **`vercel-composition-patterns`** (`SKILL.md` + `patterns-explicit-variants.md`) | Consultada e aplicada | Extrair partes compartilhadas com variantes explícitas (`tone="dark" | "light"`) em vez de duplicar marca ou proliferar booleans confusos | Criação de `NovexaSymbol` e `NovexaBrand` reutilizados entre `Login` e `Sidebar` | `NovexaBrand.tsx`, `Login.tsx`, `Sidebar.tsx` | `Sidebar.tsx` e `Login.tsx` consomem o mesmo SVG geométrico `NovexaBrand` | Fim da divergência de marca entre Login e Shell interno |
| **`webapp-testing`** (`SKILL.md`) | Consultada e aplicada | Padrão Playwright *reconnaissance-then-action* em servidor ativo aguardando `networkidle` com seletores por role/aria | Script automatizado validando ao vivo os 14 asserts funcionais e 12 cenários multi-viewport em Chromium (Claro/Escuro, ADMIN/OPERADOR, touch/desktop) | Toda a entrega 05.1.2 | [etapa_05_1_2_metrics.json](file:///C:/Users/lucas/.gemini/antigravity/brain/4aa99c0e-f0cc-4bfa-bbdf-50ea2ec0acb6/scratch/etapa_05_1_2_metrics.json) (`PW_EXIT=0`, `0` console/page errors) | Evidência determinística de ausência de regressões visuais e comportamentais |
| **`agent-browser`** (`SKILL.md` + `core`) | Consultada e aplicada | Ciclo `session id` + `open` + `wait --load networkidle` + `snapshot -i` em navegador isolado | Inspeção direta da árvore de acessibilidade servida em `http://127.0.0.1:5175/login` confirmando heading único, botões acessíveis e rótulos | `Login.tsx` (ambiente live `5175`) | Saída de `agent-browser snapshot -i` validada sem erros | Confirmação independente da árvore de acessibilidade em execução |

---

## 4. Evidências Visuais Comparativas

| Cenário | Baseline (`03.2`) | Refinamento (`05.1.2`) |
|---|---|---|
| Login Claro (`1440×900`) | [01b-login-light-1440.png](../etapa-03.2-auditoria-argon/screenshots/01b-login-light-1440.png) | [login-light-1440.png](./screenshots/login-light-1440.png) |
| Login Escuro (`1440×900`) | [01-login-desktop-1440.png](../etapa-03.2-auditoria-argon/screenshots/01-login-desktop-1440.png) | [login-dark-1440.png](./screenshots/login-dark-1440.png) |
| Dashboard ADMIN Claro (`1440×900`) | [05-dashboard-admin-light-1440.png](../etapa-03.2-auditoria-argon/screenshots/05-dashboard-admin-light-1440.png) | [dashboard-admin-light-1440.png](./screenshots/dashboard-admin-light-1440.png) |
| Dashboard ADMIN Escuro (`1440×900`) | [42-dashboard-dark-1440.png](../etapa-03.2-auditoria-argon/screenshots/42-dashboard-dark-1440.png) | [dashboard-admin-dark-1440.png](./screenshots/dashboard-admin-dark-1440.png) |
| Dashboard ADMIN `1366×768` (Claro / Escuro) | [45-notebook-1366x768-dashboard.png](../etapa-03.2-auditoria-argon/screenshots/45-notebook-1366x768-dashboard.png) | [dashboard-admin-light-1366.png](./screenshots/dashboard-admin-light-1366.png) · [dashboard-admin-dark-1366.png](./screenshots/dashboard-admin-dark-1366.png) |
| Dashboard ADMIN Tablet (`1024×768`) | [49-tablet-1024x768-dashboard.png](../etapa-03.2-auditoria-argon/screenshots/49-tablet-1024x768-dashboard.png) | [dashboard-admin-light-1024.png](./screenshots/dashboard-admin-light-1024.png) |
| Dashboard ADMIN Mobile (`390×844` + Drawer `"Mais"`) | [52-mobile-390x844-dashboard.png](../etapa-03.2-auditoria-argon/screenshots/52-mobile-390x844-dashboard.png) · [52b-mobile-390x844-menu-aberto.png](../etapa-03.2-auditoria-argon/screenshots/52b-mobile-390x844-menu-aberto.png) | [dashboard-admin-light-390.png](./screenshots/dashboard-admin-light-390.png) · [dashboard-admin-dark-390.png](./screenshots/dashboard-admin-dark-390.png) · [dashboard-admin-light-390-drawer.png](./screenshots/dashboard-admin-light-390-drawer.png) |
| Dashboard OPERADOR (`1440×900` — `"Caixa #1"` e `"Sua sessão"`) | [57-operador-dashboard-1440.png](../etapa-03.2-auditoria-argon/screenshots/57-operador-dashboard-1440.png) | [dashboard-operador-light-1440.png](./screenshots/dashboard-operador-light-1440.png) |
| Sidebar Recolhida (`64px`) | [27b-contas-receber-1440-menu-recolhido.png](../etapa-03.2-auditoria-argon/screenshots/27b-contas-receber-1440-menu-recolhido.png) | [sidebar-recolhida-1440.png](./screenshots/sidebar-recolhida-1440.png) |
| Sidebar Hover Expandida (`244px` sobreposta, `mainX=64`) | — | [sidebar-hover-expandida-1440.png](./screenshots/sidebar-hover-expandida-1440.png) |
| Sidebar Submenu Flutuante (Popover) | [06-sidebar-3-colunas-sobrepostas.png](../etapa-03.2-auditoria-argon/screenshots/06-sidebar-3-colunas-sobrepostas.png) | [sidebar-submenu-flutuante-1440.png](./screenshots/sidebar-submenu-flutuante-1440.png) |
| Contas a Receber (`1440×900`, apenas `Financeiro` expandido) | — | [modulo-contas-receber-light-1440.png](./screenshots/modulo-contas-receber-light-1440.png) |

---

## 5. Resultados de Build, Lint e Testes

### 5.1 Verificações Executadas Após a Última Edição
| Verificação | Resultado | Detalhes |
|---|---|---|
| `npm run build` (`tsc -b && vite build`) | **PASS (exit 0)** | Build em `631ms`; chunk principal `441,03 kB`. |
| `npm run lint` (`eslint .`) | **PASS (exit 0, 0 erros)** | Apenas 2 warnings pré-existentes de `watch()` em `ConfiguracaoFormaPagamentoForm.tsx` e `ContaBancariaForm.tsx`. |
| `tests/dashboard.test.mjs` | **PASS (2/2)** | Contrato `/dashboard/resumo`, indicadores e atalhos validados. |
| `tests/app-table.test.mjs` | **PASS (8/8)** | Nenhuma regressão na superfície de tabelas. |
| `tests/dark-mode.test.mjs` | **PASS (5/5)** | Paleta, 7 telas escuras, troca Claro/Escuro/Auto via 1-clique no Header, contraste do item ativo na Sidebar navy e Dashboard dark 100% aprovados. |
| Validação Playwright ao vivo (`14` asserts + `12` medições) | **PASS (`PW_EXIT=0`)** | Zero erros JS/console; `overflowX: false` em `1440/1366/1024/390`; `h1Count: 1`; `hover_expands_without_shifting_main: true`; `hover_leave_collapses: true`; `click_opens_popover_without_hover_conflict: true`; `keyboard_popover_focus_roundtrip: true`; `only_active_group_expanded: true`; `hover_disabled_persisted: true`; `touch_tablet_disables_hover: true`; `mobile_bottom_bar_labels: ["Início", "PDV", "Vendas", "Mais"]`. |
| Detector `impeccable detect --json` | **PASS (`[]`)** | Zero achados nos arquivos alterados. |

### 5.2 Incompatibilidades em Testes Legados Registradas para Revisão pelo Codex
*(Nota: `frontend/tests/*` não foi modificado nesta etapa para respeitar a fronteira com a Etapa 04.2 do Codex).*
- `tests/login.test.mjs` (1/4 pass, executado antes do último ajuste apenas de `Dashboard.tsx`): espera `"Esqueci minha senha"` e `"Fale com o suporte"` sempre presentes/desabilitados, `"Entrando..."` em vez de `"Entrando…"` e `#0E7C66` (`rgb(14, 124, 102)`) em vez de `#0B6E5B` (`rgb(11, 110, 91)`).
- `tests/ui-components.test.mjs` (2/3 pass) & `tests/secondary-ui-components.test.mjs` (4/6 pass): esperam `"ATIVO"` em vez de `"Ativo"` em `StatusChip`, `#101828` em vez de `#0F172A` e `radius.surface` `10` em vez de `8`.
- `tests/sidebar-fixar.test.mjs` (0/8 pass) & `tests/layout.test.mjs` (6/20 pass): esperam a arquitetura antiga de Sidebar em 3 painéis (`264px`/`56px`/`528px`, rail fixo `72px` no mobile, rótulos `"(ícone)"`, switch literal `"Fixar menu"`), cabeçalho de `64px` e `Configurações` sem requisição de status do caixa (`AppHeader` consulta `/financeiro/caixas/sessoes/abertas`).

---

## 6. Limitações, Pendências e Riscos

- **Atualização automática da pílula de caixa no `AppHeader`:** o cabeçalho consulta sessões abertas na montagem e nas trocas de rota (ou quando o evento `"novexa:caixa-atualizado"` for disparado). Para refletir imediatamente abertura/fechamento sem mudar de rota, a Onda 2 poderá emitir `window.dispatchEvent(new Event("novexa:caixa-atualizado"))` após mutações em `Caixa.tsx` e `AberturaCaixaDialog.tsx`.
- **Alinhamento da suíte legada (`frontend/tests/*`):** depende da integração coordenada com o Codex após a conclusão da Etapa 04.2 (Onda 0).
- **Itens deliberadamente fora do escopo (Onda 2+):** matriz de visibilidade UI do `OPERADOR`, `AppTable 2.0`, ordenação de meios de pagamento no PDV, `ProdutoForm`, JWT em `HttpOnly` e `LOGIN-ID-01`.
