# Design: Flexibilização da Conversão Simples → Kit/Combo

## Contexto e Causa Raiz

Na introdução da feature Kit/Combo (commit `74cc625f`, migration V46), assumiu-se que todo produto composto nasceria composto (`estoque_atual = 0`). Para sustentar essa premissa, foram adicionados três bloqueios:
1. `ProdutoForm.tsx` (`L1171`): `<Switch>` desabilitado quando `!!produto && !duplicando`, sem feedback explicativo.
2. `ProdutoService.java` (`L235-L236`): `ProdutoInvalidoException` rejeitando qualquer alteração de `composto`.
3. `V46__composicao_produtos.sql` (`L4`): constraint `ck_composto_sem_saldo CHECK (NOT composto OR estoque_atual = 0)`.

Além disso, `DevolucaoVendaService` (`L193` e `L391`) consultava `item.getProduto().isComposto()` (estado atual) em vez de apenas o snapshot do item (`composicaoVersao > 0` / `componentesConsumidos`), o que impediria devoluções de vendas realizadas antes de uma conversão.

## Decisões de Arquitetura

### 1. Modelo de Dados e Migration Incremental `V83`
- Em vez de criar uma nova tabela de saldo paralelo ou alterar migrations já aplicadas (proibido pelo `AGENTS.md`), **reaproveitamos a própria coluna `produtos.estoque_atual`** para representar o saldo físico próprio (e residual após conversão), pois:
  - Quando `composto = true`, a `@Formula` `saldoDisponivel` em `ProdutoEntity` já calcula exclusivamente o mínimo quociente dos componentes, **sem ler `produtos.estoque_atual`**.
  - As vendas de Kit/Combo após conversão movimentam apenas `componentes_produto` / `consumos_kit_venda` e **nunca alteram `produtos.estoque_atual` do kit**.
  - Reversões de vendas/entradas e devoluções históricas anteriores à conversão atuam sobre `produtos.estoque_atual` exatamente onde a baixa/entrada original ocorreu.
- A migration `V83__flexibilizacao_conversao_kit_combo.sql` executa `ALTER TABLE produtos DROP CONSTRAINT IF EXISTS ck_composto_sem_saldo;` sob `lock_timeout = '5s'` e `statement_timeout = '60s'`.
- `ProdutoResponseDTO` passa a expor `saldoFisico` (`produto.getEstoqueAtual()`), mantendo `estoqueAtual` (`produto.getSaldoDisponivel()`) inalterado para compatibilidade integral com PDV, Estoque, Loja Virtual e relatórios.

### 2. Regras de Conversão e Auditoria no Backend
- `ProdutoService.atualizar`:
  - Conversão `composto: true → false` continua rejeitada (`ProdutoInvalidoException`).
  - Conversão `composto: false → true`:
    - **Permitida** sem qualquer trava por vendas, movimentações, entradas ou saldo físico residual.
    - Bloqueada com `409 Conflict` **apenas** em incompatibilidade real: se `composicoes.usadoAtualmente(empresaId, id)` for verdadeiro (evita kits aninhados, listando os kits dependentes).
    - `ComposicaoProdutoService.gravar` valida a composição (1–100 componentes simples, ativos, com controle e do mesmo tenant), seta `composto=true`, `controlaEstoque=true`, `precoCusto=0`, `composicaoVersao=1`, faz `flush()` e `refresh()` preservando `estoqueAtual`.
    - `publicacoesLoja.invalidarSeInelegivel` despublica automaticamente da Loja Virtual na mesma transação caso estivesse publicado.
    - Auditoria em `produto_auditoria`: além de `controla_estoque`, `ativo` e `composicao`, passa a registrar `composto` (`false -> true`), `preco_custo` (valor anterior -> `0.00 (Kit/Combo)`), e `saldo_fisico_residual` (quando `estoqueAtual != 0`, registrando valor preservado).

