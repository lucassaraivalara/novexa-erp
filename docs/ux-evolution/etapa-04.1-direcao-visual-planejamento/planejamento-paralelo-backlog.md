# Planejamento da Implementação Paralela & Backlog Priorizado (Etapa 04.1)

Este documento organiza a execução coordenada entre **Argon** (evolução visual, UX e implementação frontend), **Codex** (arquitetura, qualidade, testes, revisão técnica e integração) e **GitHub Copilot** (qualidade, regressão e documentação na Etapa 07), eliminando conflitos entre branches e riscos de regressão.

---

## 1. Divisão de Responsabilidades e Regra Anti-Conflito

| Frente | Responsável Principal | Apoio / Revisão | Regra de Ownership |
|---|---|---|---|
| Infraestrutura de testes (`TEC-007/008`), `npm audit` (`TEC-009`), contratos de arquitetura e decomposição de monolitos (`TEC-004/005`), revisão técnica e integração em `integration/ux-evolution` | **Codex** (`feat/ux-development`) | Copilot (validação) | Codex é dono de `frontend/tests/**`, `frontend/e2e/**`, hooks/contratos críticos e merges na branch de integração. |
| Tokens semânticos, Design System visual, telas, fluxos UX, responsividade, acessibilidade visual e screenshots comparativos | **Argon** (`audit/ux-review`) | Codex (revisão técnica/contratos) | Argon é dono dos arquivos visuais/componentes do lote ativo; **nunca edita o mesmo arquivo que o Codex na mesma onda**. |
| Testes de regressão ponta a ponta, evidências de release e documentação consolidada | **Copilot** (`chore/ux-quality`) | Argon + Codex | Atua no fechamento de cada onda integrada, sem alterar regras de negócio. |

### Arquivos de Alto Risco de Conflito (Edição Serializada Obrigatória)
Os seguintes arquivos **não podem ser editados simultaneamente** por Argon e Codex em branches diferentes:
1. `frontend/src/theme/theme.ts` e `components/layout/layoutTokens.ts`
2. `frontend/src/components/ui/AppTable.tsx` (29 refs TSX)
3. `frontend/src/components/layout/Sidebar.tsx`, `AppHeader.tsx` e `routes/navigation.tsx`
4. `frontend/src/pages/Produtos/ProdutoForm.tsx` (1.259 linhas)
5. `frontend/src/pages/Vendas/Vendas.tsx` (686 linhas) e `PagamentoVendaDialog.tsx`
6. `frontend/src/pages/Financeiro/Caixa.tsx` (798 linhas)

> **Protocolo:** Cada onda integra primeiro os arquivos compartilhados em `integration/ux-evolution`, executa `build` + `lint` + testes direcionados, e somente então as worktrees recebem `git merge --ff-only integration/ux-evolution` antes de abrir a onda seguinte.

---

## 2. Backlog Priorizado de Implementação (`TASK-UX-01` a `TASK-UX-24`)

### Onda 0 — Estabilização Técnica e Baseline de Qualidade *(Paralelo à aprovação do Piloto V0)*

| ID | Tarefa | Achados Cobertos | Agente | Prioridade | Esforço | Paralelizável? | Risco Conflito |
|---|---|---|---|---|---|---|---|
| `TASK-UX-01A` | Corrigir seletor do smoke E2E (`"Entrar"` → `"Acessar"`) e isolar runner `npm test` (porta Vite/cache por worker + dirs de evidência) | `TEC-007`, `TEC-008` | **Codex** | **P0** | P | Sim (só `tests/` e `e2e/`) | Baixo |
| `TASK-UX-01B` | Reexecutar `npm audit` com registry acessível e classificar vulnerabilidades prod vs dev (sem atualizar pacotes sem autorização) | `TEC-009` | **Codex** | **P1** | PP | Sim (só docs/relatório) | Zero |
| `TASK-UX-01C` | Confirmar matriz de visibilidade UI do perfil `OPERADOR` com o Product Owner (quais rotas/KPIs ocultar vs manter leitura) | `UX-ARG-005` | **Argon + PO** | **P0** | PP | Sim (decisão documental) | Zero |

### Onda 1 — Primeira Entrega Visual Concreta: **Piloto V0** *(Referência Visual Aprovável)*

