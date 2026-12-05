# produto-kit-combo-conversao Specification

## Purpose
Permitir converter produtos simples existentes em Kit/Combo durante a edição sem bloquear por histórico operacional, preservando a integridade de vendas, cancelamentos, devoluções, entradas, saldo físico residual, auditoria e isolamento multiempresa.

## Requirements

### Requirement: Conversão de produto simples existente em Kit/Combo
O sistema SHALL permitir ativar `composto=true` na edição (`PUT /produtos/{id}`) de produto simples existente com composição válida (1 a 100 componentes físicos simples, ativos, com controle de estoque e da mesma empresa), independentemente de vendas, movimentações, entradas anteriores, saldo físico residual ou controle de estoque desativado.

#### Scenario: Produto existente com vendas e movimentações anteriores é convertido em Kit/Combo
- **WHEN** um operador edita um produto simples existente que possui vendas anteriores, movimentações históricas e saldo físico residual, ativa `Kit/Combo` e informa componentes válidos
- **THEN** o servidor persiste `composto=true`, incrementa `composicaoVersao` para `1`, ativa `controlaEstoque=true`, define custo cadastral base como zero para cálculo pelos componentes e preserva ID, código interno, código de barras, descrição, preço de venda, imagens, fornecedores e `estoque_atual` físico residual
- **AND** consultas subsequentes retornam `estoqueAtual` com a disponibilidade virtual calculada pelos componentes e `saldoFisico` com o saldo físico residual preservado

#### Scenario: Impedimento real por uso como componente de outro Kit/Combo
- **WHEN** o operador tenta converter em `Kit/Combo` um produto que é componente vigente de outro `Kit/Combo`
- **THEN** o servidor rejeita a conversão com HTTP 409 informando especificamente que o produto é componente de outro(s) kit(s) e não pode gerar kit aninhado
- **AND** nenhuma alteração parcial é persistida no produto ou na composição

#### Scenario: Conversão inversa permanece bloqueada nesta entrega
- **WHEN** um operador envia `composto=false` na edição de um produto já `Kit/Combo`
- **THEN** o servidor rejeita a alteração e preserva o produto como composto

### Requirement: Preservação integral das operações históricas e pendentes
O tipo atual `composto=true` de um produto convertido SHALL NOT alterar retroativamente a natureza das operações faturadas ou confirmadas quando o produto ainda era simples.

#### Scenario: Cancelamento de venda anterior à conversão
- **WHEN** uma venda faturada antes da conversão (item simples, `composicaoVersao=0`, `movimentacaoEstoqueId` presente) é cancelada após o produto ter se tornado `Kit/Combo`
- **THEN** o cancelamento reverte a saída física original para `produtos.estoque_atual` registrando `ENTRADA / CANCELAMENTO` auditada
- **AND** a disponibilidade virtual do kit pelos seus componentes não é alterada pelo estorno físico do item antigo

#### Scenario: Cancelamento de venda posterior à conversão
- **WHEN** uma venda faturada após a conversão (`composicaoVersao > 0` e `consumos_kit_venda` gravados) é cancelada
- **THEN** o cancelamento repõe exatamente os consumos persistidos nos componentes físicos, sem alterar `produtos.estoque_atual` do kit

#### Scenario: Devolução de venda anterior à conversão vs venda posterior
- **WHEN** uma venda faturada antes da conversão (`composicaoVersao=0` e sem `consumos_kit_venda`) recebe solicitação de devolução após a conversão do produto
- **THEN** a devolução utiliza o histórico do item simples original e credita `produtos.estoque_atual` quando `PROPRIO_PARA_REVENDA`
- **WHEN** uma venda faturada após a conversão (`composicaoVersao > 0`) recebe solicitação de devolução
- **THEN** a devolução continua bloqueada com HTTP 409 conforme a regra vigente para Kit/Combo

#### Scenario: Reversão de entrada anterior e tratamento de vendas/entradas pendentes
- **WHEN** uma entrada de mercadoria confirmada antes da conversão é cancelada após a conversão
- **THEN** a reversão subtrai a quantidade original de `produtos.estoque_atual` respeitando a validação de saldo não negativo existente
- **WHEN** uma entrada de mercadoria em rascunho ou venda em aberto criada antes da conversão tenta ser confirmada/faturada após a conversão
- **THEN** o sistema rejeita a confirmação/faturamento orientando respectivamente o uso de componentes na entrada ou remoção/reinclusão do item na venda

### Requirement: Tratamento seguro e regularização do saldo físico residual
O saldo físico próprio existente no momento da conversão SHALL permanecer preservado em `produtos.estoque_atual`, rastreável via `saldoFisico` e histórico de movimentações, sem ser zerado automaticamente, transferido a componentes ou somado à disponibilidade virtual do Kit/Combo.

#### Scenario: Regularização auditada de saldo físico residual
- **WHEN** um `Kit/Combo` convertido possui `saldoFisico != 0`
- **THEN** o sistema continua bloqueando `ENTRADA` manual, `EntradaMercadoria` e `AJUSTE` para saldo diferente de zero
- **AND** permite regularizar o saldo residual via `AJUSTE` para `0` (individual ou em lote) ou `SAIDA` manual dentro do saldo residual positivo, gravando movimentação auditada em `movimentacoes_estoque`

### Requirement: Auditoria transacional e multiempresa da conversão
A conversão e a gravação da versão inicial de composição SHALL executar na mesma transação com locks em ordem determinística de ID e isolamento por empresa do JWT, registrando em `produto_auditoria` tipo anterior/novo (`composto`), custo (`preco_custo`), controle de estoque (`controla_estoque`), composição (`composicao`) e saldo físico residual quando diferente de zero.

