# produto-cadastro Specification

## Purpose

Defines the user-visible behavior of the existing product registration experience, including its data, contextual links, validation, image handling, and accessible navigation.

## Requirements

### Requirement: Cadastro completo preserva os fluxos existentes
O cadastro SHALL manter criação, edição, duplicação e cadastro rápido usando os contratos e regras atuais. A duplicação SHALL criar outro produto sem copiar código, imagem, saldo, movimentos ou composição vigente do original.

#### Scenario: Duplicar produto composto
- **WHEN** o usuário abre a duplicação de um Kit/Combo existente
- **THEN** o novo cadastro começa como produto simples, sem composição, saldo ou imagem do original, preservando o produto de origem

#### Scenario: Cadastro rápido na entrada
- **WHEN** o usuário inicia o cadastro rápido de produto a partir da entrada de mercadorias
- **THEN** o formulário mantém somente os campos do fluxo rápido existente, sem exigir navegação por abas ou configuração avançada

### Requirement: Campos são organizados por tarefa
O cadastro completo SHALL organizar identificação e classificação, preços e estoque, fornecedores, composição e fiscal em áreas reconhecíveis, sem transformar o fluxo em etapas obrigatórias.

#### Scenario: Alternar entre áreas do cadastro
- **WHEN** o usuário seleciona uma área do formulário
- **THEN** o painel correspondente é exibido e o estado preenchido nas demais áreas permanece preservado

### Requirement: Classificações podem ser criadas no contexto do produto
O usuário SHALL poder criar categoria, subcategoria vinculada à categoria selecionada ou marca sem perder os dados preenchidos no produto, reutilizando os cadastros e validações existentes.

#### Scenario: Criar uma classificação durante o cadastro
- **WHEN** o usuário cria uma categoria, subcategoria ou marca a partir do formulário de produto
- **THEN** o novo registro fica disponível e selecionado no produto após salvar com sucesso

#### Scenario: Cancelar criação contextual de classificação
- **WHEN** o usuário cancela ou o salvamento contextual falha
- **THEN** o formulário do produto preserva seus valores e não associa um registro não salvo

### Requirement: Fornecedor pode ser cadastrado sem sair do produto
O cadastro SHALL permitir abrir o cadastro rápido existente de fornecedor, retornar ao mesmo contexto e vincular o fornecedor criado ao campo iniciado pelo usuário.

#### Scenario: Criar fornecedor e vinculá-lo
- **WHEN** o usuário cadastra um novo fornecedor no contexto do produto
- **THEN** o formulário do produto permanece preenchido e o novo fornecedor fica disponível para seleção no vínculo correspondente

### Requirement: Custo, preço e saldo mantêm significados distintos
O formulário SHALL identificar custo cadastrado ou calculado e preço de venda separadamente. O preço de venda permanece independente do custo; o saldo atual é informativo e não pode ser alterado pelo cadastro.

#### Scenario: Produto simples e produto composto
- **WHEN** o usuário consulta preços de um produto simples ou composto
- **THEN** o custo simples é identificado como cadastrado, o custo composto como calculado pelos componentes, e o preço de venda permanece editável sem ajuste automático

#### Scenario: Saldo atual no formulário
- **WHEN** o usuário consulta o estoque atual no cadastro
- **THEN** o saldo é apresentado somente para leitura e alterações continuam dependendo dos fluxos oficiais de estoque

### Requirement: Falhas de imagem não são apresentadas como sucesso completo
O gerenciamento de imagem SHALL preservar a imagem única e as validações existentes, mostrar prévia e distinguir salvamento do produto de falha parcial de upload.

#### Scenario: Upload falha após salvar o produto
- **WHEN** o produto é salvo mas o envio da imagem falha
- **THEN** a interface informa a falha parcial, mantém o produto salvo identificável e permite tentar novamente sem criar outro produto

### Requirement: Informações fiscais existentes permanecem opcionais
NCM e CEST SHALL permanecer opcionais e validar, quando preenchidos, respectivamente oito e sete dígitos, sem calcular tributos ou exigir informação fiscal não persistida.

#### Scenario: Salvar produto sem NCM ou CEST
- **WHEN** o usuário salva um produto sem preencher NCM e CEST
- **THEN** o cadastro aceita os campos vazios e não infere valores fiscais

#### Scenario: Código fiscal com tamanho inválido
- **WHEN** o usuário informa NCM ou CEST com quantidade de dígitos inválida
- **THEN** o formulário identifica o campo, explica o formato esperado e impede o salvamento

### Requirement: Navegação e validação são acessíveis
Abas, painéis, campos e erros SHALL possuir relações semânticas e rótulos acessíveis; a navegação por teclado SHALL funcionar e erros SHALL levar o foco ao primeiro campo inválido na área correspondente.

#### Scenario: Erro em outra área do formulário
- **WHEN** o usuário tenta salvar e o primeiro campo inválido está em outra área
- **THEN** o formulário seleciona essa área e move o foco para o campo com erro

#### Scenario: Uso por teclado e tela estreita
- **WHEN** o usuário percorre o cadastro por teclado ou em uma tela estreita
- **THEN** controles podem ser operados e identificados sem depender de cor, sem conteúdo essencial cortado ou sobreposto