| ID | Tarefa | Achados Cobertos | Agente | Prioridade | Esforço | Paralelizável? | Risco Conflito |
|---|---|---|---|---|---|---|---|
| `TASK-UX-02` | Criar `theme/tokens.ts` reativo (Claro/Escuro), adicionar `ptBR` locale em `theme.ts`, unificar botões `6px`, `:focus-visible` global, remover cores estáticas de `layoutTokens.ts`, evoluir `KpiCard` (`StatCard`) e completar `StatusChip` | `TEC-002`, `UX-ARG-011`, `UX-ARG-014`, `UX-ARG-029` | **Argon** *(rev. Codex)* | **P0** | M | **Base** (antecede UI) | Alto (dono único: Argon) |
| `TASK-UX-03` | Reformular **Login** Claro/Escuro (eliminar invisibilidade de labels, `gradient-text`, controles `disabled` mortos, chip `"Compras"` e scroll mobile) | `UX-ARG-001`, `UX-ARG-008`, `UX-ARG-027` | **Argon** | **P0** | P | Sim (com `TASK-UX-04` após `02`) | Baixo (`pages/Login/*`) |
| `TASK-UX-04` | Reformular **Shell Global**: `Sidebar` 1-clique (`244px/64px`), `AppHeader` `52px` com breadcrumb (sem `<h1>`), `PageHeader` `24px` (`<h1>` único) e mobile Bottom Bar + Drawer sem rail de `72px` | `UX-ARG-006`, `UX-ARG-007`, `UX-ARG-024` | **Argon** *(testes: Codex)* | **P1** | M | Após `TASK-UX-02` | Alto (`components/layout/*`) |
| `TASK-UX-05` | Evoluir **Dashboard Operacional**: `KpiCard` unificado, titular da sessão no card `Caixa operacional` + CTA coerente, e fetch paralelo `Promise.allSettled` | `UX-ARG-002` (Dashboard), `UX-ARG-014`, `UX-ARG-034` | **Argon** | **P0** | P | Sim (com `TASK-UX-03`) | Baixo (`pages/Dashboard/*`) |
| `TASK-UX-06` | Revisão técnica, atualização dos testes de `sidebar`/`layout`/`dark-mode`, validação visual 4 viewports × 2 temas e **Gate de Aprovação do Piloto V0** | Gate Piloto V0 | **Codex + Argon** | **P0** | P | Após `02`–`05` | Médio |

### Onda 2 — Segurança Operacional P0 & `AppTable 2.0` (Fim do Corte de Ações)

| ID | Tarefa | Achados Cobertos | Agente | Prioridade | Esforço | Paralelizável? | Risco Conflito |
|---|---|---|---|---|---|---|---|
| `TASK-UX-07` | Corrigir ordenação operacional dos meios de pagamento no PDV (`DINHEIRO`→`PIX`→`DEBITO`→`CREDITO`) e orientar bloqueio de caixa ocupado em `SessaoCaixaPDVDialog` | `UX-ARG-002` (PDV), `UX-ARG-003` | **Codex** *(spec Argon)* | **P0** | P | Sim (isolado em `PagamentoVendaDialog` / `SessaoCaixaPDVDialog`) | Baixo |
| `TASK-UX-08` | Evoluir `AppTable` 2.0 retrocompatível (`stickyActions` à direita, `obterAriaLabel` por linha, `prioridade`, `renderMobileCard`, skeleton de linhas, `IconButton` 36/44px) + `DetailDrawer` + `ConfirmDialog` + `CampoDataPtBr` | `TEC-003`, `UX-ARG-004`, `UX-ARG-022`, `UX-ARG-023`, `UX-ARG-027`, `UX-ARG-028` | **Codex** *(contrato)* + **Argon** *(visual)* | **P0** | M | Sequencial após Piloto V0 | Alto (`AppTable.tsx`) |
| `TASK-UX-09` | Aplicar recorte visual por perfil `OPERADOR` em `Sidebar`, `Dashboard`, `Configuracoes` e `Empresa` conforme matriz aprovada em `TASK-UX-01C` | `UX-ARG-005` | **Argon** *(rev. Codex)* | **P0** | P | Após `TASK-UX-04` e `01C` | Médio |
| `TASK-UX-10` | Compactar colunas e adotar `AppTable 2.0` + `StatusChip` em **Contas a Pagar**, **Contas a Receber**, **Contas e Saldos** e **Recebimentos de Cartão** (ações 100% visíveis em `1366×768`) | `UX-ARG-004`, `UX-ARG-011`, `UX-ARG-015`, `UX-ARG-022`, `UX-ARG-033` | **Argon** | **P0** | M | Sim (com `TASK-UX-11` após `08`) | Baixo (`pages/Financeiro/*`) |
| `TASK-UX-11` | Corrigir **Configurações, Formas de Pagamento, Empresas e Usuários**: traduzir `CARTEIRA_DIGITAL`, migrar para `PageFilters`, mascarar CPF, remover CPF hardcoded, ajustar colunas em `1366×768` e sincronizar URL em `DadosBancarios` | `UX-ARG-004`, `UX-ARG-012`, `UX-ARG-016`, `UX-ARG-026`, `UX-ARG-030`, `UX-ARG-039` | **Argon** | **P1** | P | Sim (com `TASK-UX-10` após `08`) | Baixo (`Empresa`, `Usuarios`, `FormasPagamento`) |

