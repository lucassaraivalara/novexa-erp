# Evolução por Domínio — Novexa ERP (Etapa 04.1)

Especificação detalhada dos **13 domínios** do sistema, integrando achados visuais (`UX-ARG-*`) e técnicos (`TEC-*`), preservando 100% das regras de negócio, contratos REST, isolamento multiempresa e produtividade operacional.

---

## 1. Login e Recuperação de Senha (`/login`, `/recuperar-senha`, `/redefinir-senha`)
- **Problemas atuais:** `UX-ARG-001` (labels `CPF`/`Senha` e marca invisíveis quando tema escuro está salvo — contraste `1,16:1`), `UX-ARG-008` (3 controles `disabled` fixos, chip `"Compras"` inexistente, `gradient-text` e `1780px` de scroll no mobile), `UX-ARG-027` (links `< 24px`), `TEC-007` (smoke E2E buscando `"Entrar"`), `TEC-001` (JWT em `localStorage` — decisão arquitetural separada).
- **Experiência desejada:** Porta de entrada rápida, limpa e confiável tanto de dia quanto à noite (tema escuro real), sem falsas affordances e sem rolagem no celular.
- **Alterações propostas:**
  - Migrar o card de login e fundo para tokens semânticos MUI Claro/Escuro, removendo cores fixas em `Login.css` e o `gradient-text`.
  - Remover checkbox morto `"Manter conectado"` e botão morto `"Fale com o suporte"`; mostrar `"Esqueci minha senha"` apenas quando `recuperacaoHabilitada === true`, exibindo rodapé informativo curto quando desabilitado.
  - Atualizar lista institucional para benefícios reais do varejo (sem `"Compras"`) e ocultar a coluna institucional em `< 900px` (`display: none`), mantendo 100% do login acima da dobra no mobile.
  - Padronizar `"Entrando…"` e manter o rótulo `"Acessar"` (sincronizando o smoke E2E em `TEC-007`).
- **Benefícios operacionais:** Elimina bloqueio visual P0 em troca de turno no modo escuro; reduz altura mobile de `1780px` para `100dvh` (zero rolagem).
- **Prioridade:** `P0` · **Complexidade:** Baixa (`P`)
- **Dependências:** Fundação de tokens (`TASK-UX-02`).
- **Riscos de regressão:** Baixo; preservar validação de CPF, fluxo `?sessao=expirada` (aviso de rascunho PDV preservado) e `RecuperacaoSenha`.
- **Critérios de aceitação:** Contraste `≥ 4,5:1` em Claro e Escuro; zero controles `disabled` permanentes; zero `gradient-text` no `impeccable detect`; zero rolagem vertical em `390×844`; smoke E2E autenticando com sucesso.

---

## 2. Navegação Global e Shell (`Sidebar`, `AppHeader`, `MainLayout`, `navigation.tsx`)
- **Problemas atuais:** `UX-ARG-005` (menu sem recorte para `OPERADOR`), `UX-ARG-006` (Sidebar de 3 colunas `528px`, 7 ícones duplicados e 2 cliques obrigatórios), `UX-ARG-007` (duplo `<h1>` em 18 rotas), `UX-ARG-009` (`Fornecedores` em `Produtos`; `Loja Virtual` em `Cadastros`), `UX-ARG-010` (`Formas de pagamento` / `Dados bancários` fora de `Financeiro`), `UX-ARG-024` (rail de `72px` fixo no mobile), `TEC-002` (`layoutTokens` congelado no tema claro).
- **Experiência desejada:** Navegação previsível em **1 clique** no desktop, sem desperdício lateral ou vertical, com visão focada por perfil e navegação mobile nativa em barra inferior + drawer.
- **Alterações propostas:**
  - Substituir a Sidebar de 3 colunas por **coluna única expansível (`244px` expandida com acordeão / `64px` recolhida)** e transferir o seletor de tema para o `AppHeader`.
  - Reduzir `AppHeader` para `52px`, trocar seu `<h1>` por `<nav>` breadcrumb + indicador clicável de status do caixa (`Caixa #1`).
  - Reorganizar árvore por jornada real do comerciante: `Visão geral`, `Vendas & Canais` (`PDV`, `Central de Vendas`, `Análise`, `Minha Loja Virtual`), `Catálogo & Estoque` (`Produtos`, `Saldo`, `Entradas`, `Fornecedores`), `Clientes`, `Financeiro` (`Caixas`, `Contas a Receber`, `Contas a Pagar`, `Contas e Saldos`, `Recebimentos de Cartão` + atalho para `Formas de pagamento`) e `Configurações` no rodapé.
  - Filtrar visibilidade de itens gerenciais/administrativos na Sidebar quando `perfil === "OPERADOR"`, mantendo rotas antigas acessíveis por URL compatível e backend como autoridade final.
  - Em `< 600px`, remover rail lateral fixo e ativar Bottom Navigation Bar (`56px`) + Drawer acionado pelo topo.
