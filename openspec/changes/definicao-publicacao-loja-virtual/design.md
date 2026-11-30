# Design

## Context

Consulte [proposal.md](./proposal.md) para motivação e [spec.md](./specs/publicacao-loja-virtual/spec.md) para os requisitos RN01–RN25.

O backend do Novexa fica em `backend/novexa-api` e usa Spring Boot, PostgreSQL e Flyway; o frontend administrativo fica em `frontend`. O cadastro mestre de produtos continua no ERP. `ProdutoEntity` já fornece preço, imagem, situação, controle individual de estoque e `saldoDisponivel`; `EmpresaEntity` possui o controle de estoque da empresa. Para produtos compostos, `saldoDisponivel` é calculado a partir da composição e não deve ser substituído por leitura direta de `estoqueAtual`. O DTO administrativo de produto inclui campos como custo e fornecedor e não é apropriado para exposição pública.

As operações atuais de produto recebem `UsuarioAutenticado` e derivam `empresaId` do JWT. A segurança exige autenticação por padrão; rotas públicas precisam ser permitidas explicitamente. A elegibilidade da Loja Virtual depende de produto ativo, preço positivo e produto simples. A unidade comercial é informada no catálogo e determina a política de quantidade no PDV. O Strapi permanece responsável pelo conteúdo editorial, não pelo cadastro comercial do ERP.

Referências de domínio: [SYSTEM_CONTEXT.md](../../../docs/architecture/SYSTEM_CONTEXT.md), [produtos.md](../../../docs/architecture/produtos.md) e [estoque.md](../../../docs/architecture/estoque.md).

## Goals / Non-Goals

**Goals:**
- Manter um cadastro mestre de produtos no ERP e um vínculo mínimo entre loja conectada e produto publicado.
- Entregar gestão autenticada e um catálogo público limitado à loja, reutilizando as regras atuais de produto e estoque.
- Integrar inicialmente somente o Site-Loja Mustache por consulta à API, sem replicar regras comerciais no frontend.
- Exigir validação atual da sacola antes do encaminhamento ao WhatsApp.
- Preservar Strapi para conteúdo editorial e preservar saldos e histórico de estoque.

**Non-Goals:**
- Criar cópias de produtos, preço por loja, pedidos, pagamentos, reserva ou baixa de estoque pela sacola.
- Criar filas, sincronização bidirecional, webhooks ou infraestrutura de integração distribuída.
- Implementar conectores além do Site-Loja no MVP.
- Adicionar configuração individual de quantidade ao cadastro de Produto sem aprovação ou decidir o conjunto de produtos liberados.

## Decisions

### Módulo de publicação sem motor de sincronização

O backend mantém um módulo de publicação que consulta o cadastro mestre e fornece operações administrativas e de leitura pública. A integração inicial do Site-Loja consulta esse serviço; não haverá cópia local de dados comerciais nem fila de sincronização. O domínio usa o identificador genérico `SITE_LOJA`; a integração inicial permanece o Site-Loja Mustache. Novos tipos poderão ser acrescentados depois como trabalho próprio, sem criar agora um framework de plugins ou conectores.

O Site-Loja continua responsável por apresentação, navegação e sacola. O Strapi continua fornecendo conteúdo editorial. Nenhum deles passa a ser fonte de preço ou estoque do produto conectado ao ERP.

### Modelo relacional mínimo

- **Loja virtual:** identificador interno, empresa proprietária, UUID v4 público único e imutável, tipo de integração `SITE_LOJA`, nome operacional e situação ativa. O identificador público é gerado pelo backend e funciona como localizador, não como credencial. Não guardar credenciais administrativas que precisem ser entregues ao navegador; campos específicos do conector só entram se forem necessários e aprovados.
- **Publicação de produto:** relação entre loja e produto existente, com `productRef` persistido, estado publicado/não publicado e timestamps conforme o padrão de auditoria do backend. `productRef` é único por loja; novos vínculos recebem UUID v4 e a referência não pode mudar depois de exposta publicamente. A relação produto/loja também permanece única. Despublicar mantém a relação para preservar estado e histórico, sem excluir o produto.
- **Isolamento:** validar no serviço, na mesma transação, que a loja e o produto pertencem à empresa do usuário. Consultas administrativas sempre filtram pela empresa autenticada. Índices e chaves estrangeiras devem seguir os padrões atuais do Novexa.

