# Design

## Context

V84 já estendeu `produto_auditoria` com origem e motivo e começou o histórico paginado de preços na aba do cadastro. O custo composto é calculado pela fórmula vigente de `ProdutoEntity`, usando custo do componente, quantidade e fator de conversão, com apresentação em duas casas decimais. Entradas manual e XML confirmam custo na mesma operação transacional.

## Regra aprovada pelo Product Owner

O custo de cada Kit/Combo é a soma de `custo médio unitário do componente × quantidade da composição × fator de conversão vigente`. A implementação preserva o cálculo e o arredondamento de custo já existentes no produto.

## Goals / Non-Goals

**Goals:** Reutilizar a auditoria e o drawer de EVO-005, capturar custo calculado persistido antes/depois e preservar a atribuição de componentes por evento.

**Non-Goals:** Alterar fórmula/conversões, recalcular margens, criar histórico geral ou migrar dados antigos.

## Decisions

- Usar `produto_auditoria.campo = 'preco_custo_calculado'` para eventos de Kit/Combo; manter `preco_custo` e `preco_venda` para eventos diretos. O filtro Custo consulta ambos os campos de custo.
- Acrescentar em V85 um snapshot textual JSON dos IDs e nomes dos componentes responsáveis. O snapshot mantém a atribuição mesmo após composições posteriores e não depende da relação vigente na consulta.
- Serializar alterações de preço e composição com lock pessimista na linha da empresa, adquirido antes dos locks de produto. Os fluxos encontrados que alteram custo ou composição participarão do mesmo lock. Isso mantém estável a descoberta dos Kits/Combos afetados e evita corrida entre leitura da composição e gravação dos eventos; as operações continuam transacionais.
- Em cada operação, coletar os custos calculados vigentes antes da mutação, aplicar todas as alterações, persistir/atualizar as fórmulas e comparar os custos finais com `compareTo`. Gravar no máximo um evento por produto composto afetado. A composição atribui os componentes adicionados, removidos ou alterados; entradas atribuem os componentes cujo custo foi alterado na operação.
- Estender o endpoint e o drawer existentes para classificar o evento como custo calculado e mostrar os componentes. Valores atuais continuam separados dos eventos; produtos simples conservam a apresentação atual.
- V84 permanece imutável porque já foi aplicada no banco sintético. V85 adiciona somente a atribuição e o índice de consulta correspondente; nenhum evento retroativo será criado.

## Risks / Trade-offs

- **Lock por empresa serializa edições concorrentes de custo/composição no mesmo tenant** → essas operações são administrativas e curtas; liberar o lock ao fim da transação e não incluí-lo em consultas ou operações de estoque sem mudança de preço.
- **Snapshot de nomes pode refletir o nome no momento do evento** → guardar também os IDs e tratar o snapshot como descrição histórica imutável.
- **A fórmula calculada pode estar em cache na entidade JPA** → atualizar explicitamente a entidade após o flush antes de ler o custo final.

## Migration Plan

Aplicar V85 apenas no banco sintético local para homologação. A implantação cria a coluna e o índice sem backfill. Rollback operacional consiste em reverter a aplicação mantendo a tabela/eventos; não executar downgrade destrutivo nem alterar V84.

## Open Questions

Nenhuma. A regra de custo calculado foi aprovada pelo Product Owner.
