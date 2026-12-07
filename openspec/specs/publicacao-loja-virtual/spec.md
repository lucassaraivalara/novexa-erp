# publicacao-loja-virtual Specification

## Purpose

Permite publicação explícita por loja de produtos operacionalmente elegíveis, sem revisão baseada em palavras-chave e com bloqueios proporcionais para restrições sanitárias identificáveis pelo NCM existente.

## Requirements

### Requirement: Elegibilidade sem inferência por palavras-chave
O sistema SHALL avaliar os critérios operacionais vigentes e SHALL NOT inferir proibição ou exigir revisão apenas por palavras no nome, descrição, marca ou categoria. A elegibilidade operacional não SHALL ser apresentada como certificação de conformidade legal.

#### Scenario: Produto elegível com termo anteriormente sinalizado
- **WHEN** um produto ativo, simples e com preço positivo possui nome/categoria com termo antes sinalizado, sem NCM coberto e sem restrição histórica
- **THEN** o texto não cria bloqueio, revisão ou confirmação; usuários com permissão normal podem publicar pela ação explícita

#### Scenario: Acessório ou produto de outra classificação fiscal
- **WHEN** o produto tem nome ou categoria que contenha termo ambíguo, mas seu NCM não esteja entre os códigos restritos definidos nesta especificação
- **THEN** o sistema não o bloqueia nem exige revisão com base no texto

#### Scenario: NCM ausente
- **WHEN** o produto não possui NCM cadastrado
- **THEN** o sistema não inventa uma classificação a partir do texto nem conclui que o produto possui certificação legal; aplicam-se os critérios operacionais e a restrição histórica explícita

#### Scenario: Avisos informativos
- **WHEN** um produto operacionalmente elegível possui avisos como ausência de imagem ou categoria
- **THEN** o servidor não exige confirmação adicional

### Requirement: NCM de produtos com oferta online vedada é bloqueado
O sistema SHALL bloquear a publicação, exposição no catálogo e validação da sacola para produto cujo NCM cadastrado corresponda a `2402*`, `2403.1*`, `2404.1*` ou `8543.40.00`. Essa regra usa exclusivamente a classificação estruturada existente e não SHALL generalizar para outros códigos de peças, acessórios ou categorias fiscais.

#### Scenario: Produto fumígeno para fumar
- **WHEN** o NCM começa com `2402` ou `24031`
- **THEN** a publicação e a compra online são bloqueadas com indicação de que a publicação é vedada para o NCM cadastrado

#### Scenario: Produto para inalação sem combustão ou dispositivo DEF
- **WHEN** o NCM começa com `24041` ou é `85434000`
- **THEN** a publicação e a compra online são bloqueadas

#### Scenario: Outros NCMs não são ampliados por aproximação
- **WHEN** o NCM é `24039100`, `24039910`, `24049100`, `24049200` ou pertence a outro capítulo
- **THEN** este bloqueio NCM não é aplicado sem fundamento específico

### Requirement: Restrições operacionais e registros históricos permanecem válidos
O sistema SHALL manter os bloqueios por loja inativa, produto inativo, preço inválido, produto composto e classificação histórica explicitamente `RESTRITO`.

#### Scenario: Falha de critério operacional
- **WHEN** o produto falha em critério operacional vigente
- **THEN** o vínculo não é publicado e a resposta informa o impedimento correspondente

#### Scenario: Restrição histórica explícita
- **WHEN** o produto possui classificação persistida `RESTRITO`
- **THEN** ele permanece bloqueado para publicação, fora do catálogo e inválido para a sacola, mesmo que seu NCM normalmente não seja bloqueado

#### Scenario: Registro histórico preservado
- **WHEN** elegibilidade, catálogo ou sacola são consultados
- **THEN** o sistema não altera, converte ou apaga classificação, justificativa, revisor, data ou auditoria existentes

### Requirement: Publicação continua explícita e sem revisão administrativa redundante
O sistema SHALL permitir que usuários com permissões normais publiquem produto elegível sem endpoint, modal, justificativa ou confirmação administrativa de classificação online.

#### Scenario: Publicar produto individual elegível
- **WHEN** o usuário aciona Publicar para produto elegível
- **THEN** o vínculo da loja selecionada é publicado em uma única ação explícita

#### Scenario: Publicar lote com produtos elegíveis e bloqueados
- **WHEN** o usuário publica lote que contém produtos elegíveis e bloqueados
- **THEN** cada produto mantém resultado individual, elegíveis são publicados e bloqueados permanecem inalterados com seu motivo

#### Scenario: Sem publicação automática
- **WHEN** um bloqueio por palavra-chave é removido
- **THEN** vínculos não publicados continuam inativos até uma ação explícita do lojista

#### Scenario: Rota antiga de revisão
- **WHEN** um cliente chama a rota antiga de revisão de classificação
- **THEN** a requisição não altera nem grava a classificação do produto

### Requirement: Catálogo e sacola reutilizam uma única elegibilidade
Catálogo público, validação da sacola e publicação SHALL reutilizar o mesmo serviço de elegibilidade operacional, NCM restrito e bloqueio histórico, sem condição divergente por nome/categoria.

#### Scenario: Produto operacionalmente elegível publicado
- **WHEN** um produto atende aos critérios operacionais, não tem NCM bloqueado nem restrição histórica e é publicado explicitamente
- **THEN** o catálogo o retorna e a sacola valida preço e disponibilidade vigentes

#### Scenario: Produto restrito por NCM ou histórico
- **WHEN** um produto possui NCM bloqueado ou classificação histórica `RESTRITO`
- **THEN** o catálogo não o expõe e a validação da sacola o recusa
