# Etapa 04.1 — Direção Visual e Planejamento da Evolução UX/UI do Novexa ERP

- **Agente autor:** Argon (Senior Product Designer, UX Architect & Frontend UX)
- **Worktree / Branch:** `C:\Users\lucas\IdeaProjects\novexa-erp-ux-evolution\argon` · `audit/ux-review` (baseline `b0c2d01a`)
- **Data:** 02/12/2026
- **Fontes consolidadas (somente leitura):**
  - Auditoria Visual & Operacional Argon (Etapa 03.2): `docs/ux-evolution/etapa-03.2-auditoria-argon/` (`UX-ARG-001` a `UX-ARG-040`, 70 screenshots)
  - Auditoria Técnica Complementar Codex (Etapa 03.3): `codex/docs/ux-evolution/etapa-03.3-auditoria-tecnica.md` e `achados.md` (`TEC-001` a `TEC-011`)
- **Natureza da entrega:** Planejamento visual, arquitetural e operacional completo. **Nenhuma linha de código-fonte, regra de negócio, dependência ou migration foi alterada.**

### Mapa dos Documentos da Etapa 04.1
| Arquivo | Conteúdo Principal |
|---|---|
| `README.md` *(este arquivo)* | Resumo da auditoria visual, diagnóstico integrado Argon × Codex, **Direção Visual Proposta**, referências visuais (wireframes), **Primeira Entrega Visual (Piloto V0)** e riscos/limitações. |
| [design-system-spec.md](./design-system-spec.md) | Especificação completa do Design System sobre React 19 + TypeScript + MUI 9 (tokens reativos e os 15 componentes/padrões base). |
| [evolucao-por-dominio.md](./evolucao-por-dominio.md) | Ficha de evolução dos **13 domínios** do ERP (problemas, experiência desejada, alterações, benefícios, prioridade, complexidade, dependências, regressão e aceitação). |
| [planejamento-paralelo-backlog.md](./planejamento-paralelo-backlog.md) | Backlog priorizado (`TASK-UX-01` a `TASK-UX-24`), distribuição **Argon × Codex**, controle de conflitos entre branches, mapa de dependências (Mermaid) e critérios globais de aceitação. |

---

## 1. Resumo Consolidado da Auditoria Visual Anterior (Etapa 03.2)

A auditoria prática da aplicação em execução real (perfis `ADMIN` e `OPERADOR`; viewports `1440×900`, `1366×768`, `1024×768` e `390×844`; temas Claro e Escuro) avaliou a experiência atual em **6,3 / 10** (Heurísticas de Nielsen: **21/40**; Saúde Técnica: **10/20**; Carga Cognitiva: **Alta — 5/8 falhas**):

- **O que funciona bem e deve ser preservado:** aritmética financeira em centavos com `tabular-nums`, idempotência por UUID, preservação de rascunho no PDV e proteção contra descarte em formulários, estados honestos de `zero` vs `erro/retry`, ergonomia de leitor/teclado no núcleo do PDV e separação conceitual entre comercial e financeiro.
- **Os 5 bloqueios críticos (`P0`) comprovados:**
  1. **Login ilegível no tema escuro (`UX-ARG-001`):** `Login.css` sobrepõe texto escuro (`#273848`/`#14273a`, contraste `1,16:1`) ao `<Paper>` escuro (`#23364D`), escondendo rótulos `CPF`/`Senha` e a marca.
  2. **Contradição Dashboard → PDV (`UX-ARG-002`):** Dashboard exibe `"Caixa aberto"` + CTA `"Vender"` sem mostrar o operador titular; ao clicar, outro usuário trava no modal `"Abrir Caixa"` sem caixas disponíveis.
  3. **Risco financeiro no pagamento do PDV (`UX-ARG-003`):** `F2` pré-seleciona `configuracoes[0]` por ordem alfabética (`Cartão de crédito` antes de `Dinheiro`/`PIX`).
  4. **Corte horizontal de `Ações` em desktop e notebook (`UX-ARG-004`):** 8 de 15 tabelas excedem os `1110px` úteis em `1440×900` (e `1036px` em `1366×768`), escondendo os botões `Pagar`, `Receber`, `Liquidar` e `Editar`.
  5. **Exposição administrativa ao `OPERADOR` (`UX-ARG-005`):** Caixa de balcão visualiza faturamento total, saldos bancários, Contas a Pagar e `+ Nova empresa`.
- **Dores estruturais graves (`P1`):** Sidebar de 3 colunas (`528px`) com 7 ícones duplicados e 2 cliques obrigatórios (`UX-ARG-006`); duplo `<h1>` em todas as 18 rotas internas (`UX-ARG-007`); 4 implementações de KPI e 3 de chips de status (com `CONFIRMADA` e `RASCUNHO` idênticos em cinza — `UX-ARG-011`, `UX-ARG-014`); mistura Modal vs Drawer (`UX-ARG-013`); `Fornecedores` preso como aba de `/produtos` e `Loja Virtual` em `Cadastros` (`UX-ARG-009`); `Preço de venda` escondido na Aba 2 do Produto (`UX-ARG-018`); Cliente default `Pessoa jurídica` (`UX-ARG-019`); e mobile roubando `72px` laterais fixos + PDV mobile ocultando o carrinho (`UX-ARG-024`, `UX-ARG-025`).

