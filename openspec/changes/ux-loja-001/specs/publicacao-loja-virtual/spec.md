## ADDED Requirements

### Requirement: Edição contextual do produto mestre
A gestão de produtos da loja SHALL oferecer edição contextual para cada produto listado quando a sessão puder acessar o cadastro mestre de Produtos. A ação SHALL reutilizar o identificador do produto e o fluxo de edição existente, sem ampliar permissões ou criar dados específicos por loja. A alteração do cadastro SHALL continuar sujeita às validações vigentes e SHALL NOT publicar automaticamente o produto.

#### Scenario: Editar produto sem pendências
- **GIVEN** um produto listado sem aviso ou bloqueio para uma sessão com acesso ao cadastro de Produtos
- **WHEN** a pessoa aciona Editar cadastro
- **THEN** o cadastro mestre daquele produto abre pelo fluxo existente

#### Scenario: Produto com pendência
- **GIVEN** um produto listado com uma pendência que sugere edição do cadastro
- **WHEN** a pessoa aciona Editar cadastro
- **THEN** a mesma tela de cadastro mestre abre sem alterar ou remover a pendência antecipadamente

#### Scenario: Retorno à consulta
- **GIVEN** a gestão de uma loja com busca, situação, página e tamanho de página selecionados
- **WHEN** a pessoa salva ou cancela a edição
- **THEN** a mesma loja e o contexto da consulta são restaurados, e o foco retorna à ação do produto quando ele permanecer na página

#### Scenario: Erro ao carregar o produto
- **GIVEN** uma edição contextual solicitada pela gestão da loja
- **WHEN** a consulta do cadastro falha
- **THEN** o formulário mantém o erro recuperável existente sem retorno de sucesso ou publicação

#### Scenario: Resposta parcial do cadastro
- **GIVEN** uma resposta do cadastro sem unidade de medida
- **WHEN** o formulário de edição é aberto
- **THEN** a tela mantém o valor padrão `UN` e não gera exceção ao comparar a unidade

#### Scenario: Reavaliação da publicação
- **GIVEN** um produto compartilhado por mais de uma loja
- **WHEN** a edição do cadastro mestre altera sua elegibilidade
- **THEN** o ERP aplica as regras atuais por loja e mantém a publicação explícita
