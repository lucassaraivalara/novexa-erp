# Spec Delta

## MODIFIED Requirements

### Requirement: Elegibilidade sem inferência por palavras-chave

O ERP SHALL decidir elegibilidade com o contrato `RESTRICTED`, `APPROVED` ou `INDETERMINATE`, usando as restrições específicas estruturadas já suportadas, sem depender da publicação ou de aprovação cadastral generalizada. Nome, descrição, marca e categoria SHALL NOT provar permissão ou proibição. NCM ou CEST ausentes SHALL NOT, isoladamente, classificar o produto como restrito.

#### Scenario: Restrição estruturada prevalece
- **WHEN** o produto possui classificação histórica `RESTRITO` ou NCM coberto pelas restrições existentes
- **THEN** o ERP retorna `RESTRICTED`, mesmo que exista vínculo publicado, e não expõe o produto

#### Scenario: Termos ambíguos não alteram a decisão
- **WHEN** o nome, descrição, marca ou categoria contém termos anteriormente sinalizados, sem restrição estruturada aplicável
- **THEN** esses textos não criam bloqueio nem aprovação

#### Scenario: Automático sem decisão e sem publicação ativa
- **WHEN** o produto está `AUTOMATICA`, não tem restrição conhecida e não possui vínculo ativo
- **THEN** a consulta informa `APPROVED` com razão `SEM_RESTRICAO_ESPECIFICA`, sem aprovação manual ou NCM obrigatório; Publicar permanece sujeito aos bloqueios operacionais existentes

#### Scenario: Publicação explícita de produto automático
- **WHEN** um usuário autorizado solicita publicar produto `AUTOMATICA`, sem restrição estruturada e com requisitos operacionais atendidos
- **THEN** o ERP ativa e audita o vínculo produto-loja sem alterar `classificacaoOnline` ou a decisão sobre restrições específicas, que independe do vínculo

#### Scenario: Vínculo legado ativo
- **WHEN** um vínculo de publicação legado está ativo para produto `AUTOMATICA` sem restrição estruturada
- **THEN** o ERP preserva o vínculo, sem backfill ou escrita no produto; a decisão sobre restrições específicas é independente dessa publicação

#### Scenario: Classificação explicitamente permitida
- **WHEN** o produto tem `PERMITIDO` e não possui restrição estruturada
- **THEN** a decisão é `APPROVED` mesmo sem NCM e independentemente de vínculo ativo

#### Scenario: Produto elegível com termo anteriormente sinalizado
- **WHEN** produto ativo, simples, com preço positivo e sem restrição estruturada contém termo antes sinalizado
- **THEN** o texto não cria bloqueio e a publicação normal explícita é suficiente, sem revisão adicional

#### Scenario: Acessório ou produto de outra classificação fiscal
- **WHEN** nome/categoria contém termo ambíguo e o NCM não está coberto
- **THEN** o texto não decide elegibilidade; sem restrição específica registrada o estado é `APPROVED` mesmo sem vínculo ativo e o lojista pode usar diretamente Publicar

#### Scenario: Ausência de NCM
- **WHEN** o produto não tem NCM cadastrado
- **THEN** isso não o torna `RESTRICTED` nem exige classificação separada; sem restrição específica registrada retorna `APPROVED` inclusive em `AUTOMATICA`, sem depender do vínculo

#### Scenario: NCM ausente
- **WHEN** o produto não possui NCM cadastrado
- **THEN** a ausência não prova permissão ou proibição; a ação normal de publicação segue disponível se as regras estruturadas existentes não identificarem restrição

#### Scenario: Avisos informativos
- **WHEN** um produto sem restrição estruturada tem aviso de imagem, categoria ou saldo
- **THEN** os avisos não exigem confirmação adicional e não substituem os bloqueios operacionais efetivos

#### Scenario: Sem classificação em massa
- **WHEN** uma empresa tem vários produtos `AUTOMATICA`
- **THEN** nenhuma consulta, publicação de outro produto ou atualização implícita converte seus registros em `PERMITIDO` ou publica vínculos

### Requirement: Publicação continua explícita e sem revisão administrativa redundante

O sistema SHALL permitir que usuários com a permissão normal publiquem diretamente produtos sem restrição conhecida e com condições operacionais atendidas. A ação normal de publicar é a autorização explícita de exposição; não haverá etapa independente de confirmação ou classificação. Restrições estruturadas e bloqueios operacionais efetivos continuam prevalecendo.

#### Scenario: Publicação individual sem etapa redundante
- **WHEN** um usuário autorizado clica Publicar para produto `AUTOMATICA` não restrito e operacionalmente válido
- **THEN** o ERP ativa o vínculo numa única ação auditada e não exige modal, justificativa ou ADMIN

#### Scenario: Publicação em lote mista
- **WHEN** o usuário publica lote com itens sem restrição, itens com bloqueio conhecido e itens inativos/sem preço válido
- **THEN** cada item tem resultado individual; apenas os que passam pelas regras centralizadas e operacionais são publicados

#### Scenario: Despublicação de qualquer estado
- **WHEN** o usuário solicita despublicar um vínculo
- **THEN** o ERP permite a retirada mesmo que a elegibilidade esteja indeterminada ou restrita e invalida o catálogo após commit

#### Scenario: Republicação
- **WHEN** um produto automático antes despublicado não possui restrição e o usuário solicita republicar
- **THEN** o ERP realiza uma nova ação explícita e ativa o vínculo

#### Scenario: Restrição não é sobreposta pela ação
- **WHEN** um produto tem NCM coberto ou histórico `RESTRITO`
- **THEN** publicação individual e em lote recusam o item sem alterar sua classificação ou o vínculo ativo

