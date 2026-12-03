# Especificação da Evolução do Design System — Novexa ERP (Etapa 04.1)

Esta especificação detalha como evoluir o Design System existente sobre **React 19.2 + TypeScript 6 + Material UI 9.3 (`@mui/material`)**, preservando 100% dos investimentos já realizados, sem substituir a biblioteca de componentes nem adicionar novas dependências.

---

## 1. Arquitetura de Tokens Reativos (Resolvendo `TEC-002` e `UX-ARG-001`)

### Problema atual confirmado
- `components/layout/layoutTokens.ts` importa `theme` default no topo do módulo e materializa `theme.palette.background.default` e `theme.palette.divider` estaticamente — ficando **congelado na paleta clara** mesmo no modo escuro (`TEC-002`).
- `Login.css`, `Dashboard.tsx` e `Sidebar.tsx` mantêm cores hex literais desconectadas do `ThemeModeProvider`.
- `theme/theme.ts` não passa `ptBR` de `@mui/material/locale` para `createTheme`, gerando labels em inglês (`"Open"`, `"Clear"` — `UX-ARG-029`), e aplica estilo de `:focus-visible` global apenas quando `dark === true`.

### Estrutura alvo em `frontend/src/theme/`
1. **`theme/tokens.ts` (nova fonte única de verdade):**
   - `colorPrimitives`: escala neutra Slate, verde-petróleo Novexa e semânticos.
   - `semanticPalettes`: objetos `light` e `dark` com superfícies (`canvas`, `surface`, `subtle`, `elevated`, `input`, `tableHead`), bordas (`subtle`, `control`, `strong`), textos e estados (`hover`, `selected`, `focusRing`).
   - `pdvSemanticTokens`: variante calma para barra de comandos neutra + destaque exclusivo de `confirmacao` (`F2 Finalizar`).
   - `densityTokens`: constantes puras (números/spacing, **sem cores**) para `comfortable` e `compact`.
2. **`theme/theme.ts`:**
   - `createTheme(options, ptBR)` importando `ptBR` de `@mui/material/locale`.
   - `MuiCssBaseline`: aplicar `colorScheme: mode` no `<html>`/`body` e `:focus-visible` consistente **tanto no Claro quanto no Escuro** (`2px solid primary.main`, `outlineOffset: 2`).
   - `MuiButton`: **remover `borderRadius: 999` de `outlined`** (`theme.ts:78`); unificar todos os botões em `borderRadius: 6px`, `minHeight: 38px` (`sizeSmall: 34px`, touch coarse `44px`).
   - `MuiPaper` / `MuiCard`: `borderRadius: 8px`, `boxShadow: "none"` em `variant="outlined"`, elevação reservada a `Dialog`, `Drawer`, `Menu`, `Popover` e `Autocomplete` paper.
3. **`components/layout/layoutTokens.ts` (migração segura):**
   - Remover `import theme from "../../theme/theme"` (linha 1) e remover `headerBg` / `borderColor` materializados estaticamente (linhas 51 e 55), substituindo nos consumidores por chaves semânticas MUI (`"background.default"`, `"divider"`, `theme => ...`).
   - Manter apenas métricas dimensionais puras (`sidebar: { expandida: 244, recolhida: 64 }`, `header: { altura: 52 }`, `radius`, `spacing`, `form`), garantindo compatibilidade com os testes existentes durante a transição.

---

## 2. Especificação dos 15 Componentes e Padrões Base

### 2.1 `AppTable` (`components/ui/AppTable.tsx` — 29 refs TSX · Risco Alto)
- **Estratégia:** Evolução **estritamente retrocompatível** (nenhum dos 28 consumidores quebra ao atualizar o componente).
- **Novas capacidades (aditivas):**
  1. **Coluna `Ações` fixa à direita (`stickyActions?: boolean`, default `true`):** aplica `position: "sticky", right: 0, zIndex: 2, bgcolor: "background.paper"` (e `tableHead` no cabeçalho) com borda esquerda sutil `1px solid divider` e sombra suave quando o container possui overflow horizontal — garante visibilidade permanente de `Pagar`, `Receber`, `Editar` em `1366×768` e `1440×900` (`UX-ARG-004`).
  2. **Rótulo acessível contextual por linha (`UX-ARG-028`):** em `AcaoTabela<T>`, adicionar `obterAriaLabel?: (linha: T) => string` (fallback seguro para `tooltip ?? rotulo` nos consumidores ainda não migrados).
  3. **Prioridade responsiva de colunas (`prioridade?: "essencial" | "tablet" | "desktop"`):** permite ocultar colunas secundárias automaticamente em `< 900px` / `< 1200px` sem precisar reescrever a tabela por página.
  4. **Modo Card Mobile integrado (`renderMobileCard?: (linha: T) => ReactNode`):** quando informado e em `breakpoints.down("sm")`, substitui a tabela horizontal por lista vertical de cards mantendo o mesmo `EmptyState`, `LoadingState` e `TablePagination` (`UX-ARG-022`).
  5. **Skeleton de linhas (`carregando`):** exibir 5 linhas de `Skeleton` tabular na altura real da tabela em vez de apenas 1 spinner centralizado.
  6. **Limpeza controlada (`TEC-003`):** migrar primeiro `Empresa.tsx` e `FormasPagamento.tsx` para `PageFilters`; somente em lote posterior remover as props `@deprecated` `busca` e `filtros`.