### Onda 3 — Cadastros Ágeis, Arquitetura de Informação, Estoque e Caixa

| ID | Tarefa | Achados Cobertos | Agente | Prioridade | Esforço | Paralelizável? | Risco Conflito |
|---|---|---|---|---|---|---|---|
| `TASK-UX-12` | Extrair subcomponentes e contratos de upload/validação de `ProdutoForm.tsx` (1.259L) sem mudar regra de negócio | `TEC-004`, `UX-ARG-035` | **Codex** | **P1** | M | Sim (com `TASK-UX-14` e `15`) | Alto (`ProdutoForm.tsx` — dono único: Codex nesta task) |
| `TASK-UX-13` | Reorganizar `ProdutoForm` (Aba 1 "Essencial" com Preço/Unidade/EAN/Imagem), desacoplar `Fornecedores` de `/produtos`, compactar filtros de classificação em `PageFilters` e realocar `Minha Loja Virtual` para `Vendas & Canais` | `UX-ARG-004`, `UX-ARG-009`, `UX-ARG-010`, `UX-ARG-018` | **Argon** | **P1** | M | Após `TASK-UX-12` | Médio (`pages/Produtos/*`, `navigation.tsx`) |
| `TASK-UX-14` | Evoluir **Clientes** e **Fornecedores**: extrair hook `useConsultaCep`, tornar `Pessoa física` default em `ClienteForm`, máscara CPF/CNPJ, compactar tabela e ativar cards mobile | `UX-ARG-004`, `UX-ARG-019`, `UX-ARG-022` | **Argon** | **P1** | P | Sim (com `TASK-UX-12` e `15`) | Baixo (`Clientes/*`, `Fornecedores/*`) |
| `TASK-UX-15` | Evoluir **Estoque (Saldo, Ajuste em Massa e Entradas)**: corrigir Select `Situação do estoque`, menu claro `Movimentar ▾` + `DetailDrawer` de Histórico, `StatusChip` de Entradas e layout progressivo no Ajuste em Massa | `UX-ARG-011`, `UX-ARG-021`, `UX-ARG-023`, `UX-ARG-032` | **Argon** | **P1** | M | Sim (com `TASK-UX-12` e `14`) | Baixo (`pages/Estoque/*`) |
| `TASK-UX-16` | Padronizar **Contas a Pagar** em `CadastroDialog` (igual Contas a Receber), `DetailDrawer` para consultas e sincronizar filtros principais na URL | `UX-ARG-013`, `UX-ARG-023`, `UX-ARG-026`, `UX-ARG-037` | **Argon** | **P1** | M | Sim (com `TASK-UX-15`) | Baixo (`pages/Financeiro/*`) |
| `TASK-UX-17` | Decompor `Caixa.tsx` (798L) + aplicar **Fechamento de Caixa progressivo** (Cofre após contagem), diferenciar Venda a Prazo na timeline, ajustar botão `Fechar Caixa` e sincronizar `?aba=historico` | `UX-ARG-020`, `UX-ARG-026`, `UX-ARG-035` | **Codex** *(decomposição)* → **Argon** *(UX)* | **P1** | M | Paralelo a `13`–`15` | Alto (`Caixa.tsx`) |

