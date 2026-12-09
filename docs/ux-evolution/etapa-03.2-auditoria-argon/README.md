# Etapa 03.2 — Auditoria UX/UI, Design System e Experiência Operacional do Novexa ERP (Argon)

- **Agente responsável:** Argon (Product Design, UX/UI, Design System & Usabilidade ERP/SaaS)
- **Data da auditoria:** 02/12/2026
- **Worktree:** `C:\Users\lucas\IdeaProjects\novexa-erp-ux-evolution\argon`
- **Branch / Baseline:** `audit/ux-review` @ `b0c2d01a6544fbae2f07dd99b922b2f0264d891` (`b0c2d01a`)
- **Ambiente exercitado:** Frontend `http://127.0.0.1:5175` · Backend `http://127.0.0.1:8082` · PostgreSQL local `novexa_ux_argon_v82` (Flyway V82)
- **Perfis auditados:** `ADMIN` e `OPERADOR` (autenticação real pelo formulário `/login`, sem injeção de token)
- **Viewports inspecionados:** `1440×900` (Desktop), `1366×768` (Notebook de balcão), `1024×768` (Tablet), `390×844` (Mobile)
- **Temas inspecionados:** Claro (`light`), Escuro (`dark`) e Automático (`auto`)
- **Proveniência metodológica (`impeccable`):** `⚠️ DEGRADED: single-context (auditoria integral multi-superfície de 21 rotas conduzida sequencialmente com inspeção de código + detector determinístico CLI + inspeção real em Chromium via Agent Browser e Playwright)`

---

## 1. Diagnóstico Geral da Experiência Atual

O Novexa ERP possui **fundações funcionais e de engenharia raras em ERPs para pequenos comércios**: regras financeiras íntegras em centavos, proteção contra duplo envio com chaves de idempotência, rascunho persistente no PDV, atalhos de teclado dedicados no caixa (`F2`–`F9`, `Ctrl+B`), tratamento cuidadoso de estados de erro com `retry` sem apagar dados digitados e um conjunto bem pensado de tokens escuros (`darkTokens.ts`) para as telas internas.

Contudo, **a experiência visual, informacional e operacional cresceu por acumulação incremental de entregas isoladas**, resultando hoje em um sistema que exige esforço cognitivo desnecessário, esconde ações primárias fora da área visível mesmo em telas desktop de `1440×900`, expõe dados administrativos sensíveis ao perfil `OPERADOR` e apresenta rupturas severas entre módulos irmãos.

### 1.1 Pontuação Heurística Global (Nielsen — Escala Impeccable 0–4)

| # | Heurística | Nota | Diagnóstico Principal e Caminho para o Próximo Ponto |
|---|---|---:|---|
| 1 | Visibilidade do status do sistema | **2 / 4** | Bons skeletons/loading, mas o Dashboard anuncia `"Caixa aberto"` com CTA `"Vender"` mesmo quando a sessão pertence a outro operador, levando ao bloqueio no PDV (`UX-ARG-002`); `StatusChip` exibe `CONFIRMADA` e `RASCUNHO` na mesma cor cinza neutra (`UX-ARG-011`). |
| 2 | Correspondência entre o sistema e o mundo real | **2 / 4** | Vazam enums técnicos (`CARTEIRA_DIGITAL` em Formas de Pagamento — `UX-ARG-012`), datas em `mm/dd/yyyy` quando o SO/navegador não força locale (`UX-ARG-023`), padrão `Pessoa jurídica` para clientes de varejo (`UX-ARG-019`) e `Cartão de crédito` pré-selecionado antes de Dinheiro/PIX no PDV (`UX-ARG-003`). |
| 3 | Controle e liberdade do usuário | **3 / 4** | Excelente proteção de saída em formulários editados (`EmpresaForm`, `ClienteForm`) e `Escape` nos modais/PDV, porém filtros e abas (`Caixa`, `Dados Bancários`, maioria das listagens) perdem estado ao atualizar/compartilhar URL (`UX-ARG-026`). |
| 4 | Consistência e padrões | **1 / 4** | Maior fragilidade atual: 4 implementações distintas de cards de KPI (`UX-ARG-014`), 3 estilos concorrentes de chips de status (`UX-ARG-011`), mistura arbitrária entre Modal, Drawer lateral e tela inline (`UX-ARG-013`), títulos divergentes na mesma rota (`Contas e saldos` vs `Contas Financeiras` — `UX-ARG-015`) e `PageFilters` vs `AppTable` legado (`UX-ARG-016`). |
| 5 | Prevenção de erros | **2 / 4** | Ótima validação monetária/decimal e confirmações destrutivas, mas pré-selecionar a 1ª forma de pagamento por ordem alfabética (`Cartão de crédito`) no PDV induz erro financeiro em vendas rápidas (`F2 → F2` — `UX-ARG-003`), e o perfil `OPERADOR` vê menus e botões administrativos de toda a empresa (`UX-ARG-005`). |
| 6 | Reconhecimento em vez de memorização | **2 / 4** | Menu lateral exige abrir painel sobreposto para descobrir submódulos (`UX-ARG-006`); tabelas cortam a coluna `Ações` fora da tela em `1440×900` e `1366×768` (`UX-ARG-004`); Estoque usa 4 ícones pequenos sem rótulo textual (`UX-ARG-021`). |
| 7 | Flexibilidade e eficiência de uso | **2 / 4** | PDV tem bons atalhos desktop, mas toda navegação entre módulos no ERP custa no mínimo **2 cliques** mesmo com menu fixado (`UX-ARG-006`); cadastrar um produto simples obriga trocar de aba para informar o preço (`UX-ARG-018`). |
| 8 | Estética e design minimalista | **2 / 4** | Duplicação sistemática de `<h1>` em todas as 18 rotas internas (`AppHeader` + `PageHeader` — `UX-ARG-007`), duplicação simultânea dos 7 ícones na faixa navy + coluna branca da Sidebar (`UX-ARG-006`) e barra de 9 botões arco-íris saturados no PDV (`UX-ARG-017`). |
| 9 | Ajuda para reconhecer, diagnosticar e recuperar-se de erros | **3 / 4** | Mensagens de erro da API e retry preservando dados são exemplares, exceto no bloqueio de abertura de caixa no PDV quando todos os caixas já estão ocupados por outro operador (`UX-ARG-002`) e controles mudos desabilitados no Login (`UX-ARG-008`). |
| 10 | Ajuda e documentação | **2 / 4** | Bons `helperText` nos formulários revisados, mas faltam dicas contextuais de atalhos globais, onboarding de configuração inicial (Ordem de configuração: Conta Financeira → Forma de Pagamento → Caixa → Produto) e suporte real no Login. |
| **Total** | **Design Health Score** | **21 / 40** | **Faixa: Acceptable (52,5%) — Base funcional sólida, mas requer reorganização estrutural de UX/UI antes de escalar adoção.** |

### 1.2 Saúde Técnica de Interface (`impeccable audit` — Escala 0–4)

| # | Dimensão | Nota | Achado Determinante |
|---|---|---:|---|
| 1 | Acessibilidade (A11y) | **2 / 4** | Login ilegível com tema escuro ativo (`UX-ARG-001`), dois `<h1>` por página (`UX-ARG-007`), `aria-label` repetidos sem contexto da linha em tabelas (`UX-ARG-028`), tooltips MUI em inglês (`Open`/`Clear` — `UX-ARG-029`) e alvos `< 24×24px` e `< 44×44px` (`UX-ARG-027`). |
| 2 | Performance de UI | **3 / 4** | Lazy loading por rota em `navigation.tsx` e `AbortController` exemplar; pontos de atenção: cascata sequencial (`waterfall`) no `Dashboard.tsx` (`resumo` → depois `listarVendasPaginado` — `UX-ARG-034`) e bundle principal grande sem divisão de modais pesados. |
| 3 | Temas (Claro / Escuro) | **2 / 4** | Modo escuro interno bem resolvido via `darkTokens.ts`, porém **quebra criticamente a tela `/login`** (`Login.css` mistura cores hex fixas escuras sobre `MuiPaper` escuro — `UX-ARG-001`) e há cores hex hardcoded em `Dashboard.tsx`, `Sidebar.tsx` e `AppTable`. |
| 4 | Design Responsivo | **1 / 4** | **8 de 15 tabelas cortam colunas e ações em `1440×900` e `1366×768`** (`UX-ARG-004`); no mobile (`390×844`), a faixa lateral fixa consome `72px` (18,5% da largura — `UX-ARG-024`), o carrinho do PDV some da primeira dobra (`UX-ARG-025`) e apenas `Contas a Receber` possui lista mobile em cards (`UX-ARG-022`). |
| 5 | Integridade de Implementação | **2 / 4** | Coexistência de 3 gerações visuais distintas: (a) `Login.css` promocional com `gradient-text` detectado pelo `impeccable detect`, (b) telas legadas com filtros acoplados em `AppTable` (`Empresa`, `FormasPagamento`) e (c) telas recentes (`ContasReceber`, `AnaliseVendas`). |
| **Total** | **Audit Health Score** | **10 / 20** | **Faixa: Acceptable (limiar inferior) — Exige unificação de Design System e responsividade estrutural.** |

### 1.3 Avaliação de Carga Cognitiva (`critique-rubric` — 8 Critérios)