---

## 2. Diagnóstico UX/UI Integrado aos Achados Técnicos (Argon 03.2 × Codex 03.3)

O cruzamento entre a auditoria UX/UI do Argon e a auditoria técnica do Codex revela que **os problemas visuais e os débitos técnicos têm causas-raiz compartilhadas** — o que permite atacá-los de forma coordenada e sem retrabalho:

| Eixo Integrado | Achados UX (Argon) | Achados Técnicos (Codex) | Diagnóstico Combinado & Implicação para o Plano |
|---|---|---|---|
| **1. Tokens & Temas Reativos** | `UX-ARG-001`, `UX-ARG-011`, `UX-ARG-014`, `UX-ARG-029` | `TEC-002` (`layoutTokens.ts` captura cores do tema claro no import) | A existência de cores estáticas em `layoutTokens.ts` e `Login.css` explica o vazamento entre temas. **Ordem obrigatória:** consolidar o contrato de tokens reativos em `theme/` antes de expandir a refatoração para telas. |
| **2. Superfície de `AppTable`** | `UX-ARG-004`, `UX-ARG-016`, `UX-ARG-022`, `UX-ARG-027`, `UX-ARG-028` | `TEC-003` (`AppTable` tem 523L, props `@deprecated` e **29 arquivos TSX** com referências) | Qualquer quebra de API em `AppTable` afeta 28 telas simultaneamente. A evolução deve ser **estritamente aditiva/retrocompatível** (`stickyActions`, `obterRotuloAcessivel`, `renderMobileCard`), com testes de contrato em `app-table.test.mjs` antes de migrar os consumidores legados (`Empresa`, `FormasPagamento`). |
| **3. Malha de Testes & Qualidade** | Risco de regressão nos seletores de testes (`Sidebar`, `PDV`, `Relatório`) | `TEC-007` (smoke E2E busca `"Entrar"` vs `"Acessar"`), `TEC-008` (colisões de porta/cache Vite e dirs de evidência em `npm test`), `TEC-009` (`npm audit` offline) | **Gate prévio de engenharia:** Codex precisa corrigir `TEC-007` e estabilizar `TEC-008` logo na Onda 0 para que toda entrega visual do Argon passe por validação confiável e sem falsos negativos. |
| **4. Monolitos Críticos (Produto & PDV)** | `UX-ARG-003`, `UX-ARG-017`, `UX-ARG-018`, `UX-ARG-025`, `UX-ARG-035` | `TEC-004` (`ProdutoForm` 1.259L + upload híbrido WebP), `TEC-005` (`Vendas.tsx` 686L + risco muito alto) | Ajustes pontuais de alto retorno (`UX-ARG-003` — ordem de pagamento) podem ser feitos cedo com teste unitário/UI; já a reorganização profunda de `ProdutoForm` e a reformulação visual/mobile do PDV devem ocorrer após congelar contratos e estabilizar E2E. |
| **5. Performance & Bundle** | `UX-ARG-034` (waterfall no `Dashboard.tsx`) | `TEC-006` (entrada `471,73 kB` e chunk `DashboardAnalise` `410,32 kB` com Recharts) | **Não adicionar bibliotecas de UI ou ícones extras**; evoluir 100% sobre React 19 + MUI 9 já instalados, paralelizar chamadas do Dashboard e manter lazy-loading estrito nos módulos analíticos e modais pesados. |
| **6. Sessão, Segurança & Perfis** | `UX-ARG-005` (visão do `OPERADOR` poluída por telas gerenciais) | `TEC-001` (JWT em `localStorage`), nota de autorização no backend | O recorte visual do perfil `OPERADOR` melhora usabilidade e evita erros no balcão, **mas a segurança real continua no backend**. A revisão de armazenamento do JWT (`TEC-001`) exige decisão arquitetural própria e não deve travar o avanço das ondas visuais. |

---

## 3. Direção Visual Proposta — *"Precisão de Balcão"*

### 3.1 Conceito e Identidade Visual

Um ERP para mercearias, conveniências, padarias e tabacarias é usado **8 a 14 horas por dia**, frequentemente em notebooks `1366×768` sob iluminação fluorescente forte ou em turnos noturnos (padaria às 5h / conveniência às 23h). Seu modo de uso (`impeccable / Operate`) exige **clareza instrumental, previsibilidade instantânea e zero teatro visual**.

