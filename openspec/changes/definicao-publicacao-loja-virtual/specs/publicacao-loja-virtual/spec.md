# Spec Delta

## Purpose

Permite que cada empresa publique uma seleção controlada de seu cadastro mestre em lojas online conectadas, com preço, disponibilidade e validação da sacola coerentes com o ERP.

## ADDED Requirements

### Requirement: RN01 — Lojas virtuais pertencem a uma empresa
O sistema SHALL associar cada loja virtual a uma única empresa e SHALL manter suas configurações isoladas.

#### Scenario: Empresa consulta suas lojas
- **WHEN** um usuário autenticado consulta as lojas virtuais
- **THEN** o sistema retorna somente lojas vinculadas à empresa identificada pela autenticação

#### Scenario: Plataforma diferente da Mustache no MVP
- **WHEN** uma empresa tenta cadastrar uma plataforma diferente do Site-Loja Mustache no MVP
- **THEN** o sistema rejeita a operação e não cria uma loja conectada

### Requirement: RN02 — Publicação é independente por loja
O sistema SHALL controlar separadamente a publicação de cada produto em cada loja, sem duplicar o cadastro mestre.

#### Scenario: Publicar um produto em uma loja
- **WHEN** um usuário publica um produto elegível em uma loja
- **THEN** o produto passa a integrar o catálogo público daquela loja sem alterar sua publicação em outras lojas

#### Scenario: Produto novo
- **WHEN** um produto é criado no ERP
- **THEN** ele permanece não publicado em todas as lojas até uma ação explícita de publicação

### Requirement: RN03 — Ações individuais de publicação
O sistema SHALL permitir que usuários autorizados publiquem ou removam um produto de uma loja, aplicando os mesmos critérios de elegibilidade.

#### Scenario: Publicar produto inelegível
- **WHEN** um usuário autorizado tenta publicar um produto que não atende a um critério de elegibilidade
- **THEN** o produto permanece não publicado nessa loja e o sistema informa o motivo aplicável

#### Scenario: Remover produto de uma loja
- **WHEN** um usuário autorizado despublica um produto de uma loja
- **THEN** o produto deixa de ser exposto nessa loja, sem alterar seu cadastro, preço, estoque ou publicação em outras lojas

### Requirement: RN04 — Publicação em lote informa cada resultado
O sistema SHALL processar individualmente cada produto selecionado em uma publicação ou remoção em lote e SHALL informar cada resultado e motivo de recusa conhecido.

#### Scenario: Lote com produtos elegíveis e recusados
- **WHEN** um usuário solicita publicação em lote de produtos com situações distintas de elegibilidade
- **THEN** o sistema publica os elegíveis e informa separadamente cada produto recusado e seu motivo

#### Scenario: Recusa não cancela os demais itens
- **WHEN** um produto do lote é recusado por uma regra de publicação
- **THEN** os demais produtos elegíveis do mesmo lote continuam sendo processados

### Requirement: RN05 — Produtos inativos não aparecem nas lojas
O sistema SHALL retirar produtos inativos dos catálogos de todas as lojas sem excluir seu cadastro ou histórico de publicação.

#### Scenario: Inativar produto publicado
- **WHEN** um produto publicado em uma ou mais lojas é inativado no ERP
- **THEN** ele deixa de aparecer nos catálogos públicos dessas lojas

#### Scenario: Reativar produto
- **WHEN** um produto inativado é reativado
- **THEN** ele permanece fora dos catálogos até uma nova ação explícita de publicação

### Requirement: RN06 — Preço público vem do ERP
O catálogo público SHALL usar o preço de venda vigente do cadastro mestre e SHALL NOT manter preço independente por loja.

#### Scenario: Consultar preço publicado
- **WHEN** a loja consulta um produto publicado e elegível
- **THEN** o sistema retorna o preço de venda vigente no ERP

#### Scenario: Atualizar preço no ERP
- **WHEN** o preço de venda de um produto publicado é alterado para outro valor válido
- **THEN** a próxima leitura do catálogo e a validação da sacola usam o valor vigente sem alterar a publicação

### Requirement: RN07 — Preços inválidos impedem publicação
O sistema SHALL recusar publicação quando o preço de venda for igual ou inferior a zero e SHALL retirar dos catálogos produtos publicados cujo preço se torne inválido.