### 2.2 `PageHeader` (`components/ui/PageHeader.tsx` — 21 refs TSX · Risco Baixo/Médio)
- **Função:** Único detentor do `<h1>` semântico da página (`UX-ARG-007`).
- **Ajustes:**
  - Reduzir `fontSize` do `<h1>` de `32px` para **`24px`** (`fontWeight: 700`, `lineHeight: 1.25`), alinhando o ERP à densidade *Operate* e eliminando a sobrescrita local de `28px` em `CentralVendas.tsx:104`.
  - Limite visual de ações: **1 `acaoPrincipal` (`variant="contained"`)** + até **2 `acoesSecundarias` (`variant="outlined"`)**; ações excedentes devem ir para um botão `Mais ações ▾`.
  - Suporte opcional a `badge?: ReactNode` ao lado do título (ex.: contador de registros ou status da sessão).

### 2.3 `PageFilters` (`components/ui/PageFilters.tsx` — 20 refs TSX · Risco Médio)
- **Função:** Barra unificada de pesquisa, filtros rápidos e divulgação progressiva (`Mais filtros`).
- **Ajustes:**
  - Adicionar botão nativo de **limpar busca (`✕`)** com `aria-label="Limpar pesquisa"` quando `busca.valor` não estiver vazio.
  - Suportar slot opcional `filtrosAvancados?: ReactNode` com botão padronizado `Filtros` + contador numérico de filtros ativos (ex.: `Filtros (2)`), substituindo implementações manuais divergentes de `Collapse` em `ContasPagar`, `ContasReceber` e `ContasFinanceiras`.
  - Integrar visualmente a borda inferior com `AppTable` (`PageContainer` já faz isso com `:has(+ [data-app-table])` — preservar e estender para quando há `ClassificacaoProdutoCampos` entre eles em `Produtos.tsx`).

### 2.4 `AppHeader` (`components/layout/AppHeader.tsx` — 2 refs · Risco Alto)
- **Função:** Barra superior global compacta (`altura: 52px`, redução de 12px frente aos `64px` atuais).
- **Ajustes:**
  - **Remover `component="h1"`** (`UX-ARG-007`): substituir por `<nav aria-label="Navegação estrutural">` exibindo breadcrumb limpo (ex.: `Financeiro › Contas a Receber`; no Dashboard, saudação discreta sem emoji ou nome da empresa).
  - **Mobile (`< 600px`):** exibir botão hambúrguer (`44×44px`) à esquerda para abrir o Drawer de navegação.
  - **Pílula operacional no topo direito (Desktop):** indicador discreto de sessão de caixa própria (`● Caixa #1` ou `Caixa fechado`) com link direto para `/financeiro/caixas`, nome da empresa/usuário, **seletor compacto de tema** (liberando espaço no rodapé da Sidebar!) e botão `Sair`.

### 2.5 `Sidebar` (`components/layout/Sidebar.tsx` — 2 refs · Risco Alto)
- **Função:** Navegação principal em **1 coluna única (`244px` expandida / `64px` recolhida)** sem margem flutuante dupla (`UX-ARG-006`).
- **Ajustes:**
  - **Fim da coluna duplicada e do 3º painel (`528px`):** no estado expandido, exibe logo `NOVEXA`, CTA primário `Abrir PDV` e grupos em acordeão compacto com subitens acessíveis em **1 clique** (grupo da rota atual permanece aberto automaticamente).
  - **Modo recolhido (`64px`):** somente ícones `40×40px` com tooltip; clicar num grupo abre popover lateral compacto alinhado ao ícone.
  - **Rodapé enxuto:** apenas `Configurações` (filtrado por perfil) e botão `Recolher menu ◂` (mais limpo que switch + 3 toggle buttons de tema no rodapé).
  - **Mobile (`< 600px`):** `Sidebar` vira `Drawer` temporário acionado pelo `AppHeader` + **Bottom Bar** fixa de `56px` (`Início`, `PDV`, `Produtos`, `Menu`), devolvendo `72px` horizontais ao conteúdo (`UX-ARG-024`).
  - **Filtragem por perfil:** aceitar mapa de visibilidade baseado em `sessao.perfil` (`UX-ARG-005`), sem duplicar lógica de segurança do backend.