O conceito visual proposto para o Novexa ERP chama-se **"Precisão de Balcão"**:
- **Personalidade:** Firme, nítida, calma e comercialmente madura — a sensação de um instrumento confiável de caixa e gestão (referência mental: precisão editorial de softwares financeiros modernos como Linear/Stripe/Omie atualizados, adaptada à linguagem direta do varejo brasileiro).
- **Anti-padrões proibidos (anti-AI slop):**
  - ❌ Sem gradientes decorativos em textos (`gradient-text` removido de `Login.css`), botões ou cabeçalhos.
  - ❌ Sem excesso de cards aninhados ("card dentro de card") ou sombras pesadas difusas.
  - ❌ Sem barras de botões arco-íris de alta saturação competindo em repouso (como a faixa atual do PDV).
  - ❌ Sem rótulos em `ALL-CAPS` espaçados acima de títulos comuns, sem emojis em cabeçalhos corporativos (remover `👋` do `AppHeader` ou torná-lo opt-out limpo) e sem números decorativos (`01 / 02 / 03`) onde não há etapa sequencial.
- **Assinatura de Marca:** O **Verde-Petróleo Novexa (`#0B6E5B` no claro / `#4DD0B5` no escuro)** usado com disciplina cirúrgica — exclusivo para a ação primária da tela, item ativo na navegação, foco de teclado e valores positivos-chave. O resto da tela respira em neutros frios estruturados (`Slate`), deixando dados, preços e alertas saltarem imediatamente aos olhos.

### 3.2 Paleta de Cores Semânticas (Claro e Escuro)

Todas as cores abaixo cumprem **WCAG 2.2 AA** (`≥ 4,5:1` para texto normal e `≥ 3:1` para texto grande/componentes) e são consumidas **exclusivamente via tokens do tema MUI** (zero hex solto em páginas):

| Papel Semântico | Token Alvo | Tema Claro | Tema Escuro | Uso Estrito |
|---|---|---|---|---|
| **Canvas (fundo geral)** | `bg.canvas` | `#F5F7F9` | `#0C1524` | Fundo base do shell atrás das superfícies |
| **Superfície primária** | `bg.surface` | `#FFFFFF` | `#152236` | Tabelas, cards de conteúdo, cabeçalho, formulários |
| **Superfície secundária** | `bg.subtle` | `#EEF2F6` | `#1C2C42` | Sidebar, cabeçalho de tabela, barra de comandos neutra do PDV |
| **Superfície elevada** | `bg.elevated` | `#FFFFFF` | `#1F3149` | Modais, drawers, menus dropdown, popovers |
| **Borda sutil (hairline)** | `border.subtle` | `#DFE5EC` | `#2B3E57` | Divisores, contornos de tabela e cards |
| **Borda de controle** | `border.control` | `#C5D0DC` | `#4A627D` | Inputs, selects e botões secundários em repouso |
| **Texto primário** | `text.primary` | `#0F172A` | `#E8EFF7` | Títulos, valores principais, células primárias |
| **Texto secundário** | `text.secondary` | `#475569` | `#A7B8CC` | Subtítulos, labels, cabeçalhos de tabela, metadados |
| **Texto desabilitado** | `text.disabled` | `#94A3B8` | `#6E839C` | Controles inativos e placeholders discretos |
| **Marca / Ação Primária** | `primary.main` | `#0B6E5B` | `#4DD0B5` | 1 CTA principal por tela, seleção ativa, ring de foco |
| **Hover Primário** | `primary.dark` | `#085747` | `#36B89E` | Hover/active da ação primária |
| **Fundo Tonal Primário** | `primary.light` | `#E6F4F0` | `#153B38` | Item ativo do menu, seleção suave de linha/meio |
| **Sucesso / Recebido** | `success.main / light` | `#157347` / `#E7F6EE` | `#6AD49F` / `#16382E` | Faturada, Confirmada, Ativo, Pago, Caixa aberto |
| **Atenção / Pendente** | `warning.main / light` | `#B45309` / `#FEF3E1` | `#F0B96B` / `#3E311E` | Estoque baixo, Pendente, Parcialmente paga |
| **Erro / Crítico / Vencido** | `error.main / light` | `#C62828` / `#FDECEC` | `#F48C94` / `#42252F` | Vencida, Estoque zerado/negativo, Cancelada, ações destrutivas |
| **Informativo / Rascunho** | `info.main / light` | `#2558C9` / `#EBF1FE` | `#84B6F7` / `#1B3350` | Rascunho, Aberta, Parcial, avisos contextuais |

> **Regra de Cor no PDV:** A barra superior de comandos abandona o arco-íris de 5 cores saturadas (`UX-ARG-017`) e adota `bg.subtle` + `border.control` com badge de tecla em alto contraste (`F3`, `F5`, `F7`, `F8`, `F9`, `F10`). Apenas **`F2 Finalizar venda`** recebe verde sólido (`primary.main` / `success.main`) e as ações de cancelamento (`F4`, `F6`) usam texto/ícone discreto em `error.main` com hover tonal suave (`error.light`), nunca vermelho sólido berrante em repouso.

### 3.3 Tipografia e Hierarquia (Escala Fixa de ERP)

- **Família única:** `Inter, -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, system-ui, sans-serif` (sem fontes display decorativas).
- **Números financeiros e contadores:** `font-variant-numeric: tabular-nums` obrigatório em KPIs, preços, quantidades, subtotais, datas, códigos e paginação.
- **Escala tipográfica compacta (ratio ~1.18, fixa em `px`/`rem`, sem `clamp` fluido):**

