# Delta: publicação da loja virtual

## ADDED Requirements

### Requirement: A galeria pública é consultada sob demanda
O catálogo público SHALL manter o contrato legado da imagem principal. Imagens complementares SHALL ser fornecidas somente pelo endpoint de detalhe por `publicId` e `productRef`, depois de validar loja ativa, empresa, publicação e elegibilidade vigentes.

#### Scenario: Detalhe de produto elegível com imagens
- **WHEN** o consumidor autorizado consulta produto publicado e elegível por seu `productRef`
- **THEN** o ERP responde com principal e complementares em ordem, URLs temporárias e identificadores opacos, sem referências internas de armazenamento

#### Scenario: Detalhe elegível sem imagens
- **WHEN** o consumidor consulta um produto disponível sem imagem
- **THEN** recebe resposta válida com `primary: null` e `gallery: []`, preservando fallback visual do consumidor

#### Scenario: Produto fora da elegibilidade
- **WHEN** produto não pertence à loja/empresa ou deixa de estar publicado/elegível
- **THEN** a consulta não devolve URLs nem permite distinguir qual controle impediu a exposição

### Requirement: Listagens não carregam complementares
Catálogo, cartões e listagens SHALL continuar incluindo somente a imagem principal já disponível. O consumidor SHALL pedir a galeria apenas ao abrir detalhe.

#### Scenario: Abrir e fechar detalhe
- **WHEN** o usuário abre o detalhe de um produto
- **THEN** o consumidor solicita a galeria sob demanda e mantém a imagem principal existente como fallback em erro ou ausência

#### Scenario: Percorrer listagem
- **WHEN** o usuário consulta ou percorre cartões do catálogo
- **THEN** nenhuma consulta de complementares é realizada

### Requirement: Cache e links temporários mantêm seus limites
O consumidor SHALL respeitar ETag, validade de URL, cache e invalidação documentados pelo ERP. Atualização de consultas não SHALL ser descrita como revogação imediata de conteúdo já obtido.

#### Scenario: Alterar galeria
- **WHEN** uma galeria muda e o detalhe é consultado novamente após invalidação/TTL
- **THEN** a nova consulta usa a ordem e links atuais no prazo documentado, limitado a dois minutos

#### Scenario: URL expirada ou erro temporário
- **WHEN** o link não é mais utilizável ou a consulta falha
- **THEN** o consumidor mantém a principal legada, limita retries e não oculta o produto elegível
