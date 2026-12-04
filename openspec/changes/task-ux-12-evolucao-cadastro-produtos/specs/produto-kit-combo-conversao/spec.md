# Spec Delta

## ADDED Requirements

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
