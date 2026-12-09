# EVO-001: Preços e estoque no cadastro de Produto

**Estado:** implementação visual homologada pelo Product Owner; release 0.3.4 autorizada.
**Origem:** observações do Product Owner durante implantação de cliente.
**Área autorizada:** somente a aba Preços e estoque do cadastro completo de Produto.

## Problema observado

Implementação EVO-001: a aba usa uma grade equilibrada para unidade, custo e venda; reduziu divisórias redundantes; deixou o controle de estoque sem contorno de cartão; e destacou saldo atual ou disponibilidade calculada com unidade. Ajuda operacional curta permanece visível e vinculada ao mesmo controle. Os campos e comportamentos funcionais foram preservados.

O proprietário relata contêineres e bordas em excesso em Custo e aquisição e Comercialização, hierarquia baixa dos campos, ajuda extensa, alinhamento inconsistente, largura excessiva do Estoque mínimo, utilidade incerta dos controles +/- e saldo atual pouco destacado. Também pediu conferir o contexto em que aparece a orientação de estoque de Kit/Combo. A ajuda relevante deve permanecer acessível.

## Diagnóstico do código da baseline

Inspecionados ProdutoForm.tsx, CampoDecimal.tsx, os tokens do tema, produtos.md, estoque.md, frontend.md, CURRENT_STATE.md e a OpenSpec existente de Estoque e Saldo.

- O formulário completo já usa a aba Preços e estoque. A implementação V83 chama os agrupamentos de Preços, Estoque e Status; os títulos literais Custo e aquisição e Comercialização não aparecem no código desta baseline.
- Unidade, custo e preço de venda ficam em uma grade de três colunas a partir do breakpoint sm. A grade não cria caixas individuais ao redor dos campos de custo e comercialização. A inspeção do código, sozinha, não reproduziu o relato de bordas nesses grupos.
- Estoque usa duas colunas a partir de sm. Controla estoque fica em uma linha com borda própria e texto auxiliar. Estoque mínimo ocupa a outra coluna, recebe a unidade e mostra a orientação de três casas decimais.
- Estoque mínimo usa CampoQuantidade com passo 1. Esse componente apresenta botões de diminuir/aumentar, permite operação por ArrowUp/ArrowDown e mantém entrada direta com até três casas. O botão ocupa 32 px em desktop e 44 px em mobile.
- Saldo atual aparece em uma superfície com fundo action.hover, com peso visual semelhante ao texto de corpo. O valor vem de estoqueAtual e o texto abaixo diz que alterações são feitas em Estoque; a unidade não é renderizada nesse resumo.
- Para Kit/Combo, estoqueAtual representa disponibilidade calculada pelos componentes e saldoFisico é um campo distinto. A mesma legenda genérica de saldo aparece no cadastro; o rótulo Saldo atual não distingue claramente disponibilidade calculada de saldo físico residual.
- Os alertas de produto componente aparecem apenas quando há kits dependentes e o controle está ligado; a mensagem de conversão está ligada à tentativa de conversão. Não foi encontrado no formulário um alerta genérico de Kit/Combo em todos os contextos. A mensagem de bloqueio de movimentação física existe na rotina de Estoque e deve continuar contextualizada à operação não permitida.
- O arquivo da baseline não fornece evidência de aparência real em navegador. Não foram executados servidor, testes ou interação autenticada. O diagnóstico acima é estático; os nomes de agrupamento e alertas relatados devem ser conferidos na homologação do cliente.

## Proposta para homologação

Prévia: [EVO-001-mockup.html](EVO-001-mockup.html). É uma demonstração autocontida, não salva dados e não integra o produto.

### Sistema visual

- Cores: tema Novexa já existente. Claro: fundo #F7F9FB, superfície #FFFFFF, texto #101828, texto secundário #5D6B7A, divisor #E4E8EC e primário #0E7C66. Escuro: fundo #0E1828, superfície #1B2B40, texto #E5EDF6, texto secundário #B1C1D3, divisor #34495F e primário #62D0BA.
- Tipografia: Inter, corpo 14 px e ajuda 12 px, seguindo theme.ts.
- Campos: CampoTexto, CampoMonetario e CampoQuantidade; preservar labels, formato e precisão atuais.
- Contêineres: uma superfície de formulário, títulos de seção, espaços e divisórias discretas. Evitar repetir cartões com bordas ao redor de campos relacionados.

### Distribuição proposta

~~~text
┌──────────────────────────────────────────────────────────────────┐
│ Custo e aquisição                 │ Comercialização               │
│ Unidade de medida │ Preço de custo│ Preço de venda                │
├──────────────────────────────────────────────────────────────────┤
│ Estoque                                                          │
│ Controla estoque │ Estoque mínimo, com unidade │ Saldo atual     │
└──────────────────────────────────────────────────────────────────┘
~~~

