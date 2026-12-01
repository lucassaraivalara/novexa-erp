# postgres-audit Specification

## Purpose
Esta capacidade protege a integridade dos vínculos multiempresa e mantém previsível o custo das consultas paginadas auditadas, com evidências reproduzíveis em PostgreSQL.

## Requirements

### Requirement: Integridade dos vínculos tenant existentes
O banco SHALL rejeitar vínculos de Venda com usuário/cliente, Estoque com produto/usuário, lançamento financeiro com Venda, lote com usuário, auditoria com produto/usuário, consumo de kit com movimento/reversão e Produto com revisor de outra empresa, incluindo UPDATE. SHALL preservar vínculos válidos, nulabilidade e a cascata preexistente da auditoria de Produto.

#### Scenario: Referência de outra empresa
- **WHEN** INSERT ou UPDATE associa um registro ao ID válido de outro tenant
- **THEN** PostgreSQL rejeita com violação de FK sem persistir efeitos parciais

#### Scenario: Legado inconsistente
- **WHEN** a atualização V81 encontra um vínculo histórico incompatível
- **THEN** a migration aborta, sem corrigir ou remover dados e sem avançar Flyway

### Requirement: Leituras paginadas com custo limitado
As páginas de Clientes e Transferências SHALL preservar conteúdo, ordenação, total, filtros e isolamento, sem consultas adicionais por item e sem paginação em memória.

#### Scenario: Página cheia com referências distintas
- **WHEN** a página contém 25 clientes ou transferências com relações distintas
- **THEN** a contagem de SQL permanece limitada por página, com coleções e nomes completos e estornador opcional preservado

### Requirement: Evidência e compatibilidade
As otimizações SHALL ser reproduzíveis em PostgreSQL real descartável, com histórico Flyway imutável e medição antes/depois quando houver alegação de desempenho.

#### Scenario: Atualização V81 e banco novo
- **WHEN** Flyway inicializa um banco vazio ou atualiza V81 sintética
- **THEN** valida a cadeia, aplica apenas migrations pendentes e mantém dados anteriores
