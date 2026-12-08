# Spec Delta

## MODIFIED Requirements

### Requirement: Elegibilidade sem inferência por palavras-chave
O sistema SHALL avaliar a elegibilidade com dados estruturados e decisões explícitas. Nome, descrição, marca e categoria SHALL NOT provar proibição ou aprovação; NCM ausente, isoladamente, SHALL NOT significar produto restrito nem certificação legal.

#### Scenario: Termos ambíguos não alteram a decisão
- **WHEN** um produto contém palavras anteriormente sinalizadas, mas não tem restrição estruturada conhecida
- **THEN** o texto não cria bloqueio nem aprovação; sem decisão positiva suficiente, o estado é `INDETERMINATE`

#### Scenario: NCM ausente com decisão positiva explícita
- **WHEN** um produto sem NCM possui decisão persistida `PERMITIDO`
- **THEN** a ausência de NCM não o torna restrito e sua elegibilidade online é `APPROVED`, desde que cumpra os critérios operacionais

#### Scenario: Produto automático sem evidência suficiente
- **WHEN** um produto permanece `AUTOMATICA` e as informações estruturadas disponíveis não estabelecem a elegibilidade
- **THEN** sua elegibilidade é `INDETERMINATE`, sem classificá-lo como `RESTRICTED` nem inferir estado pelo texto

#### Scenario: Produto elegível com termo anteriormente sinalizado
- **WHEN** um produto com decisão positiva explícita, ativo, simples e com preço positivo possui nome/categoria com termo antes sinalizado, sem NCM coberto e sem restrição histórica
- **THEN** o texto não cria bloqueio, revisão ou confirmação; usuários com permissão normal podem publicar pela ação explícita

#### Scenario: Acessório ou produto de outra classificação fiscal
- **WHEN** o produto tem nome ou categoria que contenha termo ambíguo, mas seu NCM não esteja entre os códigos restritos definidos nesta especificação
- **THEN** o sistema não o bloqueia nem exige revisão com base no texto; sem decisão positiva explícita, permanece `INDETERMINATE`

#### Scenario: NCM ausente
- **WHEN** o produto não possui NCM cadastrado
- **THEN** o sistema não inventa classificação a partir do texto nem o considera restrito somente por esse motivo; decisão positiva existente prevalece e, sem ela, o estado é `INDETERMINATE`

#### Scenario: Avisos informativos
- **WHEN** um produto aprovado possui avisos como ausência de imagem ou categoria
- **THEN** o servidor não exige confirmação adicional para publicá-lo

### Requirement: Publicação continua explícita e sem revisão administrativa redundante
O sistema SHALL permitir publicação direta de produtos `APPROVED` a usuários com a permissão normal da loja. Para `INDETERMINATE`, SHALL oferecer uma declaração explícita no ERP usando o estado persistido existente, sem justificativa obrigatória ou exigência ADMIN; essa ação não publica o produto.

#### Scenario: Publicar produto aprovado
- **WHEN** um usuário autorizado aciona Publicar para produto operacionalmente elegível e `APPROVED`
- **THEN** o ERP ativa o vínculo da loja em uma ação explícita, sem modal ou confirmação de classificação

#### Scenario: Resolver elegibilidade indeterminada
- **WHEN** um usuário com permissão normal de publicação confirma que um produto `INDETERMINATE` pode ser ofertado online
- **THEN** o ERP grava `PERMITIDO` e a trilha existente de usuário/data, sem justificar obrigatoriamente, e mantém o vínculo de publicação inalterado

#### Scenario: Confirmação não publica produto
- **WHEN** o usuário confirma elegibilidade de um produto cujo vínculo está despublicado
- **THEN** o vínculo permanece despublicado até ação explícita de publicação

#### Scenario: Restrição ou histórico protegido
- **WHEN** o produto tem NCM bloqueado ou classificação histórica `RESTRITO`
- **THEN** o sistema recusa a confirmação de permissão e preserva a classificação e seus registros históricos

#### Scenario: Publicar lote
- **WHEN** o usuário publica um lote com produtos aprovados, indeterminados e restritos
- **THEN** os aprovados têm resultado individual de sucesso e os demais permanecem inalterados com motivo explícito