| Papel | Tamanho | Peso | Line-Height | Aplicação |
|---|---:|---:|---:|---|
| `display.pdv` | `36px` | 800 | `1.15` | Exclusivo para **Total da venda** no PDV e Pagamento |
| `h1` (título único da página) | `24px` | 700 | `1.25` | `PageHeader` (reduzido de `32px` para economizar altura em `1366×768`) |
| `kpi.value` | `22px` | 700 | `1.2` | Valores de `KpiCard` (Dashboard e Financeiro) |
| `h2` (seção / modal) | `17px` | 600 | `1.3` | Títulos de cards de seção, `CadastroDialog` e `DetailDrawer` |
| `subtitle` / `table.primary` | `14px` | 600 | `1.4` | Nome do produto/cliente/fornecedor na tabela, labels de aba |
| `body` | `14px` | 400 | `1.45` | Textos de formulário, descrições, células padrão |
| `table.head` / `label` | `12.5px` | 600 | `1.35` | Cabeçalhos de tabela e labels de filtro (*Sentence case*, nunca ALL-CAPS) |
| `caption` / `meta` | `12px` | 400/500 | `1.4` | Metadados secundários (marca · categoria, parcelas, ajuda de campo) |

### 3.4 Espaçamentos, Densidade, Bordas, Superfícies e Iconografia

- **Grade de 4px / 8px:** espaçamento vertical padrão entre blocos de página reduzido de `20px` (`spacing={2.5}`) para **`16px` (`spacing={2}`)** e padding do `<main>` calibrado para `{ xs: 1.5, sm: 2, md: 2.5 }` (`12px / 16px / 20px`), liberando **+48px a +72px de área útil** em notebooks `1366×768`.
- **Dois modos de densidade explícitos:**
  - `comfortable` (padrão de gestão): linha de tabela `46px`, input `40px` (`small` no filtro `38px`, formulário `42px`).
  - `compact` (PDV, Contas a Pagar/Receber, Estoque denso): linha de tabela `40px`, cabeçalho `38px`, padding de célula `8px 12px`.
- **Bordas e Elevações (Flat Instrumental):**
  - Raios padronizados: controles/botões/inputs **`6px`** (acabando com o conflito atual onde `outlined` virava pílula `999px` enquanto `contained` era `6px`!), superfícies/cards/tabelas **`8px`**, modais/drawers **`10px`**, chips/badges **`999px`**.
  - Superfícies em repouso: **borda `1px solid border.subtle` + sombra `none`** (superfície plana limpa); elevação (`0 8px 24px rgba(15,23,42,.10)`) reservada **exclusivamente** a elementos flutuantes (modais, drawers, dropdowns e popovers).
- **Iconografia:** Manter exclusivamente `@mui/icons-material` na família **`Rounded`** (`20px` em navegação/botões, `18px` em ações de tabela/adornments), sempre com `aria-hidden="true"` quando acompanhados de texto.

### 3.5 Navegação, Cabeçalhos, Responsividade, Acessibilidade e Feedback

- **Menu Lateral (Sidebar Única 1-Clique):**
  - **Desktop expandido (`244px`, integrado à borda esquerda sem margem flutuante de 8px que roubava espaço):** 1 coluna única com logo `NOVEXA`, botão de destaque `Abrir PDV`, e grupos em acordeão leve revelando subitens em **1 clique** (fim da duplicação de ícones `56px + 208px` e do 3º painel de `528px`!).
  - **Desktop recolhido (`64px`):** rail compacto somente ícones com tooltip + popover sob demanda; preferência persistida em `novexa-menu-fixed`.
  - **Mobile (`< 600px`):** zero rail lateral fixo (ganho imediato de **`+72px` de largura útil**); usa botão menu no `AppHeader` (abrindo Drawer completo) + **Bottom Navigation Bar** fixa de `56px` com 4 atalhos de polegar (`Início`, `PDV`, `Produtos`, `Mais`).
- **Cabeçalho Global + Cabeçalho de Página (Fim do Duplo `<h1>`):**
  - `AppHeader` enxuto de **`52px`** com Breadcrumb navegável (`Financeiro / Contas a Receber`), pílula de status do Caixa (`Caixa aberto · #1` clicável), Empresa/Usuário, seletor rápido de Tema (ícone 1-clique ou popover) e Sair.
  - `PageHeader` com o **único `<h1>` (`24px`)** da página, subtítulo curto em 1 linha e ações alinhadas à direita (`1` botão primário `contained` + no máximo `2` secundários `outlined`).
- **Acessibilidade (WCAG 2.2 AA) & Feedback:**
  - `outline: 2px solid primary.main; outlineOffset: 2px` em `:focus-visible` tanto no Claro quanto no Escuro (hoje `theme.ts:55` aplica só no escuro!).
  - Alvos mínimos `≥ 36×36px` em desktop (`pointer: fine`) e `≥ 44×44px` em touch (`pointer: coarse`), zero controles `< 24×24px`.
  - Transições restritas a `150ms–200ms` em `background-color`, `border-color`, `opacity`, `transform`, respeitando `@media (prefers-reduced-motion: reduce)`.
  - `Skeleton` estrutural em carregamento inicial; `aria-live="polite"` em notificações e validações; reticências tipográficas `…`.