#### Scenario: Publicar produto individual elegível
- **WHEN** o usuário autorizado aciona Publicar para produto operacionalmente válido sem restrição conhecida
- **THEN** o vínculo fica ativo em uma ação explícita, inclusive para `AUTOMATICA`, sem confirmação separada

#### Scenario: Publicar lote com produtos elegíveis e bloqueados
- **WHEN** o usuário publica lote com produtos sem restrição e produtos com impedimentos estruturados ou operacionais
- **THEN** o ERP publica individualmente os itens elegíveis e retorna o motivo dos bloqueados, sem conversão em massa da classificação

#### Scenario: Sem publicação automática
- **WHEN** produto ainda não publicado é consultado ou outro produto é publicado
- **THEN** nenhum vínculo é criado automaticamente; somente a ação explícita do próprio produto publica esse vínculo

#### Scenario: Rota antiga de revisão
- **WHEN** cliente chama uma rota de confirmação de elegibilidade separada da publicação
- **THEN** a rota não altera classificação; a única decisão de publicação permanece na ação normal existente

### Requirement: Catálogo e sacola reutilizam uma única elegibilidade

O mesmo serviço SHALL avaliar restrições específicas independentemente de publicação ativa ou solicitada nos pontos administrativos, publicação, catálogo e sacola. Sem restrição específica registrada o estado é `APPROVED`, inclusive em `AUTOMATICA` sem NCM. O vínculo controla a exposição, sem comprovar conformidade. A disponibilidade de estoque continua independente.

#### Scenario: Catálogo inclui item publicado automaticamente
- **WHEN** o vínculo está ativo e o produto `AUTOMATICA` não tem restrição estruturada nem bloqueio operacional
- **THEN** o catálogo retorna o item com `elegibilidadeOnline: "APPROVED"` e razão `SEM_RESTRICAO_ESPECIFICA`

#### Scenario: Catálogo exclui item não aprovado ou bloqueado
- **WHEN** um produto não está publicado ou a decisão compartilhada resulta `RESTRICTED`/`INDETERMINATE`
- **THEN** o catálogo não envia o item

#### Scenario: Sacola de publicação ativa
- **WHEN** a sacola valida referência de vínculo ativo sem restrição
- **THEN** a elegibilidade é `APPROVED` e preço, publicação e disponibilidade continuam sendo validados

#### Scenario: Sacola de vínculo despublicado
- **WHEN** uma referência resolve para vínculo inativo
- **THEN** a validação recusa com `PRODUTO_NAO_PUBLICADO`; a elegibilidade base permanece coerente com a classificação do produto

#### Scenario: Restrição posterior
- **WHEN** NCM passa a cobrir uma restrição ou a classificação histórica permanece `RESTRITO` após publicação
- **THEN** o catálogo omite o item, a sacola o recusa e a invalidação/cache respeita o fluxo transacional existente

#### Scenario: Produto operacionalmente elegível publicado
- **WHEN** produto ativo, simples, com preço válido e vínculo ativo não tem restrição estruturada
- **THEN** catálogo e sacola usam a mesma avaliação centralizada `APPROVED`, independentemente de imagem, vínculo como prova ou classificação automática

#### Scenario: Produto restrito por NCM ou histórico
- **WHEN** NCM coberto ou estado histórico `RESTRITO` está presente
- **THEN** catálogo omite o produto e validação da sacola retorna `PRODUTO_RESTRITO`, mesmo se o vínculo estava ativo

#### Scenario: Isolamento multiempresa
- **WHEN** usuário tenta consultar, publicar ou alterar produto de outra empresa
- **THEN** a operação não revela nem altera publicação, decisão ou dados do produto alheio

## ADDED Requirements

### Requirement: Contrato explícito e compatível de elegibilidade

O ERP SHALL preservar `elegibilidadeOnline` como string enum autoritativo `APPROVED`, `RESTRICTED` ou `INDETERMINATE`, acompanhado por `motivoElegibilidade`. `APPROVED` representa ausência de restrição específica registrada nos controles existentes, sem depender do consentimento de publicação e sem certificar conformidade jurídica. `INDETERMINATE` permanece compatível com consumidores, sem ser imposto universalmente a produtos comuns sem NCM.

#### Scenario: Produto autorizado no catálogo
- **WHEN** produto elegível e com vínculo ativo é retornado
- **THEN** contém `elegibilidadeOnline: "APPROVED"` e `motivoElegibilidade: "SEM_RESTRICAO_ESPECIFICA"`, inclusive para produto `AUTOMATICA`

#### Scenario: Produto histórico restrito
- **WHEN** produto resolvido na validação tem NCM bloqueado ou `RESTRITO` histórico
- **THEN** retorna `RESTRICTED`, razão objetiva e divergência `PRODUTO_RESTRITO`

#### Scenario: Indeterminado resolvido na sacola
- **WHEN** a referência resolve para produto sem vínculo ativo e sem restrição
- **THEN** a solicitação é recusada como `PRODUTO_NAO_PUBLICADO`, independentemente da decisão sobre restrições específicas

#### Scenario: Caso concreto sem informação confiável
- **WHEN** existe evidência externa concreta de restrição que ainda não está representada nos controles cadastrais
- **THEN** a simplificação não certifica esse item; a disponibilização depende de tratamento pontual pelo responsável usando NCM real, restrição existente ou retirada operacional temporária, sem heurística por texto, IDs fixos ou revisão generalizada

#### Scenario: Compatibilidade de clientes
- **WHEN** cliente antigo recebe os novos campos aditivos ou ERP anterior omite o campo
- **THEN** campos existentes permanecem e Site-Loja usa `ERP_AUTHORITATIVE` apenas quando o contrato explícito está presente; para ERP 0.3.2 mantém o fallback defensivo existente