#### Scenario: Publicar produto sem preço válido
- **WHEN** um usuário tenta publicar um produto com preço de venda igual ou inferior a zero
- **THEN** o sistema mantém o produto fora do catálogo e informa que o preço precisa ser maior que zero

#### Scenario: Preço publicado torna-se inválido
- **WHEN** o preço de venda de um produto publicado passa a ser igual ou inferior a zero
- **THEN** o produto deixa de ser exposto nas lojas até voltar a ter preço válido e ser publicado novamente

### Requirement: RN08 - Unidade comercial e elegibilidade sao independentes
O sistema SHALL considerar elegibilidade de publicacao somente atividade do produto, preco positivo e restricao vigente a produto simples. A unidade comercial SHALL determinar a validacao de quantidade no PDV, sem criar configuracao individual de modalidade. A resposta publica do catalogo SHALL incluir `unidadeMedida`; a sacola atual SHALL continuar limitada a quantidades inteiras positivas.

#### Scenario: Produto simples elegivel em qualquer unidade
- **WHEN** produto simples esta ativo e tem preco positivo, independentemente da unidade
- **THEN** o sistema permite sua publicacao e deixa a disponibilidade sob a regra existente de estoque

#### Scenario: Produto inelegivel pelas regras comerciais existentes
- **WHEN** produto esta inativo, tem preco invalido ou e composto
- **THEN** o sistema bloqueia a publicacao pelo motivo correspondente, sem motivo de modalidade

#### Scenario: Catalogo informa unidade comercial
- **WHEN** o produto publicado aparece no catalogo publico
- **THEN** a resposta inclui `unidadeMedida` do cadastro mestre e nao expoe propriedade de modalidade

### Requirement: RN09 — Controle efetivo usa as configurações existentes
O sistema SHALL considerar o estoque controlado somente quando o controle estiver habilitado simultaneamente para a empresa e para o produto.

#### Scenario: Controles da empresa e produto habilitados
- **WHEN** o controle de estoque está habilitado para a empresa e para o produto
- **THEN** o estoque do produto é considerado efetivamente controlado

#### Scenario: Um dos controles está desabilitado
- **WHEN** o controle de estoque está desabilitado para a empresa ou para o produto
- **THEN** o estoque do produto não é considerado efetivamente controlado

### Requirement: RN10 — Estoque não controlado não limita a loja
Quando o estoque não for efetivamente controlado, o resultado centralizado SHALL indicar `UNCONTROLLED`, omitir quantidade máxima e alerta de estoque na serialização, e o catálogo SHALL omitir a quantidade e SHALL NOT bloquear ou limitar a compra por saldo nem exibir alertas derivados do estoque.

#### Scenario: Controle efetivo desabilitado
- **WHEN** a loja consulta um produto publicado sem controle efetivo de estoque
- **THEN** a resposta omite a quantidade e alertas de estoque, e a sacola não aplica limite de quantidade baseado no saldo

#### Scenario: Disponibilidade física não controlada
- **WHEN** o cliente encaminha ao WhatsApp uma sacola com produto sem controle efetivo de estoque
- **THEN** a loja solicita confirmação comercial e não representa a disponibilidade física como garantida

### Requirement: RN11 — Estoque controlado determina disponibilidade
Quando o estoque for efetivamente controlado, quantidade inteira vendável positiva SHALL indicar `AVAILABLE`; quantidade inteira vendável zero SHALL indicar `SOLD_OUT`, sem ocultar o produto publicado. A apuração SHALL reutilizar `ProdutoEntity.getSaldoDisponivel()`, limitar a quantidade máxima a `floor(max(saldo, 0))` e preservar o resultado independente da elegibilidade: esgotamento não torna um produto inelegível para publicação.

#### Scenario: Saldo controlado positivo
- **WHEN** um produto publicado tem controle efetivo e pelo menos uma unidade inteira vendável
- **THEN** o catálogo o indica como disponível

#### Scenario: Saldo controlado zerado ou negativo
- **WHEN** um produto publicado tem controle efetivo e saldo igual ou inferior a zero
- **THEN** o produto continua visível como esgotado e não pode ser adicionado à sacola

### Requirement: RN12 — Quantidade da sacola respeita a disponibilidade do servidor
Para produtos elegíveis à venda por unidade e com estoque controlado, o servidor SHALL determinar a quantidade disponível e SHALL impedir que a quantidade solicitada exceda o saldo utilizável.