---

## 4. Evolução do Design System (Resumo Executivo)

> Especificação detalhada dos 15 componentes/padrões e contratos de migração segura em [design-system-spec.md](./design-system-spec.md).

- **Decisão técnica e econômica:** **Manter React 19 + TypeScript + MUI 9 (`@mui/material`)**. A substituição da biblioteca traria alto custo e risco de regressão nos 29 consumidores de `AppTable`, nos 16 de `CadastroDialog` e na suíte de testes existentes. O ganho visual e operacional vem de **governança de tokens reativos**, **unificação de primitivos** e **correção dos overrides do tema**.
- **Pilares da evolução sem ruptura:**
  1. **Tema reativo + `ptBR`:** `theme/tokens.ts` + `createNovexaTheme` com `ptBR` de `@mui/material/locale` + remoção de cores literais em `layoutTokens.ts` (`TEC-002`).
  2. **Botões coerentes:** remover `borderRadius: 999` de `MuiButton.outlined` em `theme.ts:78` — todos os botões usam `6px`, preservando `999px` para Chips/Badges.
  3. **`KpiCard` + `StatusChip` canônicos:** eliminar as 4 variações de cards e os 3 tipos concorrentes de chips (incluindo `CONFIRMADA`, `RASCUNHO`, `PARCIALMENTE_PAGA`, `NEGATIVO`).
  4. **`AppTable` 2.0 aditivo:** `stickyActions` à direita por padrão quando houver overflow, `obterRotuloAcessivel` por linha, suporte opcional a `renderMobileCard`, e migração de `Empresa`/`FormasPagamento` para `PageFilters`.
  5. **Superfícies disciplinares:** `CadastroDialog` para criar/editar; `DetailDrawer` para consultar/extrato/histórico; `CampoDataPtBr` padronizando `dd/mm/aaaa`.

---

## 5. Propostas Visuais e Referências de Interface (Wireframes Estruturais)

### 5.1 Shell Global + Listagem Padrão em Notebook `1366×768` (Sem Corte de Ações)

```text
+----------------------+---------------------------------------------------------------------------+
| [N] NOVEXA           | Financeiro / Contas a Receber         [● Caixa #1] [Novexa UX · AS] [☀] [→|
|----------------------|---------------------------------------------------------------------------+
| [ + Abrir PDV  F2 ]  | Contas a Receber                                   [↻] [ + Nova conta ]  |
|                      | Acompanhe vencimentos e registre baixas parciais ou totais.               |
|  ▪ Visão geral       |                                                                           |
|  ▾ Vendas & Canais   | +-----------+ +-----------+ +-----------+ +-----------+ +---------------+ |
|      PDV             | | Vencidas  | | Em 7 dias | | Em 30 dias| | Em aberto | | Recebido mês  | |
|      Central Vendas  | | R$ 12,00  | | R$ 0,00   | | R$ 10,90  | | R$ 22,90  | | R$ 12,00      | |
|      Análise Vendas  | | 1 conta   | | 0 contas  | | 1 conta   | | 2 contas  | | 1 recebimento | |
|      Loja Virtual    | +-----------+ +-----------+ +-----------+ +-----------+ +---------------+ |
|  ▾ Catálogo & Estoque| +-----------------------------------------------------------------------+ |
|      Produtos        | | [🔍 Buscar cliente, documento ou descrição...] [Status ▾] [⚙ Filtros] | |
|      Saldo Estoque   | +-----------------------------------------------------------------------+ |
|      Entradas        | | Cliente / Doc       | Descrição      | Venc.    | Status   | Saldo  | Ações* |
|      Fornecedores    | |---------------------+----------------+----------+----------+--------+--------|
|  ▪ Clientes          | | UX03 Cliente Corp.  | Venda #3 (1/3) | 24/11/26 | ● Vencida|R$ 12,00|[Receber]⋮|
|  ▾ Financeiro        | | CPF/CNPJ —          | Venda a prazo  |          |          |        |        |
|      Caixas          | | UX03 Cliente Corp.  | Venda #3 (2/3) | 12/12/26 | ● Receb. |R$ 0,00 | [Ver]  ⋮|
|      Contas & Saldos | | UX03 Cliente Corp.  | Venda #3 (3/3) | 01/01/27 | ● Pend.  |R$ 10,90|[Receber]⋮|
|      Contas a Pagar  | +-----------------------------------------------------------------------+ |
|    ▸ Contas a Receber|  1–3 de 3                                          Itens: [25▾]  [<] [>]  |
|      Cartões         | (* Coluna Ações sticky right: sempre visível mesmo em 1024px / 1366px)    |
|----------------------|---------------------------------------------------------------------------+
|  ⚙ Configurações  [◂]|
+----------------------+
```
*Ganhos concretos:* `244px` de sidebar (vs `280px` + `264px` overlay), `52px` de header sem duplo `<h1>`, **1 clique** para qualquer rota e **100% das ações visíveis em `1366×768`**.

