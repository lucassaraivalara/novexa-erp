# Etapa 05.1 — Implementação e Validação Visual do Piloto V0 (Novexa ERP)

- **Agente executor:** Argon (`audit/ux-review`, worktree `C:\Users\lucas\IdeaProjects\novexa-erp-ux-evolution\argon`)
- **Direção visual aplicada:** *"Precisão de Balcão"* (Etapa 04.1 aprovada)
- **Data:** 02/12/2026
- **Escopo executado:** `TASK-UX-02`, `TASK-UX-03`, `TASK-UX-04`, `TASK-UX-05` e `TASK-UX-06`
- **Ambiente isolado ativo para inspeção:**
  - Frontend: `http://127.0.0.1:5175`
  - Backend: `http://127.0.0.1:8082`
  - Banco sintético: `novexa_ux_argon_v82` (Flyway V82 intocado)

---

## 1. Resumo das Entregas (`TASK-UX-02` a `TASK-UX-06`)

### `TASK-UX-02` — Fundação do Design System
- Criado `frontend/src/theme/tokens.ts` como fonte única de verdade de cores semânticas (`light` e `dark`), tipografia, raios, sombras planas e densidade.
- Evoluído `frontend/src/theme/theme.ts` com locale `ptBR` (`@mui/material/locale`), `:focus-visible` global nos temas Claro e Escuro, botões padronizados em `6px` (removendo `outlined` em pílula `999px`), superfícies planas (`1px solid divider`, sombra `none` em repouso) e alvos mínimos `36px` desktop / `44px` touch.
- Alinhado `frontend/src/theme/darkTokens.ts` aos novos tokens mantendo 100% de retrocompatibilidade para consumidores legados (`AppTable`, `PdvActionButton`, `Vendas`).
- Removida a importação estática de `theme` em `frontend/src/components/layout/layoutTokens.ts` (`TEC-002`), deixando apenas métricas dimensionais e chaves semânticas MUI reativas (`"background.default"`, `"divider"`).
- Evoluído `frontend/src/components/ui/StatCard.tsx` exportando `KpiCard` (com suporte a `variante="compact"`, `carregando`, `erro`, `tone` sem ruído textual `"Positivo"`/`"Atenção"`/`"Crítico"`) e preservando `export default KpiCard` para retrocompatibilidade.
- Completado o dicionário semântico de `frontend/src/components/ui/StatusChip.tsx` (`CONFIRMADA`, `RASCUNHO`, `PARCIALMENTE_PAGA`, `NEGATIVO`, `ABERTO`, `NORMAL`, `BAIXO` etc. com rótulos humanos em *Sentence case*).

### `TASK-UX-03` — Login
- Reformulado `frontend/src/pages/Login/Login.tsx` 100% sobre tokens reativos do tema MUI (removendo a dependência de cores fixas de `Login.css`).
- Contraste WCAG 2.2 AA comprovado nos dois temas (rótulo `CPF` no modo escuro subiu de `1,16:1` para **`13,79:1`**).
- Eliminados `gradient-text`, card ilustrativo fictício, chip `"Compras"`, controles permanentemente desabilitados (`Manter conectado`, `Fale com o suporte`) e rolagem institucional no mobile (`< 900px`).
- Adicionado seletor discreto de tema Claro/Escuro e preservadas integralmente validação de CPF/senha, tratamento de `?sessao=expirada`, prevenção de duplo submit, `realizarLogin` e `salvarSessao`.

### `TASK-UX-04` — Navegação Global
- Nova `Sidebar` (`frontend/src/components/layout/Sidebar.tsx`): coluna única integrada (`244px` expandida / `64px` recolhida com popover por grupo), navegação em **1 clique** via grupos acordeão inline (fim da duplicação de ícones e do 3º painel de `528px`), e no mobile (`< 600px`) substituição do rail fixo de `72px` por **Drawer sob demanda + Bottom Navigation Bar de `56px`**.
- Novo `AppHeader` (`frontend/src/components/layout/AppHeader.tsx`): altura compacta (`52px`), remoção de `component="h1"` (fim do duplo `<h1>`), `<nav aria-label="Navegação estrutural">` com breadcrumbs via `obterBreadcrumbDaPagina` em `frontend/src/routes/navigation.tsx`, menu compacto `Aparência (tema)` e preservação de empresa/usuário/logomarca/logout.
- `PageHeader` (`frontend/src/components/ui/PageHeader.tsx`): `<h1>` único em `24px`/`22px` com prop opcional `badge`.
- `MainLayout` (`frontend/src/components/layout/MainLayout.tsx`): coordenação do Drawer mobile e `padding-bottom` seguro acima da Bottom Navigation Bar.
- **Preservadas integralmente** todas as rotas, permissões e regras de acesso existentes.