#### Scenario: Quantidade solicitada excede o saldo
- **WHEN** a sacola é validada com quantidade maior que o saldo utilizável atual
- **THEN** a validação não permite uma quantidade acima do saldo e informa a quantidade disponível

#### Scenario: Estoque não controlado
- **WHEN** a sacola é validada para um produto sem controle efetivo de estoque
- **THEN** o sistema não aplica limite de quantidade baseado no saldo

#### Scenario: Saldo decimal para produto vendido por unidade
- **WHEN** um produto elegível para venda por unidade tem saldo controlado fracionário
- **THEN** a quantidade máxima é o maior número inteiro que não excede o saldo

#### Scenario: Menos de uma unidade utilizável
- **WHEN** um produto elegível para venda por unidade tem saldo positivo inferior a uma unidade inteira
- **THEN** o estado é SOLD_OUT com quantidade máxima 0 e nenhuma quantidade inteira pode ser adicionada à sacola, sem alterar o saldo real

### Requirement: RN13 — Estoque baixo é informado de forma consistente
Para produtos elegíveis com estoque efetivamente controlado e quantidade inteira efetivamente vendável de uma a três unidades, o sistema SHALL informar baixa disponibilidade.

#### Scenario: Saldo dentro do limite de estoque baixo
- **WHEN** um produto elegível tem quantidade inteira vendável de uma, duas ou três unidades
- **THEN** o ERP, a gestão da loja e o catálogo público informam baixa disponibilidade

#### Scenario: Saldo sem interpretação segura
- **WHEN** o estoque não é controlado ou o produto é inelegível para venda inteira
- **THEN** o limite de estoque baixo não é aplicado nem convertido por suposição

#### Scenario: Saldo decimal com sacola inteira
- **WHEN** um produto publicado em qualquer unidade tem saldo controlado de 2,500
- **THEN** sua quantidade máxima é 2 e o indicador de estoque baixo é aplicado à quantidade vendável, preservando o saldo 2,500

### Requirement: RN14 — Saldos do piloto são preservados
A integração SHALL usar as regras de estoque existentes e SHALL NOT alterar, recalcular ou corrigir saldos históricos da Mustache.

#### Scenario: Preparar produtos do piloto
- **WHEN** produtos da Mustache são reconciliados para publicação real
- **THEN** os saldos existentes permanecem inalterados e a publicação aguarda a revisão dos saldos afetados

### Requirement: RN15 — Imagem do produto é opcional
O sistema SHALL usar a imagem cadastrada quando disponível e SHALL permitir a publicação sem imagem se os demais critérios forem atendidos.

#### Scenario: Produto possui imagem
- **WHEN** um produto publicado possui imagem cadastrada no ERP
- **THEN** a resposta pública inclui essa imagem

#### Scenario: Produto não possui imagem
- **WHEN** um produto sem imagem atende aos demais critérios de publicação
- **THEN** a publicação é permitida e o responsável pela loja é informado sobre a imagem ausente

### Requirement: RN16 — Loja usa placeholder neutro para imagem ausente
O Site-Loja SHALL exibir um placeholder neutro e reutilizável para produto sem imagem, preservando o layout sem copiar ou fabricar imagem do produto.

#### Scenario: Exibir produto sem imagem
- **WHEN** o catálogo contém um produto publicado sem imagem
- **THEN** o cartão exibe o placeholder neutro e informa a ausência da imagem sem alterar suas proporções

### Requirement: RN17 — Restrições de exposição são verificadas nos itens ERP selecionados
Produtos do catálogo STATIC legado não são automaticamente publicados, importados ou associados a produtos ERP. No modo ERP, somente vínculos ativos publicados manualmente para a loja e produtos elegíveis são expostos. Restrições comerciais e regulatórias SHALL ser revisadas para os produtos efetivamente selecionados antes da aprovação do piloto. A migração integral do catálogo legado é uma iniciativa posterior e independente.

#### Scenario: Catálogo STATIC legado em modo ERP
- **WHEN** o Site-Loja está configurado em modo ERP
- **THEN** nenhum produto de `products.gen.ts` é carregado como fallback, inclusive quando o ERP retorna catálogo vazio ou indisponível