- **Benefícios operacionais:** Reduz em **50% os cliques** de navegação (2 → 1 clique), recupera **`+72px` de largura no mobile** e **`+48px` verticais** em notebooks `1366×768`.
- **Prioridade:** `P0/P1` · **Complexidade:** Média (`M`)
- **Dependências:** Fundação de tokens (`TASK-UX-02`) e validação da matriz de visibilidade `OPERADOR` com o PO.
- **Riscos de regressão:** Alto (afeta todas as 21 telas e os 33 testes de `sidebar-fixar`/`layout`/`dark-mode`). Exige atualização coordenada desses testes.
- **Critérios de aceitação:** `h1Count === 1` em todas as rotas; 1 clique para sub-rotas no desktop expandido; persistência `novexa-menu-fixed` preservada; zero overflow em `1440/1366/1024/390`; teclado (`Tab`, `Esc`, setas) funcional.

---

## 3. Dashboard (`/dashboard`)
- **Problemas atuais:** `UX-ARG-002` (card `"Caixa operacional"` omite titular da sessão e exibe `"Vender"` mesmo quando o usuário logado não tem sessão aberta), `UX-ARG-005` (expõe faturamento total ao `OPERADOR`), `UX-ARG-014` (`MetricCard` isolado), `UX-ARG-034` (waterfall HTTP sequencial entre resumo e últimas vendas), `UX-ARG-040` (sem guia de primeiros passos para loja nova).
- **Experiência desejada:** Painel de abertura de dia que responde em 3 segundos: *"Quanto vendi hoje? Meu caixa está aberto? Há estoque crítico ou conta vencendo?"* — adaptado ao perfil logado.
- **Alterações propostas:**
  - Adotar o `KpiCard` unificado nos 6 indicadores (4 principais em destaque + 2 operacionais, sem truncar títulos no mobile).
  - No card `Caixa operacional`, exibir **operador titular + horário de abertura** em cada sessão aberta; só exibir CTA primário `"Vender"` quando houver sessão própria do usuário logado; caso contrário exibir `"Abrir meu caixa"` ou `"Ver sessão em andamento"` com explicação clara.
  - Para perfil `OPERADOR`, exibir visão operacional focada no próprio turno/caixa, atalho direto ao PDV e consulta rápida, ocultando faturamento consolidado se definido na matriz de perfil.
  - Disparar `buscarResumoDashboard` e `listarVendasPaginado` em paralelo com `Promise.allSettled` (`UX-ARG-034`).
  - Adicionar card recolhível `"Primeiros passos"` somente quando faltarem cadastros-base (caixa/produtos/pagamento).
- **Benefícios operacionais:** Elimina a frustração P0 de clicar em `"Vender"` e cair em bloqueio; acelera o carregamento inicial da home.
- **Prioridade:** `P0/P1` · **Complexidade:** Baixa/Média (`P`)
- **Dependências:** `KpiCard` (`TASK-UX-02`).
- **Riscos de regressão:** Baixo; manter endpoints `/dashboard/resumo` e `/vendas` inalterados.
- **Critérios de aceitação:** Titular da sessão visível no card; zero chamadas sequenciais desnecessárias; skeletons idênticos ao layout final; legível sem truncamento em `390×844` e `1366×768`.

---