### `TASK-UX-05` — Dashboard Operacional
- Reformulado `frontend/src/pages/Dashboard/Dashboard.tsx` com `PageHeader` (`<h1>` único sem emoji), 6 indicadores no `KpiCard` unificado (`tabular-nums`), `StatusChip` canônico em `Últimas vendas` e `Alertas operacionais` 100% reativos aos temas Claro/Escuro.
- **Paralelização de consultas (`Promise.allSettled`):** `buscarResumoDashboard`, `listarVendasPaginado(..., 0, 5, ...)` e `listarSessoesAbertas` executam em paralelo, eliminando o waterfall anterior e preservando a diferenciação entre carregamento (`DashboardSkeleton`), ausência real de dados e erro com retry.
- **Titularidade do Caixa Operacional (`UX-ARG-002`):** cruza `resumo.sessoesCaixaAbertas` com `listarSessoesAbertas` (contrato REST existente, zero alteração de backend) para exibir explicitamente `Operador: <nome>`, diferenciando **`Seu caixa aberto` / `Sua sessão`** (perfil `OPERADOR`) de **`Aberto por outro operador`** (perfil `ADMIN`), com orientação clara e CTA coerente (`Gerenciar caixas` vs `Vender`).

---

## 2. Arquivos Criados e Alterados

| Arquivo | Tipo | Tarefa |
|---|---|---|
| `frontend/src/theme/tokens.ts` | Criado | `TASK-UX-02` |
| `frontend/src/theme/darkTokens.ts` | Alterado | `TASK-UX-02` |
| `frontend/src/theme/theme.ts` | Alterado | `TASK-UX-02` |
| `frontend/src/components/layout/layoutTokens.ts` | Alterado | `TASK-UX-02` |
| `frontend/src/components/ui/StatCard.tsx` | Alterado | `TASK-UX-02` |
| `frontend/src/components/ui/StatusChip.tsx` | Alterado | `TASK-UX-02` |
| `frontend/src/pages/Login/Login.tsx` | Alterado | `TASK-UX-03` |
| `frontend/src/routes/navigation.tsx` | Alterado | `TASK-UX-04` |
| `frontend/src/components/ui/PageHeader.tsx` | Alterado | `TASK-UX-04` |
| `frontend/src/components/layout/Sidebar.tsx` | Alterado | `TASK-UX-04` |
| `frontend/src/components/layout/AppHeader.tsx` | Alterado | `TASK-UX-04` |
| `frontend/src/components/layout/MainLayout.tsx` | Alterado | `TASK-UX-04` |
| `frontend/src/pages/Dashboard/Dashboard.tsx` | Alterado | `TASK-UX-05` |

> **Itens explicitamente preservados (não alterados nesta etapa):** matriz de permissões do `OPERADOR`, ordem/pré-seleção de formas de pagamento, atalhos do PDV, `AppTable 2.0`, `ProdutoForm`, JWT/auth, regras financeiras/estoque, migrations, `package.json` e `frontend/tests/*`.

---

## 3. Achados UX e Técnicos Resolvidos

| Código | Descrição | Status no Piloto V0 |
|---|---|---|
| `UX-ARG-001` | Login ilegível no tema escuro (`1,16:1`) | **Resolvido** (`13,79:1` validado em Chromium) |
| `UX-ARG-002` | Contradição Dashboard → PDV sem titularidade do caixa | **Resolvido no Dashboard** (exibe titular + distinção `Seu caixa aberto` vs `Aberto por outro operador`) |
| `UX-ARG-006` | Sidebar de 3 colunas (`528px`) e 2 cliques obrigatórios | **Resolvido** (`244px` 1-clique / `64px` recolhida) |
| `UX-ARG-007` | Duplo `<h1>` em todas as rotas internas | **Resolvido** (`h1Count === 1` em 100% das rotas validadas) |
| `UX-ARG-008` | Controles mortos, `gradient-text`, chip `"Compras"` e scroll mobile no Login | **Resolvido** |
| `UX-ARG-011` | `StatusChip` incompleto (`CONFIRMADA`, `RASCUNHO` etc.) | **Resolvido** no componente canônico + Dashboard |
| `UX-ARG-014` | Múltiplos KPIs + ruído textual `"Positivo"`/`"Atenção"` | **Resolvido** (`KpiCard` unificado aplicado no Dashboard) |
| `UX-ARG-024` | Mobile roubando `72px` laterais fixos | **Resolvido** (`sidebarWidth: 0` + Drawer + Bottom Bar `56px`) |
| `UX-ARG-029` | Labels MUI em inglês (`Open`/`Clear`) | **Resolvido** (`ptBR` em `createNovexaTheme`) |
| `UX-ARG-034` | Waterfall sequencial de consultas no Dashboard | **Resolvido** (`Promise.allSettled`) |
| `TEC-002` | `layoutTokens.ts` congelado na paleta clara no import | **Resolvido** (import de `theme` removido; chaves semânticas reativas) |