#### Scenario: Revisão de exposição do produto selecionado
- **WHEN** um produto ERP é proposto para publicação no piloto
- **THEN** suas restrições comerciais e regulatórias são revisadas antes de sua aprovação, e nenhuma correspondência com o catálogo STATIC é presumida

#### Scenario: Migração futura do catálogo legado
- **WHEN** a equipe decide migrar itens STATIC para o ERP
- **THEN** essa iniciativa exige reconciliação própria e correspondência segura, sem fazer parte do requisito de publicação controlada ERP

### Requirement: RN18 — Catálogo público é limitado a uma loja
O catálogo público SHALL retornar somente produtos publicados, ativos e elegíveis para a loja indicada pelo UUID público, usando `productRef` como identificador público do vínculo e sem expor o `produtoId` interno do ERP. Produtos esgotados permanecem no catálogo com estado indisponível.

#### Scenario: Consultar catálogo de uma loja
- **WHEN** uma loja solicita seu catálogo público
- **THEN** a resposta contém somente seus produtos publicados e elegíveis e os campos públicos necessários, como identificador, nome, categoria, marca, preço, imagem e disponibilidade

#### Scenario: Produto não publicado para a loja
- **WHEN** um produto está despublicado, inativo ou publicado somente em outra loja
- **THEN** ele não aparece no catálogo solicitado

#### Scenario: Campos administrativos
- **WHEN** o catálogo público é gerado
- **THEN** a resposta contém apenas `productRef`, nome, categoria/marca quando disponíveis, preço vigente, URL pública da imagem e disponibilidade/limites aplicáveis
- **AND** exclui custos, margens, fornecedores, tenant, dados fiscais, códigos mestre e configuração da integração

#### Scenario: Cache e revalidação condicional
- **WHEN** o catálogo é solicitado sem snapshot válido
- **THEN** o servidor carrega a projeção sob demanda, responde com ETag e `Cache-Control: public, max-age=60, must-revalidate`, e não executa sincronização periódica
- **WHEN** um cliente envia `If-None-Match` que corresponde ao ETag do snapshot ainda válido
- **THEN** o servidor responde `304 Not Modified` sem corpo e sem recarregar o catálogo do banco
- **WHEN** expira o TTL de 60 segundos e dados expostos mudaram
- **THEN** a próxima leitura recompõe a projeção e o ETag passa a identificar seu novo conteúdo

### Requirement: RN19 — Operações respeitam o isolamento por empresa
O sistema SHALL validar a propriedade da empresa e a autorização em operações de gestão, configuração e publicação sem expor credenciais administrativas ao cliente React.

#### Scenario: Publicação no escopo da empresa
- **WHEN** um usuário autorizado publica produtos em uma loja
- **THEN** o sistema verifica que a loja e os produtos pertencem à empresa autorizada do usuário

#### Scenario: Consulta pública por identidade da loja
- **WHEN** uma loja externa solicita o catálogo usando sua identidade pública
- **THEN** o servidor resolve uma única loja registrada e retorna apenas seu catálogo público sem expor credenciais administrativas

#### Scenario: Resolver referência de produto público
- **WHEN** uma operação pública recebe um `productRef`
- **THEN** o servidor resolve primeiro a loja pelo UUID público e a empresa vinculada, e consulta a referência somente dentro desse escopo
- **AND** não aceita nem retorna o `produtoId` interno do ERP

### Requirement: RN20 — Atualizações são refletidas e dados antigos não confirmam disponibilidade
A integração SHALL atualizar preço, estoque, ativação e publicação a partir do ERP e SHALL revalidar a sacola antes do encaminhamento ao WhatsApp, sem tratar dados em cache como confirmação atual.

#### Scenario: Recarregar catálogo após alteração
- **WHEN** o catálogo é atualizado após mudança de preço, estoque, ativação ou publicação
- **THEN** a loja recebe os valores e estados mais recentes disponíveis no ERP

#### Scenario: Validar sacola antes do WhatsApp
- **WHEN** o cliente tenta abrir o WhatsApp com uma sacola não vazia
- **THEN** a loja solicita validação atual de produtos, preços e quantidades antes de preparar o encaminhamento

#### Scenario: Falha na validação
- **WHEN** a solicitação de validação falha ou não confirma os dados comerciais atuais
- **THEN** a loja não prossegue como se a sacola estivesse confirmada e informa que não foi possível validar os itens

