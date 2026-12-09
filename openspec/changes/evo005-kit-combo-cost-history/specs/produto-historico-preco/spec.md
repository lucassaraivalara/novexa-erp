# Spec Delta

## Purpose

Registra e apresenta alterações persistidas de custo e venda de produtos, incluindo custos calculados de Kits/Combos e os componentes responsáveis por cada variação.

## ADDED Requirements

### Requirement: Histórico contém somente alterações efetivas persistidas
O sistema SHALL registrar eventos de preço apenas quando custo ou venda mudar efetivamente após a operação ser persistida, incluindo o responsável, a empresa e a origem da operação.

#### Scenario: Atualização sem alteração efetiva
- **WHEN** um produto é salvo sem mudança de preço, ou com o mesmo valor em representação decimal diferente
- **THEN** nenhum evento de histórico de preço é criado

#### Scenario: Falha na transação de preço
- **WHEN** a operação que alteraria um preço sofre rollback
- **THEN** nenhum evento dessa operação permanece no histórico

### Requirement: Alterações de custo calculado são consolidadas por produto composto
Para cada operação que alterar o custo dos componentes ou a composição, o sistema SHALL registrar no máximo um evento por Kit/Combo afetado com custo calculado anterior e final, data/hora, usuário, origem e os componentes responsáveis quando aplicável; não SHALL registrar evento se os valores forem iguais.
A aplicação SHALL manter a fórmula vigente: soma do custo médio unitário de cada componente multiplicado pela quantidade da composição e pelo fator de conversão existente.

#### Scenario: Custo de componente afeta vários Kits/Combos
- **WHEN** o custo persistido de um componente muda e ele participa de um ou mais Kits/Combos vigentes
- **THEN** cada Kit/Combo afetado recebe um único evento com o custo calculado anterior e final e a identificação do componente

#### Scenario: Operação altera vários componentes do mesmo Kit/Combo
- **WHEN** uma única operação altera os custos de dois ou mais componentes de um mesmo Kit/Combo
- **THEN** o histórico contém um evento consolidado por Kit/Combo, sem valores intermediários, identificando os componentes responsáveis

#### Scenario: Edição de composição altera o custo calculado
- **WHEN** a inclusão, remoção ou alteração de quantidade/fator dos componentes muda o custo calculado persistido do Kit/Combo
- **THEN** o histórico registra um evento com os valores calculados anterior e novo e os componentes relacionados à alteração

### Requirement: Evento de custo calculado informa variação e contexto
Um evento de custo calculado SHALL apresentar valores anterior e novo, variação percentual quando matematicamente aplicável, data/hora, usuário, origem e componentes responsáveis; custos atuais SHALL ser apresentados separadamente dos eventos históricos.

#### Scenario: Custo anterior maior que zero
- **WHEN** um evento registra uma mudança de custo calculado cujo valor anterior é maior que zero
- **THEN** a consulta apresenta a variação percentual calculada a partir dos valores anterior e novo

#### Scenario: Custo anterior igual a zero
- **WHEN** um evento registra custo calculado anterior igual a zero
- **THEN** a consulta apresenta os valores e omite a variação percentual indefinida

### Requirement: Consulta conserva autorização e contexto do cadastro
A consulta do histórico SHALL respeitar o tenant e as permissões atuais para visualizar custos, apresentar eventos em ordem decrescente com filtros e paginação, e manter o produto simples e composto no cadastro sem navegação para módulo separado.

#### Scenario: Usuário autorizado consulta o histórico de Kit/Combo
- **WHEN** um usuário autorizado consulta o histórico no cadastro de um Kit/Combo
- **THEN** a consulta apresenta separadamente os preços atuais e os eventos de custo calculado e venda direta, com filtros e paginação

#### Scenario: Usuário sem acesso a custo ou usuário de outra empresa
- **WHEN** o usuário não possui autorização para visualizar custo ou consulta produto de outra empresa
- **THEN** os valores de custo e eventos não são expostos

#### Scenario: Produto sem histórico anterior à implantação
- **WHEN** um produto ainda não possui eventos registrados pela funcionalidade
- **THEN** a consulta apresenta estado vazio e os preços atuais sem inventar eventos retroativos