---

## 4. Evidências Visuais (`TASK-UX-06`) — Comparativo Antes × Depois

### 4.1 Métricas Reais Coletadas em Chromium (20 cenários)
- **Zero erros JS e console:** `page_errors = []`, `console_errors = []`.
- **Zero overflow horizontal:** `scrollWidth <= innerWidth` em **20/20** cenários (`1440×900`, `1366×768`, `1024×768`, `390×844`).
- **Semântica de títulos:** `h1Count = 1` em **100%** das telas (Login, Dashboard ADMIN, Dashboard OPERADOR, Produtos, Contas a Receber, Caixas e Configurações).
- **Dimensões reais do Shell:** `AppHeader = 53px` (`52px + 1px border`), `Sidebar = 244px` expandida / `64px` recolhida / `0px` fixa no mobile (`390px`).
- **Contraste WCAG 2.2 AA medido no Login:**
  - Claro: rótulo `CPF` sobre card **`17,85:1`** · botão `Acessar` **`6,18:1`**
  - Escuro: rótulo `CPF` sobre card **`13,79:1`** (antes: `1,16:1`) · botão `Acessar` **`8,59:1`**
- **Foco por teclado (`:focus-visible`):** `outline: 2px solid rgb(11, 110, 91)` validado no tema claro (antes existia apenas no tema escuro).

### 4.2 Tabela Comparativa (Antes: Etapa 03.2 × Depois: Piloto V0)

| Cenário | Antes (Etapa 03.2) | Depois (Piloto V0 — Etapa 05.1) |
|---|---|---|
| Login Claro (`1440×900`) | [01b-login-light-1440.png](../etapa-03.2-auditoria-argon/screenshots/01b-login-light-1440.png) | [login-light-1440.png](./screenshots/login-light-1440.png) |
| Login Escuro (`1440×900`) | [01-login-desktop-1440.png](../etapa-03.2-auditoria-argon/screenshots/01-login-desktop-1440.png) | [login-dark-1440.png](./screenshots/login-dark-1440.png) |
| Login Mobile (`390×844` Claro / Escuro) | [03-login-mobile-390-fullpage.png](../etapa-03.2-auditoria-argon/screenshots/03-login-mobile-390-fullpage.png) | [login-light-390.png](./screenshots/login-light-390.png) · [login-dark-390.png](./screenshots/login-dark-390.png) |
| Login `1366×768` e `1024×768` | — | [login-light-1366.png](./screenshots/login-light-1366.png) · [login-light-1024.png](./screenshots/login-light-1024.png) |
| Dashboard ADMIN Claro (`1440×900`) | [05-dashboard-admin-light-1440.png](../etapa-03.2-auditoria-argon/screenshots/05-dashboard-admin-light-1440.png) | [dashboard-admin-light-1440.png](./screenshots/dashboard-admin-light-1440.png) |
| Dashboard ADMIN Escuro (`1440×900`) | [42-dashboard-dark-1440.png](../etapa-03.2-auditoria-argon/screenshots/42-dashboard-dark-1440.png) | [dashboard-admin-dark-1440.png](./screenshots/dashboard-admin-dark-1440.png) |
| Dashboard ADMIN `1366×768` (Claro / Escuro) | [45-notebook-1366x768-dashboard.png](../etapa-03.2-auditoria-argon/screenshots/45-notebook-1366x768-dashboard.png) | [dashboard-admin-light-1366.png](./screenshots/dashboard-admin-light-1366.png) · [dashboard-admin-dark-1366.png](./screenshots/dashboard-admin-dark-1366.png) |
| Dashboard ADMIN `1024×768` | [49-tablet-1024x768-dashboard.png](../etapa-03.2-auditoria-argon/screenshots/49-tablet-1024x768-dashboard.png) | [dashboard-admin-light-1024.png](./screenshots/dashboard-admin-light-1024.png) |
| Dashboard ADMIN Mobile (`390×844` + Drawer) | [52-mobile-390x844-dashboard.png](../etapa-03.2-auditoria-argon/screenshots/52-mobile-390x844-dashboard.png) · [52b-mobile-390x844-menu-aberto.png](../etapa-03.2-auditoria-argon/screenshots/52b-mobile-390x844-menu-aberto.png) | [dashboard-admin-light-390.png](./screenshots/dashboard-admin-light-390.png) · [dashboard-admin-dark-390.png](./screenshots/dashboard-admin-dark-390.png) · [dashboard-admin-light-390-drawer.png](./screenshots/dashboard-admin-light-390-drawer.png) |
| Sidebar Recolhida (`64px`) | [27b-contas-receber-1440-menu-recolhido.png](../etapa-03.2-auditoria-argon/screenshots/27b-contas-receber-1440-menu-recolhido.png) | [dashboard-admin-light-1440-recolhida.png](./screenshots/dashboard-admin-light-1440-recolhida.png) |
| Dashboard OPERADOR (`1440×900` — `"Seu caixa aberto"`) | [57-operador-dashboard-1440.png](../etapa-03.2-auditoria-argon/screenshots/57-operador-dashboard-1440.png) | [dashboard-operador-light-1440.png](./screenshots/dashboard-operador-light-1440.png) |
| Módulos impactados (`1366×768`) | [43b-produtos-dark-1440.png](../etapa-03.2-auditoria-argon/screenshots/43b-produtos-dark-1440.png) | [Produtos Claro](./screenshots/modulo-produtos-light-1366.png) · [Produtos Escuro](./screenshots/modulo-produtos-dark-1366.png) · [Contas a Receber](./screenshots/modulo-contas-receber-light-1366.png) · [Caixas](./screenshots/modulo-caixas-light-1366.png) · [Configurações](./screenshots/modulo-configuracoes-light-1366.png) |