#### Scenario: Catálogo previamente carregado
- **WHEN** um catálogo carregado anteriormente continua visível antes de uma atualização bem-sucedida
- **THEN** a disponibilidade em cache não é apresentada como garantia de disponibilidade física atual

### Requirement: RN21 — Sacola respeita mudanças de publicação sem reservar estoque
A loja SHALL impedir o encaminhamento de produtos despublicados ou esgotados como compráveis, reconciliar itens e quantidades após atualização e SHALL NOT reservar ou baixar estoque durante a montagem da sacola.

#### Scenario: Produto despublicado enquanto está na sacola
- **WHEN** os dados atualizados deixam de incluir um produto que está na sacola
- **THEN** a loja remove ou sinaliza claramente o item e não o encaminha como comprável

#### Scenario: Disponibilidade diminui
- **WHEN** os dados atuais informam menos unidades que a quantidade da sacola
- **THEN** a loja ajusta ou sinaliza a quantidade para que ela não exceda a disponibilidade

#### Scenario: Cliente altera a sacola
- **WHEN** o cliente adiciona, altera ou remove itens antes da finalização
- **THEN** a operação da sacola não reserva nem baixa estoque

#### Scenario: Cliente finaliza a sacola
- **WHEN** o cliente escolhe finalizar pelo Site-Loja Mustache
- **THEN** a loja prepara o contato pelo WhatsApp sem criar pedido, venda, baixa de estoque ou movimento financeiro no ERP

### Requirement: RN22 — Somente produtos simples são elegíveis
O sistema SHALL recusar publicação de kits e produtos compostos no MVP.

#### Scenario: Tentar publicar um kit ou produto composto
- **WHEN** um usuário tenta publicar um produto identificado como composto
- **THEN** o produto permanece fora da loja e o sistema informa que somente produtos simples podem ser publicados

### Requirement: RN23 — Referência pública de produto é estável por loja
O sistema SHALL persistir um `productRef` por vínculo produto × loja, SHALL garantir sua unicidade dentro da loja e SHALL mantê-lo imutável depois de exposto publicamente. Novos vínculos SHALL receber UUID v4. A reconciliação SHALL preservar de forma controlada e rastreável o `Product.id` legado do Site-Loja, sem substituir correspondências incertas. A API pública SHALL usar `productRef` e SHALL NOT expor o `produtoId` interno do ERP.

#### Scenario: Criar vínculo novo
- **WHEN** um vínculo produto × loja é criado
- **THEN** o backend persiste um `productRef` UUID v4 único naquela loja

#### Scenario: Reconciliar catálogo existente
- **WHEN** um produto Mustache é associado a um produto mestre do ERP por correspondência revisada
- **THEN** a reconciliação preserva o `Product.id` legado e registra a associação sem alterar o cadastro mestre
- **AND** correspondências incertas, duplicadas ou divergentes permanecem sem publicação

#### Scenario: Referência já exposta
- **WHEN** um `productRef` já foi exposto publicamente
- **THEN** o sistema não o altera nem o reutiliza para outro produto

### Requirement: RN24 — ERP é a origem exclusiva do catálogo em modo ERP
Uma loja nova SHALL iniciar sem publicações. Em modo ERP, o catálogo SHALL conter somente vínculos publicados manualmente na loja selecionada cujos produtos estejam ativos e elegíveis. Produtos cadastrados mas não publicados, produtos publicados em outra loja e produtos STATIC SHALL NOT ser incluídos. Uma resposta válida sem produtos resulta em catálogo vazio. Falha ou resposta inválida da API SHALL NOT acionar fallback STATIC.

#### Scenario: Loja nova sem publicações
- **WHEN** um catálogo é consultado para uma loja sem vínculos publicados
- **THEN** a API retorna `produtos: []` e o Site-Loja ERP exibe catálogo vazio

#### Scenario: Produto cadastrado sem publicação
- **WHEN** um produto existe no ERP mas não foi publicado para a loja consultada
- **THEN** ele não aparece no catálogo dessa loja

#### Scenario: Publicações independentes por loja
- **WHEN** um produto foi publicado em uma loja e não em outra
- **THEN** somente o catálogo da loja com vínculo publicado o retorna

#### Scenario: API indisponível no modo ERP
- **WHEN** a API do ERP falha ou retorna resposta inválida
- **THEN** o Site-Loja informa estado de falha/ausência de catálogo e não carrega produtos STATIC