Preço, imagem, situação e disponibilidade são lidos do produto e do estoque existentes, não copiados para a relação.

### Decisão 0.1 aprovada — identidade de publicação

Cada vínculo produto × loja persiste uma referência pública opaca `productRef`, única dentro da loja. Novos vínculos geram UUID v4 no backend. Depois de exposta, a referência é imutável; qualquer correção de correspondência exige fluxo controlado, sem reutilizar a referência para outro produto.

Na reconciliação do Site-Loja, preservar o `Product.id` existente como identificador legado sob mapeamento revisado e rastreável. Não renumerar produtos nem associar por nome; divergências, duplicados ou correspondências incertas ficam retidos para resolução explícita. A referência ERP (`produtoId`) continua interna: a API pública atual retorna `productRef` e não expõe `produtoId`.

A resolução de uma referência pública deve primeiro escopar a loja pelo UUID público e sua empresa, e só então localizar o vínculo por `(loja, empresa, productRef)`. Nunca resolver `productRef` globalmente nem confiar em um `produtoId` fornecido pelo cliente público.

A migration V70 adiciona `product_ref` e `product_ref_exposto_em` ao vínculo produto × loja. Vínculos preexistentes recebem UUID v4 sem alteração do relacionamento ou estado. `product_ref` tem unicidade por loja e geração automática também na persistência JPA. A marca de exposição permite atribuição controlada de identificador legado somente antes da primeira resposta pública; trigger PostgreSQL impede mudança depois da exposição. Nenhum mapeamento Mustache foi executado nesta tarefa.

### Publicação e elegibilidade

Uma única política de elegibilidade é reutilizada por publicação individual, publicação em lote, catálogo e validação da sacola. Publicação em lote processa itens independentemente e retorna, por produto, sucesso ou recusa com motivo; uma recusa não cancela os demais.

Produtos inativos ou com preço inválido deixam de ser publicados em todas as lojas e exigem publicação explícita após a correção. A atualização do produto e a invalidação dos vínculos publicados devem ocorrer de forma síncrona na mesma transação; isso evita uma fila e impede que a reativação ou correção de preço publique o item automaticamente.

Decisao vigente: somente produtos simples, ativos e com preco positivo sao elegiveis; a elegibilidade independe da unidade comercial. A unidade comercial orienta quantidades no PDV. A sacola permanece em quantidade inteira.

A elegibilidade de publicação aplica produto ativo, preço positivo e produto simples; política de quantidade por unidade é responsabilidade do PDV.

### Confirmação de avisos e revisão de classificação

Elegibilidade distingue bloqueios impeditivos de avisos confirmáveis. Atividade, preço positivo, suporte da sacola para composição, situação da loja e classificação revisada restrita permanecem bloqueios. Ausência de imagem, descrição ou categoria e estoque efetivo esgotado são avisos; o servidor exige `confirmarAvisos=true`, reavalia as regras e registra usuário, loja e códigos no `produto_auditoria` antes de publicar. A mesma regra é usada em operações individuais e em lote, catálogo e sacola.

Os sinais automáticos de nome/categoria levam a `CLASSIFICACAO_PENDENTE`; não afirmam proibição legal. Somente ADMIN autenticado da mesma empresa pode gravar `PERMITIDO` ou `RESTRITO`, com justificativa, revisor e data. V81 adiciona esses campos de revisão. `RESTRITO` continua bloqueando catálogo e sacola; revisão `PERMITIDO` não ignora atividade, preço ou integridade do checkout.

A interface recebe pendências estruturadas do backend. Os indicadores vêm de um resumo global por loja; a edição passa o ID do produto pela navegação, e o estado de retorno reabre a mesma loja após salvar ou cancelar. A interface não duplica critérios de elegibilidade.

### APIs administrativas

As operações administrativas seguem o padrão autenticado de Produtos, sem aceitar `empresaId` do cliente:

- listar lojas da empresa, cadastrar uma loja `SITE_LOJA`, consultar e atualizar seu nome;
- ativar/desativar uma loja sem excluir suas publicações;
- listar produtos com estado de publicação e motivo de inelegibilidade;
- publicar ou despublicar um produto em uma loja;
- executar publicação em lote e retornar resultado por produto.

Os contratos devem usar DTOs próprios do módulo e paginação existente para listagens. As mutações verificam empresa da loja, empresa do produto e elegibilidade antes de persistir. Aplicam-se os mesmos perfis que já podem administrar Produtos; não se cria um papel de acesso novo nesta mudança.

#### Publicação administrativa — tarefa 1.5

Implementada por `PublicacaoProdutoLojaService` e `PublicacaoProdutoLojaController`, sob autenticação vigente e tenant do JWT:

- `GET /lojas-virtuais/{lojaId}/produtos`: página de produtos da empresa com publicação, elegibilidade/disponibilidade e `exposicaoPermitida`; parâmetros `busca`, `page`, `size` (1–100), `sort` (`id` ou `nome`). Não cria vínculos nem retorna custo, fornecedor ou entidades.
- `GET /lojas-virtuais/{lojaId}/produtos/{produtoId}`: estado administrativo do produto naquela loja.
- `PUT /lojas-virtuais/{lojaId}/produtos/{produtoId}/publicacao`: corpo `{publicado: boolean}`.
- `PUT /lojas-virtuais/{lojaId}/produtos/publicacoes`: corpo `{produtoIds: [ids], publicado: boolean}`, de 1 a 100 IDs positivos distintos.

As mutações retornam `produtoId`, `sucesso`, `publicado`, `alterado`, `motivo`; a individual retorna um objeto e o lote uma lista na ordem enviada. Recusas de negócio retornam HTTP 200 com sucesso false e motivo conhecido; recurso individual ausente/alheio retorna 404, sessão ausente 401 e payload inválido 400. No lote, produto ausente ou de outra empresa retorna somente `PRODUTO_NAO_ENCONTRADO`, sem revelar dados. Os demais motivos são os da elegibilidade e `LOJA_INATIVA`. Despublicar é permitido para loja/produto inativo; publicar exige loja ativa e elegibilidade, mas não saldo positivo.

O lote usa uma transação: recusas de negócio não cancelam os itens válidos; falha técnica inesperada reverte o conjunto. Loja é bloqueada por tenant e produtos são bloqueados por ID crescente, com refresh após lock. O índice único da V68 permanece como proteção final do par. Novo vínculo é inserido false antes da ação explícita; repetição com o mesmo estado não duplica vínculo, auditoria ou atualização fictícia. Despublicação mantém o registro e suas datas.

Cada mudança efetiva reutiliza `produto_auditoria`: campo `publicacao_loja_{id}`, valor anterior/novo, empresa, produto, usuário autenticado e horário. O usuário é carregado pelo contexto de persistência e conferido contra a empresa, evitando consultas repetidas por item. Gancho pontual em `ProdutoService` invalida vínculos na mesma transação ao editar/inativar produto inelegível. Verificação antes e depois da edição impede republicação automática ao corrigir preço ou reativar cadastro; preço válido alterado para outro válido preserva vínculos. Não modifica regras, preços ou estoque do mestre. Mudanças diretas em SQL fora dos serviços não são interceptadas; os futuros consumidores públicos devem sempre revalidar elegibilidade.

`exposicaoPermitida` combina vínculo publicado, loja ativa e elegibilidade atual; não depende do saldo, preservando esgotados. Este campo prepara a integração, sem criar catálogo público. Testes direcionados cobrem lotes parciais, isolamento, auditoria, concorrência do mesmo par em H2 e os ciclos de inativação/preço inválido. Locks e cadeia Flyway ainda precisam de homologação PostgreSQL antes do release.

### Gestão de publicação no frontend — tarefa 2.3

A ação **Gerenciar produtos** na página Minha Loja Virtual abre `ProdutosLojaVirtual` para a loja selecionada. Voltar preserva a página da lista de lojas; trocar de loja inicia um contexto independente. O cadastro e o UUID somente leitura existentes não são alterados.