Em viewport estreito, empilhar os campos na ordem de leitura. Evitar esticar o Estoque mínimo até o limite disponível; mostrar saldo e unidade em destaque, com número tabular. O protótipo mostra também a variação Kit/Combo com o rótulo Disponibilidade calculada e mensagem de movimentação limitada aos componentes.

### Ajuda

Manter rótulos e orientação curta no fluxo. Preservar o conteúdo completo da ajuda, oferecendo explicações extensas por ícone acessível por foco e toque se a homologação confirmar boa descoberta. Erros e avisos de consequência continuam visíveis junto da operação. Não remover texto de orientação.

### Controles +/- do Estoque mínimo

Recomendação de homologação: comparar o campo sem ícones +/- com o campo atual. O incremento atual é 1 mesmo quando são permitidas três casas decimais e a largura visual do campo fica reservada aos controles. A alteração não deve ser feita só com CSS: CampoDecimal também associa passo a semântica de spinbutton e às setas do teclado. A decisão de manter, remover ou separar esses comportamentos fica pendente do Product Owner.

### Saldo e Kit/Combo

- Produto simples: destacar saldo e unidade; manter leitura e regra de saldo sem alteração nesta tarefa.
- Kit/Combo: usar o valor de disponibilidade calculada que o cadastro já recebe e separar o rótulo de saldo físico residual. Exibir orientação sobre movimentar componentes apenas no contexto Kit/Combo ou quando uma movimentação for recusada.
- Produto novo: saldo continua começando conforme o comportamento atual. Saldo inicial é tema EVO-003 e está fora desta proposta.
- Ação contextual de ajuste de saldo é EVO-002 e não integra esta prévia.

## Critérios para futura implementação

- [ ] Homologação explícita da hierarquia e distribuição.
- [ ] Ajuda existente preservada em texto visível ou mecanismo acessível aprovado.
- [ ] Somente a aba Preços e estoque alterada.
- [ ] Nenhuma regra, obrigatoriedade, permissão, campo de API ou migration alterada.
- [ ] Estado simples e Kit/Combo corretamente rotulados.
- [ ] Tema claro/escuro e larguras desktop, tablet e mobile validados com evidências reais.
- [ ] Navegação por teclado, foco, mensagens e toque conferidos.

## Verificações após autorização

- Rodar os testes direcionados existentes em produto-campos-form.test.mjs e correcoes-criticas.test.mjs, acrescentando casos apenas para comportamento aprovado que ainda não esteja coberto.
- Revisar em tema claro e escuro, nas larguras 1440 px, 1024 px e 390 px; registrar capturas da aplicação real.
- Conferir ajuda por teclado/toque, foco, rótulo e unidade do saldo para Produto simples e Kit/Combo.

Nenhum teste ou captura da aplicação real foi executado nesta etapa documental.

## Decisões pendentes do Product Owner

1. Aprovar os agrupamentos Custo e aquisição / Comercialização ou preservar o título atual Preços.
2. Decidir se as explicações extensas ficam em tooltip/ícone ou em texto curto expandível.
3. Decidir manter ou remover os botões +/- e o comportamento por setas.
4. Homologar o rótulo do Kit/Combo e a mensagem contextual.
5. Confirmar a aparência com a captura real da aplicação/cliente, pois ela não está anexada nesta baseline.

## Registro de execução

- Base autorizada: origin/main e origin/release/0.2.0-v83 em fb9ea284.
- Branch/worktree: feat/evolucao-operacional / .worktrees/evolucao-operacional.
- Arquivos do produto alterados: nenhum.
- Testes: não executados; entrega de diagnóstico e proposta apenas.
- Estado: implementação concluída e homologada; publicação na release 0.3.4 autorizada.
- Parecer técnico: condensar o agrupamento visual, destacar saldo com sua semântica e preservar as orientações acessíveis. Conferir discrepâncias visuais com o Product Owner antes de alterar o formulário.

## Registro de homologação para a release 0.3.4

- Aprovação visual do Product Owner: 2026-12-09.
- Base produtiva: `33d7a91fd4daabec916eab88e3add90cf32a2bcb` (ERP 0.3.3; Flyway V83).
- Commit EVO-001 homologado: `a7cdaf3c3215668abb5183847a40d8d67a3bd0c1`.
- Escopo funcional: somente a apresentação da aba Preços e estoque. Backend, API, dados e schema permanecem inalterados.
- Release 0.3.4: publicação do frontend Novexa ERP; backend 0.3.3 e Flyway V83 preservados.
- EVO-002 permanece fora desta release.