### 5.2 Console PDV — Desktop (Calmo, Foco no Leitor e no Total) e Mobile (Carrinho em 1º Plano)

```text
DESKTOP (1366×768 / 1440×900 — 100dvh sem rolagem da página):
+--------------------------------------------------------------------------------------------------+
| [PDV] Novexa · Novexa UX Teste · Operador Sintetico · Sessão #1         [Limpar F6] [← Voltar]  |
+--------------------------------------------------------------------------------------------------+
| [F5 Produto] [F3 Qtd] [F7 Desconto] [F8 Cliente] [F9 Obs.] [F10 Entrega] | [F4 Rem. Item]       |
|  (superfície neutra bg.subtle + badges de tecla; zero arco-íris saturado)                       |
+------------------------------------------------------------------+-------------------------------+
| [🔍 Código de barras, código interno ou nome...] [Ctrl+B Busca]  | RESUMO · 2 itens              |
|  Qtd: [ 1 ]  Unitário: R$ 25,90          [ + Adicionar ]         | Cliente: Consumidor  [F8 ✎]  |
|------------------------------------------------------------------|-------------------------------|
| #  | Produto               | Quantidade     | Unit.    | Subtot. | Subtotal            R$ 29,30  |
| 01 | Cafe torrado 500 g    | [-] [ 1 ] [+]  | R$ 25,90 | R$ 25,90| Desconto             R$ 0,00  |
| 02 | Agua mineral 1 L      | [-] [ 1 ] [+]  | R$ 3,40  | R$ 3,40 | Taxa entrega         R$ 0,00  |
|                                                                  |-------------------------------|
|                                                                  | TOTAL DA VENDA                |
|                                                                  | R$ 29,30                      |
|                                                                  |                               |
|------------------------------------------------------------------| [ 🛒 Finalizar venda  (F2) ]  |
| Item selecionado: Agua mineral 1 L · UX03-003 · LT · Enter add  |  (Único bloco verde sólido!)  |
+------------------------------------------------------------------+-------------------------------+

MOBILE (390×844 — sem grade F2..F9, carrinho imediatamente visível):
+-----------------------------------------+
| [←] PDV · Sessão #1           [⋮ Mais]  |  <- Mais: Cliente, Desconto, Entrega, Obs., Limpar
|-----------------------------------------|
| [🔍 Buscar ou ler código...] [Busca]    |
|-----------------------------------------|
| 01 Cafe torrado 500 g        R$ 25,90   |  <- Itens do carrinho visíveis SEM rolar!
|    [-] [ 1 ] [+]  UN              [🗑]  |
| 02 Agua mineral 1 L           R$ 3,40   |
|    [-] [ 1 ] [+]  LT              [🗑]  |
|-----------------------------------------|
| Total (2 itens)   R$ 29,30  [ Pagar → ] |  <- Rodapé fixo na zona do polegar
+-----------------------------------------+
```

### 5.3 Login Contemporâneo (100% Compatível Claro/Escuro, Zero Controles Mortos)

```text
DESKTOP (1440×900 — sem gradient-text, sem "Compras", sem checkbox/links mortos):
+------------------------------------------+------------------------------------------+
|  [N] NOVEXA  ERP & PDV                   |                                          |
|                                          |          [N] NOVEXA                      |
|  Gestão simples no balcão                |          Acesso ao sistema               |
|  e controle real do seu caixa.           |          Entre com seu CPF e senha.      |
|                                          |                                          |
|  Operação diária integrada para          |          CPF                             |
|  mercearias, padarias e conveniências:   |          [ 000.000.000-00              ] |
|                                          |                                          |
|   ✓ PDV rápido por leitor e atalhos      |          Senha        (link só se ativo) |
|   ✓ Estoque e entradas de mercadoria     |          [ Digite sua senha         👁 ] |
|   ✓ Caixa, contas a pagar e receber      |                                          |
|   ✓ Controle multiusuário por perfil     |          [      Acessar sistema →      ] |
|                                          |                                          |
|  Ambiente seguro · Dados em nuvem        |   Precisa redefinir o acesso? Fale com   |
|  (oculto em < 900px para zero scroll)    |   o administrador da sua loja.           |
+------------------------------------------+------------------------------------------+
```

### 5.4 Cadastro de Produto — Aba 1 "Essencial" (1 Tela para 85% dos Cadastros)