## 4. PDV (`/pdv` — `Vendas.tsx`, `PagamentoVendaDialog.tsx`, `SessaoCaixaPDVDialog.tsx`)
- **Problemas atuais:** `UX-ARG-002` (modal `Abrir Caixa` sem saída útil quando todos os caixas estão ocupados por outro usuário), `UX-ARG-003` (pré-seleção alfabética de `Cartão de crédito` antes de `Dinheiro`/`PIX`), `UX-ARG-017` (barra de 9 botões arco-íris saturados + `Entrega` sem atalho), `UX-ARG-025` (PDV mobile esconde itens do carrinho e quebra `"Observaçõe / s"`), `UX-ARG-027` (botões `+/-` e lixeira `26×28px`), `TEC-005` (`Vendas.tsx` com 686L e risco muito alto).
- **Experiência desejada:** Console de altíssima velocidade no balcão (zero erro de lançamento no pagamento, hierarquia calma que leva o olho direto ao Total e ao `F2 Finalizar`) e operação touch funcional em tablet/celular.
- **Alterações propostas:**
  - **Onda 2 (cirúrgica / P0):**
    1. Em `PagamentoVendaDialog.tsx`, ordenar os meios por prioridade operacional (`DINHEIRO` → `PIX` → `DEBITO` → `CREDITO` → `A_PRAZO`), garantindo que `F2 → F2` nunca lance cartão por acidente.
    2. Em `SessaoCaixaPDVDialog.tsx`, quando `caixasAtivos.length === 0`, listar os caixas atualmente abertos e seus operadores titulares + botões `"Gerenciar Caixas"` e `"Voltar ao Dashboard"`.
  - **Onda 4 (visual + mobile, após congelar contratos com Codex):**
    3. Substituir os 9 blocos arco-íris por barra de ferramentas neutra (`bg.subtle`) com badges de tecla (`F3`, `F5`, `F7`, `F8`, `F9`, `F10 Entrega`) — único preenchimento verde sólido em **`F2 Finalizar venda`**.
    4. Aumentar alvos `+/-` e remover item para `32×32px` desktop / `44×44px` mobile.
    5. No mobile (`< 600px`), ocultar grade `F2..F9` (agrupando opcionais em menu `Mais`), manter busca fixa no topo, **lista do carrinho imediatamente visível** e barra sticky `Total + Pagar`.
- **Benefícios operacionais:** Elimina erros financeiros silenciosos no pagamento rápido; destrava entendimento de troca de turno; torna o PDV utilizável em celular/tablet.
- **Prioridade:** `P0` (pagamento/sessão) · `P1/P2` (visual/mobile) · **Complexidade:** Alta (`M`–`G`)
- **Dependências:** Testes E2E/PDV estabilizados (`TEC-007/008`); decomposição de apresentação revisada pelo Codex (`TEC-005`).
- **Riscos de regressão:** **Muito alto** (estoque, caixa, troco, misto, UUID de idempotência, rascunho `sessionStorage`, atalhos `F2–F9` e `Ctrl+B`). Não tocar em `pdv.ts` nem no contrato `POST /vendas`.
- **Critérios de aceitação:** `Dinheiro`/`PIX` priorizados sobre `Cartão` no `F2`; todos os testes `pdv*.test.mjs` 100% aprovados; venda completa em dinheiro, PIX e mista validada por teclado sem mouse; carrinho visível acima da dobra em `390×844`.

---

## 5. Central de Vendas, Análise de Vendas e Devoluções (`/vendas`, `/devolucoes`)
- **Problemas atuais:** `UX-ARG-023` (datas `mm/dd/yyyy`), `UX-ARG-028` (`aria-label` repetido sem `#id` da venda), `UX-ARG-031` (coluna `Itens` exibe `—` até expandir), `UX-ARG-033` (badge `"Sem base anterior"` colando na borda em Análise), `UX-ARG-038` (ranking escondido num botão de texto solto), `TEC-006` (chunk `DashboardAnalise` `410 kB`).
- **Experiência desejada:** Consulta instantânea de vendas sem colunas mortas, análise gerencial coesa com `KpiCard` e acesso óbvio ao ranking de produtos.
- **Alterações propostas:**
  - Remover coluna `Itens` vazia da grade principal (ou preencher se o resumo já retornar contagem) — deixando a tabela ainda mais limpa em `1366×768`.
  - Migrar filtros de data para `CampoDataPtBr` e contextualizar `aria-label` (`"Consultar venda #4"`).
  - Na `Análise de vendas`, migrar os 4 KPIs superiores para `KpiCard`, corrigir margem do badge `"Sem base anterior"` e transformar `"Consultar ranking de produtos e categorias"` em seção `Paper` expansível com ícone/chevron.
  - Em `Devolucoes.tsx`, herdar `PageHeader`, `AppTable 2.0` e `StatusChip` canônico.