#### Scenario: Publicar produto individual elegível
- **WHEN** o usuário aciona Publicar para produto `APPROVED` com critérios operacionais atendidos
- **THEN** o vínculo da loja selecionada é publicado em uma única ação explícita

#### Scenario: Publicar lote com produtos elegíveis e bloqueados
- **WHEN** o usuário publica lote que contém produtos aprovados e produtos com bloqueio ou indeterminação
- **THEN** cada produto mantém resultado individual; somente os aprovados são publicados e os demais permanecem inalterados com motivo

#### Scenario: Sem publicação automática
- **WHEN** a elegibilidade de um produto indeterminado é confirmada
- **THEN** vínculos não publicados continuam inativos até uma ação explícita do lojista

#### Scenario: Rota antiga de revisão
- **WHEN** um cliente chama a rota antiga de revisão de classificação
- **THEN** a requisição não altera nem grava a classificação do produto

## ADDED Requirements

### Requirement: Contrato de elegibilidade é explícito e compatível
O ERP SHALL expor `elegibilidadeOnline` como campo autoritativo com os valores `APPROVED`, `RESTRICTED` e `INDETERMINATE`; respostas antigas permanecem compatíveis com clientes que ignoram campos adicionais.

#### Scenario: Produto autorizado no catálogo
- **WHEN** um produto publicado e operacionalmente válido é retornado pelo catálogo
- **THEN** `elegibilidadeOnline` é `APPROVED` e `motivoElegibilidade` informa uma razão estável, sem texto de produto

#### Scenario: Catálogo público exclui itens não aprovados
- **WHEN** um produto vinculado está `RESTRICTED` ou `INDETERMINATE`
- **THEN** o endpoint de catálogo não o inclui e não envia dados do produto para filtragem pelo Site-Loja

#### Scenario: Validação de sacola com elegibilidade recusada
- **WHEN** um item da sacola referencia vínculo cujo produto está `RESTRICTED` ou `INDETERMINATE`
- **THEN** a resposta inclui `elegibilidadeOnline`, motivo objetivo e divergência `PRODUTO_RESTRITO` ou `ELEGIBILIDADE_INDETERMINADA`

#### Scenario: Compatibilidade de cliente anterior
- **WHEN** cliente anterior recebe um produto aprovado com campos novos
- **THEN** os campos existentes e seu significado permanecem iguais e os campos adicionais não alteram a desserialização

## MODIFIED Requirements

### Requirement: Catálogo e sacola reutilizam uma única elegibilidade
Publicação individual/em lote, consulta administrativa, catálogo e validação da sacola SHALL consultar a mesma decisão central, combinada aos bloqueios operacionais existentes. A elegibilidade online SHALL ser separada da disponibilidade de estoque.

#### Scenario: Mesma decisão em publicação e catálogo
- **WHEN** um produto `INDETERMINATE` é submetido à publicação e depois consultado no catálogo
- **THEN** a publicação é recusada com o motivo da indeterminação e o catálogo não inclui o produto

#### Scenario: Mesma decisão na sacola
- **WHEN** a decisão de um produto muda para `RESTRICTED` ou `INDETERMINATE`
- **THEN** a validação da sacola recusa o item, mesmo se um vínculo publicado antigo existir

#### Scenario: Permissão confirmada
- **WHEN** um usuário confirma um produto indeterminado e ele cumpre os critérios operacionais
- **THEN** a mesma decisão `APPROVED` aparece na consulta administrativa e no catálogo após invalidação do cache

#### Scenario: Isolamento multiempresa
- **WHEN** um usuário tenta consultar, alterar ou publicar produto de outra empresa
- **THEN** a operação não revela nem altera o estado de elegibilidade do produto alheio

#### Scenario: Produto operacionalmente elegível publicado
- **WHEN** um produto atende aos critérios operacionais e tem decisão `APPROVED`, sem NCM bloqueado ou restrição histórica, e é publicado explicitamente
- **THEN** o catálogo o retorna com `elegibilidadeOnline: APPROVED` e a sacola valida preço e disponibilidade vigentes

#### Scenario: Produto restrito por NCM ou histórico
- **WHEN** um produto possui NCM bloqueado ou classificação histórica `RESTRITO`
- **THEN** o catálogo não o expõe e a validação da sacola o recusa com estado `RESTRICTED`