### 2.6 `CadastroDialog` (`components/ui/CadastroDialog.tsx` — 16 refs · Risco Médio/Alto) e Novo `DetailDrawer`
- **Convenção definitiva de superfícies (`UX-ARG-013`):**
  - **`CadastroDialog`** (Modal centralizado `compact: 600px` | `full: 920px`, `fullScreen` em `< 600px`): obrigatório para **criação e edição** de entidades (`Produto`, `Cliente`, `Fornecedor`, `Conta a Pagar`, `Conta a Receber`, `Conta Financeira`, `Usuário`, `Empresa`, `Forma de Pagamento`, `Categoria`, `Marca`).
  - **`DetailDrawer`** (novo wrapper padronizado em `components/ui/DetailDrawer.tsx`, `anchor="right"`, largura `{ xs: "100%", sm: 520 }` ou `640`): obrigatório para **consultas sem sair da listagem** (`Extrato`, `PIX e Cartões`, `Detalhe de Venda`, `Detalhe de Conta`, `Histórico de Estoque`, `Histórico de Sessão`).
- **Ajustes em `CadastroDialog`:** manter `overscrollBehavior: "contain"`, rodapé fixo, `Escape` seguro, `salvando ? "Salvando…" : textoSalvar` e prop opcional `alterado?: boolean` para centralizar a confirmação de descarte de alterações (hoje duplicada em `ClienteForm` e `EmpresaForm`).

### 2.7 Formulários (`CampoTexto`, `CampoDecimal`, `CampoDataPtBr`, `FormActions`)
- Preservar integralmente `CampoTexto` e `CampoDecimal` (`CampoMonetario`, `CampoQuantidade`, `CampoPercentual`) e seus cálculos em `utils/numeroFormulario.ts` (`POS-01`).
- Criar **`CampoDataPtBr.tsx`** (`components/ui/CampoDataPtBr.tsx`): garante entrada e exibição em `dd/mm/aaaa` + calendário acessível independente do locale do SO/navegador (`UX-ARG-023`), convertendo para `YYYY-MM-DD` (America/Sao_Paulo) no contrato da API.
- Unificar **`FormActions.tsx`**: corrigir `"Salvando..."` → `"Salvando…"` (`FormActions.tsx:75`), adotar `variant="text"` ou `outlined` (`6px`) consistente com `CadastroDialog` e incluir `CircularProgress` durante envio.
- Reutilizar `cepService.ts` (ViaCEP já pronto em `EmpresaForm`) em um hook compartilhado `useConsultaCep` consumido por `EmpresaForm`, `ClienteForm` e `FornecedorForm` (`UX-ARG-019`).

### 2.8 Campos de Pesquisa (`useRemoteSearch`, `Autocomplete`, Busca por Coluna)
- Preservar `useRemoteSearch.ts` (debounce + `AbortController` + cancelamento).
- Com `ptBR` no `theme.ts` (`UX-ARG-029`), todos os `Autocomplete` (`ClienteAutocomplete`, `FornecedorAutocomplete`, `ClassificacaoProdutoCampos`) passam a anunciar `"Abrir"`, `"Fechar"`, `"Limpar"` e `"Nenhuma opção"` em português automaticamente.
- Em `AppTable` com `buscaPorColuna`, adicionar dica visual discreta no cabeçalho pesquisável (ícone sutil ou tooltip `"Clique para filtrar por esta coluna"`) para melhorar a descoberta.

### 2.9 Botões e Ações
- **Hierarquia rígida de 3 níveis:**
  1. **Primário (`variant="contained" color="primary"`):** máximo **1 por tela/modal** (ex.: `Novo produto`, `Salvar`, `Finalizar venda`).
  2. **Secundário (`variant="outlined" color="inherit"` ou `primary` com borda `border.control` e raio `6px`):** ações de apoio (`Importar XML`, `Relatório de preços`, `Exportar CSV`, `Cancelar`).
  3. **Terciário (`variant="text"`):** ações auxiliares discretas (`Limpar filtros`, `Atualizar`, `Ver todas`).
  4. **Destrutivo (`color="error"`):** `outlined` ou `text` em listas/menus; `contained color="error"` **apenas** no botão final dentro do diálogo de confirmação.
- **Alvos mínimos (`UX-ARG-027`):** `IconButton sizeSmall` sobe de `32×32px` para **`36×36px`** em desktop (`pointer: fine`) e **`44×44px`** em touch (`@media (pointer: coarse)`). Links de ação textual têm `minHeight: 32px` (nunca `16px`).