- **Benefícios operacionais:** Elimina ruído visual na grade de vendas e aumenta descoberta do ranking de produtos mais vendidos.
- **Prioridade:** `P2` · **Complexidade:** Baixa/Média (`P`)
- **Dependências:** `KpiCard`, `CampoDataPtBr`, `AppTable 2.0`.
- **Riscos de regressão:** Baixo/Médio (preservar links `?vendaId=...`, exportação CSV e diferenciação entre data de criação e faturamento).
- **Critérios de aceitação:** Zero coluna vazia `—`; datas exibidas em `dd/mm/aaaa`; badges sem colisão em `1366×768`; exportações CSV e detalhe de venda/PIX preservados.

---

## 6. Produtos, Categorias e Marcas (`/produtos`, `/configuracoes/categorias-produtos`, `/configuracoes/marcas-produtos`)
- **Problemas atuais:** `UX-ARG-004` (`minWidth: 1214` corta `Duplicar` e `Inativar` em `1440×900` e `1366×768`), `UX-ARG-009` (`Fornecedores` preso como aba em `ProdutosArea.tsx`), `UX-ARG-011` (`Chip` verde sólido divergente de `StatusChip`), `UX-ARG-018` (`Preço de venda *` e `Unidade` escondidos na Aba 2 de `ProdutoForm.tsx`), `UX-ARG-026` (filtros/página fora da URL), `UX-ARG-028/029` (labels repetidos e `Autocomplete` em inglês), `TEC-004` (`ProdutoForm.tsx` com 1.259L + upload híbrido WebP).
- **Experiência desejada:** Catálogo 100% visível em notebooks de balcão e cadastro de novo produto concluído em **1 única tela** para os 85% de itens comuns, mantendo acesso organizado às abas avançadas (Fornecedores, Kit/Combo, Fiscal).
- **Alterações propostas:**
  - Desacoplar `Fornecedores` de `ProdutosArea.tsx` (eliminando a barra de abas desnecessária em `/produtos`, mantendo redirect/compatibilidade caso alguém acesse `/produtos?aba=fornecedores`).
  - Ajustar larguras e ativar `stickyActions` + `renderMobileCard` em `AppTable` + `StatusChip` + `obterAriaLabel` com nome do produto.
  - Consolidar `ClassificacaoProdutoCampos` dentro do slot `filtrosAvancados` de `PageFilters` (reduzindo altura antes da tabela no mobile de `720px` para `< 260px`!).
  - **Modularizar e reorganizar `ProdutoForm`** (Codex decompõe submódulos preservando upload híbrido WebP; Argon reorganiza abas): **Aba 1 "Essencial"** reúne `Nome *`, `Preço de venda *`, `Preço de custo`, `Unidade *`, `EAN`, `Código interno`, `Estoque mínimo`, `Controla estoque`, `Ativo` e `Imagem`; **Aba 2 "Classificação & Detalhes"** reúne `Categoria`, `Subcategoria`, `Marca` e `Descrição (2000)`; mantém `Fornecedores`, `Kit/Combo` e `Fiscal`.
  - Padronizar `CategoriasProdutos` e `Marcas` com `StatusChip` e `ConfirmDialog`.
- **Benefícios operacionais:** Reduz cliques e tempo de cadastro de produto em **~40%**; torna todas as ações visíveis em `1366×768`; recupera `460px` verticais no mobile.
- **Prioridade:** `P0` (tabela/ações) · `P1` (Aba 1 Essencial e desacoplamento) · **Complexidade:** Alta (`M`–`G`)
- **Dependências:** `AppTable 2.0`, `StatusChip` e decomposição modular de `ProdutoForm` pelo Codex (`TEC-004`).
- **Riscos de regressão:** Alto (upload híbrido JPG/PNG/WebP até 10 MiB / 2 MiB, Kit/Combo, vínculos de fornecedor, Relatório de Preços e testes `produto*.test.mjs`).
- **Critérios de aceitação:** Ações `Editar`, `Duplicar` e `Inativar` visíveis sem scroll em `1366×768`; novo produto cadastrado com sucesso sem sair da Aba 1; upload/remoção/preview de imagem e testes existentes 100% aprovados.