#### Scenario: Falha de composição durante conversão realiza rollback integral
- **WHEN** a composição informada na conversão falha na validação de negócio ou pertence a outra empresa
- **THEN** o produto permanece simples (`composto=false`), sem registros em `componentes_produto` nem em `produto_auditoria`

### Requirement: Orientação contextual e confirmação na interface
Na aba `Kit/Combo` da edição de um produto simples existente, a interface SHALL manter a flag habilitada quando a API suportar composição e, ao ativá-la, consultar o contexto real do produto para exibir apenas orientações relevantes, bloqueio específico de kits aninhados e diálogo de confirmação quando houver consequências relevantes, sem impedir a gravação por avisos meramente informativos.

#### Scenario: Edição de produto simples exibe orientações contextuais e confirma conversão
- **WHEN** o usuário edita um produto simples com saldo físico, vendas anteriores ou publicação ativa na loja virtual e ativa `Produto composto (Kit/Combo)`
- **THEN** a aba exibe avisos claros sobre saldo físico residual preservado, preservação do histórico anterior, mudança no cálculo de custo/estoque e eventual despublicação da loja virtual
- **AND** ao clicar em salvar com composição válida, solicita confirmação resumindo as consequências relevantes antes de enviar o `PUT`

### Requirement: Composição mantém Kit/Combo reconhecível
A interface SHALL apresentar a composição existente com linguagem didática, mantendo Kit/Combo identificável e distinguindo a venda de itens em conjunto da venda avulsa originada de um produto de estoque, sem criar tipo persistido paralelo.

#### Scenario: Composição de Kit/Combo tradicional
- **WHEN** o usuário configura um produto composto por dois ou mais produtos
- **THEN** a interface mantém a seleção de componentes e quantidades e apresenta o resultado como Kit/Combo

### Requirement: Venda avulsa pode usar equivalência exata
A venda fracionada SHALL reutilizar a composição existente para um produto derivado em unidade UN, com um componente simples, ativo, controlado em estoque e elegível no mesmo tenant; a equivalência informada SHALL ser convertida em consumo sem arredondamento.

#### Scenario: Um maço gera vinte unidades avulsas
- **WHEN** o usuário configura uma unidade avulsa originada de uma unidade UN que rende vinte unidades UN
- **THEN** o produto derivado consome exatamente 0,050 unidade de estoque da origem por venda e pode ser salvo na composição existente

#### Scenario: Reabrir composição avulsa salva
- **WHEN** o usuário reabre um produto com um único componente UN e consumo positivo inferior a uma unidade cujo inverso seja inteiro
- **THEN** a interface apresenta novamente a equivalência inteira configurada como venda avulsa, sem depender de um tipo persistido separado

### Requirement: Equivalência não representável é bloqueada
A configuração SHALL ser recusada quando o consumo por unidade não puder ser representado exatamente com a precisão de três casas decimais do estoque.

#### Scenario: Equivalência de seis ou doze unidades
- **WHEN** o usuário informa que uma unidade de estoque deve gerar seis ou doze unidades avulsas
- **THEN** a interface explica que a divisão não é exata na precisão atual e impede salvar sem arredondar ou criar saldo

#### Scenario: Equivalência de dez ou vinte unidades
- **WHEN** o usuário informa uma equivalência de dez ou vinte unidades
- **THEN** a interface calcula e salva respectivamente os consumos exatos 0,100 ou 0,050

### Requirement: Venda avulsa preserva custo e preço independentes
O custo do produto derivado SHALL refletir a proporção consumida do componente, enquanto seu preço de venda permanece informado pelo usuário e não é calculado a partir do preço da origem.

#### Scenario: Custo proporcional e preço livre
- **WHEN** uma origem custa R$ 12,00 e o usuário configura vinte unidades avulsas por origem
- **THEN** o custo do derivado é calculado como R$ 0,60 e seu preço de venda permanece independente do preço de venda da origem

### Requirement: Disponibilidade representa unidades equivalentes
Na venda fracionada, a disponibilidade SHALL refletir a quantidade de unidades derivadas que a composição permite atender, sem declarar que embalagens físicas foram abertas ou distinguir saldo fechado sem dado de domínio que o comprove.

#### Scenario: Consultar saldo equivalente
- **WHEN** o usuário consulta um produto avulso originado de um maço com saldo em estoque
- **THEN** o sistema apresenta a disponibilidade virtual em unidades avulsas equivalentes e mantém o saldo físico da origem segundo as regras existentes

### Requirement: Operações usam a composição e as políticas existentes
A venda, o consumo e o cancelamento SHALL reutilizar os mecanismos e snapshots vigentes da composição, sem reprocessar operações anteriores a uma alteração de composição. Devoluções e Loja Virtual SHALL continuar sujeitas às regras e gates existentes; a configuração de venda avulsa não poderá sugerir que essas operações são suportadas quando a política ou o ambiente não as permite.

#### Scenario: Cancelar venda avulsa
- **WHEN** uma venda do produto derivado é cancelada após consumir estoque da origem
- **THEN** o sistema reverte o consumo registrado para aquela venda sem alterar o preço ou a composição histórica do item

#### Scenario: Devolução ainda indisponível
- **WHEN** a rota de devolução está bloqueada pela validação fiscal ou ativação comercial global
- **THEN** a API mantém o bloqueio vigente e a configuração de venda avulsa informa que a operação não foi liberada

#### Scenario: Produto composto sem elegibilidade na Loja Virtual
- **WHEN** o usuário configura a composição de venda avulsa
- **THEN** a interface explica que produto composto continua inelegível para publicação online pela regra atual