```text
+---------------------------------------------------------------------------------+
| Novo produto                                                                [✕] |
| [ Essencial ]  [ Classificação & Detalhes ]  [ Fornecedores ] [ Kit ] [ Fiscal ]|
|---------------------------------------------------------------------------------|
|  Nome do produto *                                      +---------------------+ |
|  [ Ex.: Refrigerante cola lata 350 ml             ]     |                     | |
|                                                         |  Adicionar foto     | |
|  Preço de venda (R$) *     Unidade *    Preço de custo  |  JPG/PNG até 10 MB  | |
|  [ R$ 5,50           ]     [ UN   ▾]    [ R$ 3,10     ] |                     | |
|                                                         +---------------------+ |
|  Código de barras (EAN)    Código interno               Estoque mínimo          |
|  [ 789...            ]     [ Automático          ]      [ 12,000    -  + ]      |
|                                                                                 |
|  [✓] Controlar estoque deste produto   [✓] Produto ativo                        |
|---------------------------------------------------------------------------------|
|                                                    [ Cancelar ] [ Cadastrar ]   |
+---------------------------------------------------------------------------------+
```
*Benefício operacional:* cadastrar um produto de varejo cai de **2 abas obrigatórias + 6 cliques** para **1 tela única sem trocar de aba**.

---

## 6, 7, 8 e 9. Backlog, Divisão Argon × Codex, Dependências e Critérios de Aceitação

> A matriz completa das **24 tarefas (`TASK-UX-01` a `TASK-UX-24`)**, distribuição **Argon × Codex**, regras anti-conflito de branches, diagrama Mermaid de dependências e critérios de aceitação detalhados estão em [planejamento-paralelo-backlog.md](./planejamento-paralelo-backlog.md) e por domínio em [evolucao-por-dominio.md](./evolucao-por-dominio.md).

Resumo da governança paralela:
- **Onda 0 (Pré-requisito técnico — Codex em paralelo à aprovação visual):** corrigir smoke E2E (`TEC-007`), estabilizar runner de testes isolado (`TEC-008`) e reavaliar `npm audit` (`TEC-009`).
- **Onda 1 — Primeira Entrega Visual (Piloto V0 — Argon + revisão Codex):** Fundação de Tokens Reativos (`TEC-002`) + Login Claro/Escuro + Shell Unificado (Sidebar 1-clique + `AppHeader` sem duplo `<h1>` + Mobile sem rail fixo) + Dashboard Operacional com `KpiCard` e titularidade do caixa.
- **Onda 2 — Segurança Operacional & `AppTable` 2.0 (Argon + Codex):** Prioridade operacional de pagamento no PDV (`UX-ARG-003`), orientação no bloqueio de caixa (`UX-ARG-002`), `AppTable` `sticky right` + compactação das 8 tabelas cortadas (`UX-ARG-004`), `StatusChip` completo (`UX-ARG-011`), recorte de UI do `OPERADOR` (`UX-ARG-005`).
- **Onda 3 — Cadastros Ágeis, Estoque & Financeiro Coeso:** Reorganização de `ProdutoForm` (Aba 1 Essencial) após modularização pelo Codex (`TEC-004`/`UX-ARG-018`), `ClienteForm` PF-first + ViaCEP (`UX-ARG-019`), desacoplamento de `Fornecedores`/`Loja Virtual`, padronização Modal vs Drawer (`UX-ARG-013`), Fechamento de Caixa progressivo (`UX-ARG-020`) e URL state (`UX-ARG-026`).
- **Onda 4 — Modernização Visual do PDV, Mobile Universal e Performance:** Barra de comandos calma + `F10 Entrega` + PDV Mobile focado no carrinho (`UX-ARG-017`/`UX-ARG-025`), cards mobile em `AppTable` (`UX-ARG-022`), `CampoDataPtBr` (`UX-ARG-023`) e otimização de chunk/bundle (`TEC-006`).

---

## 10. Recomendação da Primeira Entrega Visual Concreta (Piloto V0)

Para validar a nova linguagem visual rapidamente com o Product Owner **sem assumir risco de regressão em PDV, Estoque ou Financeiro**, recomenda-se iniciar a implementação pelo **Piloto V0 — "Fundação Visual, Login, Shell e Dashboard"**:

### Escopo Fechado do Piloto V0
1. **Fundação de Tokens & Tema (`theme/tokens.ts`, `theme/theme.ts`, `layoutTokens.ts`):** tokens semânticos Claro/Escuro reativos (`TEC-002`), `ptBR` locale no MUI (`UX-ARG-029`), botões coerentes (`6px`), foco visível global, `KpiCard` único (`UX-ARG-014`) e `StatusChip` completo (`UX-ARG-011`).
2. **Tela de Login (`pages/Login/Login.tsx`, `Login.css`):** 100% compatível com Claro e Escuro (`UX-ARG-001`), remoção do `gradient-text`, remoção dos 3 controles mortos, correção dos chips e mobile sem rolagem institucional (`UX-ARG-008`).
3. **Shell Unificado (`Sidebar.tsx`, `AppHeader.tsx`, `MainLayout.tsx`, `PageHeader.tsx`):** Sidebar única 1-clique (`244px / 64px` sem rail duplicado nem 3ª coluna de `528px` — `UX-ARG-006`), `AppHeader` de `52px` com breadcrumb + fim do duplo `<h1>` (`UX-ARG-007`), e mobile sem faixa fixa de `72px` (`UX-ARG-024`).
4. **Dashboard Operacional (`pages/Dashboard/Dashboard.tsx`):** adoção do `KpiCard` unificado, exibição do titular da sessão aberta no card `Caixa operacional` com CTA coerente (`UX-ARG-002`), e fetch paralelo `Promise.allSettled` (`UX-ARG-034`).