---

## 7. Minha Loja Virtual (`/minha-loja-virtual`)
- **Problemas atuais:** `UX-ARG-009` (alocada em `Cadastros` na Sidebar enquanto exibe breadcrumb `Vender > Minha Loja Virtual`), `UX-ARG-014` (`LojaIndicadores` e `LojaCabecalho` fora do padrão `PageHeader`/`KpiCard`).
- **Experiência desejada:** Integrada naturalmente ao domínio `Vendas & Canais`, com a mesma identidade visual e componentes do restante do ERP.
- **Alterações propostas:**
  - Mover entrada do menu para `Vendas & Canais → Minha Loja Virtual` e remover breadcrumb duplicado interno (`LojaCabecalho`), adotando `PageHeader` + `KpiCard` unificado + `StatusChip`.
- **Benefícios operacionais:** Elimina confusão de localização e reduz inconsistência visual.
- **Prioridade:** `P1/P2` · **Complexidade:** Baixa (`P`)
- **Dependências:** Nova Sidebar (`TASK-UX-03`) e `KpiCard` (`TASK-UX-02`).
- **Riscos de regressão:** Baixo (preservar fluxo `reabrirProdutosLojaId` e contrato público do Site-Loja sem alterar regras comerciais).
- **Critérios de aceitação:** Menu destaca `Vendas & Canais`; `h1Count === 1`; estado vazio e gestão de produtos preservados.

---

## 8. Clientes (`/clientes`)
- **Problemas atuais:** `UX-ARG-004` (`minWidth: 1300` corta `Situação` e `Ações` em `1440×900`), `UX-ARG-011` (`Chip` fora do `StatusChip`), `UX-ARG-019` (default `Pessoa jurídica` / `CNPJ` em ERP de varejo PF; sem máscara CPF/CNPJ e sem ViaCEP no endereço), `UX-ARG-022` (sem cards mobile).
- **Experiência desejada:** Cadastro ágil de clientes de balcão/entrega em poucos segundos (PF por padrão, busca de CEP automática) e listagem completa sem corte horizontal.
- **Alterações propostas:**
  - Unir `Nome / Razão social` + `Nome fantasia` na mesma célula (reduzindo largura mínima para `~960px`), aplicar `StatusChip`, `stickyActions` e `renderMobileCard`.
  - Alterar default de `ClienteForm` para **`FISICA` (CPF)** com toggle limpo `Pessoa Física | Pessoa Jurídica`, máscara automática de CPF/CNPJ e telefone, e consulta **ViaCEP** (`useConsultaCep`) dentro de `EnderecoDialog`.
- **Benefícios operacionais:** Reduz passos em 90%+ dos cadastros de clientes de bairro/delivery; elimina erros de digitação de endereço e documento.
- **Prioridade:** `P0` (corte tabela) · `P1` (PF-first + ViaCEP) · **Complexidade:** Baixa/Média (`P`)
- **Dependências:** `AppTable 2.0`, `useConsultaCep`.
- **Riscos de regressão:** Baixo (preservar contrato `ClienteInput` e validação de limite de crédito).
- **Critérios de aceitação:** `Situação` e `Ações` visíveis em `1366×768`; Novo cliente abre em Pessoa Física com máscara CPF; endereço preenche por CEP mantendo edição manual em caso de falha ViaCEP.

---

## 9. Fornecedores (`/fornecedores` — legado `/produtos?aba=fornecedores`)
- **Problemas atuais:** `UX-ARG-009` (acoplado à rota/abas de Produtos), `UX-ARG-022` (sem cards mobile), `UX-ARG-028` (labels repetidos de ação).
- **Experiência desejada:** Módulo independente dentro de `Catálogo & Estoque` (ou `Compras & Suprimentos`), com acesso direto em 1 clique e busca de CEP no formulário.
- **Alterações propostas:**
  - Promover `/fornecedores` como rota própria de 1º nível (mantendo compatibilidade automática com `/produtos?aba=fornecedores` para links antigos como `EntradaMercadoriaForm`).
  - Adicionar `obterAriaLabel` por fornecedor, `renderMobileCard` e `useConsultaCep` em `FornecedorForm`.
