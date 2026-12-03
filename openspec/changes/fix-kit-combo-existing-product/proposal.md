# Proposal

## Why

O Novexa ERP bloqueia a ativação da flag `Kit/Combo` (`composto`) durante a edição de qualquer produto simples já cadastrado — tanto visualmente na interface (`Switch` desabilitado) quanto no backend (`ProdutoService` rejeitando alteração de tipo simples/composto) e no banco (`ck_composto_sem_saldo`). Pequenos varejistas frequentemente cadastram ou importam produtos como simples e posteriormente passam a vendê-los como combos ou kits; exigir recadastro e perda do identificador/histórico prejudica a operação.

## What Changes

- Revogar a regra de imutabilidade para a transição `produto simples → Kit/Combo` durante a edição de produto existente, independentemente de o produto possuir vendas, movimentações de estoque, entradas anteriores ou saldo físico residual.
- Compatibilizar a constraint de banco `ck_composto_sem_saldo` via nova migration incremental posterior à V82 (`V83__flexibilizacao_conversao_kit_combo.sql`), mantendo intactas todas as migrations já aplicadas.
- Preservar integralmente o comportamento histórico das operações anteriores à conversão (`VendaService`, `CancelamentoVendaService`, `DevolucaoVendaService`, `EntradaMercadoriaService`, `MovimentacaoEstoqueService`), baseando reversões e devoluções no snapshot histórico de cada item/movimento e não apenas no estado atual `produto.composto`.
- Preservar o saldo físico residual (`produtos.estoque_atual`) sem zeramento automático, transferência automática ou mistura com a disponibilidade virtual do Kit/Combo (`saldoDisponivel`), mantendo-o consultável (`saldoFisico` no DTO) e passível de regularização auditada em Estoque (`SAIDA` manual dentro do saldo residual ou `AJUSTE` para `0`).
- Registrar auditoria completa da conversão em `produto_auditoria` (tipo anterior/atual, custo, controle de estoque, composição/versão e saldo físico residual existente) dentro da mesma transação atômica.
- Expor endpoint de contexto (`GET /produtos/{id}/conversao-kit`) e habilitar a flag `Kit/Combo` na aba correspondente de `ProdutoForm.tsx`, exibindo orientações contextuais relevantes, bloqueio específico para impedimento real (kits aninhados quando componente de outro kit) e diálogo de confirmação quando houver consequências relevantes.
- Manter fora de escopo a conversão inversa (`Kit/Combo → produto simples`).

## Capabilities

### New Capabilities

- `produto-kit-combo-conversao`: Conversão de produto simples existente em Kit/Combo durante a edição, preservação do ciclo de operações históricas, tratamento do saldo físico residual, auditoria cadastral e orientações contextuais na interface.

### Modified Capabilities

Nenhuma spec prévia modificada (a funcionalidade Kit/Combo V46 não possuía spec formal em `openspec/specs/`).

## Impact

- **Database / Migrations:** Nova migration `backend/novexa-api/src/main/resources/db/migration/V83__flexibilizacao_conversao_kit_combo.sql`.
- **Backend:** `ProdutoController`, `ProdutoService`, `ComposicaoProdutoService`, `DevolucaoVendaService`, `MovimentacaoEstoqueService`, `AjusteEstoqueLoteService`, `VendaService`, `ProdutoMapper`, `ProdutoResponseDTO`, `ContextoConversaoKitDTO` e repositórios de consulta contextual.
- **Frontend:** `ProdutoForm.tsx`, `ComposicaoProdutoCampos.tsx`, `produtoService.ts`, `types/produto.ts`, `Estoque.tsx`, `AjusteEstoqueMassa.tsx` e `estoqueRegras.ts`.
- **Documentação:** Atualização de `docs/architecture/produtos.md`, `docs/architecture/estoque.md` e `docs/architecture/CURRENT_STATE.md`.
- **Fora de escopo:** Conversão inversa `Kit/Combo → simples`, Site-Loja e alterações do roadmap UX/UI em andamento em outra frente.