- **Falhas identificadas: 5 de 8 (Carga Cognitiva Alta)**
  1. ❌ **Foco único:** Barra superior do PDV exibe 9 botões coloridos de alta saturação competindo com a busca e o CTA `Finalizar venda`.
  2. ❌ **Chunking (≤ 4 itens por grupo):** Fechamento de caixa abre de imediato resumo + conferência + rateio troco/cofre + seleção de cofre + responsável + observação na mesma vista rolável.
  3. ✅ **Agrupamento:** Seções internas de formulários usam títulos e divisores claros.
  4. ❌ **Hierarquia visual:** Duplo cabeçalho (`AppHeader` + `PageHeader`) + abas + barra de filtros + subfiltros consomem 35%–45% da altura útil de um notebook `1366×768` antes da primeira linha de dados.
  5. ❌ **Escolhas mínimas:** Menu e telas exibem todas as áreas financeiras e administrativas mesmo para o perfil `OPERADOR`.
  6. ❌ **Memória de trabalho:** Cadastrar Conta Financeira Bancária ou Entrada de Mercadoria exige abrir `Dados bancários` / `Produtos` em nova aba e lembrar de voltar e clicar em `"Atualizar..."`.
  7. ✅ **Divulgação progressiva parcial:** `Mais filtros` em Contas a Pagar/Receber funciona bem, mas falta o mesmo princípio em Produtos e no Fechamento de Caixa.
  8. ❌ **Padrão consistente:** Cadastros ora abrem em Modal (`Produtos`, `Clientes`, `Contas a Receber`), ora em Drawer lateral (`Contas a Pagar`, `Contas Financeiras`, `Usuários`), ora substituem a tela (`Entradas`, `Ajuste em massa`).

### 1.4 Red Flags por Persona

- ** Dona Marta (Comerciante / Baixa familiaridade tecnológica — Persona Projeto + "Jordan"):**
  - Procura `"Fornecedores"` e cai numa aba dentro de `"Produtos"`; procura `"Formas de pagamento"` no menu `"Financeiro"` e não encontra (está em `"Configurações"`).
  - Em `Contas a Pagar` e `Contas a Receber` no seu notebook `1366×768` (e mesmo em `1440×900`), **não vê o botão `"Pagar"` nem `"Receber"`** porque a coluna `Ações` ficou escondida à direita da tabela sem barra de rolagem visível.
  - Em `Estoque → Saldo`, vê 4 ícones abstratos (`[→`, `→]`, sliders, relógio) sem saber qual dá entrada de nota e qual ajusta perda.
  - Ao cadastrar um cliente do bairro (fiado/entrega), o formulário pede `CNPJ` e `Inscrição estadual` por padrão (`Pessoa jurídica`).
- ** Lucas / Caixa de Balcão (Operador Rápido — Persona Projeto + "Alex"):**
  - Aperta `F2` para finalizar uma venda em dinheiro e o PDV pré-seleciona automaticamente **`UX03 Cartao credito`** por ordem alfabética; um segundo `F2` registra venda no cartão por engano.
  - Quando o gerente deixa a tela em modo escuro e sai do sistema, a tela de Login do próximo turno fica com rótulos `CPF`, `Senha` e logo `NOVEXA` escuros sobre card azul-escuro (quase invisíveis).
  - Quando o gerente entra no Dashboard, vê `"Caixa aberto"` e clica em `"Vender"`, mas fica travado num modal `"Abrir Caixa"` sem caixas disponíveis porque a sessão aberta pertence ao operador.
- ** Sam (Usuário Dependente de Teclado e Leitor de Tela):**
  - Encontra dois `<h1>` idênticos em todas as telas internas.
  - Nos `Autocomplete` de Categoria/Subcategoria/Marca ouve `"Open"` em inglês.
  - Ao navegar pelos botões de `Produtos`, `Fornecedores`, `Vendas` ou `Contas`, ouve dezenas de botões repetidos `"Editar produto"`, `"Visualizar detalhes"`, `"Receber"` sem identificação de qual registro da linha será acionado.
- ** Casey (Gestor no Celular `390×844`):**
  - Perde `72px` laterais fixos em todas as telas; em `Produtos` e `Contas a Pagar` precisa rolar horizontalmente uma tabela de `1214px–1423px` dentro de `284px` úteis; no `PDV` mobile não enxerga os itens adicionados ao carrinho na primeira tela.

---

## 2. Avaliação por Módulo (Notas de 0 a 10)

| Módulo / Domínio | Nota (0–10) | Síntese da Avaliação |
|---|---:|---|
| **Identidade Visual & Design System** | **6,2** | Paleta teal (`#0E7C66`) sobria e adequada ao varejo, `tabular-nums` bem aplicado e bom `darkTokens.ts` interno; perde pontos pela fragmentação de componentes (4 KPI cards, 3 chips, Modal vs Drawer) e `Login.css` desconectado do tema. |
| **Menu Lateral, Shell & Cabeçalhos** | **5,2** | Sidebar flutuante duplica os mesmos 7 ícones em duas colunas simultâneas (`56px + 208px`), exige 2 cliques para qualquer subitem cobrindo `528px` da tela, rouba `72px` fixos no mobile e repete o `<h1>` entre `AppHeader` e `PageHeader`. |
| **Login & Recuperação de Senha** | **4,8** | Quebra severa de contraste quando o tema escuro está salvo (`UX-ARG-001`), 3 controles permanentemente desabilitados no card principal (`Esqueci minha senha`, `Manter conectado`, `Fale com o suporte`), menção ao módulo inexistente `"Compras"` e página institucional extensa abaixo da dobra no mobile. |
| **Dashboard** | **7,2** | Limpo, escaneável, com bons skeletons e alertas acionáveis de estoque. Falha ao omitir o titular da sessão no card `"Caixa operacional"` (induzindo clique em `"Vender"` bloqueado), expor faturamento global ao `OPERADOR` e carregar últimas vendas em cascata (`waterfall`). |
| **PDV (`/pdv`)** | **7,4** | Rápido por teclado/scanner, rascunho resiliente, ótimo modal de pagamento misto e busca avançada (`Ctrl+B`). Penalizado pela pré-seleção alfabética do meio de pagamento (`Cartão` antes de `Dinheiro`/`PIX`), barra superior de 9 cores vibrantes, falta de atalho para `Entrega`, botões `+/-` de `26×28px` e layout mobile que oculta o carrinho. |
| **Central de Vendas & Análise (`/vendas`)** | **7,6** | Um dos módulos mais maduros: expansão inline + modal detalhado, separação clara entre faturamento comercial e liquidação financeira, e boa aba `Análise de vendas` com CSV. Pontos a melhorar: coluna `Itens` exibe `—` até expandir, datas nativas sem máscara pt-BR garantida e botão de ranking escondido como texto solto. |
| **Produtos (`/produtos`)** | **6,0** | Busca por coluna, classificação e upload híbrido WebP robustos, mas a tabela (`minWidth: 1214`) corta `Ações` em `1440×900` e `1366×768`, o modal de 5 abas esconde `Preço de venda` e `Unidade` na Aba 2 (forçando troca de aba em todo cadastro) e hospeda `Fornecedores` indevidamente como aba. |
| **Minha Loja Virtual (`/minha-loja-virtual`)** | **6,8** | Boa clareza de estado vazio e orientação sobre catálogo mestre, mas está alocada erroneamente em `Cadastros` na Sidebar enquanto exibe breadcrumb `Vender > Minha Loja Virtual` e usa cabeçalho/KPIs exclusivos fora do padrão `PageHeader`/`StatCard`. |
| **Clientes (`/clientes`)** | **6,0** | Listagem clara e proteção contra descarte no formulário, porém corta `Situação` e `Ações` em `1440×900`, traz `Pessoa jurídica` (`CNPJ`) como padrão em um ERP de pequeno varejo PF e usa modal de 5 abas pesado para um cadastro rápido de balcão. |
| **Fornecedores (`/produtos?aba=fornecedores`)** | **6,6** | Tabela bem ajustada (`minWidth: 960` cabe em `1440×900`) e deduplicação inteligente entre razão social e fantasia. Sofre por viver acoplado à rota e às abas de `Produtos` (`ProdutosArea.tsx`), gerando confusão conceitual de navegação. |
| **Estoque — Saldo, Ajuste em Massa & Entradas (`/estoque`)** | **5,8** | Regras sólidas de lote e XML, mas `StatusChip` renderiza `CONFIRMADA` e `RASCUNHO` na mesma cor cinza neutra, o label `Situação do estoque` colide com a seta do Select, as 4 ações por linha são ícones crípticos sem texto e o Ajuste em Massa espreme a coluna de busca/edição em 50% da tela. |
| **Financeiro — Caixas (`/financeiro/caixas`)** | **6,8** | Excelente painel de sessão aberta com polling inteligente e cálculo automático troco/cofre. Porém a timeline mistura venda a prazo (`+R$ 34,90`) com entradas da sessão sem distinção visual clara, o botão `Fechar Caixa` usa ícone de proibido/bloqueio e estende 100% da largura, e o modal de fechamento exibe campos de cofre antes da contagem física. |
| **Financeiro — Contas e Saldos & Cofre (`/financeiro/contas-financeiras`)** | **6,5** | Separação exemplar entre saldo disponível, `A liquidar` e `Dinheiro em cofre`, mas diverge no próprio título (`Contas e saldos` vs `Contas Financeiras`), estoura levemente a tabela em `1440×900`, usa Drawers enquanto `Contas a Receber` usa Modais e fica visível para `OPERADOR`. |
| **Financeiro — Contas a Pagar (`/financeiro/contas-pagar`)** | **5,8** | Bons resumos de vencimento e filtros progressivos, mas `minWidth` corta `Pago` e **toda a coluna `Ações` (botão `Pagar`) em `1440×900` e `1366×768`**, não possui cards mobile (`390×844` exibe tabela cortada), usa Drawer para `Nova conta` (divergindo de Contas a Receber) e fica acessível ao `OPERADOR`. |
| **Financeiro — Contas a Receber (`/financeiro/contas-receber`)** | **6,4** | Possui lista mobile dedicada (`ContaReceberMobileList`) e ótimo detalhe com histórico/estorno, mas em desktop tem `minWidth: 1481` — **cortando `Valor original`, `Recebido` e o botão `Receber` em `1440×900` mesmo com a Sidebar recolhida!** Botão `Nova conta` é secundário `outlined` sem `acaoPrincipal`. |
| **Financeiro — Recebimentos de Cartão (`/financeiro/recebiveis`)** | **6,2** | Boa transparência de bruto/taxas/líquido e Agenda de recebimentos, porém corta `Tipo/Configuração` e `Ações` em `1440×900` (`1345px > 1110px`) e renderiza dois travessões empilhados (`—` sobre `—`) quando não liquidado. |
| **Configurações, Empresas, Usuários, Pagamentos & Bancos** | **5,6** | Central `/configuracoes` organizou bem os links e o botão voltar no `AppHeader`, mas `Formas de pagamento` vaza `CARTEIRA_DIGITAL` na tabela, `Empresas` exibe `+ Nova empresa` para `OPERADOR` e usa `AppTable` legado, `Usuários` repete CPF sem máscara em duas colunas cortando `Ações` e contém CPF hardcoded na lógica de bloqueio (`Usuarios.tsx:107`), e `Dados bancários` não reflete a aba na URL. |