- **Benefícios operacionais:** Fim da confusão conceitual "Fornecedor dentro de Produto"; acesso direto em 1 clique.
- **Prioridade:** `P1` · **Complexidade:** Baixa (`P`)
- **Dependências:** Nova Sidebar (`TASK-UX-03`).
- **Riscos de regressão:** Baixo (validar links de `EntradaMercadoriaForm` e `ContasPagar`).
- **Critérios de aceitação:** `/fornecedores` e `/produtos?aba=fornecedores` funcionam; menu destaca `Fornecedores` corretamente; mobile em cards legível.

---

## 10. Estoque — Saldo, Ajuste em Massa e Entradas de Mercadoria (`/estoque`)
- **Problemas atuais:** `UX-ARG-011` (`StatusChip` cinza em `CONFIRMADA` e `RASCUNHO`), `UX-ARG-021` (Select `Situação do estoque▾` colidindo texto com seta; 4 ícones sem texto na linha), `UX-ARG-023` (datas `mm/dd/yyyy`), `UX-ARG-032` (`AjusteEstoqueMassa` espremendo busca em 50% com placeholder cortado), `UX-ARG-036` (consulta em nova aba na Entrada manual).
- **Experiência desejada:** Controle visual inequívoco de saldo crítico e notas de entrada, com ações de movimentação autoexplicativas para operadores iniciantes.
- **Alterações propostas:**
  - `StatusChip` completo diferenciando visualmente `Confirmada` (verde), `Rascunho` (azul), `Cancelada` (vermelho), `Normal` (verde), `Estoque baixo` (âmbar), `Zerado`/`Negativo` (vermelho).
  - Em `Saldo`: ampliar `minWidth` do Select de situação (`190px`); substituir os 4 ícones crípticos por botão textual claro **`Movimentar ▾`** (`Entrada avulsa`, `Saída avulsa`, `Ajuste de saldo`) + ícone/botão **`Histórico`** (abrindo em `DetailDrawer`!).
  - Em `AjusteEstoqueMassa`: exibir formulário de seleção em largura confortável (`100%` ou `65%/35%`) e revelar o painel de prévia/conferência em destaque ao acionar `Gerar prévia` (sem truncar o campo de busca).
  - Em `Entradas`: aplicar `CampoDataPtBr` e destacar total/status de obrigação financeira gerada.
- **Benefícios operacionais:** Elimina erro de clique entre Entrada/Saída/Ajuste; distingue instantaneamente rascunhos de notas confirmadas.
- **Prioridade:** `P1` (`StatusChip`, ações claras) · `P2` (Ajuste em massa, `DetailDrawer`) · **Complexidade:** Média (`M`)
- **Dependências:** `StatusChip`, `DetailDrawer`, `CampoDataPtBr`.
- **Riscos de regressão:** Médio (preservar bloqueio de Kit/Combo em movimentação avulsa e entrada, reversão de estoque e importação XML).
- **Critérios de aceitação:** `Confirmada` verde e `Rascunho` azul; zero colisão no Select; usuário iniciante identifica Entrada/Saída/Ajuste sem depender de tooltip hover.

---

## 11. Caixas (`/financeiro/caixas`)
- **Problemas atuais:** `UX-ARG-020` (timeline mistura venda a prazo `+R$ 34,90` com entradas de caixa; botão `Fechar Caixa` usa ícone `⊘` em 100% de largura; modal de fechamento pré-expande 3 campos obrigatórios de Cofre antes de informar o valor contado), `UX-ARG-026` (aba `Caixa Atual`/`Caixas Anteriores` sem sincronização na URL), `UX-ARG-035` (`Caixa.tsx` com 798 linhas).
- **Experiência desejada:** Abertura, acompanhamento do turno e fechamento de caixa tranquilos, passo a passo, sem susto visual nem soma enganosa na timeline.
- **Alterações propostas:**
  - Na timeline da sessão aberta, identificar explicitamente vendas `A_PRAZO` com badge `"A prazo · Não entra no caixa"` em cor neutra (sem sinal `+` verde/preto igual a dinheiro), mantendo a coerência visual com `Total vendido`.
  - Trocar o botão gigante `Fechar Caixa` (`⊘`) por botão dimensionado de destaque com `LockOutlinedIcon` / `CheckCircleOutlineRoundedIcon` posicionado no rodapé/cabeçalho do card da sessão.
  - No modal `Fechamento de caixa`: **divulgação progressiva** — exibir primeiro `Resumo da sessão` + `Dinheiro físico contado`; expandir `Destino do dinheiro contado (Troco / Cofre)` automaticamente assim que `contado > 0`, eliminando rolagem forçada na abertura.
  - Sincronizar `?aba=historico` na URL e decompor `Caixa.tsx` em subcomponentes (`SessaoAbertaPainel`, `FechamentoCaixaDialog`, `HistoricoCaixasTab`).
