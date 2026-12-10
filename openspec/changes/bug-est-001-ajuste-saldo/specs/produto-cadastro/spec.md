## ADDED Requirements

### Requirement: Ajuste contextual regulariza saldo negativo
O sistema SHALL aceitar novo saldo físico não negativo com até três casas decimais mesmo quando o saldo anterior é negativo. SHALL preservar concorrência, tenant, permissões, atomicidade, histórico e motivo opcional.

#### Scenario: Regularização e compatibilidade
- **WHEN** o operador confirma -3→0, -3→1, 0→0, 5→0, 5→8 ou uma quantidade fracionada válida
- **THEN** registra um ajuste com saldo anterior e posterior corretos, inclusive em chamadas legadas sem referência

#### Scenario: Rejeições sem efeitos
- **WHEN** o saldo final é negativo, a precisão é inválida, a referência diverge no saldo ou última movimentação, ou o produto pertence a outro tenant
- **THEN** rejeita sem mudar saldo ou histórico

### Requirement: Feedback contextual do ajuste
O diálogo SHALL identificar erros junto ao campo editável, sem duplicação, preservar quantidade e motivo após conflito e exigir reconfirmação explícita. SHALL apresentar sucesso e permanecer legível em desktop/mobile e temas claro/escuro.

#### Scenario: Validação da entrada
- **WHEN** o novo saldo está vazio, negativo ou inválido
- **THEN** mostra respectivamente “Informe o novo saldo.”, “O novo saldo não pode ser negativo.” ou “Informe uma quantidade válida.” junto ao campo

#### Scenario: Concorrência e sucesso
- **WHEN** uma operação altera o estado lido antes da confirmação
- **THEN** mostra “O saldo foi atualizado por outra operação. Confira o saldo atual antes de confirmar.”, atualiza a referência e só tenta novamente por ação explícita; após sucesso mostra “Saldo de estoque ajustado com sucesso.”
