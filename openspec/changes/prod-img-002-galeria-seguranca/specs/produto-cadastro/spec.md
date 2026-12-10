# Spec Delta

## MODIFIED Requirements

### Requirement: Consulta pública aditiva da galeria
O ERP SHALL expor consulta sob demanda GET /v1/public/lojas/{publicId}/catalogo/produtos/{productRef}/imagens, validando loja ativa, empresa, publicação e elegibilidade vigente antes de fornecer URLs em toda requisição, inclusive em cache hit e resposta 304. A resposta SHALL manter a listagem existente sem complementares, ocultar referências internas e respeitar os controles, cache e expiração aplicáveis à origem da imagem. Respostas HTTP exigem revalidação a cada consulta.

#### Scenario: Consultar galeria elegível
- **WHEN** uma loja ativa consulta um produto publicado e elegível por seu productRef
- **THEN** recebe a principal e as complementares ordenadas, com URLs compatíveis com a origem e sem IDs internos

#### Scenario: Principal legada sem expiração assinada
- **WHEN** o produto elegível usa uma referência legada do storage público
- **THEN** a resposta preserva a URL legada, informa expiresAt nulo quando não houver link assinado e não expõe chave do bucket

#### Scenario: Consultar produto elegível sem imagens
- **WHEN** uma loja consulta produto publicado e elegível sem imagens
- **THEN** recebe HTTP 200, primary null e gallery []

#### Scenario: Consultar produto indisponível
- **WHEN** loja, publicação, empresa ou elegibilidade não autorizam expor o produto
- **THEN** recebe resposta não enumerável sem URL ou referência de imagem, mesmo que exista resposta anterior em cache

#### Scenario: Cache hit e resposta condicional
- **WHEN** uma loja solicita uma galeria em cache ou envia If-None-Match após despublicação, desativação da loja ou inelegibilidade
- **THEN** o ERP revalida o contexto atual antes de devolver conteúdo ou HTTP 304

#### Scenario: Retirada emergencial após resposta armazenada
- **WHEN** uma imagem é retirada emergencialmente e uma consulta usa ETag anterior
- **THEN** o cache HTTP exige revalidação e o ERP não devolve nova URL para a imagem retirada

#### Scenario: Atualização e cache
- **WHEN** a galeria é alterada e uma consulta posterior passa pela expiração ou invalidação
- **THEN** a nova consulta reflete a ordem/URLs atuais em até dois minutos; listagens não passam a buscar complementares

## ADDED Requirements

### Requirement: Validade de URLs assinadas e cache de bytes
O backend SHALL limitar URLs assinadas a 900 segundos e respostas privadas de bytes ao menor valor entre 300 segundos e a validade restante, sem armazenar erros ou URLs expiradas.

#### Scenario: Configuração válida ou inválida
- **WHEN** o backend inicia com TTL positivo de até 900 segundos
- **THEN** assina URLs dentro do TTL configurado

#### Scenario: Configuração insegura
- **WHEN** o backend inicia com TTL zero, negativo ou acima de 900 segundos
- **THEN** a inicialização falha sem emitir URLs

#### Scenario: Assinatura adulterada ou expirada
- **WHEN** uma requisição altera assinatura, caminho, empresa, produto ou expiração, ou apresenta link vencido
- **THEN** o ERP recusa a entrega dos bytes sem consultar o Object Storage

#### Scenario: Cache de bytes perto da expiração
- **WHEN** uma URL válida tem menos de 300 segundos restantes
- **THEN** Cache-Control usa no máximo os segundos inteiros restantes; abaixo de um segundo, a resposta usa no-store

#### Scenario: Cache de erro
- **WHEN** a rota de imagem devolve erro ou a assinatura já venceu
- **THEN** a resposta não é armazenável por cliente ou cache compartilhado

### Requirement: Retirada emergencial de imagem
ADMIN ou GERENTE SHALL poder retirar emergencialmente uma imagem própria, informando motivo; o evento SHALL ser auditável e bloquear novas emissões e futuras entregas do servidor sem excluir o objeto como único bloqueio.

#### Scenario: Retirar imagem da própria empresa
- **WHEN** ADMIN ou GERENTE solicita retirada para imagem pertencente ao produto de sua empresa e informa motivo válido
- **THEN** o ERP registra usuário, produto, imagem, motivo e instante, e não emite novas URLs para a imagem

#### Scenario: URL anterior após retirada
- **WHEN** uma URL assinada emitida antes da retirada é usada novamente no servidor
- **THEN** o ERP recusa a entrega antes de ler o objeto

#### Scenario: Retirada de outra empresa ou por perfil sem autorização
- **WHEN** o produto/imagem pertence a outra empresa ou o perfil não é ADMIN/GERENTE
- **THEN** o ERP não registra retirada nem revela a existência da referência

### Requirement: Escritores concorrentes mantêm invariantes da galeria
Todos os escritores autorizados SHALL serializar alterações por produto e preservar limite de três imagens, ordem contígua, principal única, sincronização com imagem_path, tenant e referências de objetos.

#### Scenario: Duas inclusões concorrentes
- **WHEN** escritores simultâneos tentam ocupar posições restantes, incluindo uma possível quarta imagem
- **THEN** o banco confirma no máximo três imagens com posições contíguas e uma única principal

#### Scenario: Escritor legado altera a principal
- **WHEN** cadastro, edição ou escritor legado modifica imagem_path enquanto a galeria existe
- **THEN** a mesma transação mantém imagem_path e a linha principal sincronizados sem remover complementares

#### Scenario: Limpeza concorrente com referência
- **WHEN** uma limpeza concorre com gravação/referenciamento de um objeto
- **THEN** o objeto referenciado é preservado e permanece reconciliável após falha

### Requirement: Compatibilidade e rollback sobre V86
O rollback SHALL preservar V86, referências e objetos, e a publicação SHALL permanecer bloqueada até qualificação com o artefato exato 0.4.1.

#### Scenario: Artefato exato validado
- **WHEN** o manifesto identifica o artefato 0.4.1 e o ensaio sobre PostgreSQL 17.6/V86 termina sem divergência
- **THEN** o rollback pode receber qualificação técnica, condicionado a escritas e limpeza suspensas e reconciliação de imagem_path

#### Scenario: Artefato exato indisponível ou referência divergente
- **WHEN** o artefato exato não está disponível ou a reconciliação não preserva a galeria
- **THEN** rollback e publicação permanecem NO-GO, sem rebaixar o schema ou excluir objetos