- **Benefícios operacionais:** Reduz drasticamente erros e estresse no fechamento de turno (momento de maior tensão do operador).
- **Prioridade:** `P1` · **Complexidade:** Média (`M`)
- **Dependências:** `DetailDrawer` para histórico de sessão.
- **Riscos de regressão:** Alto (cálculo em centavos de troco/recolhimento, política V49 de conferência de meios, polling de 10s da Tarefa 19, confirmação explícita de entrega ao cofre).
- **Critérios de aceitação:** Modal de fechamento abre sem campos de cofre cortados antes da contagem; rateio troco/cofre e validações V49 100% preservados; timeline diferencia claramente dinheiro, eletrônico e a prazo.

---

## 12. Financeiro — Contas e Saldos/Cofre, Contas a Pagar, Contas a Receber e Cartões (`/financeiro/*`)
- **Problemas atuais:** `UX-ARG-004` (`ContasPagar` `1423px`, `ContasReceber` `1481px`, `Recebiveis` `1345px`, `ContasFinanceiras` `1135px` cortam `Pagar`/`Receber`/`Liquidar` em `1440×900` e `1366×768`), `UX-ARG-005` (acessível ao `OPERADOR`), `UX-ARG-013` (`ContasPagar` usa Drawer enquanto `ContasReceber` usa Modal), `UX-ARG-014` (cards próprios), `UX-ARG-015` (`Contas e saldos` vs `Contas Financeiras`), `UX-ARG-022` (`ContasPagar` e `Recebiveis` sem cards mobile), `UX-ARG-023` (datas `mm/dd/yyyy`), `UX-ARG-033` (duplo `—` em Recebíveis e cabeçalho `Vencimento ↑ ...` truncado), `UX-ARG-037` (`+ Nova conta` `outlined` discreto).
- **Experiência desejada:** Um módulo Financeiro verdadeiramente unificado onde Contas a Pagar, Contas a Receber, Contas e Saldos e Cartões falam exatamente a mesma língua visual, com os botões `Pagar` / `Receber` / `Extrato` sempre visíveis sem scroll horizontal.
- **Alterações propostas:**
  - **Compactação inteligente + `stickyActions` (`UX-ARG-004`):**
    - `Contas a Receber` (`1481px → ~980px`): unir `Cliente` + `CPF/CNPJ` em 2 linhas; unir `Original / Recebido` numa coluna de composição ou detalhe; manter `Cliente`, `Descrição/Parcela`, `Vencimento`, `Status`, `Saldo` e `Ações (Receber)` 100% visíveis em `1366×768`.
    - `Contas a Pagar` (`1423px → ~960px`): unir `Fornecedor` + `Documento` em 2 linhas; manter `Pagar` + `⋮` sempre visível e adicionar `renderMobileCard`.
    - `Recebimentos de Cartão` (`1345px → ~980px`): condensar `Bruto / Taxas` em célula empilhada e exibir um único `—` quando não liquidado.
  - Unificar todos os indicadores no `KpiCard` compacto, unificar o título para **`Contas e saldos`** e padronizar `CadastroDialog` para `Nova conta a pagar`, `Nova conta a receber` e `Nova conta financeira` — deixando `DetailDrawer` para `Extrato`, `PIX e Cartões` e `Detalhes/Histórico`.
  - Migrar filtros de vencimento para `CampoDataPtBr` e sincronizar filtros principais na URL.