`lojaVirtualService.ts` consome GET paginado `/lojas-virtuais/{lojaId}/produtos`, PUT individual `/{produtoId}/publicacao` e PUT em lote `/publicacoes`, usando autenticação existente. Corpos contêm somente `publicado` e, no lote, `produtoIds`; não há alterações cadastrais ou inferência de elegibilidade. Não foi necessário consumir o GET individual: a página já retorna o estado necessário para cada ação.

Pesquisa por nome possui debounce de 300 ms e cancela consultas obsoletas. Paginação usa o servidor com tamanhos 10/25/50. Seleção é explícita e limitada à página atual, limpa ao pesquisar/paginar/trocar loja; após reconsulta, mantém somente IDs ainda presentes na página. Após operação, mantém loja, busca, página e tamanho, atualizando o estado pelo backend. Envios em andamento bloqueiam ações concorrentes e retorno à lista de lojas; não há polling ou retries automáticos de escrita.

Operações individuais e em lote mostram resultados do servidor, incluindo sucessos sem alteração e motivos de rejeição traduzidos em orientações. Lote parcial distingue aprovados e rejeitados e mantém selecionados apenas os rejeitados ainda presentes. Falha HTTP não indica sucesso e preserva a seleção para nova tentativa. Todos os produtos retornados podem ser selecionados; regras de kits, atividade e preço não são reproduzidas no cliente. Saldo esgotado não impede o botão de publicação.

Desktop reutiliza AppTable, PageFilters e os componentes MUI/Novexa. Mobile apresenta os mesmos produtos e ações em linhas empilhadas, com checkboxes acessíveis por teclado e sem rolagem horizontal global. O resultado do lote tem resumo e lista por produto; não há edição de Produto, catálogo público, sincronização ou integração Site-Loja nesta tarefa.

Verificação direcionada: testes de navegador da página com HTTP simulado cobrem contratos/payloads, independência por loja, publicação/despublicação individual e lote parcial, motivos, paginação/pesquisa, falhas recuperáveis, envio duplicado, teclado e viewport mobile. Build/TypeScript, lint do escopo e revisão visual desktop/mobile complementam os testes. Isto não equivale à homologação integrada com backend real; estados consolidados da 2.5 e os avisos específicos da 2.4 continuam tarefas próprias.

### Imagens e avisos da gestão de produtos, tarefa 2.4

O DTO administrativo `PublicacaoProdutoLojaResponseDTO` inclui `imagemUrl`, obtida de `Produto.imagemPath` por `ArquivoStorageService.obterUrlPublica`. Caminho ausente resulta em null, omitido pelo Jackson; URL configurada permanece string. A listagem usa miniatura MUI no desktop e mobile, com ícone neutro quando não há imagem ou quando a imagem não carrega. A imagem é apenas informativa e não participa da elegibilidade/publicação. Os avisos de inatividade, preço, esgotamento e estoque baixo seguem a resposta administrativa existente, sem inferência na interface.

Validação direcionada: 10 testes `PublicacaoProdutoLojaHttpTest`, 18 testes de UI e build/TypeScript aprovados. Sem persistência nova ou migration.

### Estados recuperáveis da gestão, tarefa 2.5

Cadastro e alteração de situação usam trava imediata de envio além do estado visual de espera. O formulário preserva os valores após falha e permite nova tentativa explícita; durante a escrita informa a operação em andamento e bloqueia fechamento/ações concorrentes. Publicação preserva seleção e motivos individuais. Se a escrita for confirmada e a consulta seguinte falhar, o resultado permanece visível e a mensagem orienta repetir somente a leitura. Sucesso de cadastro também permanece identificado quando a atualização da lista falha. Não há retry automático de escrita.

Validação local: 18 cenários de navegador com API simulada, build/TypeScript e lint direcionado aprovados. A homologação com backend real permanece na tarefa 4.3. A tarefa 1.9 foi concluída posteriormente com V70; a reconciliação Mustache continua na homologação.

### Catálogo e validação públicos

