# Tasks

## 1. Especificação e Migration (OpenSpec + Schema)
- [x] 1.1 Validar `fix-kit-combo-existing-product` com `openspec validate`.
- [x] 1.2 Criar migration incremental `backend/novexa-api/src/main/resources/db/migration/V83__flexibilizacao_conversao_kit_combo.sql` removendo `ck_composto_sem_saldo` com timeouts seguros.

## 2. Backend — Testes TDD e Regras de Domínio
- [x] 2.1 Adicionar testes TDD em `KitProdutoHttpTest`, `KitProdutoPostgresTest` (PostgreSQL real isolado) e `DevolucaoVenda*` cobrindo conversão de produto simples com/sem histórico e saldo, uso em outro kit, venda pós-conversão, cancelamento pré e pós-conversão, devolução histórica, reversão de entrada, regularização de saldo residual, auditoria, rollback e multi-tenancy.
- [x] 2.2 Atualizar `ProdutoResponseDTO` e `ProdutoMapper` expondo `saldoFisico` (`produto.getEstoqueAtual()`).
- [x] 2.3 Criar `ContextoConversaoKitDTO` e endpoint `GET /produtos/{id}/conversao-kit` no `ProdutoController`/`ProdutoService` com consultas isoladas por `empresaId` do JWT.
- [x] 2.4 Atualizar `ProdutoService.atualizar` para permitir `composto: false -> true`, bloquear apenas se componente vigente de outro kit (`409`), preservar `estoqueAtual` residual e registrar auditoria completa (`composto`, `preco_custo`, `controla_estoque`, `composicao`, `saldo_fisico_residual`).
- [x] 2.5 Atualizar `DevolucaoVendaService` para validar Kit/Combo exclusivamente pelo snapshot do item (`composicaoVersao > 0` / `componentesConsumidos`), preservando devolução de vendas simples anteriores à conversão.
- [x] 2.6 Atualizar `VendaService` (`adicionarItem`, `alterarQuantidade`, `faturar`) para orientar claramente quando um item adicionado como simples foi convertido para Kit/Combo em venda `ABERTA`.
- [x] 2.7 Atualizar `MovimentacaoEstoqueService` e `AjusteEstoqueLoteService` para permitir regularização auditada do saldo físico residual (`AJUSTE` para `0` e `SAIDA` dentro do saldo positivo residual) em Kits convertidos, mantendo bloqueio para `ENTRADA`, `EntradaMercadoria` e ajustes não nulos.

## 3. Frontend — UX Contextual e Estoque Residual
- [x] 3.1 Atualizar tipos (`types/produto.ts`) e `services/produtoService.ts` (`consultarContextoConversaoKit`).
- [x] 3.2 Atualizar `ProdutoForm.tsx` e `ComposicaoProdutoCampos.tsx` para habilitar o switch `Kit/Combo` na edição de produto simples, exibir orientações contextuais relevantes, bloquear kits aninhados com mensagem específica e solicitar confirmação antes de salvar quando houver consequências relevantes.
- [x] 3.3 Atualizar `Estoque.tsx`, `AjusteEstoqueMassa.tsx` e `estoqueRegras.ts` para exibir saldo físico residual de Kits convertidos e permitir sua regularização auditada.
- [x] 3.4 Criar e executar testes Playwright em `frontend/tests/produto-fornecedor.test.mjs` (e `estoque.test.mjs`) cobrindo conversão na edição, orientações contextuais, confirmação, impedimento de kit aninhado e regularização residual.

## 4. Validação Final, Documentação e Commit
- [x] 4.1 Executar suítes backend (H2 + PostgreSQL 17.6 isolado com Flyway V1–V83 e Hibernate `validate`), testes frontend, `npm run build`, `npx tsc --noEmit` e `npm run lint`.
- [x] 4.2 Capturar screenshots da aba Kit/Combo com orientações contextuais e diálogo de confirmação.
- [x] 4.3 Atualizar `docs/architecture/produtos.md`, `docs/architecture/estoque.md` e `docs/architecture/CURRENT_STATE.md`.
- [x] 4.4 Consolidar alterações em commit local na branch `hotfix/produto-kit-combo-edicao` (sem push/deploy).
