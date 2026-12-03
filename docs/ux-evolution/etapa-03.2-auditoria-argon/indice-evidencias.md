# Índice de Evidências Visuais (Screenshots) — Etapa 03.2 (Argon)

Todas as capturas foram obtidas da aplicação **Novexa ERP em execução real** no ambiente isolado do Argon (`http://127.0.0.1:5175` ↔ `http://127.0.0.1:8082`, banco `novexa_ux_argon_v82`) e estão armazenadas em `./screenshots/`.

| Arquivo | Viewport | Tema | Perfil | Superfície / Achados Comprovados |
|---|---|---|---|---|
| `01-login-desktop-1440.png` | 1440×900 | Dark salvo | Público | **Bug P0 (`UX-ARG-001`):** Card de login escuro com marca `NOVEXA` e labels `CPF`/`Senha` quase invisíveis; `gradient-text`; controles `disabled` (`UX-ARG-008`). |
| `01b-login-light-1440.png` | 1440×900 | Light | Público | Referência comparativa do Login em modo claro; comprova chip `"Compras"` inexistente e 3 controles desabilitados (`UX-ARG-008`). |
| `02-login-validacao-cpf.png` | 1440×900 | Dark salvo | Público | Feedback inline de validação de CPF inválido no Login. |
| `03-login-mobile-390-fullpage.png` | 390×844 | Dark salvo | Público | Login mobile full-page (`1780px` de altura) empilhando banner institucional inteiro abaixo da dobra (`UX-ARG-008`). |
| `04-recuperar-senha-indisponivel.png` | 1440×900 | Dark salvo | Público | Rota `/recuperar-senha` com aviso informativo de indisponibilidade de e-mail no ambiente local. |
| `05-dashboard-admin-light-1440.png` | 1440×900 | Light | ADMIN | Dashboard claro; card `"Caixa operacional — Caixa aberto"` omitindo operador titular (`UX-ARG-002`). |
| `06-sidebar-3-colunas-sobrepostas.png` | 1440×900 | Light | ADMIN | **Achado `UX-ARG-006`:** Sidebar com 3 colunas (`56px + 208px + 264px = 528px`), ícones duplicados e sobreposição do conteúdo. |
| `07-produtos-listagem-1440.png` | 1440×900 | Light | ADMIN | Duplo `<h1>` (`UX-ARG-007`), aba `Fornecedores` acoplada (`UX-ARG-009`) e **corte da coluna `Ações` em 1440px** (`UX-ARG-004`). |
| `08-produto-modal-aba-dados-gerais.png` | 1440×900 | Light | ADMIN | **Achado `UX-ARG-018`:** Aba 1 de Novo Produto sem `Preço de venda` e sem `Unidade`, com `Descrição` longa. |
| `09-produto-modal-aba-precos-estoque.png` | 1440×900 | Light | ADMIN | Aba 2 (`Preços e estoque`) escondendo os campos obrigatórios de operação de venda. |
| `10-fornecedores-aba-em-produtos.png` | 1440×900 | Light | ADMIN | Fornecedores renderizado dentro da URL/abas de `/produtos?aba=fornecedores` (`UX-ARG-009`). |
| `11-minha-loja-virtual.png` | 1440×900 | Light | ADMIN | **Achado `UX-ARG-009` / `UX-ARG-014`:** Menu destaca `Cadastros`, mas breadcrumb diz `Vender > Minha Loja Virtual`; header e KPIs próprios. |
| `12-clientes-listagem.png` | 1440×900 | Light | ADMIN | Colunas `Situação` e `Ações` 100% cortadas fora da tela em `1440×900` (`UX-ARG-004`). |
| `13-cliente-modal-cadastro.png` | 1440×900 | Light | ADMIN | **Achado `UX-ARG-019`:** Novo cliente inicia em `Pessoa jurídica` (`CNPJ` + `Inscrição estadual`). |
| `14-estoque-saldo.png` | 1440×900 | Light | ADMIN | **Achado `UX-ARG-021`:** Colisão de texto em `Situação do estoque▾` e 4 ícones de ação sem rótulo textual. |
| `15-estoque-ajuste-em-massa.png` | 1440×900 | Light | ADMIN | **Achado `UX-ARG-032`:** Divisão 50/50 truncando placeholder `"...do produt"` com metade direita vazia. |
| `16-estoque-entradas.png` | 1440×900 | Light | ADMIN | Estado vazio de Entradas de mercadoria + inputs de data `mm/dd/yyyy` (`UX-ARG-023`). |
| `16b-estoque-entradas-com-rascunho-chip.png` | 1440×900 | Light | ADMIN | **Achado `UX-ARG-011`:** Entradas `CONFIRMADA` e `RASCUNHO` renderizadas na mesma cor cinza neutra em caixa alta. |
| `17-estoque-entrada-manual-form.png` | 1440×900 | Light | ADMIN | Modal de Entrada manual com links de consulta em nova aba (`UX-ARG-036`) e botões `+ Novo` inline. |
| `18-central-vendas-consulta.png` | 1440×900 | Light | ADMIN | Central de Vendas com coluna `Itens` preenchida por `—` (`UX-ARG-031`) e datas `mm/dd/yyyy`. |
| `19-central-vendas-detalhe-modal.png` | 1440×900 | Light | ADMIN | Detalhe expandido/modal da venda com separação clara entre Total, Pagamentos registrados e A receber (`POS-06`). |
| `20-central-vendas-analise.png` | 1440×900 | Light | ADMIN | Análise de vendas: badge `"Sem base anterior"` encostando na borda (`UX-ARG-033`) e botão de ranking solto no rodapé (`UX-ARG-038`). |
| `21-financeiro-caixas-sessao.png` | 1440×900 | Light | ADMIN | **Achado `UX-ARG-020`:** Timeline da sessão listando venda a prazo como `+R$ 34,90` e botão `Fechar Caixa` com ícone `⊘` em 100% da largura. |
| `22-caixa-modal-fechamento-conferencia.png` | 1440×900 | Light | ADMIN | **Achado `UX-ARG-020`:** Modal de fechamento pré-expandindo campos obrigatórios de Cofre antes da contagem física. |
| `23-contas-saldos-cofre.png` | 1440×900 | Light | ADMIN | **Achado `UX-ARG-015`:** Divergência `Contas e saldos` (Header) vs `Contas Financeiras` (`PageHeader`). |
| `24-contas-saldos-drawer-nova-conta.png` | 1440×900 | Light | ADMIN | Modal de Nova Conta Financeira exigindo ir a `Dados bancários (nova aba)` + `Atualizar contas bancárias` (`UX-ARG-036`). |
| `25-contas-pagar-1440.png` | 1440×900 | Light | ADMIN | **Achado `UX-ARG-004`:** Cabeçalho `Vencimento ↑ ...` truncado e coluna `Ações` (`Pagar`) 100% cortada fora da tela em `1440×900`. |
| `26-contas-pagar-drawer-nova-conta.png` | 1440×900 | Light | ADMIN | **Achado `UX-ARG-013` / `UX-ARG-033`:** `Nova conta a pagar` abre em `Drawer` lateral com placeholder `"referênci"` cortado. |
| `27-contas-receber-1440.png` | 1440×900 | Light | ADMIN | **Achado `UX-ARG-004`:** `Valor origin` cortado nos centavos e colunas `Recebido` e `Ações` (`Receber`) 100% invisíveis em `1440×900`. |
| `27b-contas-receber-1440-menu-recolhido.png` | 1440×900 | Light | ADMIN | Comprova que **mesmo recolhendo a Sidebar**, `Contas a Receber` (`1481px`) ainda corta o botão `Receber` (`Rece`) em `1440×900`. |
| `28-contas-receber-modal-nova-conta.png` | 1440×900 | Light | ADMIN | **Achado `UX-ARG-013`:** `Nova conta a receber` abre em Modal centralizado (enquanto Contas a Pagar usa Drawer). |
| `29-recebimentos-cartao.png` | 1440×900 | Light | ADMIN | **Achado `UX-ARG-004` / `UX-ARG-033`:** Corte da coluna direita e `Ações` em `1440×900`, além de duplo `—` empilhado. |
| `30-configuracoes-central.png` | 1440×900 | Light | ADMIN | Central `/configuracoes` organizada por grupos para perfil `ADMIN`. |
| `31-config-empresas.png` | 1440×900 | Light | ADMIN | Tela `Empresas` usando `AppTable` legado (`UX-ARG-016`), botão `+ Nova empresa` (`UX-ARG-039`) e `Ações` cortada. |
| `32-config-usuarios.png` | 1440×900 | Light | ADMIN | **Achado `UX-ARG-030`:** CPF sem máscara repetido em `Login` e corte de `Situação`/`Ações` em `1440×900`. |
| `33-config-formas-pagamento.png` | 1440×900 | Light | ADMIN | **Achado `UX-ARG-012`:** Enum técnico `CARTEIRA_DIGITAL` exposto em `Conta destino`. |
| `34-config-dados-bancarios.png` | 1440×900 | Light | ADMIN | Abas `Bancos` / `Agências` / `Contas Bancárias` sem sincronização na URL (`UX-ARG-026`). |
| `35-config-recebimentos-caixa.png` | 1440×900 | Light | ADMIN | Políticas gerenciais de recebimento e conferência de fechamento. |
| `36-config-categorias-produtos.png` | 1440×900 | Light | ADMIN | Cadastro de Categorias e Subcategorias com abas sincronizadas por URL. |
| `37-config-marcas-produtos.png` | 1440×900 | Light | ADMIN | Cadastro de Marcas de Produtos. |
| `38-pdv-console-vazio-1440.png` | 1440×900 | Light | ADMIN | **Bug P0 (`UX-ARG-002`):** ADMIN bloqueado no PDV sem caixas disponíveis porque a sessão aberta pertence ao Operador. |
| `38b-pdv-operador-ativo-vazio-1440.png` | 1440×900 | Light | OPERADOR | Console PDV ativo na Sessão #1 do Operador. |
| `39-pdv-busca-dropdown-e-carrinho.png` | 1440×900 | Light | OPERADOR | Busca rápida no PDV, carrinho com item e barra de 9 botões arco-íris saturados (`UX-ARG-017`). |
| `40-pdv-busca-avancada-dialog.png` | 1440×900 | Light | OPERADOR | Diálogo de Busca Avançada de Produtos (`Ctrl+B`) com imagens sintéticas locais funcionando (`POS-05`). |
| `40b-pdv-desconto-dialog.png` | 1440×900 | Light | OPERADOR | Diálogo de Desconto (`F7`) no PDV. |
| `41-pdv-pagamento-dialog.png` | 1440×900 | Light | OPERADOR | **Bug P0 (`UX-ARG-003`):** `UX03 Cartao credito` pré-selecionado automaticamente antes de `Dinheiro` e `PIX`. |
| `42-dashboard-dark-1440.png` | 1440×900 | Dark | ADMIN | Dashboard em modo escuro com bom contraste de superfícies (`POS-07`). |
| `43-contas-receber-dark-1440.png` | 1440×900 | Dark | ADMIN | Contas a Receber em modo escuro (mantendo o corte horizontal de colunas). |
| `43b-produtos-dark-1440.png` | 1440×900 | Dark | ADMIN | Produtos em modo escuro. |
| `44-pdv-console-dark-1440.png` | 1440×900 | Dark | OPERADOR | Console PDV em modo escuro real (`novexa-theme-choice="dark"`). |
| `45-notebook-1366x768-dashboard.png` | 1366×768 | Light | ADMIN | Dashboard em resolução de notebook de balcão (`1366×768`). |
| `46-notebook-1366x768-produtos-overflow.png` | 1366×768 | Light | ADMIN | Produtos em `1366×768`: coluna `Ações` 100% oculta fora da viewport (`1036px < 1214px`) e apenas 5 linhas visíveis. |
| `47-notebook-1366x768-contas-receber-overflow.png` | 1366×768 | Light | ADMIN | Contas a Receber em `1366×768`: corte severo (`1036px < 1481px`). |
| `48-notebook-1366x768-pdv.png` | 1366×768 | Light | OPERADOR | PDV em notebook `1366×768` (encaixe funcional adequado em 100dvh). |
| `49-tablet-1024x768-dashboard.png` | 1024×768 | Light | ADMIN | Dashboard em tablet `1024×768` (Sidebar fixa consome 27% da tela). |
| `50-tablet-1024x768-produtos.png` | 1024×768 | Light | ADMIN | Produtos em tablet `1024×768` (`694px` úteis vs `1214px` da tabela). |
| `51-tablet-1024x768-pdv.png` | 1024×768 | Light | OPERADOR | PDV em tablet `1024×768` (barra de comandos quebra em 2 linhas de 5+4 botões). |
| `52-mobile-390x844-dashboard.png` | 390×844 | Light | ADMIN | **Achado `UX-ARG-024`:** Rail lateral fixo de `72px` truncando KPIs no celular. |
| `52b-mobile-390x844-menu-aberto.png` | 390×844 | Light | ADMIN | Submenu aberto sobreposto no mobile `390×844`. |
| `53-mobile-390x844-produtos-tabela.png` | 390×844 | Light | ADMIN | **Achado `UX-ARG-022`:** Tabela de Produtos cortada em `284px` úteis e 720px de cabeçalho/filtros antes da 1ª linha. |
| `54-mobile-390x844-contas-pagar-tabela.png` | 390×844 | Light | ADMIN | Contas a Pagar sem modo card no mobile (`284px` vs `1423px`). |
| `55-mobile-390x844-contas-receber-cards.png` | 390×844 | Light | ADMIN | Contas a Receber usando `ContaReceberMobileList` em cards no mobile (referência positiva para replicar). |
| `56-mobile-390x844-pdv.png` | 390×844 | Light | OPERADOR | **Achado `UX-ARG-025`:** PDV mobile com 9 teclas `F`, quebra `"Observaçõe / s"` e itens do carrinho ocultos fora da dobra. |
| `57-operador-dashboard-1440.png` | 1440×900 | Light | OPERADOR | **Achado `UX-ARG-005`:** Operador visualizando faturamento total da loja e todos os menus financeiros. |
| `58-operador-configuracoes.png` | 1440×900 | Light | OPERADOR | Central de Configurações vista pelo Operador (omite `Usuários` e `Recebimentos e Caixa`, mas mantém `Empresas` e `Dados bancários`). |
| `59-operador-empresa-acesso.png` | 1440×900 | Light | OPERADOR | **Achado `UX-ARG-005`:** Operador na tela `Empresas` com botão `+ Nova empresa` visível e habilitado. |
| `60-operador-contas-pagar.png` | 1440×900 | Light | OPERADOR | **Achado `UX-ARG-005`:** Operador visualizando todas as despesas/fornecedores da empresa em `Contas a Pagar`. |
| `61-operador-contas-saldos.png` | 1440×900 | Light | OPERADOR | **Achado `UX-ARG-005`:** Operador visualizando saldo total das contas financeiras da empresa (`R$ 4.917,80`). |
| `62-operador-caixas.png` | 1440×900 | Light | OPERADOR | Tela `Caixas` vista pelo Operador (botões gerenciais Suprimento/Sangria ocultos, `Fechar Caixa` próprio disponível). |
| `63-operador-central-vendas.png` | 1440×900 | Light | OPERADOR | Central de Vendas vista pelo Operador (aba `Análise de vendas` e botão cancelar ocultos corretamente). |
| `64-operador-pdv-bloqueio-sessao.png` | 1440×900 | Light | OPERADOR | Captura da primeira rodada (Sessão #1 em andamento pelo Operador). |
