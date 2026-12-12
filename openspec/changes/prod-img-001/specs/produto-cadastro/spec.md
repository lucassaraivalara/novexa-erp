# Delta: cadastro de produtos

## MODIFIED Requirements

### Requirement: Falhas de imagem não são apresentadas como sucesso completo
O gerenciamento de imagens SHALL preservar os dados e validações do produto, mostrar prévias e distinguir o salvamento do produto do resultado individual de cada upload.

#### Scenario: Upload falha após salvar o produto
- **WHEN** o produto é salvo e um dos uploads de imagem falha
- **THEN** o produto e as imagens aceitas permanecem válidos, a interface identifica o arquivo falho e permite repetir somente esse upload

### Requirement: Compatibilidade da imagem principal e listagens
O sistema SHALL manter `imagem_path`, DTOs e URLs legados sincronizados com a principal. PDV, estoque, listagens administrativas e catálogo público SHALL continuar lendo apenas a imagem principal; complementares SHALL ser consultadas sob demanda.

#### Scenario: Cliente legado consulta produto
- **WHEN** um consumidor legado consulta produto ou catálogo
- **THEN** recebe a principal no contrato existente e não carrega imagens complementares

#### Scenario: Migração de produto existente
- **WHEN** V86 candidata executa o backfill em produto com `imagem_path`
- **THEN** uma linha principal é criada referenciando a chave existente, sem nova leitura, upload, cópia ou exclusão de objeto

#### Scenario: Reexecução segura
- **WHEN** o backfill é executado novamente
- **THEN** não cria duplicatas nem altera chaves ou posições já reconciliadas

## MODIFIED Requirements

### Requirement: Galeria do produto mestre
O cadastro SHALL manter até três imagens por produto mestre: uma principal e até duas complementares, com ordem persistente. A primeira imagem anexada SHALL ser a principal. Kits e Combos SHALL manter imagens próprias; componentes não fornecem imagens herdadas.

#### Scenario: Incluir primeiras imagens
- **WHEN** o usuário anexa uma, duas ou três imagens válidas ao produto
- **THEN** a primeira anexada é principal, as demais ficam em ordem complementar e o contador apresenta o total de três vagas

#### Scenario: Recusar quarta imagem
- **WHEN** o produto já tem três imagens e outra inclusão é solicitada, inclusive por requisições concorrentes
- **THEN** o backend recusa sem substituir ou remover qualquer imagem válida existente

#### Scenario: Ordenar e trocar a principal
- **WHEN** o usuário define uma complementar como principal ou move uma complementar
- **THEN** os arquivos permanecem armazenados e a principal/ordem são atualizadas de forma atômica e determinística

### Requirement: Remoção e substituição individual
O usuário SHALL poder substituir e remover uma imagem sem reenviar ou alterar as outras. Remover a principal SHALL informar o efeito e promover a primeira complementar; remover a última imagem SHALL deixar o produto sem imagem para usar o placeholder existente.

#### Scenario: Remover a principal com complementares
- **WHEN** o usuário confirma a remoção da imagem principal
- **THEN** a primeira complementar vira principal, as restantes mantêm ordem relativa e a interface informa a promoção

#### Scenario: Substituir uma complementar
- **WHEN** o upload de substituição de uma complementar falha
- **THEN** o arquivo armazenado e a posição anteriores continuam válidos e a falha pode ser tentada novamente isoladamente

#### Scenario: Remover a última imagem
- **WHEN** o usuário remove a única imagem do produto
- **THEN** a galeria fica vazia e os consumidores legados continuam apresentando o placeholder configurado

### Requirement: Falhas parciais de upload
Cada arquivo SHALL ser validado, processado e persistido individualmente. Uma falha não SHALL apagar ou invalidar imagens anteriormente confirmadas nem arquivos concluídos na mesma operação; retry SHALL reenviar somente o arquivo que falhou.

#### Scenario: Inclusão parcial
- **WHEN** alguns arquivos são aceitos e outro falha no processamento, storage ou persistência
- **THEN** as inclusões confirmadas permanecem e a resposta/UI identifica cada resultado sem repetir sucessos no retry

#### Scenario: Falha antes de gravar a referência
- **WHEN** um objeto novo é salvo no storage e a atualização do banco falha
- **THEN** a imagem anterior continua referenciada e o objeto novo é encaminhado à compensação de limpeza existente

### Requirement: Isolamento e regras de produto existentes
Toda operação SHALL autorizar e confirmar a propriedade empresarial do produto antes do processamento custoso, usando a empresa autenticada e as permissões existentes. Inativos seguem as permissões atuais; duplicados começam sem imagens; lojas compartilham a galeria do mestre.

#### Scenario: Acesso entre empresas
- **WHEN** um usuário tenta consultar ou alterar uma galeria pertencente a outra empresa
- **THEN** a operação é negada sem assinar, processar, ler ou apagar os objetos

#### Scenario: Duplicar produto ou Kit/Combo
- **WHEN** o usuário duplica um produto simples, Kit ou Combo
- **THEN** o produto novo começa sem imagens, sem alterar a galeria original

#### Scenario: Produto publicado em várias lojas
- **WHEN** uma imagem do produto mestre é alterada
- **THEN** a mesma galeria atualizada fica disponível às lojas onde o produto segue elegível, sem duplicação por loja ou mudança de elegibilidade

### Requirement: Consulta pública aditiva da galeria
O ERP SHALL expor consulta sob demanda GET /v1/public/lojas/{publicId}/catalogo/produtos/{productRef}/imagens, validando loja ativa, empresa, publicação e a elegibilidade vigente antes de fornecer URLs. A resposta SHALL manter a listagem existente sem complementares, ocultar referências internas e respeitar os controles, cache e expiração aplicáveis à origem da imagem.

#### Scenario: Consultar galeria elegível
- **WHEN** uma loja ativa consulta um produto publicado e elegível por seu `productRef`
- **THEN** recebe a principal e as complementares ordenadas, com URLs compatíveis com a origem e sem IDs internos

#### Scenario: Principal legada sem expiração assinada
- **WHEN** o produto elegível usa uma referência legada do storage público
- **THEN** a resposta preserva a URL legada, informa expiresAt nulo quando não houver link assinado e não expõe chave do bucket

#### Scenario: Consultar produto elegível sem imagens
- **WHEN** uma loja consulta produto publicado e elegível sem imagens
- **THEN** recebe HTTP 200, `primary: null` e `gallery: []`

#### Scenario: Consultar produto indisponível
- **WHEN** loja, publicação, empresa ou elegibilidade não autorizam expor o produto
- **THEN** recebe resposta não enumerável sem URL ou referência de imagem

#### Scenario: Atualização e cache
- **WHEN** a galeria é alterada e uma consulta posterior passa pela expiração ou invalidação
- **THEN** a nova consulta reflete a ordem/URLs atuais em até dois minutos; listagens não passam a buscar complementares

### Requirement: Rollback de aplicação preserva o schema
O rollback SHALL manter V86 e os objetos armazenados. Escritores legados que só conhecem `imagem_path` SHALL ser tratados como incapazes de manter complementares; a reativação da aplicação nova exige reconciliação da coluna com a tabela antes de retomar limpeza.

#### Scenario: Backend anterior sobre V86
- **WHEN** a aplicação é revertida temporariamente para a versão anterior
- **THEN** o banco não executa downgrade; mutações de imagem e limpeza são suspensas, a principal legada continua consultável e a galeria é reconciliada antes do retorno ao binário novo