O limite público tem duas operações conceituais: leitura do catálogo de uma loja e validação de uma sacola. O catálogo é filtrado pela publicação e elegibilidade daquela loja e retorna somente identificador comercial aprovado, nome, categoria/marca quando disponíveis, preço vigente, URL pública de imagem opcional e estado de disponibilidade. Não reutilizar `ProdutoResponseDTO`, não expor custo, fornecedor, tenant, caminhos privados ou configuração do conector.

A validação recebe linhas com `productRef`, quantidade inteira positiva e o preço do snapshot de catálogo somente para comparação. O preço enviado não é usado como preço de venda: o serviço sempre lê e retorna o preço atual do ERP. Divergência de preço bloqueia a sacola até o cliente rever o valor e validar novamente. Para cada item, a resposta informa `valido`, preço atual quando publicável, estado de disponibilidade, máximo quando houver controle efetivo e divergências. `podeProsseguir` só é true quando todos os itens foram validados sem divergências. Referência ausente ou de outra loja recebe o mesmo motivo, sem revelar sua existência fora do escopo. A requisição aceita de 1 a 100 itens sem `productRef` repetido. A validação não reserva nem movimenta estoque.

A decisão 0.4 aprova o UUID v4 público, estável e não secreto da loja, o catálogo versionado por leitura `GET` e uma projeção allowlist de dados comerciais autorizados. As rotas públicas exatas de catálogo e validação recebem permissão explícita na `SecurityConfig`; todas as operações de gestão continuam autenticadas. Segredos administrativos nunca podem ser enviados ao bundle React.

### Decisão de cache de exibição — 0.5

Decisão aprovada pelo Product Owner: snapshot do catálogo carregado sob demanda, com TTL inicial de 60 segundos, sem sincronização periódica. Cada instância mantém até 256 snapshots em memória por UUID público; entradas vencidas são removidas no acesso seguinte. O `ETag` é um SHA-256 dos bytes JSON exatos da projeção. Com `If-None-Match` correspondente, a API responde `304 Not Modified` sem corpo; em cache hit, a validação do ETag não consulta novamente o banco. `Cache-Control` é `public, max-age=60, must-revalidate`.

Ao vencer o TTL, a primeira consulta carrega novamente a loja e seus vínculos publicados, recalcula elegibilidade/disponibilidade com os serviços compartilhados e produz novo JSON/ETag. Mudanças representadas no catálogo são refletidas nessa renovação; portanto, preço, publicação, ativação, imagem e disponibilidade podem levar até 60 segundos para aparecer, além de eventual cache downstream igualmente limitado pelo max-age. Não há invalidação ativa entre instâncias nem worker; falhas não confirmam dados atuais. A validação da sacola consulta novamente a loja e os vínculos no repositório, sem reutilizar snapshot ou ETag.

O contrato implementado é `GET /v1/public/lojas/{publicId}/catalogo`, com corpo `{ "produtos": [...] }`. Cada produto retorna `productRef`, `nome`, `categoria` e `marca` quando disponíveis, `preco`, `imagemUrl` pública quando disponível, `disponibilidade`, `quantidadeMaxima` e `estoqueBaixo` quando aplicáveis; nunca `produtoId`. Campos nulos são omitidos. Não são enviados tenant, custo, margem, fornecedor, dados fiscais, códigos mestre nem configuração da integração. Apenas produtos com vínculo publicado, loja ativa e elegibilidade atual são retornados; disponibilidade não filtra itens esgotados. O vínculo marca como exposta cada referência efetivamente incluída na resposta.

A API de catálogo e `POST /v1/public/lojas/{publicId}/validacao-sacola` usam a referência do vínculo da loja. O endpoint resolve a loja ativa pelo UUID público, então consulta os vínculos em lote por empresa, loja e conjunto de `productRef`; não aceita `produtoId`, rejeita campos desconhecidos e não diferencia referência inexistente de referência pertencente a outra loja. A resposta não contém IDs internos.