### 3. Integridade das Operações Históricas e Saldo Residual
- `CancelamentoVendaService`: já decide por `item.getComposicaoVersao() > 0` e `item.getMovimentacaoEstoqueId()` / `item.getComponentesConsumidos()`. Com a remoção de `ck_composto_sem_saldo`, vendas anteriores à conversão repõem `produto.estoqueAtual` normalmente e vendas posteriores repõem os componentes.
- `DevolucaoVendaService`: remove `item.getProduto().isComposto()` de `confirmar` e `validarNaoKit`, baseando-se exclusivamente no snapshot `item.getComposicaoVersao() > 0 || !item.getComponentesConsumidos().isEmpty()`.
- `VendaService`: mantém bloqueio em `faturar` quando `item.getComposicaoVersao() != produto.getComposicaoVersao()` (orientando remover/reincluir o item em vendas `ABERTA`) e adiciona mensagem específica quando `item.getComposicaoVersao() == 0 && produto.isComposto()`.
- `MovimentacaoEstoqueService` e `AjusteEstoqueLoteService`:
  - `ENTRADA` manual e `EntradaMercadoria` continuam bloqueadas (`409`) para `composto=true`.
  - `AJUSTE` para `0` (`saldoFinal == 0`) e `SAIDA` manual (até `estoqueAtual > 0`) tornam-se permitidos para `composto=true` **exclusivamente** quando `estoqueAtual != 0`, garantindo regularização auditada do saldo físico residual sem permitir entrada ou saldo positivo novo no Kit.

### 4. Contexto e UX na Aba `Kit/Combo` e Estoque
- Novo endpoint `GET /produtos/{id}/conversao-kit` (`ContextoConversaoKitDTO`) retorna em consulta única read-only por `empresaId` do JWT: `saldoFisicoAtual`, `unidadeMedida`, `controlaEstoqueAtual`, `precoCustoAtual`, `possuiVendasAnteriores`, `possuiMovimentacoesAnteriores`, `possuiEntradasRascunho`/`quantidadeEntradasRascunho`, `possuiVendasAbertas`/`quantidadeVendasAbertas`, `publicadoLojaVirtual` e `kitsDependentes`.
- `ProdutoForm.tsx`:
  - Habilita o `<Switch>` na edição de produto simples (`disabled={(!!produto && !duplicando && !!produto.composto) || salvando || !suportaKit}`).
  - Ao ativar `composto`, exibe orientações contextuais apenas para condições efetivamente presentes (sem bloquear por avisos informativos).
  - Bloqueia o salvamento na UI somente se `kitsDependentes.length > 0` (incompatibilidade real).
  - Quando houver consequências relevantes, exibe diálogo de confirmação resumido antes de enviar `PUT /produtos/{id}`.
  - Passa `produtoId={produto?.composto && !duplicando ? produto.id : undefined}` e `excluirProdutoId={duplicando ? undefined : produto?.id}` para `ComposicaoProdutoCampos`, evitando que o componente tente carregar composição inexistente durante a conversão.
- `Estoque.tsx` / `estoqueRegras.ts`: exibe `Saldo físico residual: X UN` na linha do Kit quando `(saldoFisico ?? 0) !== 0` e habilita `Ajuste` (para zerar) / `Saída` (quando positivo) exclusivamente para regularização auditada desse residual.

## Riscos e Mitigações
- **Concorrência durante conversão:** `ProdutoService.atualizar` já adquire `PESSIMISTIC_WRITE` no produto e componentes em ordem crescente de ID. Se um componente estiver sendo editado ou uma venda `ABERTA` faturada em paralelo, `VendaService` revalida `composicaoVersao` sob lock.
- **Rollback em produção:** Como `V83` executa apenas `DROP CONSTRAINT IF EXISTS ck_composto_sem_saldo`, o binário anterior (`4e21908`) continua compatível com o schema sem essa constraint caso um rollback emergencial de aplicação seja necessário sem downgrade de banco.