- **Benefícios operacionais:** Botões `Pagar`, `Receber` e `Liquidar` passam de **invisíveis** a **100% visíveis em 1º plano** em `1366×768` e `1440×900`; reduz curva de aprendizado entre Pagar e Receber.
- **Prioridade:** `P0` (corte ações) · `P1` (padronização Modal/Drawer/KPI) · **Complexidade:** Média (`M`)
- **Dependências:** `AppTable 2.0`, `KpiCard`, `StatusChip`, `DetailDrawer`, `CampoDataPtBr`.
- **Riscos de regressão:** Alto (baixas parciais/integrais, estornos individuais, vinculação à Conta Financeira, UUID de retry, testes de `ContasReceber` e `ContasPagar`).
- **Critérios de aceitação:** Zero corte da coluna `Ações` em `1366×768` e `1440×900`; Pagar e Receber compartilham exatamente a mesma gramática de `KpiCard`, `PageFilters`, `AppTable`, `CadastroDialog` e `DetailDrawer`; mobile em cards funcionando em Pagar e Receber.

---

## 13. Configurações, Empresas, Usuários, Formas de Pagamento e Dados Bancários
- **Problemas atuais:** `UX-ARG-004` (`Empresas` `1204px` e `Usuários` `1318px` cortam `Ações`), `UX-ARG-005` (`OPERADOR` vê `Empresas` com `+ Nova empresa` e `Dados bancários`), `UX-ARG-012` (`CARTEIRA_DIGITAL` cru em Formas de Pagamento), `UX-ARG-016` (`Empresa` e `FormasPagamento` usando `AppTable` legado), `UX-ARG-026` (`DadosBancarios` sem `?aba=` na URL), `UX-ARG-030` (CPF sem máscara repetido em `Login` + CPF `"02360684663"` hardcoded em `Usuarios.tsx:107`), `UX-ARG-039` (`Empresas` em modo lista multiempresa para lojista single-tenant).
- **Experiência desejada:** Central de configurações clara, livre de jargão técnico, respeitando o perfil do usuário e tratando `Dados da Empresa` com clareza para o dono da loja.
- **Alterações propostas:**
  - `FormasPagamento.tsx`: traduzir `contaFinanceiraDestino.tipo` com `rotulosTipoContaFinanceira` (`UX-ARG-012`), migrar para `PageFilters`, padronizar botão `"Nova forma de pagamento"` e `StatusChip`.
  - `Usuarios.tsx`: formatar CPF com `formatarCPF`, unir `CPF / Login` quando idênticos (recuperando `160px` para exibir `Ações` em `1366×768`), usar `CadastroDialog` e substituir CPF hardcoded na linha 107 por proteção baseada em atributo de contrato/perfil sem literal de pessoa física.
  - `Empresa.tsx`: migrar para `PageContainer` + `PageFilters` + `StatusChip` + `stickyActions`; ocultar `+ Nova empresa` para `OPERADOR` e avaliar visão de perfil da empresa ativa quando houver apenas 1 empresa no tenant (`UX-ARG-039`).
  - `DadosBancarios.tsx`: sincronizar `?aba=bancos|agencias|contas` na URL.
  - `Configuracoes.tsx`: filtrar seções administrativas (`Empresa`, `Dados bancários`, `Formas de pagamento` edição) conforme perfil.
- **Benefícios operacionais:** Elimina jargão técnico, corta vazamentos de visão administrativa para `OPERADOR` e devolve visibilidade às ações em `1366×768`.
- **Prioridade:** `P0/P1` (`OPERADOR`, `CARTEIRA_DIGITAL`, corte ações) · `P2` (URL state, perfil empresa) · **Complexidade:** Baixa/Média (`P`)
- **Dependências:** `AppTable 2.0`, `StatusChip`, matriz de permissões `OPERADOR`.
- **Riscos de regressão:** Baixo/Médio (preservar avisos de react-hook-form `watch()` em `ConfiguracaoFormaPagamentoForm` e `ContaBancariaForm` sem alterar payload de cartão/taxas).
- **Critérios de aceitação:** Zero enum cru (`CARTEIRA_DIGITAL`) visível; CPF mascarado em Usuários; zero CPF literal hardcoded no frontend; abas de Dados Bancários preservadas no `F5`.