### Por que este é o melhor Piloto?
- **Máximo impacto visual percebido** já na primeira revisão: transforma o Login, o contorno de todas as 21 telas e a tela inicial do produto.
- **Zero risco em transações críticas:** não altera `pdv.ts`, `PagamentoVendaDialog`, `AppTable` (28 consumidores), `ProdutoForm` nem contratos REST.
- **Serve de referência viva (Golden Visual Reference):** depois de aprovado pelo Product Owner em `1440×900`, `1366×768`, `1024×768` e `390×844` (Claro e Escuro), todas as Ondas 2, 3 e 4 apenas herdam e replicam os tokens e primitivos já aprovados.

### Critérios Objetivos de Aprovação do Piloto V0
- [ ] `npm run build` e `npm run lint` (0 erros) aprovados na worktree.
- [ ] Testes existentes de `sidebar`, `layout`, `dark-mode` e `smoke` E2E (após `TEC-007/008`) 100% verdes.
- [ ] Contraste WCAG AA (`≥ 4,5:1`) comprovado no Login e Dashboard nos temas Claro e Escuro.
- [ ] Exatamente `1` elemento `<h1>` em todas as rotas internas autenticadas.
- [ ] Zero overflow horizontal da página em `1440×900`, `1366×768`, `1024×768` e `390×844`.
- [ ] Navegação de qualquer módulo alcançável em **1 clique** no desktop expandido.
- [ ] Comparativo visual antes/depois (screenshots) aprovado pelo Product Owner.

---

## 11. Riscos, Limitações e Skills Aplicadas

### 11.1 Riscos Principais e Mitigações
1. **Conflito de edição simultânea em arquivos centrais:** `theme.ts`, `AppTable.tsx`, `Sidebar.tsx` e `navigation.tsx` são tocados por múltiplas frentes. **Mitigação:** ownership exclusivo por lote (Argon e Codex nunca editam o mesmo arquivo na mesma onda; cada lote integra em `integration/ux-evolution` antes do próximo fast-forward).
2. **Quebra silenciosa nos 28 consumidores de `AppTable` (`TEC-003`):** **Mitigação:** manter assinatura 100% retrocompatível na Onda 2, adicionar props opcionais e só remover props `@deprecated` após migrar `Empresa` e `FormasPagamento`.
3. **Regressão de memória muscular e testes do PDV (`TEC-005`):** **Mitigação:** congelar atalhos `F2`–`F9`, `Ctrl+B`, ciclo de foco `Busca ↔ Quantidade` e cálculos em centavos de `pdv.ts`, validando toda a bateria `frontend/tests/pdv*.test.mjs` antes de cada merge.
4. **Decisão pendente de produto sobre permissões do `OPERADOR` (`UX-ARG-005`):** **Mitigação:** validar com o Product Owner a tabela exata de rotas visíveis/ocultas para `OPERADOR` antes de codificar o filtro de menu, mantendo o backend como autoridade única de autorização.
5. **Segurança da cadeia e de sessão (`TEC-001`, `TEC-009`):** `npm audit` segue inconclusivo sem acesso ao registry e a mudança de `localStorage` para cookies `HttpOnly` exige alteração coordenada no backend (fora do escopo puramente visual).

### 11.2 Limitações desta Etapa
- Não foi executada nova bateria de navegador nesta etapa (reaproveitadas integralmente as evidências das Etapas 03.2 e 03.3, conforme diretriz de eficiência).
- O módulo `Devoluções` (`/devolucoes`) permanece atrás da feature flag `VITE_DEVOLUCOES_ATIVADAS`, sendo planejado para herdar automaticamente `AppTable 2.0`, `PageHeader` e `StatusChip`.
- Nenhuma biblioteca foi adicionada ou atualizada (`package.json` intocado).

### 11.3 Skills Efetivamente Utilizadas na Etapa 04.1
- **`impeccable`** (`reference/operate.md`, `reference/shape.md`): definição de modo *Operate*, escala tipográfica fixa, contenção cromática, disciplina de densidade e estruturação do brief visual sem código.
- **`frontend-design`**: concepção da direção visual *"Precisão de Balcão"*, rejeição de clichês genéricos de IA, wireframes estruturais em ASCII e diretrizes de microcopy orientada ao lojista.
- **`web-design-guidelines`**: critérios obrigatórios de foco `:focus-visible`, semântica `<h1>` único, alvos de toque, URL state, `tabular-nums`, localização pt-BR e `prefers-reduced-motion`.
- **`vercel-react-best-practices`**: planejamento de eliminação de waterfall no `Dashboard.tsx` (`async-parallel`), preservação de code splitting/lazy loading (`bundle-dynamic-imports`) sem inflar o bundle de `471 kB`.
- **`vercel-composition-patterns`**: desenho da decomposição de componentes monolíticos (`ProdutoForm`, `Caixa`, `Vendas`) em variantes explícitas e composição via contexto/slots compatível com React 19.