### 2.10 Indicadores (`KpiCard` Unificado e `StatusChip` Canônico)
- **`KpiCard` (`components/ui/StatCard.tsx` evoluído mantendo compatibilidade):**
  - Substitui as 4 implementações concorrentes (`StatCard`, `Dashboard.MetricCard`, cards com `borderTop` em Contas a Pagar/Receber/Saldos e `LojaIndicadores` — `UX-ARG-014`).
  - Props: `titulo`, `valor`, `detalhe?`, `icone?`, `tone?: "neutral" | "primary" | "success" | "warning" | "error" | "info"`, `variante?: "default" | "compact"`, `carregando?: boolean`, `erro?: boolean`, `onClick?`.
  - **Remoção do ruído textual:** eliminar o label literal `"Positivo"`/`"Atenção"`/`"Crítico"` que `StatCard.tsx:55` imprimia ao lado do ícone; o tom semântico é comunicado pelo ícone/acento tonal + texto descritivo real do indicador.
- **`StatusChip` (`components/ui/StatusChip.tsx` — `UX-ARG-011`):**
  - Completar o dicionário com **tom + rótulo humano em *Sentence case*** para 100% dos domínios:
    - `success`: `ATIVO`→`Ativo`, `ATIVA`→`Ativa`, `FATURADA`→`Faturada`, `CONFIRMADA`→`Confirmada`, `PAGO`→`Pago`, `PAGA`→`Paga`, `RECEBIDA`→`Recebida`, `LIQUIDADO`→`Liquidado`, `NORMAL`→`Normal`
    - `warning`: `PENDENTE`→`Pendente`, `BAIXO`→`Estoque baixo`, `PARCIALMENTE_PAGA`→`Parcial`
    - `info`: `ABERTA`→`Aberta`, `ABERTO`→`Aberto`, `RASCUNHO`→`Rascunho`, `PARCIAL`→`Parcial`
    - `error`: `VENCIDA`→`Vencida`, `CANCELADO`→`Cancelado`, `CANCELADA`→`Cancelada`, `ZERADO`→`Zerado`, `NEGATIVO`→`Negativo`
    - `neutral`: `INATIVO`→`Inativo`, `INATIVA`→`Inativa`, `SEM CONTROLE`→`Sem controle`

### 2.11 Modais de Confirmação (`ConfirmDialog`)
- Criar wrapper enxuto `components/ui/ConfirmDialog.tsx` para eliminar os `<Dialog>` de confirmação repetidos manualmente em 10+ telas (`Produtos`, `Fornecedores`, `Usuarios`, `ContasPagar`, `ContasFinanceiras`, `EntradasMercadoria`, `Recebiveis`, `MinhaLojaVirtual`).
- Regras: título em forma de pergunta direta (*"Inativar fornecedor?"*), consequência objetiva em 1–2 linhas, foco inicial seguro no botão `Cancelar` em ações destrutivas e bloqueio de fechamento durante `processando`.

### 2.12 Notificações (`AppSnackbar`)
- Padronizar posição (`bottom-right` desktop, `bottom-center` acima da bottom-bar no mobile), `autoHideDuration: 4500`, `variant="filled"` com contraste garantido, `role="status"` / `aria-live="polite"` e verbo espelhado da ação (*"Salvar"* → *"Salvo"*; *"Inativar"* → *"Inativado"*).

### 2.13 Estados Vazios (`EmptyState.tsx`)
- Preservar o componente atual e padronizar **duas variantes de copy**:
  - **Sem registros cadastrados:** explica o propósito + CTA direto (*"Cadastre seu primeiro produto para começar a vender no PDV"* + `[+ Novo produto]`).
  - **Sem resultados para os filtros atuais:** explica que há filtros ativos + botão `[Limpar filtros]` (nunca sugerir cadastrar duplicado quando a busca apenas não encontrou correspondência).

### 2.14 Carregamento (`LoadingState.tsx` e Skeletons)
- Corrigir `"Carregando..."` → `"Carregando…"` (`LoadingState.tsx:16`).
- Usar **`Skeleton` estrutural** (com a mesma geometria dos `KpiCard` e das linhas de `AppTable`) para cargas iniciais de tela, reservando `CircularProgress` pequeno (`16–18px`) apenas dentro de botões `aria-busy` e adornments de busca.

### 2.15 Mensagens de Erro e Orientação
- Seguir a voz operacional do produto (`frontend-design`): **o que aconteceu + como resolver agora**, sem códigos técnicos crus nem desculpas genéricas.
- Todo erro de carregamento de listagem ou indicador exibe `<Alert severity="error">` com ação inline `[Tentar novamente]`, preservando filtros e dados já preenchidos (`POS-03`, `POS-04`).