**Média Geral Ponderada da Experiência Atual:** **6,3 / 10**

---

## 3. Pontos Positivos que Devem Ser Preservados

 Qualquer evolução visual ou estrutural **deve preservar integralmente** estas conquistas já consolidadas no código:

- **`POS-01` — Integridade aritmética e monetária (`CampoDecimal.tsx`, `numeroFormulario.ts`, `pdv.ts`):** cálculos em inteiros escalados/centavos, aceitação natural de vírgula pt-BR sem arredondamento silencioso e `font-variant-numeric: tabular-nums` consistente em valores monetários.
- **`POS-02` — Resiliência operacional e idempotência:** geração e preservação de `chaveRequisicao` (UUID) em retries de venda, abertura/fechamento de caixa, cofre e obrigações financeiras, evitando duplicação em oscilações de rede.
- **`POS-03` — Preservação do trabalho do usuário em falhas e saídas acidentais:** rascunho de venda persistido por empresa/operador/sessão no PDV (inclusive após expiração de JWT), `useBlocker` + `beforeunload` em `EmpresaForm`, confirmação de descarte em `ClienteForm` e preservação de campos preenchidos quando a API retorna erro.
- **`POS-04` — Tratamento honesto de estados assíncronos e indisponibilidade:** distinção rigorosa entre `zero` (`R$ 0,00`), `carregando` (`Skeleton`) e `indisponível` (`Indisponível` + botão `Tentar novamente`), sem mascarar falhas de rede como saldo zero.
- **`POS-05` — Fluxo de teclado no núcleo do PDV:** foco automático no campo de busca/scanner, transição `Busca → Enter → Quantidade selecionada → Enter → Busca`, `Escape` restaurando quantidade anterior e navegação por setas no pagamento misto.
- **`POS-06` — Transparência conceitual entre Comercial e Financeiro:** textos e resumos que distinguem com clareza *faturamento comercial*, *caixa físico do PDV*, *valores a liquidar (PIX/cartão)*, *contas financeiras* e *identidade bancária*.
- **`POS-07` — Sistema de cores escuras nas superfícies internas (`darkTokens.ts`):** camadas de superfície bem calibradas (`#0E1828` → `#1B2B40` → `#23364D`), sem preto puro chapado e com boa legibilidade no Dashboard e no console do PDV escuro.
- **`POS-08` — Deduplicação textual inteligente nas listagens de Produtos e Fornecedores:** omissão automática da descrição ou nome fantasia quando idênticos ao nome principal normalizado, reduzindo ruído repetitivo.
- **`POS-09` — Paginação, ordenação e busca remotas com `AbortController` e debounce:** proteção contra condições de corrida (`signal.aborted`) em todas as listagens paginadas.
- **`POS-10` — Referência temporal única em `America/Sao_Paulo` (`utils/dataHora.ts`):** coerência civil de datas de vencimento e movimento diário.

---

## 4. Problemas Comprovados, Evidências e Screenshots

Cada achado possui identificador único `UX-ARG-NNN` para rastreabilidade direta com o Codex e o Copilot. O catálogo tabular completo com os **40 achados** encontra-se em [catalogo-achados.md](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/catalogo-achados.md) e o índice das **70 capturas** em [indice-evidencias.md](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/indice-evidencias.md).

### 4.1 Problemas Críticos (`P0` — Bloqueios Operacionais, Segurança de Papel e Quebras Severas)