---

## 5. Build, Lint e Testes Disponíveis

| Verificação | Resultado | Observações |
|---|---|---|
| `npm run build` (`tsc -b && vite build`) | **PASS (exit 0)** | Build de produção gerado em `1.30s` sem erros de TypeScript. |
| `npm run lint` (`eslint .`) | **PASS (0 erros)** | Apenas 2 warnings pré-existentes de `watch()` em `ConfiguracaoFormaPagamentoForm.tsx` e `ContaBancariaForm.tsx` (fora do escopo). |
| `tests/dashboard.test.mjs` | **PASS (2/2)** | Contrato de `/dashboard/resumo` e indicadores/atalhos preservados. |
| `tests/app-table.test.mjs` | **PASS (8/8)** | Zero regressão após remoção da cor estática em `layoutTokens.ts`. |
| `tests/dark-mode.test.mjs` | **4/5 PASS** | 1 falha esperada: teste busca botão `"Tema claro"` direto na Sidebar (movido para menu `"Aparência (tema)"` no `AppHeader`). |
| `tests/ui-components.test.mjs` | **2/3 PASS** | 1 falha esperada: `StatusChip` passou a exibir `"Ativo"` em *Sentence case* em vez de `"ATIVO"` quando `label` não é informado. |
| `tests/secondary-ui-components.test.mjs` | **4/6 PASS** | 2 falhas esperadas de snapshot de tokens antigos (`#101828` → `#0F172A`, `radius.surface` `10` → `8`). |
| `tests/rotas-lazy.test.mjs` | **3/5 PASS** | 2 falhas pré-existentes (`TEC-008`: `ENOENT docs/audits/assets/sprint20h/...`). |

> **Nota de coordenação com o Codex (Etapa 04.2):** Conforme diretriz da Etapa 05.1, nenhum arquivo em `frontend/tests/*` foi alterado pelo Argon. Na integração com a Onda 0 do Codex, os testes legados de UI (`login.test.mjs`, `layout.test.mjs`, `sidebar-fixar.test.mjs`, `dark-mode.test.mjs`, `ui-components.test.mjs` e `secondary-ui-components.test.mjs`) deverão ser alinhados aos novos seletores e tokens aprovados do Piloto V0.

---

## 6. Riscos, Pendências e Skills Aplicadas

- **Pendências para integração:** revisão técnica pelo Codex após encerramento da Etapa 04.2 (Onda 0) e atualização coordenada das assertions legadas em `frontend/tests/*`.
- **Pendências de produto para Onda 2 (não alteradas aqui):** definição formal da matriz de visibilidade UI do `OPERADOR` (`TASK-UX-01C`), `AppTable 2.0` (`stickyActions`), ordenação de pagamentos do PDV (`UX-ARG-003`) e evolução de `ProdutoForm`.
- **Skills utilizadas:** `impeccable`, `frontend-design`, `web-design-guidelines`, `vercel-react-best-practices`, `vercel-composition-patterns` e `webapp-testing` (Playwright).