### Onda 4 — Refinamento do Console PDV, Vendas/Análise, Performance e Polimento

| ID | Tarefa | Achados Cobertos | Agente | Prioridade | Esforço | Paralelizável? | Risco Conflito |
|---|---|---|---|---|---|---|---|
| `TASK-UX-18` | Congelar contratos de busca/rascunho/sessão/pagamento do PDV e separar subcomponentes de apresentação de `Vendas.tsx` (686L) | `TEC-005`, `UX-ARG-035` | **Codex** | **P1** | M | Sim (com `TASK-UX-20`) | Muito alto (`Vendas.tsx`) |
| `TASK-UX-19` | Modernizar **PDV Desktop & Mobile**: barra de comandos neutra com destaque verde único em `F2 Finalizar`, atalho `F10 Entrega`, alvos `+/-` 32/44px e empilhamento mobile com carrinho visível acima da dobra | `UX-ARG-017`, `UX-ARG-025`, `UX-ARG-027` | **Argon** *(rev. Codex)* | **P1** | M | Após `TASK-UX-18` | Muito alto (`Vendas.tsx`, `PdvActionButton.tsx`) |
| `TASK-UX-20` | Polir **Central de Vendas & Análise**: remover coluna `Itens` vazia (`—`), aplicar `KpiCard` + `CampoDataPtBr`, corrigir badge `"Sem base anterior"` e destacar seção de Ranking | `UX-ARG-023`, `UX-ARG-031`, `UX-ARG-033`, `UX-ARG-038` | **Argon** | **P2** | P | Sim (com `TASK-UX-18`) | Baixo (`CentralVendas`, `AnaliseVendas`) |
| `TASK-UX-21` | Medir e otimizar bundle de entrada (`471 kB`) e chunk de `DashboardAnalise` (`410 kB`) + revisar avisos `watch()` do lint | `TEC-006`, notas de lint | **Codex** | **P2** | M | Sim (com `TASK-UX-22`) | Baixo |
| `TASK-UX-22` | Adicionar card opcional `"Primeiros passos"` para lojas novas + cadastros rápidos inline (evitar fluxo "nova aba" em Conta Bancária/Categoria) | `UX-ARG-036`, `UX-ARG-040` | **Argon** | **P2** | M | Sim (com `TASK-UX-21`) | Baixo |
| `TASK-UX-23` | **Decisão arquitetural separada:** avaliar migração de sessão JWT (`localStorage` vs cookie `HttpOnly` + backend) e limpeza de roteamento `RouterProvider`/`Routes` | `TEC-001`, `TEC-010` | **Codex + PO** | **P1** *(trilha própria)* | G | Independente (não bloqueia UI) | Alto (auth/backend) |
| `TASK-UX-24` | Bateria final de regressão multi-viewport, acessibilidade, perfis `ADMIN`/`OPERADOR`, build/lint e homologação em `integration/ux-evolution` | Etapa 07 | **Copilot + Codex + Argon** | **P0** | M | Final de cada onda e encerramento | Baixo |

---

## 3. Mapa de Dependências