#### `UX-ARG-001` · [Acessibilidade / Temas · P0] Tela de Login fica com rótulos e marca invisíveis quando o Tema Escuro está ativo
- **Onde:** [Login.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/pages/Login/Login.tsx#L125-L178), [Login.css](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/pages/Login/Login.css#L18-L86), [theme.ts](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/theme/theme.ts#L62)
- **Evidência visual:** [01-login-desktop-1440.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/01-login-desktop-1440.png), [01b-login-light-1440.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/01b-login-light-1440.png), [03-login-mobile-390-fullpage.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/03-login-mobile-390-fullpage.png)
- **Comprovação:** Quando o usuário utiliza o ERP no tema escuro (`novexa-theme-choice = "dark"` ou `auto` com SO em modo escuro) e sai da sessão, `<Paper className="login-card">` recebe `backgroundColor: d.elevated` (`#23364D`), mas `Login.css` mantém cores escuras fixas para tema claro: `.login-brand` (`#14273a` sobre `#23364D` — razão de contraste **1,38:1**, reprovado WCAG AA 4,5:1) e `.login-label` (`#273848` sobre `#23364D` — contraste **1,16:1**, tornando os rótulos **"CPF"** e **"Senha"** praticamente invisíveis), enquanto `.login-access` permanece branco (`#f8fbfa`) e os inputs brancos (`#fcfdfd`).

#### `UX-ARG-002` · [Funcional / Fluxo Operacional · P0] Contradição entre Dashboard ("Caixa aberto → Vender") e bloqueio sem saída no PDV quando a sessão pertence a outro usuário
- **Onde:** [Dashboard.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/pages/Dashboard/Dashboard.tsx#L104-L131), [SessaoCaixaPDVDialog.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/pages/Vendas/SessaoCaixaPDVDialog.tsx#L41-L82), [AberturaCaixaDialog.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/pages/Financeiro/AberturaCaixaDialog.tsx#L106-L109)
- **Evidência visual:** [05-dashboard-admin-light-1440.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/05-dashboard-admin-light-1440.png) vs [38-pdv-console-vazio-1440.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/38-pdv-console-vazio-1440.png)
- **Comprovação:** No Dashboard do `ADMIN`, o card `Caixa operacional` exibe chip verde `"Caixa aberto"`, lista `"UX03 PDV principal"` **sem informar o operador titular** (`Operador Sintetico UX`) e destaca o CTA primário `"Vender"`. Ao clicar em `"Vender"`, o PDV bloqueia a tela com o modal `"Abrir Caixa"` exibindo *"Não há sessão de caixa aberta para o seu usuário"* e `"Nenhum Caixa ativo está disponível"` (pois o único caixa já tem sessão aberta pelo Operador), deixando `Confirmar abertura` desabilitado sem explicar quem ocupa o caixa nem oferecer atalho para `/financeiro/caixas` (onde o gerente pode cadastrar outro caixa ou gerenciar a sessão).

#### `UX-ARG-003` · [Usabilidade / Risco Financeiro · P0] Pagamento do PDV pré-seleciona automaticamente a primeira forma em ordem alfabética ("Cartão de crédito" antes de "Dinheiro" ou "PIX")
- **Onde:** [PagamentoVendaDialog.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/pages/Vendas/PagamentoVendaDialog.tsx#L53-L60)
- **Evidência visual:** [41-pdv-pagamento-dialog.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/41-pdv-pagamento-dialog.png)
- **Comprovação:** Na abertura do diálogo (`F2`), `const primeira = configuracoes[0]` aloca automaticamente 100% do total da venda na primeira configuração retornada pela API (ordenada alfabeticamente: `"UX03 Cartao credito"` vem antes de `"UX03 Dinheiro"` e `"UX03 PIX"`). Se o operador pressionar `F2` → `F2` rapidamente numa venda em dinheiro de balcão, registra venda em cartão de crédito (gerando recebível com taxa e distorcendo o saldo físico esperado do caixa).

#### `UX-ARG-004` · [Responsividade / Usabilidade · P0] Coluna de Ações (Pagar, Receber, Liquidar, Editar, Excluir) fica cortada fora da tela mesmo em Desktop `1440×900` e Notebook `1366×768`
- **Onde:** [AppTable.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/components/ui/AppTable.tsx#L130-L247), [Produtos.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/pages/Produtos/Produtos.tsx#L380), [ContasPagar.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/pages/Financeiro/ContasPagar.tsx#L177), [ContasReceber.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/pages/Financeiro/ContasReceber.tsx#L180), [Recebiveis.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/pages/Financeiro/Recebiveis.tsx#L129), [Clientes.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/pages/Clientes/Clientes.tsx#L121), [Usuarios.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/pages/Usuarios/Usuarios.tsx#L148), [Empresa.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/pages/Empresa/Empresa.tsx#L84)
- **Evidência visual:** [07-produtos-listagem-1440.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/07-produtos-listagem-1440.png), [12-clientes-listagem.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/12-clientes-listagem.png), [25-contas-pagar-1440.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/25-contas-pagar-1440.png), [27-contas-receber-1440.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/27-contas-receber-1440.png), [27b-contas-receber-1440-menu-recolhido.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/27b-contas-receber-1440-menu-recolhido.png), [29-recebimentos-cartao.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/29-recebimentos-cartao.png), [32-config-usuarios.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/32-config-usuarios.png), [46-notebook-1366x768-produtos-overflow.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/46-notebook-1366x768-produtos-overflow.png)
- **Comprovação métrica (DOM):** Com a Sidebar fixada por padrão (`280px`) + paddings (`50px`), a área útil em `1440×900` é **`1110px`** e em `1366×768` (resolução mais comum em balcões de comércio) é **`1036px`**. Porém as tabelas fixam larguras mínimas superiores sem coluna `Ações` fixa (`sticky right`):
  - `Contas a Receber`: `1481px` (**+371px ocultos em 1440px; mesmo recolhendo o menu sobram `1318px` e o botão `Receber` continua cortado!**)
  - `Contas a Pagar`: `1423px` (**botão `Pagar` 100% invisível**)
  - `Recebimentos de cartão`: `1345px` (**botão `Liquidar` 100% invisível**)
  - `Usuários`: `1318px` (**coluna `Ações` 100% invisível**)
  - `Clientes`: `1300px` (**`Situação` e `Ações` 100% invisíveis**)
  - `Produtos`: `1214px` (**`Duplicar` e `Inativar` invisíveis**)
  - `Empresas`: `1204px` (**`Ações` 100% invisível**)

#### `UX-ARG-005` · [Funcional / Experiência por Perfil · P0] Perfil `OPERADOR` visualiza menus, saldos bancários globais, Contas a Pagar/Receber e botão `+ Nova empresa` sem recorte operacional
- **Onde:** [Sidebar.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/components/layout/Sidebar.tsx#L38), [navigation.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/routes/navigation.tsx#L188-L231), [AppRoutes.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/routes/AppRoutes.tsx#L53), [Empresa.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/pages/Empresa/Empresa.tsx#L116), [ContasPagar.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/pages/Financeiro/ContasPagar.tsx#L33)
- **Evidência visual:** [57-operador-dashboard-1440.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/57-operador-dashboard-1440.png), [58-operador-configuracoes.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/58-operador-configuracoes.png), [59-operador-empresa-acesso.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/59-operador-empresa-acesso.png), [60-operador-contas-pagar.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/60-operador-contas-pagar.png), [61-operador-contas-saldos.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/61-operador-contas-saldos.png)
- **Comprovação:** No frontend, apenas `/usuarios` verifica perfil na rota (`AppRoutes.tsx:53`). Um operador de caixa vê no menu e acessa integralmente `Contas e saldos` (`R$ 4.917,80` na carteira da empresa), `Contas a Pagar` (despesas, aluguel, fornecedores e botão `+ Nova conta`), `Empresas` (com botão primário `+ Nova empresa` habilitado!), `Dados bancários`, `Categorias` e `Marcas`. Além de expor dados gerenciais sensíveis no balcão, polui a interface do operador que só precisa de PDV, seu Caixa, consulta básica de Produtos/Estoque e Clientes.

---

### 4.2 Problemas Graves (`P1` — Arquitetura de Navegação, Consistência, Fluxos e Mobile)

#### `UX-ARG-006` · [Navegação / Eficiência · P1] Menu lateral duplica os mesmos 7 ícones em duas colunas simultâneas e exige 2 cliques + painel flutuante de `528px` para toda navegação
- **Onde:** [Sidebar.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/components/layout/Sidebar.tsx#L71-L166), [layoutTokens.ts](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/components/layout/layoutTokens.ts#L4-L12)
- **Evidência visual:** [06-sidebar-3-colunas-sobrepostas.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/06-sidebar-3-colunas-sobrepostas.png)
- **Comprovação:** Quando fixado (`280px`), a Sidebar exibe simultaneamente a faixa navy (`56px`) e a coluna branca (`208px`) contendo **exatamente os mesmos 7 itens lado a lado** (`Vender`, `Visão geral`, `Cadastros`, `Estoque`, `Vendas`, `Financeiro`, `Configurações`). Ao clicar em `Financeiro`, abre-se uma **3ª coluna branca (`264px`)**, totalizando **`528px` de largura** sobre o conteúdo. Nenhuma sub-rota fica visível diretamente na árvore principal, forçando **2 cliques** em 100% das trocas de módulo.

#### `UX-ARG-007` · [Hierarquia Visual / Acessibilidade · P1] Duplicação de `<h1>` e cabeçalho duplo em todas as 18 páginas internas
- **Onde:** [AppHeader.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/components/layout/AppHeader.tsx#L71-L73) + [PageHeader.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/components/ui/PageHeader.tsx#L34-L44)
- **Evidência visual:** [07-produtos-listagem-1440.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/07-produtos-listagem-1440.png), [18-central-vendas-consulta.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/18-central-vendas-consulta.png)
- **Comprovação:** Métrica `h1Count = 2` verificada nas 18 rotas internas do `MainLayout`. O `AppHeader` (64px) renderiza `<h1 fontSize="16px">Produtos</h1>` e, imediatamente abaixo, o `PageHeader` renderiza `<h1 fontSize="32px">Produtos</h1>`, desperdiçando ~76px verticais e violando a hierarquia semântica de documento único.

#### `UX-ARG-008` · [Usabilidade / Login · P1] Três controles permanentemente desabilitados no card de Login + módulo fictício "Compras" + rolagem desnecessária no mobile
- **Onde:** [Login.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/pages/Login/Login.tsx#L24-L31) e `#L149-L185`, [Login.css](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/pages/Login/Login.css#L36-L99)
- **Evidência visual:** [01b-login-light-1440.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/01b-login-light-1440.png), [03-login-mobile-390-fullpage.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/03-login-mobile-390-fullpage.png), [04-recuperar-senha-indisponivel.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/04-recuperar-senha-indisponivel.png)
- **Comprovação:** (1) `"Esqueci minha senha"` fica desabilitado com cor `#4b8173` que aparenta link ativo (e em touch não exibe tooltip); (2) `"Manter conectado"` é um `<Checkbox checked disabled>` imutável (falsa affordance); (3) `"Fale com o suporte"` está permanentemente `disabled`; (4) os chips listam `"Compras"`, módulo inexistente no menu; (5) `Login.css:36` usa `gradient-text` decorativo sinalizado pelo detector `impeccable`; (6) no mobile (`390×844`), a página tem `1780px` de altura porque empilha todo o banner institucional de marketing abaixo do login de `100dvh`.

#### `UX-ARG-009` · [Arquitetura da Informação · P1] `Fornecedores` está acoplado como aba dentro de `/produtos` e `Minha Loja Virtual` está em `Cadastros` com breadcrumb `Vender > Minha Loja Virtual`
- **Onde:** [ProdutosArea.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/pages/Produtos/ProdutosArea.tsx#L7-L20), [navigation.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/routes/navigation.tsx#L192-L197), [MinhaLojaVirtual.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/pages/LojaVirtual/MinhaLojaVirtual.tsx#L10)
- **Evidência visual:** [07-produtos-listagem-1440.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/07-produtos-listagem-1440.png), [10-fornecedores-aba-em-produtos.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/10-fornecedores-aba-em-produtos.png), [11-minha-loja-virtual.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/11-minha-loja-virtual.png)
- **Comprovação:** Fornecedores são parceiros comerciais/financeiros (usados em Entradas e Contas a Pagar), não uma sub-aba de Produtos — e adicionam uma barra de `Tabs` permanente que consome altura vertical em `/produtos`. Já `Minha Loja Virtual` é um canal comercial (e seu próprio breadcrumb diz `Vender > Minha Loja Virtual` apontando para `/pdv`), mas na Sidebar acende o grupo `Cadastros`.

#### `UX-ARG-010` · [Arquitetura da Informação · P1] `Formas de pagamento` e `Dados bancários` usam rotas `/financeiro/*`, mas estão ocultos do menu `Financeiro`
- **Onde:** [navigation.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/routes/navigation.tsx#L152-L162) e `#L208-L235`
- **Evidência visual:** [06-sidebar-3-colunas-sobrepostas.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/06-sidebar-3-colunas-sobrepostas.png), [30-configuracoes-central.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/30-configuracoes-central.png)
- **Comprovação:** Gestores procuram taxas de maquininha/PIX e contas bancárias em `Financeiro`, mas os itens só existem em `Configurações`. Quando acessados, a URL mostra `/financeiro/formas-pagamento`, porém o menu destaca `Configurações`.

#### `UX-ARG-011` · [Inconsistência Visual / Status · P1] `StatusChip` renderiza `CONFIRMADA` e `RASCUNHO` na mesma cor cinza neutra e coexiste com 3 estilos diferentes de Chips no sistema
- **Onde:** [StatusChip.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/components/ui/StatusChip.tsx#L6-L25), [EntradasMercadoria.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/pages/Estoque/EntradasMercadoria.tsx#L119), [Clientes.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/pages/Clientes/Clientes.tsx#L118), [Produtos.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/pages/Produtos/Produtos.tsx#L286)
- **Evidência visual:** [16b-estoque-entradas-com-rascunho-chip.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/16b-estoque-entradas-com-rascunho-chip.png), [07-produtos-listagem-1440.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/07-produtos-listagem-1440.png), [10-fornecedores-aba-em-produtos.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/10-fornecedores-aba-em-produtos.png)
- **Comprovação:** `statusTones` em `StatusChip.tsx` não mapeia `CONFIRMADA`, `CONFIRMADO`, `RASCUNHO`, `PARCIALMENTE_PAGA` nem `NEGATIVO`. Em `Entradas de mercadoria`, tanto `• CONFIRMADA` quanto `• RASCUNHO` aparecem em cinza neutro idêntico e em UPPERCASE cru. Paralelamente, `Produtos` e `Empresas` usam `<Chip variant="filled" color="success">` verde escuro sólido, `Clientes` e `Usuários` usam `<Chip variant="outlined">` pastel sem ponto, e `Fornecedores`/`Vendas` usam `StatusChip` com ponto.

#### `UX-ARG-012` · [Usabilidade / Linguagem · P1] Vazamento de enum técnico `CARTEIRA_DIGITAL` na listagem de Formas de Pagamento
- **Onde:** [FormasPagamento.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/pages/Financeiro/FormasPagamento.tsx#L27)
- **Evidência visual:** [33-config-formas-pagamento.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/33-config-formas-pagamento.png)
- **Comprovação:** A coluna `Conta destino` concatena `linha.contaFinanceiraDestino.tipo` sem passar por `rotulosTipoContaFinanceira`, exibindo `"UX03 Carteira digital — CARTEIRA_D..."` para o usuário final.

#### `UX-ARG-013` · [Design System / Consistência · P1] Mistura arbitrária entre Modal (`Dialog`), `Drawer` lateral e substituição de tela em cadastros equivalentes
- **Onde:** [ContaPagarDrawer.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/pages/Financeiro/ContaPagarDrawer.tsx) vs [ContaReceberForm.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/pages/Financeiro/ContaReceberForm.tsx), [ContaFinanceiraDrawer.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/pages/Financeiro/ContaFinanceiraDrawer.tsx), [UsuarioDrawer.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/pages/Usuarios/UsuarioDrawer.tsx) vs [CadastroDialog.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/components/ui/CadastroDialog.tsx)
- **Evidência visual:** [24-contas-saldos-drawer-nova-conta.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/24-contas-saldos-drawer-nova-conta.png), [26-contas-pagar-drawer-nova-conta.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/26-contas-pagar-drawer-nova-conta.png) vs [28-contas-receber-modal-nova-conta.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/28-contas-receber-modal-nova-conta.png)
- **Comprovação:** `Nova conta a pagar` abre um `Drawer` lateral direito, enquanto `Nova conta a receber` (operação simétrica!) abre um `CadastroDialog` centralizado; `Nova conta financeira` abre um `Dialog` apesar de o arquivo se chamar `ContaFinanceiraDrawer.tsx`!

#### `UX-ARG-014` · [Design System · P1] Quatro implementações incompatíveis de cards de indicadores (KPIs) no mesmo produto
- **Onde:** [StatCard.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/components/ui/StatCard.tsx), [Dashboard.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/pages/Dashboard/Dashboard.tsx#L221-L230), [ContasReceber.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/pages/Financeiro/ContasReceber.tsx#L144-L151), [LojaVirtualVisual.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/pages/LojaVirtual/MinhaLojaVirtual.tsx#L10)
- **Evidência visual:** [05-dashboard-admin-light-1440.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/05-dashboard-admin-light-1440.png), [11-minha-loja-virtual.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/11-minha-loja-virtual.png), [20-central-vendas-analise.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/20-central-vendas-analise.png), [27-contas-receber-1440.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/27-contas-receber-1440.png)
- **Comprovação:** O componente compartilhado `StatCard.tsx` quase não é usado pelas telas novas porque exibe textos redundantes (`"Positivo"`, `"Atenção"`) ao lado do ícone; em consequência, Dashboard criou `MetricCard`, Financeiro criou `Paper` com `borderTop: 3`, Loja Virtual criou `LojaIndicadores` e Análise de Vendas criou cards com sparkline.

#### `UX-ARG-018` · [Usabilidade / Cadastros · P1] Cadastro de Produto exige trocar de aba para preencher `Preço de venda` e `Unidade`, enquanto dedica metade da Aba 1 à `Descrição` opcional
- **Onde:** [ProdutoForm.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/pages/Produtos/ProdutoForm.tsx#L89)
- **Evidência visual:** [08-produto-modal-aba-dados-gerais.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/08-produto-modal-aba-dados-gerais.png), [09-produto-modal-aba-precos-estoque.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/09-produto-modal-aba-precos-estoque.png)
- **Comprovação:** Para cadastrar um item básico de varejo, o usuário abre `Novo produto` e vê 5 abas (`Dados gerais`, `Preços e estoque`, `Fornecedores`, `Kit/Combo`, `Fiscal`). Os campos essenciais de operação (`Preço de venda *`, `Preço de custo`, `Unidade de medida`, `Estoque mínimo`) ficam ocultos na Aba 2, obrigando cliques extras ou gerando erro de validação cruzada ao clicar em `Cadastrar produto` na Aba 1.

#### `UX-ARG-019` · [Usabilidade / Cadastros · P1] Cadastro de Cliente inicia por padrão como `Pessoa jurídica` (`CNPJ` + `Inscrição estadual`) em um ERP para pequeno varejo B2C
- **Onde:** [ClienteForm.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/pages/Clientes/ClienteForm.tsx#L28)
- **Evidência visual:** [13-cliente-modal-cadastro.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/13-cliente-modal-cadastro.png)
- **Comprovação:** `tipoPessoa: cliente?.tipoPessoa ?? "JURIDICA"`. Em mercearias, conveniências, padarias e tabacarias, a imensa maioria dos clientes cadastrados (entrega ou venda a prazo) é **Pessoa Física (`CPF`)**. Além disso, não há máscara automática de CPF/CNPJ nem busca de CEP no `EnderecoDialog` de Clientes (`ClienteForm.tsx:90`), diferente de `EmpresaForm.tsx` que já possui ViaCEP!

#### `UX-ARG-020` · [Usabilidade / Caixa · P1] Fechamento de Caixa pré-expande campos obrigatórios de Cofre antes da contagem física e Timeline da sessão mistura Venda a Prazo (`+R$`) com entradas financeiras
- **Onde:** [Caixa.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/pages/Financeiro/Caixa.tsx#L169) e modal de fechamento, [EntregaCofreCampos.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/pages/Financeiro/EntregaCofreCampos.tsx)
- **Evidência visual:** [21-financeiro-caixas-sessao.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/21-financeiro-caixas-sessao.png), [22-caixa-modal-fechamento-conferencia.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/22-caixa-modal-fechamento-conferencia.png)
- **Comprovação:** (1) Na tela da sessão (`21`), `Total de vendas` marca `R$ 68,70` (dinheiro + PIX + cartão), mas a lista `Movimentações da sessão` logo abaixo exibe `Venda #3 · Pagamento · +R$ 34,90` (venda a prazo) com o mesmo destaque positivo `+R$` das vendas à vista, fazendo a soma aparente das 4 linhas dar `R$ 103,60` contra `R$ 68,70` acima; o botão `Fechar Caixa` usa ícone `BlockRoundedIcon` (`⊘` — semântica de "proibido/cancelar") e estica por ~1100px. (2) No modal `Fechamento de caixa` (`22`), mesmo com `Dinheiro físico contado` ainda em branco, `Recolher ao cofre` já aparece preenchido com `R$ 40,30` e exibe 3 campos de cofre que forçam rolagem interna.

#### `UX-ARG-024` & `UX-ARG-025` · [Responsividade Mobile · P1] Sidebar lateral rouba `72px` fixos no celular (`390px`) e PDV mobile empurra os itens do carrinho para fora da tela
- **Onde:** [Sidebar.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/components/layout/Sidebar.tsx#L68-L75), [Vendas.tsx](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/frontend/src/pages/Vendas/Vendas.tsx#L444-L660)
- **Evidência visual:** [52-mobile-390x844-dashboard.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/52-mobile-390x844-dashboard.png), [53-mobile-390x844-produtos-tabela.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/53-mobile-390x844-produtos-tabela.png), [54-mobile-390x844-contas-pagar-tabela.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/54-mobile-390x844-contas-pagar-tabela.png), [56-mobile-390x844-pdv.png](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/screenshots/56-mobile-390x844-pdv.png)
- **Comprovação:** Em `390×844`, a faixa lateral fixa deixa apenas `318px` (`284px` úteis dentro dos cards), truncando títulos no Dashboard e inviabilizando tabelas sem modo card (`Produtos`, `Contas a Pagar`, `Clientes`, `Estoque`). No PDV mobile (`56`), os 9 botões `F2..F9` (inúteis em tela touch sem teclas F) ocupam o topo com quebra `"Observaçõe / s"`, seguidos por inclusão e resumo, ocultando completamente a lista de itens do carrinho.

---

### 4.3 Problemas Moderados e de Polimento (`P2` e `P3` — Usabilidade, Acessibilidade, Código/Performance)

- **`UX-ARG-015` [Consistência · P2]:** Divergência de título na mesma rota: `Contas e saldos` (Sidebar/AppHeader) vs `Contas Financeiras` (`PageHeader` em `ContasFinanceiras.tsx`) e `Vender` vs `PDV`.
- **`UX-ARG-016` [Design System · P2]:** `Empresa.tsx` e `FormasPagamento.tsx` ainda usam as props `@deprecated` `busca`/`filtros` embutidas em `AppTable` (`Empresa.tsx` tampouco usa `PageContainer`), gerando espaçamento e bordas diferentes de `PageFilters`.
- **`UX-ARG-017` [Hierarquia Visual PDV · P2]:** Barra de comandos do PDV usa 9 blocos sólidos ultra-saturados em 5 cores (`azul`, `laranja`, `roxo`, `verde`, `vermelho`) em estado de repouso (`Vendas.tsx:444-454`) e `Entrega` é o único comando sem tecla de atalho (`F10` livre).
- **`UX-ARG-021` [Usabilidade / Estoque · P2]:** Select `Situação do estoque` sobrepõe texto na seta dropdown (`14-estoque-saldo.png`) e as 4 ações da linha (`Entrada`, `Saída`, `Ajuste`, `Histórico`) usam apenas ícones `32×32px` sem rótulo nem agrupamento.
- **`UX-ARG-022` [Responsividade · P2]:** Apenas `Contas a Receber` implementa lista mobile responsiva (`ContaReceberMobileList.tsx`); `Produtos`, `Clientes`, `Fornecedores`, `Estoque`, `Contas a Pagar` e `Recebíveis` forçam tabela horizontal em telas `< 600px`.
- **`UX-ARG-023` [Localização / Forms · P2]:** Campos `<TextField type="date">` nativos exibem máscara `mm/dd/yyyy` em navegadores sem locale pt-BR forçado no SO (`18`, `20`, `25`, `27`, `29`), causando confusão entre dia e mês.
- **`UX-ARG-026` [Navegação / URL State · P2]:** Abas de `Caixa.tsx` (`Caixa Atual` / `Caixas Anteriores`) e `DadosBancarios.tsx` (`Bancos` / `Agências` / `Contas`), bem como filtros/paginação da maioria das tabelas (`Produtos`, `Clientes`, `ContasPagar`), não sincronizam query params na URL.
- **`UX-ARG-027` [Acessibilidade Touch/Click · P2]:** Alvos interativos abaixo do mínimo recomendado (`44×44px`) e até abaixo do mínimo WCAG 2.2 AA (`24×24px`): `.login-text-link` (`~16px` altura), botões `+/-` e excluir do carrinho PDV desktop (`26×28px` e `26×26px` em `Vendas.tsx:606,630`), e `IconButton sizeSmall` global (`32×32px` em `theme.ts:91` e `AppTable.tsx:443`).
- **`UX-ARG-028` [Acessibilidade Leitor de Tela · P2]:** Ações de linha em `AppTable` (`Produtos`, `Fornecedores`, `CentralVendas`, `ContasPagar`, `ContasReceber`, `BuscaAvancada`) repetem `aria-label` genérico (`"Editar produto"` 6×, `"Receber"` 3×) sem incluir o identificador/nome da linha.
- **`UX-ARG-029` [Acessibilidade / i18n · P2]:** `createNovexaTheme` (`theme.ts`) não importa `ptBR` de `@mui/material/locale`, expondo `aria-label="Open"`, `"Close"` e `"Clear"` em inglês nos `Autocomplete` (`Categoria`, `Subcategoria`, `Marca`, `Cliente`, `Fornecedor`).
- **`UX-ARG-030` [Usabilidade / Usuários & Empresas · P2]:** Tabela de `Usuários` exibe CPF sem máscara (`52998224725`) duplicado na coluna `Login` (`32-config-usuarios.png`), e `Usuarios.tsx:107` contém um CPF literal hardcoded (`"02360684663"`) no código de UI.
- **`UX-ARG-031` [Usabilidade / Central de Vendas · P2]:** Coluna `Itens` na `Central de Vendas` exibe `—` em todas as linhas até que o usuário expanda cada venda individualmente (`18-central-vendas-consulta.png`), desperdiçando uma coluna inteira por padrão.
- **`UX-ARG-032` [Layout / Ajuste em Massa · P2]:** `AjusteEstoqueMassa.tsx` divide a tela em duas colunas fixas desde o início, truncando o placeholder da busca (`"...do produt"` em `15-estoque-ajuste-em-massa.png`) enquanto metade da tela permanece vazia aguardando prévia.
- **`UX-ARG-033` [Polimento Visual / Truncamentos · P3]:** Truncamentos e micro-colisões visuais comprovadas: badge `"Sem base anterior"` colando na borda em `AnaliseVendas` (`20`), placeholder `"Ex.: nota, boleto ou referênci"` cortado em `ContaPagarDrawer` (`26`), cabeçalho `"Vencimento ↑ ..."` truncado em `ContasPagar`/`ContasReceber` (`25`, `27`), duplo `"—"` empilhado em `Recebiveis` (`29`) e reticências ASCII `"..."` em `Login.tsx:175`, `LoadingState.tsx:16` e `AnaliseVendas.tsx:94`.
- **`UX-ARG-034` [Performance React · P2]:** `Dashboard.tsx:48-55` executa `buscarResumoDashboard` e **só após resolver (`await`)** dispara `listarVendasPaginado` (waterfall sequencial evitável com `Promise.allSettled` — regra `async-parallel` de `vercel-react-best-practices`).
- **`UX-ARG-035` [Arquitetura de Componentes · P2]:** Componentes monolíticos com excesso de estados booleanos e responsabilidades acopladas (`ProdutoForm.tsx` com 1.259 linhas, `Caixa.tsx` com 798 linhas, `CentralVendas.tsx` com 692 linhas, `Vendas.tsx` com 686 linhas — oportunidade direta para `vercel-composition-patterns`).

---

## 5. Classificação por Prioridade, Impacto e Esforço Estimado

Resumo executivo dos principais grupos de achados (detalhamento individual dos 40 itens em [catalogo-achados.md](file:///C:/Users/lucas/IdeaProjects/novexa-erp-ux-evolution/argon/docs/ux-evolution/etapa-03.2-auditoria-argon/catalogo-achados.md)):

| ID | Problema Resumido | Categoria | Prioridade | Impacto | Esforço |
|---|---|---|---|---|---|
| `UX-ARG-001` | Login com rótulos/marca invisíveis quando tema escuro está ativo | Acessibilidade / Tema | **P0** | Crítico | **PP** |
| `UX-ARG-002` | Dashboard diz "Caixa aberto → Vender" mas PDV bloqueia sem saída quando titular é outro | Funcional / Fluxo | **P0** | Crítico | **P** |
| `UX-ARG-003` | Pagamento PDV pré-seleciona 1ª forma por ordem alfabética (Cartão antes de Dinheiro/PIX) | Operacional / PDV | **P0** | Crítico | **P** |
| `UX-ARG-004` | 8 tabelas cortam coluna `Ações` (Pagar/Receber/Editar) em `1440×900` e `1366×768` | Responsividade / UI | **P0** | Crítico | **M** |
| `UX-ARG-005` | Perfil `OPERADOR` vê saldos bancários, Contas a Pagar/Receber e `+ Nova empresa` | Funcional / Perfis | **P0** | Alto | **M** |
| `UX-ARG-006` | Sidebar com coluna dupla redundante + 3º painel sobreposto (`528px`) e 2 cliques fixos | Navegação / IA | **P1** | Alto | **M** |
| `UX-ARG-007` | Duplo `<h1>` (`AppHeader` + `PageHeader`) em todas as 18 rotas internas | Hierarquia / A11y | **P1** | Alto | **P** |
| `UX-ARG-008` | Login com 3 controles mortos desabilitados, módulo "Compras" inexistente e scroll mobile | Usabilidade / Login | **P1** | Médio | **P** |
| `UX-ARG-009` | `Fornecedores` preso como aba de `/produtos` e `Loja Virtual` em `Cadastros` | Arquitetura Info | **P1** | Alto | **M** |
| `UX-ARG-010` | `Formas de pagamento` e `Dados bancários` fora do menu `Financeiro` | Arquitetura Info | **P1** | Médio | **PP** |
| `UX-ARG-011` | `StatusChip` cinza em `CONFIRMADA`/`RASCUNHO` + 3 estilos concorrentes de chips | Design System | **P1** | Alto | **P** |
| `UX-ARG-012` | Enum cru `CARTEIRA_DIGITAL` exibido em Formas de Pagamento | Usabilidade / Copy | **P1** | Médio | **PP** |
| `UX-ARG-013` | Inconsistência Modal vs Drawer entre Contas a Pagar, Contas a Receber e Cadastros | Design System | **P1** | Médio | **M** |
| `UX-ARG-014` | 4 componentes distintos de KPI Cards sem padrão único | Design System | **P1** | Médio | **P** |
| `UX-ARG-018` | Cadastro de Produto esconde Preço de Venda e Unidade na Aba 2 | Usabilidade / Fluxo | **P1** | Alto | **M** |
| `UX-ARG-019` | Cadastro de Cliente inicia em `Pessoa jurídica` (CNPJ) e sem ViaCEP/máscara em endereço | Usabilidade / Fluxo | **P1** | Alto | **P** |
| `UX-ARG-020` | Fechamento de Caixa pré-abre campos de Cofre antes do contado; Timeline mistura Prazo | Operacional / Caixa | **P1** | Alto | **M** |
| `UX-ARG-024` | Sidebar mobile ocupa `72px` laterais fixos em `390×844` + tabelas sem modo card | Mobile / Responsivo | **P1** | Alto | **G** |
| `UX-ARG-025` | PDV mobile exibe 9 teclas `F` e oculta os itens do carrinho fora da primeira dobra | Mobile / PDV | **P1** | Alto | **M** |
| `UX-ARG-027` | Alvos interativos `< 24px` e `< 44px` em tabelas, Login e controles `+/-` do PDV | Acessibilidade | **P2** | Médio | **P** |
| `UX-ARG-028` | `aria-label` de ações em linhas repetidos sem nome do item + MUI locale em inglês | Acessibilidade | **P2** | Médio | **P** |
| `UX-ARG-034` | Waterfall HTTP em `Dashboard.tsx` + monolitos de 700–1250 linhas | Performance / Código | **P2** | Médio | **P** |

*(Legenda de esforço: **PP** = < 2h · **P** = 2h–1 dia · **M** = 2–4 dias · **G** = 5+ dias)*

---

## 6. Recomendações Específicas de Melhoria (Redução de Cliques e Rolagem)

1. **Corrigir imediatamente o Login (`UX-ARG-001`, `UX-ARG-008`):**
   - Migrar `Login.tsx` para tokens do tema MUI (eliminando cores escuras fixas em `Login.css` ou forçando superfície clara consistente com textos de alto contraste `> 7:1`).
   - Remover o checkbox morto `"Manter conectado"` e o link morto `"Fale com o suporte"`; exibir `"Esqueci minha senha"` apenas quando `recuperacaoHabilitada === true` (ou abrir instruções claras de como pedir redefinição ao administrador).
   - Substituir o chip `"Compras"` por `"Entradas"` ou `"Caixa"` e ocultar o painel institucional abaixo da dobra em telas `< 900px` (**redução de rolagem mobile: de `1780px` para `100dvh` sem scroll**).
2. **Alinhar Dashboard ↔ Sessão de Caixa ↔ PDV (`UX-ARG-002`):**
   - Exibir o **nome do operador titular** em cada sessão aberta no card `Caixa operacional` do Dashboard.
   - Se o usuário logado **não** possuir sessão própria aberta, trocar o CTA do card de `"Vender"` para `"Abrir meu caixa"` (se houver caixa livre) ou `"Ver sessão em andamento"` (explicando que o caixa `UX03 PDV principal` está em uso por `Operador Sintetico UX`).
   - Em `SessaoCaixaPDVDialog` / `AberturaCaixaDialog`, quando `caixasAtivos.length === 0`, exibir mensagem explícita listando qual caixa está ocupado e por quem, com botões `"Ir para Caixas"` e `"Voltar ao Dashboard"`.
3. **Priorização segura no Pagamento do PDV (`UX-ARG-003`):**
   - Ordenar os meios de pagamento no PDV por **prioridade operacional de varejo** (`DINHEIRO` → `PIX` → `DEBITO` → `CREDITO` → `A_PRAZO`, ou ordem configurável), nunca por ordem alfabética do nome cadastrado.
4. **Eliminar o corte horizontal da coluna `Ações` em Desktop e Notebook (`UX-ARG-004`):**
   - Tornar a coluna `Ações` de `AppTable` **`position: sticky; right: 0`** com sutil sombra lateral quando houver overflow horizontal (`scrollWidth > clientWidth`).
   - Reduzir `minWidth` excessivos combinando colunas secundárias:
     - Em **Contas a Receber** (`1481px → ~980px`): unir `Cliente` + `CPF/CNPJ` (linha secundária discreta, igual Fornecedores já faz!) e unir `Valor original` + `Recebido` abaixo ou como detalhe, mantendo `Cliente`, `Descrição/Parcela`, `Vencimento`, `Status`, `Saldo a receber` e `Ações` 100% visíveis em `1366×768`!
     - Em **Contas a Pagar** (`1423px → ~960px`): unir `Fornecedor` + `Documento` na mesma célula em duas linhas e manter `Ações` (`Pagar`) sempre visível.
     - Em **Usuários** (`1318px → ~920px`): formatar CPF com máscara e ocultar `Login` quando idêntico ao CPF.
     - Em **Clientes** (`1300px → ~960px`): unir `Nome / Razão social` + `Nome fantasia` (como em Fornecedores!) e formatar CPF/CNPJ.
5. **Simplificar Cadastro de Produto e Cliente para velocidade de balcão (`UX-ARG-018`, `UX-ARG-019`):**
   - **Produto:** Reunir na **Aba 1 ("Essencial")**: `Nome *`, `Preço de venda *`, `Preço de custo`, `Unidade de medida *`, `Código de barras (EAN)`, `Código interno (auto)`, `Estoque mínimo` e `Categoria/Marca` + `Imagem` lateral. Mover `Descrição longa` para seção recolhível ou aba complementar (**redução de cliques no cadastro comum: de 2 abas obrigatórias para 1 tela única**).
   - **Cliente:** Mudar default para **`Pessoa física` (`CPF`)** com máscara automática de CPF/CNPJ e integrar a consulta **ViaCEP** já existente (`cepService.ts`) dentro do `EnderecoDialog` de Clientes e Fornecedores!
6. **Fechamento de Caixa em etapas progressivas (`UX-ARG-020`):**
   - Só expandir `Destino do dinheiro contado (Troco / Cofre)` **depois** que o operador informar `Dinheiro físico contado > 0` (ou manter recolhido enquanto vazio).
   - Na timeline da sessão aberta, rotular vendas `A_PRAZO` com badge `"A prazo · Não compõe caixa"` em cor neutra, sem sinal `+` monetário de entrada de caixa, e trocar o ícone de `Fechar Caixa` para `LockOutlinedIcon` ou `CheckCircleOutlineRoundedIcon` alinhado à direita.

---

## 7. Propostas de Evolução do Design System

1. **Arquitetura de Tokens em 3 Camadas (`theme/tokens.ts`):**
   - **Primitivos:** escala neutra fria (`slate 50..950`), `brand.teal` (`#0E7C66` / `#45B49F`), semânticos (`success`, `warning`, `error`, `info`).
   - **Semânticos de Superfície (Claro & Escuro unificados):** `bg.canvas`, `bg.surface`, `bg.elevated`, `bg.subtle`, `border.subtle`, `border.strong`, `text.primary`, `text.secondary`, `text.muted`. Proibir hex hardcoded em páginas (`Login.css`, `Dashboard.tsx`, `Sidebar.tsx`).
   - **Densidade Operacional:** criar tokens de densidade `comfortable` (cadastros/gestão: linha `48px`, input `40px`) e `compact` (PDV e tabelas financeiras densas: linha `40px`, cabeçalho `38px`, célula `8px 12px`).
2. **Unificação de Componentes Base (`components/ui/`):**
   - **`KpiCard` único (evolução de `StatCard`):** variante compacta para 4–6 colunas (usada em Dashboard, Contas a Pagar/Receber, Contas e Saldos, Loja Virtual e Análise), suportando `titulo`, `valor` (`tabular-nums`), `subtitulo`, `tone` (borda superior sutil ou ícone tonal **sem** imprimir a palavra literal `"Positivo"`/`"Atenção"`), `loading` (`Skeleton`) e `erro` (`Indisponível`).
   - **`StatusChip` canônico completo:** mapear todos os estados de domínio com rótulo humano em *Sentence case* (`Ativo`, `Inativo`, `Faturada`, `Confirmada` → `success`; `Pendente`, `Aberta`, `Estoque baixo`, `Parcialmente paga` → `warning`; `Rascunho`, `Parcial` → `info`; `Vencida`, `Cancelada`, `Zerado`, `Negativo` → `error`; `Sem controle` → `neutral`). Substituir todos os `<Chip>` avulsos de status nas tabelas.
   - **Convenção clara `Modal` vs `Drawer`:**
     - **`Drawer` lateral direito (`440px–560px`):** consultas contextuais rápidas sem perder a linha da tabela de vista (`Extrato`, `Detalhe de Conta/Venda`, `Histórico de Estoque`, `PIX e Cartões`).
     - **`CadastroDialog` centralizado (`680px` compact / `920px` full):** criação e edição estruturada de entidades (`Produto`, `Cliente`, `Fornecedor`, `Conta a Pagar`, `Conta a Receber`, `Conta Financeira`, `Usuário`).
   - **`AppTable` 2.0:**
     - Coluna `Ações` sempre `sticky right: 0` com fundo opaco do tema e borda/sombra condicional no scroll.
     - Prop `prioridadeColuna?: "essencial" | "tablet" | "desktop"` para ocultar colunas secundárias graciosa e automaticamente antes de estourar a largura, ou renderizar card-list automático em `< 600px` (`renderMobileCard`).
     - `aria-label` obrigatório contextualizado por linha: `acao.obterRotuloAcessivel?: (linha: T) => string` (ex.: `"Editar Cafe torrado 500 g"`).
     - `IconButton` de ação com área de toque mínima de `36×36px` em desktop (`pointer: fine`) e `44×44px` em dispositivos touch (`@media (pointer: coarse)`).
   - **Localização global pt-BR no MUI:** incluir `ptBR` de `@mui/material/locale` em `createNovexaTheme` e criar `CampoData` padronizado (`dd/mm/aaaa`) para eliminar `mm/dd/yyyy`.

---

## 8. Oportunidades de Reorganização e Modernização das Interfaces

### 8.1 Nova Arquitetura de Navegação (1 Clique, Sem Coluna Duplicada)

Substituir a Sidebar atual de **3 colunas (`56px + 208px + 264px = 528px`)** por uma **Sidebar única inteligente (`248px` expandida / `64px` recolhida em ícones)**:
- **Quando expandida (`248px`):** exibe uma única coluna com logo `NOVEXA`, botão de destaque `Abrir PDV` (`Ctrl+Alt+V`), e grupos expansíveis em acordeão leve (ou seções diretas visíveis) — **1 clique direto** para ir a `Produtos`, `Clientes`, `Saldo de Estoque`, `Contas a Pagar`, etc., sem abrir uma 3ª gaveta cobrindo a tela!
- **Quando recolhida (`64px`):** exibe apenas os ícones com tooltip + popover compacto no clique/hover.
- **No Mobile (`< 600px`):** remover os `72px` laterais fixos (devolvendo **100% dos `390px`** para o conteúdo!) e adotar **Top AppHeader compacto + Bottom Navigation Bar** com os 4 destinos essenciais (`Início`, `PDV`, `Estoque`, `Menu`)!
- **Reorganização lógica dos domínios na árvore:**
  - **Início:** `Visão geral` (`/dashboard`)
  - **Vendas & Canais:** `PDV` (`/pdv`), `Central de Vendas` (`/vendas`), `Análise de Vendas` (`/vendas?aba=analise`), `Minha Loja Virtual` (`/minha-loja-virtual`)
  - **Catálogo & Suprimentos (Estoque/Compras):** `Produtos` (`/produtos`), `Saldo de Estoque` (`/estoque`), `Entradas de Mercadoria` (`/estoque?aba=entradas`), `Fornecedores` (`/fornecedores` — rota própria ou entrada dedicada sem forçar aba em Produtos)
  - **Clientes:** `Clientes` (`/clientes`)
  - **Financeiro:** `Caixas` (`/financeiro/caixas`), `Contas a Receber` (`/financeiro/contas-receber`), `Contas a Pagar` (`/financeiro/contas-pagar`), `Contas e Saldos` (`/financeiro/contas-financeiras`), `Recebimentos de Cartão` (`/financeiro/recebiveis`)
  - **Configurações** (rodapé, filtrado por perfil): `Empresa`, `Usuários`, `Formas de Pagamento` (com atalho cruzado no menu Financeiro), `Dados Bancários`, `Recebimentos e Caixa`, `Categorias` e `Marcas`.

### 8.2 Cabeçalho Unificado (Fim do Duplo `<h1>`)

- Integrar `AppHeader` e `PageHeader`: manter uma barra superior enxuta (`52px`) contendo apenas contexto global (Breadcrumb clicável `Financeiro / Contas a Receber`, indicador rápido de Caixa aberto, Empresa/Usuário + Tema + Sair), deixando o **`<h1>` único** no `PageHeader` da página — ganhando `40px–56px` imediatos de área útil vertical para tabelas em notebooks `1366×768`.

### 8.3 Visão Focada por Perfil (`OPERADOR` vs `GERENTE/ADMIN`)

- Para `OPERADOR`:
  - Sidebar enxuta exibindo apenas o que compete à operação de loja (`Meu Caixa / PDV`, `Vendas realizadas`, `Produtos (consulta)`, `Estoque (consulta)`, `Clientes`).
  - No Dashboard do Operador: foco no **seu turno/caixa**, atalho direto `"Iniciar atendimento no PDV"`, últimas vendas da sessão e consulta rápida de preço de produto — ocultando faturamento global da empresa, saldos bancários e despesas administrativas (salvo se o backend/empresa explicitamente conceder permissão).

### 8.4 Evolução do Console PDV

- **Acalmar a barra superior de comandos:** substituir os 9 blocos sólidos arco-íris por uma barra de atalhos limpa em superfície neutra (`bg.subtle`) com badges de tecla (`F3`, `F5`, `F7`, `F8`, `F9`, `F10 Entrega`) e ícones sutis, reservando **cor sólida primária exclusivamente para `F2 Finalizar venda`**!
- **No PDV Mobile (`< 600px`):** ocultar a grade de teclas `F2..F9`, manter busca/leitor no topo, **lista de itens do carrinho imediatamente visível no centro** e barra inferior fixa com `Total` + `Opções (Cliente/Desconto/Entrega)` + `Pagar`.

---

## 9. Roadmap Sugerido, Organizado por Domínio

### Onda 1 — Correções Críticas `P0` e Segurança Operacional (Curto Prazo / Alto Impacto)
- **Autenticação & Temas:** Corrigir contraste/tokens do Login com tema escuro ativo (`UX-ARG-001`) e remover controles desabilitados enganosos (`UX-ARG-008`).
- **PDV & Caixa:** Ordenar meios de pagamento por prioridade operacional (`Dinheiro`/`PIX` primeiro — `UX-ARG-003`); exibir titular da sessão aberta no Dashboard e orientar saída clara no bloqueio de caixa ocupado (`UX-ARG-002`).
- **Tabelas Globais:** Implementar coluna `Ações` `sticky right` em `AppTable` e compactar colunas de `Contas a Pagar`, `Contas a Receber`, `Produtos`, `Clientes`, `Recebíveis` e `Usuários` para caberem sem perda de ação em `1366×768` e `1440×900` (`UX-ARG-004`).
- **Perfis & Permissões de UI:** Filtrar navegação, KPIs sensíveis e botões administrativos (`+ Nova empresa`, `Contas a Pagar`, `Contas e saldos`) para o perfil `OPERADOR`, alinhado às permissões do backend (`UX-ARG-005`).

### Onda 2 — Unificação do Design System e Shell Global
- **Shell & Navegação:** Unificar Sidebar em coluna única expansível (1 clique, fim da duplicação de ícones e do overlay de `528px` — `UX-ARG-006`), eliminar o duplo `<h1>` entre `AppHeader` e `PageHeader` (`UX-ARG-007`) e realocar `Fornecedores`, `Minha Loja Virtual` e atalhos de `Formas de pagamento` (`UX-ARG-009`, `UX-ARG-010`).
- **Design System:** Consolidar `StatusChip` (incluindo `CONFIRMADA`, `RASCUNHO`, `PARCIALMENTE_PAGA` — `UX-ARG-011`), `KpiCard` único (`UX-ARG-014`), tradução de enums (`CARTEIRA_DIGITAL` — `UX-ARG-012`), `ptBR` locale no MUI (`UX-ARG-029`), `aria-label` contextual por linha (`UX-ARG-028`) e migração de `Empresa`/`FormasPagamento` para `PageFilters` (`UX-ARG-016`).

### Onda 3 — Fluidez de Cadastros, Estoque e Financeiro
- **Cadastros:** Reorganizar `ProdutoForm` com campos essenciais de venda na Aba 1 (`UX-ARG-018`); tornar `Pessoa física` default em `ClienteForm` com máscara CPF/CNPJ e busca ViaCEP (`UX-ARG-019`); remover CPF hardcoded de `Usuarios.tsx` (`UX-ARG-030`).
- **Estoque:** Corrigir select `Situação do estoque`, adicionar rótulos/menu claro às ações de linha (`UX-ARG-021`) e tornar o layout de `Ajuste em massa` progressivo (`UX-ARG-032`).
- **Financeiro & Caixa:** Padronizar `Dialog` vs `Drawer` entre Contas a Pagar e Contas a Receber (`UX-ARG-013`), refinar conferência progressiva no `Fechamento de caixa` e clareza de vendas a prazo na timeline (`UX-ARG-020`), e sincronizar URLs de abas/filtros (`UX-ARG-026`).

### Onda 4 — Refinamento do Console PDV, Responsividade Mobile e Performance
- **PDV:** Refinar hierarquia cromática da barra de comandos (`UX-ARG-017`), adicionar atalho `F10` para `Entrega` e redesenhar o empilhamento do PDV mobile priorizando o carrinho (`UX-ARG-025`).
- **Mobile & Responsividade:** Substituir a faixa lateral fixa de `72px` no mobile por navegação superior/inferior e adicionar renderização em cards para listagens em `< 600px` (`UX-ARG-022`, `UX-ARG-024`).
- **Performance & Código:** Paralelizar consultas do `Dashboard.tsx` (`UX-ARG-034`) e decompor componentes monolíticos (`ProdutoForm`, `Caixa`, `CentralVendas`, `Vendas` — `UX-ARG-035`).

---

## 10. Riscos de Regressão Operacional (Cuidados Obrigatórios na Implementação)

Ao executar as etapas 04 a 07 desta frente, Codex, Argon e Copilot devem proteger rigorosamente os seguintes invariantes:

1. **Contratos HTTP, Multiempresa e Flyway V82:** Nenhuma reformulação de UI deve enviar `empresaId` pelo payload nem exigir alteração não coordenada de migrations aplicadas até V82.
2. **Atalhos e Fluxo Muscular do PDV (`F2`–`F9`, `Ctrl+B`, `Enter`, `Esc`):** Operadores em produção já possuem memória muscular de `Enter` no scanner → foco na quantidade → `Enter` → busca → `F2` pagamento. Mudar cores/layout da barra de comandos **não pode alterar o ciclo de foco nem os bindings de teclado existentes**.
3. **Alocação em Centavos e Idempotência (`crypto.randomUUID()`):** Ao alterar a ordenação padrão das formas de pagamento em `PagamentoVendaDialog` (`UX-ARG-003`), preservar intactas as funções puras de cálculo em `pdv.ts` (`totais`, `parcelamentoValido`, `criarPedido`) e o armazenamento do pedido `pendente` no `sessionStorage`.
4. **Suíte de Testes Frontend Existente (`frontend/tests/*.test.mjs`):** Há testes automatizados que verificam seletores acessíveis (`aria-label`, nomes de abas, `Fixar menu`, `Relatório de preços`, `PDV`). Toda renomeação de rótulo ou mudança de estrutura na Sidebar/Header deve atualizar e revalidar os testes correspondentes na Etapa 07.
5. **Restrição de Perfil `OPERADOR`:** Ocultar menus gerenciais no frontend (`UX-ARG-005`) deve ser validado contra a matriz real de permissões de cada cliente/empresa (confirmando com o Product Owner quais telas o `OPERADOR` deve consultar vs bloquear, sem quebrar fluxos legítimos de abertura/fechamento da própria sessão de caixa).

---

## 11. Skills Utilizadas e Limitações Encontradas

### 11.1 Skills Efetivamente Utilizadas
- **`impeccable` (`v4.13.0` / CLI `0.1.34`):** Executado `impeccable context` e o detector mecânico `impeccable detect --json frontend/src` (que capturou o anti-pattern `gradient-text` em `Login.css:36`), além da aplicação integral das referências `critique.md`, `critique-rubric.md` (10 heurísticas 0–4, checklist de carga cognitiva de 8 pontos e personas), `audit.md` (5 dimensões técnicas 0–4) e `operate.md` (regras de superfícies operacionais densas).
- **`frontend-design`:** Fundamentou a avaliação de especificidade visual, hierarquia tipográfica, contenção de cores saturadas e clareza de microcopy orientada ao usuário final.
- **`web-design-guidelines` (`v1.1.0`):** Aplicado o checklist completo de `references/command.md` sobre código e DOM renderizado (foco visível, `aria-label`, headings `h1`–`h6`, estados de loading com `…`, URL state em abas/filtros, `tabular-nums`, alvos de toque e dark mode `color-scheme`).
- **`agent-browser` (`CLI 0.45.0`):** Sessão dedicada por worktree (`argon-812f414fb421`) utilizada para inspeção da árvore real de acessibilidade (`snapshot -i`) na tela de Login e validação semântica dos controles expostos a leitores de tela.
- **`webapp-testing` (`Playwright Python 1.65.3`):** Scripts em diretório isolado (`scratch/`, fora do repositório) autenticaram pelos formulários reais como `ADMIN` e `OPERADOR`, exercitaram fluxos completos (incluindo criação de entradas sintéticas `RASCUNHO` e `CONFIRMADA` no banco `novexa_ux_argon_v82`), mediram geometria/overflow/alvos em **46 estados de tela** e registraram **70 screenshots** em `screenshots/`.
- **`vercel-react-best-practices` (`v1.0.0`):** Fundamentou a análise de data fetching client-side (`AbortController`, detecção de waterfall sequencial em `Dashboard.tsx` — regra `async-parallel`, e análise de imports lazy).
- **`vercel-composition-patterns` (`v1.0.0`):** Fundamentou o diagnóstico de proliferação de estados/modos booleanos em componentes monolíticos (`ProdutoForm.tsx`, `Caixa.tsx`, `Vendas.tsx`, `AppTable.tsx`) e a proposta de composição do Design System.

### 11.2 Limitações Registradas
1. **Sem `PRODUCT.md` / `DESIGN.md` prévios do Impeccable:** `impeccable context` reportou ausência de `PRODUCT.md`, `DESIGN.md` e `.agents/hooks.json` no repositório; conforme restrição da Etapa 03.2 (não alterar arquivos fora da pasta de auditoria), nenhum artefato do Impeccable foi gravado na raiz do projeto.
2. **Data inputs em Chromium Headless:** O Chromium headless do ambiente Windows renderizou a máscara visual interna de `<input type="date">` como `mm/dd/yyyy`, o que inclusive ajudou a comprovar a vulnerabilidade de localização de inputs nativos de data quando o navegador do cliente não está configurado em `pt-BR`.
3. **Dados sintéticos em `Minha Loja Virtual` e `Devoluções`:** O seed homologado possui 0 lojas virtuais cadastradas (permitindo auditar o estado vazio real) e a flag `VITE_DEVOLUCOES_ATIVADAS` está desativada por padrão no runner local (`navigation.tsx:56`), de modo que a rota `/devolucoes` foi avaliada via inspeção estática e pontos de entrada na Central de Vendas.
4. **Isolamento estrito cumprido:** Nenhum arquivo de código-fonte, migration, dependência ou outra worktree foi alterado; os serviços locais (`8082` e `5175`) foram encerrados ao término da coleta.
