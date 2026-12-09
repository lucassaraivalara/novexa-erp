# Spec Delta

## ADDED Requirements

### Requirement: Alterações efetivas de custo calculado do Kit/Combo são auditadas
O sistema SHALL auditar alterações efetivas do custo calculado do Kit/Combo com base na fórmula e nas conversões vigentes, sem criar eventos por valores intermediários ou por composição/custo sem variação final.

#### Scenario: Alteração de custo médio de componente
- **WHEN** o custo médio persistido de um componente utilizado muda
- **THEN** cada Kit/Combo vigente que o utiliza registra uma única alteração com o custo calculado anterior e final e o componente responsável

#### Scenario: Alteração da composição
- **WHEN** a composição vigente inclui, remove ou altera quantidade ou fator de conversão e o custo calculado final muda
- **THEN** o histórico do Kit/Combo registra uma alteração com os valores anterior e final e os componentes relacionados à mudança

#### Scenario: Quantidade fracionada com conversão vigente
- **WHEN** uma alteração de custo ou composição envolve quantidade fracionada ou conversão de unidade
- **THEN** o custo anterior e novo registrados correspondem ao cálculo vigente aplicado à composição persistida

#### Scenario: Alteração não muda o custo final
- **WHEN** uma operação modifica custos ou composição, mas o custo calculado final permanece igual ao anterior
- **THEN** nenhum evento de custo calculado é criado para o Kit/Combo