O request é `{ "itens": [{ "productRef": "...", "quantidade": 2, "precoCatalogo": 10.00 }] }`. `precoCatalogo` é obrigatório para detectar alteração desde o snapshot; serve apenas para comparação. Quantidades devem ser inteiras positivas, refs não podem repetir e a lista fica limitada a 100 itens. O response contém `podeProsseguir` e resultados por item com `productRef`, quantidade solicitada, preço atual do ERP, flag de alteração, disponibilidade, máximo e estoque baixo quando aplicáveis, validade e lista de divergências. Preço alterado ou qualquer bloqueio deixa `podeProsseguir=false`.

### Estoque e disponibilidade

O controle efetivo permanece `Empresa.controlaEstoque && Produto.controlaEstoque`, usando os campos e a semântica atuais. Quando não houver controle efetivo, a resposta omite saldo e alertas de estoque, não impõe limite de quantidade e a interface informa que a disponibilidade física precisa de confirmação comercial.

Com controle efetivo, o produto publicado continua visível quando esgotado, mas não pode ser adicionado à sacola. Como a sacola atual aceita somente quantidades inteiras, a quantidade máxima é o maior inteiro que não exceda o saldo utilizável; zero unidades inteiras vendáveis implica esgotamento. O indicador de estoque baixo usa de uma a três unidades inteiras vendáveis, sem alterar conversões do estoque. Leituras não escrevem saldo, custo ou movimentos.

Implementação local da tarefa 1.4: `DisponibilidadeLojaVirtualService.avaliar(ProdutoEntity)` reutiliza `ElegibilidadePublicacaoService` e `ProdutoEntity.getSaldoDisponivel()`, sem reposicionar ou recalcular saldo físico. Deriva o controle da empresa do próprio produto, usando `Boolean.TRUE.equals` para ambos os controles. O resultado separa `elegibilidade` de `disponibilidade` e não contém produto/empresa ou entidades para serialização. Para inelegíveis, preserva o motivo compartilhado e não informa disponibilidade, máximo ou alerta. Para elegíveis:

- `UNCONTROLLED`: `quantidadeMaxima` e `estoqueBaixo` são null e omitidos na serialização; não consulta o saldo.
- `SOLD_OUT`: quantidade inteira vendável zero, inclusive saldo positivo abaixo de 1; máximo 0 e estoque baixo false. O produto continua elegível, preservando sua visibilidade quando publicado.
- `AVAILABLE`: pelo menos uma unidade inteira vendável; máximo `floor(max(saldoDisponivel, 0))` em BigDecimal sem perda de precisão, sem modificar saldo.
- `estoqueBaixo`: true com quantidade inteira vendável de 1 a 3, inclusive saldo 2,500 (máximo 2). Não usa estoque mínimo do ERP como novo limite do canal. Ajuste aprovado na tarefa 1.5 substitui o critério anterior baseado somente em saldos inteiros.

O serviço é uma leitura pura do produto fornecido; os consumidores carregam produtos atuais no escopo da loja/empresa, preservam esgotados no catálogo e respeitam `quantidadeMaxima` ao validar quantidades positivas inteiras. A tarefa 1.7 implementa a validação pública sem cache ou escrita em estoque.

### Integração e atualização

O `ErpCatalogProvider` do Site-Loja adapta a projeção pública ao modelo de catálogo existente; componentes de apresentação não acessam DTOs administrativos. Produtos sem foto usam o placeholder neutro reutilizável do Site-Loja. Strapi continua servindo conteúdo editorial.

A API é a única sincronização necessária para o MVP. O cache de exibição tem TTL de 60 segundos, conforme decisão 0.5; qualquer valor em cache é apenas informativo e não confirma disponibilidade. A validação anterior ao WhatsApp consulta o ERP sem reutilizar cache de catálogo.

### Ativação e reversão

As futuras migrations serão aditivas, sem alterar migrations aplicadas, registros de produto ou saldos. Nenhum produto é publicado automaticamente ao cadastrar uma loja. Antes de liberar publicação real, reconciliar o catálogo Mustache por identificador aprovado e manter produtos sem correspondência ou com elegibilidade incerta fora da loja. Homologar em ambiente não produtivo; a ativação da origem ERP deve ser controlada por configuração, permitindo retorno à origem estática sem excluir vínculos nem alterar estoque. Esta seção descreve o caminho futuro e não autoriza execução ou deploy.

