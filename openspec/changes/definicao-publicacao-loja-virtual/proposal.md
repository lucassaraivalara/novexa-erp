# Proposal

## Why

O ERP ainda não representa lojas online conectadas nem controla quais produtos cada loja pode expor. Esta mudança consolida o contrato de publicação e disponibilidade no Novexa antes da integração piloto com o Site-Loja, sem duplicar o cadastro mestre nem alterar saldos existentes.

## What Changes

- Definir lojas vinculadas a uma empresa e publicação explícita e independente de produtos por loja, com operações individuais e em lote.
- Usar dados atuais do cadastro mestre do ERP, com critérios de elegibilidade, preço, disponibilidade, imagem e projeção pública limitada à loja.
- Revalidar publicação, preço e quantidade solicitada antes do encaminhamento da sacola ao WhatsApp; falhas de validação não podem ser tratadas como confirmação.
- Consumir `ProdutoEntity.modalidadeVenda`, disponibilizada pela mudança independente `modalidade-venda-produtos`: somente `INTEIRA` é elegível; `FRACIONADA` e null ficam fora da publicação. Não inferir pela unidade ou saldo nem modificar o cadastro mestre neste MVP.
- Em modo ERP, expor somente vínculos publicados manualmente na loja selecionada e aprovados pelas regras de elegibilidade. O catálogo STATIC legado permanece preservado para rollback, sem importação, associação ou fallback automáticos; eventual migração será uma iniciativa independente.
- Usar o Site-Loja Mustache como primeira integração, mantendo o Strapi para conteúdo editorial.
- Excluir outros conectores no MVP, sincronização de pedidos, pagamento online, reserva/baixa de estoque pela sacola, preço por loja, novo cadastro de produtos e alterações em saldos históricos.

## Capabilities

### New Capabilities
- `publicacao-loja-virtual`: lojas vinculadas a empresas, publicação independente de produtos do cadastro mestre e catálogo público com elegibilidade, disponibilidade e validação da sacola.

### Modified Capabilities
- Nenhuma. `openspec/specs/` não contém especificações estáveis; a mudança existente já usa o caminho `publicacao-loja-virtual`, que será mantido para evitar uma capability duplicada.

## Impact

- Backend Novexa: `backend/novexa-api`; gestão autenticada e escopada por empresa, além de uma projeção pública limitada à loja.
- Frontend administrativo Novexa: `frontend`; gestão de lojas e publicação individual/em lote, sem criar cópias do produto por canal.
- Documentação Novexa: caminhos como `docs/architecture/arquitetura.md`, `docs/architecture/frontend.md` e `docs/architecture/requisitos.md` são relativos à raiz do repositório Novexa.
- Integração entre projetos: Site-Loja (`..\site-loja`, repositório separado) consome o contrato público por seu `app/src/lib/catalog-provider.ts`, preservando apresentação, conteúdo editorial no Strapi e finalização via WhatsApp.
- Dados: a implementação poderá exigir modelagem aditiva via Flyway; esta mudança não autoriza alterar saldos, dados de produção ou configurações históricas.
- Estado implementado: `ProdutoEntity` concentra preço, imagem, status, controle individual e saldo; os endpoints administrativos derivam a empresa do JWT; os vínculos produto × loja controlam publicação; a API pública consulta somente vínculos publicados, ativos e elegíveis para a loja indicada. O Site-Loja mantém STATIC como padrão, e o provider ERP não recorre ao catálogo STATIC em respostas vazias ou falhas.