### Requirement: RN25 — Modo ERP pode ser habilitado com catálogo vazio
A ativação técnica do modo ERP SHALL poder ocorrer com catálogo vazio mediante autorização explícita do Product Owner. A aprovação comercial 0.6 e a revisão 4.2 SHALL ser obrigatórias antes da publicação de qualquer produto comercial, mas não bloqueiam habilitar o modo sem produtos.

#### Scenario: Ativação inicial sem produtos comerciais
- **WHEN** o Product Owner autoriza habilitar o modo ERP para uma loja sem vínculos publicados e a aprovação comercial 0.6 ainda está pendente
- **THEN** o Site-Loja inicia com catálogo vazio, sem importar STATIC nem publicar produtos ERP automaticamente
- **AND** nenhum produto comercial pode ser publicado até concluir a revisão 0.6 e 4.2

### Requirement: RN26 — Avisos cadastrais exigem confirmação, não bloqueio absoluto
A gestão SHALL permitir publicar produto ativo, simples e com preço positivo apesar de avisos cadastrais ou operacionais confirmáveis, desde que o usuário confirme explicitamente os avisos. Sem confirmação, a publicação SHALL permanecer inalterada. Restrições revisadas, dados comerciais indispensáveis ausentes, loja inativa e operações que comprometam a integridade da sacola continuam impeditivos. A decisão SHALL ser registrada na auditoria da empresa e do produto.

#### Scenario: Publicar produto com avisos confirmáveis
- **WHEN** o usuário confirma todos os avisos apresentados para um produto sem bloqueios impeditivos
- **THEN** o vínculo é publicado, o catálogo é invalidado após o commit e a auditoria registra usuário, loja e códigos dos avisos confirmados

#### Scenario: Tentar publicar sem confirmar avisos
- **WHEN** o produto tem avisos confirmáveis e a solicitação não declara confirmação
- **THEN** o servidor não altera o vínculo e retorna os avisos estruturados para a interface

#### Scenario: Produto sem foto ou descrição e produto esgotado
- **WHEN** um produto elegível não tem imagem ou descrição, ou tem estoque efetivo zero
- **THEN** o lojista pode publicá-lo após confirmação; a vitrine usa o fallback de imagem ou descrição e o produto esgotado não aceita compra

### Requirement: RN27 — Classificação automática não confirma proibição
Termos no nome ou categoria SHALL servir somente como sinal de revisão. A classificação automática incerta SHALL impedir a exposição até revisão por ADMIN, mas SHALL NOT ser registrada como restrição legal confirmada. Somente ADMIN da empresa autenticada pode definir classificação `PERMITIDO` ou `RESTRITO`, com justificativa obrigatória e trilha de auditoria. `RESTRITO` SHALL bloquear publicação, catálogo público e validação de sacola; `PERMITIDO` remove somente o bloqueio de classificação e não supera outras regras impeditivas.

#### Scenario: Sinal automático em nome ou categoria
- **WHEN** um termo sinaliza possível classificação regulatória
- **THEN** a interface pede revisão e o servidor não publica nem expõe o produto como se a proibição estivesse confirmada

#### Scenario: ADMIN revisa classificação
- **WHEN** um ADMIN da empresa registra classificação e justificativa para o produto autorizado
- **THEN** o sistema persiste revisor, data e justificativa, registra auditoria e invalida o catálogo após o commit

#### Scenario: Usuário sem permissão tenta revisar
- **WHEN** usuário sem perfil ADMIN ou de outra empresa tenta alterar a classificação
- **THEN** o servidor recusa a operação sem alterar produto, publicação ou catálogo

### Requirement: RN28 — Pendências orientam a próxima ação
A interface SHALL exibir contagens globais da loja, todas as pendências estruturadas e suas consequências. Quando houver vários itens, SHALL apresentar cada um sem cortar o texto. A ação de edição SHALL abrir diretamente o produto selecionado e permitir retornar à mesma loja após salvar ou cancelar; publicação, despublicação e edição SHALL atualizar listagem e indicadores pela resposta atual do servidor.

#### Scenario: Editar um produto a partir da gestão da loja
- **WHEN** o usuário aciona a edição de uma pendência cadastral
- **THEN** o ERP abre o cadastro do produto correspondente e, ao concluir ou cancelar, retorna à gestão de produtos daquela loja