## Risks / Trade-offs

- **Vazamento entre empresas** → Derivar o tenant somente do JWT, validar loja e produto no serviço e cobrir consultas/mutações com testes de isolamento.
- **DTO administrativo expõe dados internos** → Criar projeção pública allowlist e testar a ausência de custos, fornecedores, tenant e configuração.
- **Preço ou publicação muda durante a navegação** → Revalidar cada linha no backend imediatamente antes do WhatsApp e bloquear falhas.
- **Inativação ou preço inválido volta a publicar automaticamente** → Despublicar os vínculos afetados na mesma transação; reativação/correção exige ação explícita.
- **Unidades ou cadastros legados** ? publicar se cumprirem as regras comerciais vigentes; preservar valores historicos sem saneamento retroativo.
- **Cache pode mostrar disponibilidade antiga por até 60 segundos** → Não usá-lo para autorizar a sacola; ela será revalidada diretamente no ERP, sem cache.
- **Reconciliação incorreta expõe produto indevido** → Não usar correspondência apenas por nome; manter sem correspondência segura fora da publicação.
- **Falha na API interrompe o checkout** → Exibir erro recuperável e não encaminhar uma sacola não validada como confirmada.

## Migration Plan

Reserva V70, registrada em 2026-11-13 para `productRef` nesta change e no worktree principal `main`, foi consumida pela migration aditiva `V70__product_ref_publicacao_loja.sql`. A migration preserva vínculos, estados, catálogo mestre, preços e saldos, e não altera V64–V69.

1. V64–V69 permaneceram inalteradas.
2. V70 foi aplicada e validada em clones PostgreSQL descartáveis sobre a cadeia V64–V69, incluindo vínculo publicado preexistente, unicidade e proteção de referência exposta. Flyway validou 71 migrations e Hibernate `ddl-auto=validate` foi aprovado.
3. O catálogo público retorna `productRef`; DTOs administrativos mantêm `produtoId`.
4. A reconciliação real Mustache e a ativação do catálogo ERP continuam dependentes de revisão e homologação próprias.

### Segurança dos endpoints públicos, tarefa 1.8

Entre as rotas da Loja Virtual, somente `GET /v1/public/lojas/{publicId}/catalogo` e `POST /v1/public/lojas/{publicId}/validacao-sacola` têm `permitAll`; os demais caminhos continuam sob autenticação. Gestão de lojas e publicações deriva a empresa do JWT. A validação é consulta atual, com `Cache-Control: no-store`; recebe no máximo 100 itens, refs únicas e campos estritos. Erros de parsing/validação são genéricos, loja ausente/inativa retorna 404 sem diagnóstico interno, e productRef de outra loja é tratado como inexistente. A projeção pública permite somente os campos de catálogo e validação necessários. `productRef` é marcado como exposto no primeiro catálogo retornado e seu trigger V70 impede alteração posterior; não existe endpoint público ou administrativo para atribuição/edição de referência.

Testes H2/HTTP da tarefa 1.8 passaram para acesso anônimo/admin, isolamento entre empresas e lojas, publicação, referência desconhecida, payloads, ausência de campos internos e revalidação. Não foi encontrado rate limiter de aplicação nem regra Nginx `limit_req` na configuração consultada. O limite de payload lógico é 100 itens, mas mitigação de tráfego abusivo depende de configuração futura no gateway/proxy; não foi introduzida infraestrutura nesta tarefa.

## Validação administrativa isolada na retomada

A elegibilidade de publicação considera produto ativo, preço positivo e produto simples. A unidade comercial orienta a quantidade no PDV e não altera as regras comerciais de publicação.