```mermaid
flowchart TD
    T01A["TASK-UX-01A (Codex): Smoke E2E + Runner de Testes (TEC-007/008)"]
    T01B["TASK-UX-01B (Codex): npm audit + baseline (TEC-009)"]
    T01C["TASK-UX-01C (Argon+PO): Matriz UI OPERADOR (UX-ARG-005)"]

    T02["TASK-UX-02 (Argon): Tokens Reativos + ptBR + KpiCard + StatusChip (TEC-002)"]
    T03["TASK-UX-03 (Argon): Login Claro/Escuro (UX-ARG-001/008)"]
    T04["TASK-UX-04 (Argon): Shell 1-Clique + Header + Mobile Nav (UX-ARG-006/007/024)"]
    T05["TASK-UX-05 (Argon): Dashboard + Titular Caixa + Fetch Paralelo (UX-ARG-002/034)"]
    T06["TASK-UX-06 (Codex+Argon): GATE DE APROVACAO PILOTO V0"]

    T07["TASK-UX-07 (Codex): Ordem Pagamento PDV + Bloqueio Caixa (UX-ARG-002/003)"]
    T08["TASK-UX-08 (Codex+Argon): AppTable 2.0 + DetailDrawer + CampoDataPtBr (TEC-003/UX-ARG-004)"]
    T09["TASK-UX-09 (Argon): Recorte UI OPERADOR (UX-ARG-005)"]
    T10["TASK-UX-10 (Argon): Financeiro sem corte 1366px (UX-ARG-004/015)"]
    T11["TASK-UX-11 (Argon): Config + Pagamentos + Usuarios + Empresas (UX-ARG-012/030)"]

    T12["TASK-UX-12 (Codex): Modularizar ProdutoForm (TEC-004)"]
    T13["TASK-UX-13 (Argon): Produto Aba 1 + Desacoplar Fornecedores + Loja (UX-ARG-009/018)"]
    T14["TASK-UX-14 (Argon): Clientes PF + ViaCEP + Fornecedores (UX-ARG-019)"]
    T15["TASK-UX-15 (Argon): Estoque + Entradas + Ajuste Massa (UX-ARG-021/032)"]
    T16["TASK-UX-16 (Argon): Padronizacao Modal/Drawer Financeiro (UX-ARG-013/026)"]
    T17["TASK-UX-17 (Codex->Argon): Decompor Caixa + Fechamento Progressivo (UX-ARG-020)"]

    T18["TASK-UX-18 (Codex): Congelar Contratos + Separar PDV (TEC-005)"]
    T19["TASK-UX-19 (Argon): PDV Calmo + F10 + PDV Mobile (UX-ARG-017/025)"]
    T20["TASK-UX-20 (Argon): Central de Vendas & Analise (UX-ARG-031/038)"]
    T21["TASK-UX-21 (Codex): Otimizacao Bundle/Chunks (TEC-006)"]
    T24["TASK-UX-24 (Copilot): Validacao Regressao & Integracao Final"]

    T01A --> T06
    T02 --> T03
    T02 --> T04
    T02 --> T05
    T03 --> T06
    T04 --> T06
    T05 --> T06

    T06 --> T07
    T06 --> T08
    T04 --> T09
    T01C --> T09

    T08 --> T10
    T08 --> T11
    T08 --> T14
    T08 --> T15
    T08 --> T16

    T06 --> T12
    T12 --> T13
    T08 --> T13

    T06 --> T17
    T07 --> T18
    T01A --> T18
    T18 --> T19
    T08 --> T20
    T06 --> T21

    T09 --> T24
    T10 --> T24
    T11 --> T24
    T13 --> T24
    T14 --> T24
    T15 --> T24
    T16 --> T24
    T17 --> T24
    T19 --> T24
    T20 --> T24
    T21 --> T24
```

---

## 4. Critérios Globais de Aceitação (Definition of Done por Onda)

Nenhuma onda é considerada concluída ou pronta para merge em `integration/ux-evolution` sem cumprir integralmente:

1. **Qualidade Técnica:** `npm run build` (`tsc -b && vite build`) aprovado, `npm run lint` com **0 erros**, zero regressão nos testes unitários/contrato do domínio e smoke E2E aprovado.
2. **Responsividade Real:** screenshots validados em **`1440×900`**, **`1366×768`**, **`1024×768`** e **`390×844`**, com **0 overflow horizontal de página** e **0 corte da coluna `Ações`** em desktop/notebook.
3. **Temas Claro e Escuro:** legibilidade e contraste WCAG 2.2 AA (`≥ 4,5:1` texto, `≥ 3:1` componentes) comprovados nos dois temas, sem regressão de cores fixas.
4. **Acessibilidade & Teclado:** `1` único `<h1>` por tela, foco visível em 100% dos controles, alvos `≥ 36px` desktop / `≥ 44px` touch (`0` controles `< 24px`), `aria-label` em português e contextualizado por linha.
5. **Perfis & Segurança:** testado autenticado pela UI real como `ADMIN` e como `OPERADOR`, sem alterar contratos REST, sem enviar `empresaId` pelo payload e sem tocar em migrations Flyway V82.
6. **Preservação Operacional:** fluxos reais de PDV (dinheiro, PIX, cartão, prazo), caixa, estoque e financeiro preservando cálculos em centavos, idempotência UUID e rascunho local.