Na branch local `integration/modalidade-venda-unitaria`, a implementacao originada em `bc49c8a` teve 71 testes backend direcionados aprovados; a suite HTTP de venda/kit, cancelamento, estoque e isolamento teve 234 execucoes, 232 aprovadas, 2 skips e zero falhas; 31 testes frontend passaram e 2 skips existentes permaneceram. Build frontend passou e lint não teve erros, com dois avisos em arquivos financeiros fora do escopo. Em PostgreSQL 17.6.1.178 descartável, V1–V63 e V71–V78 foram aplicadas com target 78, sem executar V64–V70; V79 foi aplicada separadamente. Hibernate validate e readiness UP passaram nos targets 78 e 79. Fixtures sintéticas de modalidade antiga preservaram unidade, preço e estoque; o item de venda histórica de quantidade 0,500 UN permaneceu intacto. Nenhuma produção foi acessada; a branch aguarda homologação e aprovação para integração compartilhada.

Registro de retomada: a cadeia compartilhada V64–V69 foi validada em clone PostgreSQL com Hibernate `ddl-auto=validate`; a reserva V67 foi encerrada formalmente. A tarefa 1.9 registrou V70 para `productRef` em 2026-11-13, no worktree principal `main`. A reconciliação Mustache e a validação da sacola continuam fora desta tarefa.

Conclusão da tarefa 1.9 (13/11/2026): V70 aplicada em clones descartáveis; referências UUID v4 foram geradas para vínculos existentes sem alterar publicação ou relacionamento. O catálogo público agora devolve `productRef`, marca sua primeira exposição e não serializa `produtoId`; endpoints administrativos seguem com identificador interno. Testes direcionados de persistência e HTTP aprovados. Nenhum banco operacional ou catálogo Mustache foi alterado.

Conclusão da tarefa 1.7 (13/11/2026): `POST /v1/public/lojas/{publicId}/validacao-sacola` valida em leitura atual, resolve referências dentro da loja/empresa, compara preço de catálogo com o preço ERP, reutiliza elegibilidade e disponibilidade e retorna divergências por item. A rota é anônima; requisições inválidas, duplicadas ou com campos desconhecidos são rejeitadas. Não grava pedidos nem estoque. Seis testes HTTP direcionados passaram; integração Site-Loja e homologação continuam pendentes.

## Open Questions

Estas decisões seguem pendentes e não são aprovadas por este design:

1. Quais produtos e categorias da Mustache serão liberados após reconciliação das restrições de exposição?
2. A decisão de aplicar os mesmos perfis que administram Produtos não define uma matriz específica, e os endpoints atuais de Produto exigem autenticação sem restrição adicional de perfil. Confirmar se lojas virtuais precisarão de uma restrição por perfil além desse padrão; até lá, não criar uma regra nova no frontend.


## Separação aprovada entre homologação técnica e piloto comercial

O Product Owner aprovou que a homologação técnica da tarefa 4.3 use exclusivamente dados sintéticos em ambiente não produtivo e possa ocorrer sem a reconciliação do catálogo STATIC ou a aprovação dos produtos reais. O catálogo STATIC é legado do Site-Loja e não faz parte das publicações ERP. Em modo ERP, a fonte exclusiva é o conjunto de vínculos publicados manualmente na loja selecionada e elegíveis no Novexa; ausência de publicações resulta em lista vazia, e falha da API nunca aciona fallback STATIC. A migração integral do catálogo legado fica para iniciativa posterior. A decisão 0.6 e a tarefa 4.2 exigem aprovação e revisão rastreável dos itens ERP efetivamente selecionados, incluindo restrições comerciais e regulatórias, antes de sua publicação. A ativação técnica inicial pode ocorrer com catálogo vazio, após autorização explícita e homologação 4.3, mesmo com 0.6 e 4.2 pendentes. Nenhum produto comercial pode ser publicado até a conclusão dessas aprovações.

Auditoria de prontidão: o Site-Loja limita a 99 unidades por item, enquanto a API aceita até `Integer.MAX_VALUE` quando não há limite por saldo. O limite comercial do piloto permanece para decisão do Product Owner. CORS do catálogo foi ajustado para expor `ETag` e permitir `If-None-Match` à origem configurada; testes locais do processador e HTTP MVC de 200/304 passaram, e navegador/gateway do ambiente de destino ainda precisam ser verificados. Evidências, restrições e procedimento proposto constam em `prontidao-piloto-mustache.md`.
