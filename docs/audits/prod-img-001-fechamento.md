# PROD-IMG-001 | Fechamento técnico e preparação para integração

Data: 10/12/2026. Este registro complementa o relatório de medição e não altera
produção, o Site-Loja, a política de URLs ou o contrato CONTRACT READY.

## 1. Estado de branches e publicação

- Base da implementação: f2c4c72de573753af09f2974af4ce456de21d4d6, tag 0.4.0,
  PostgreSQL 17.6 e Flyway V85.
- Branch local: feat/prod-img-001-galeria, HEAD inicial 4985a42a. Commits da
  entrega: e189ba2a (implementação) e 4985a42a (fechamento OpenSpec anterior).
  O branch tem dois commits próprios e está três commits atrás de origin/main.
- origin/main foi confirmado no GitHub em eff40463bd1c847010504de8b92959b228b4d77a.
  É descendente da base f2c4c72.
- O manifesto e a release 0.4.1 registram publicação em 10/12/2026, tag
  0.4.1 em 640b97b0, Flyway V85 e exclusão explícita de PROD-IMG-001, UX-LOJA-001
  e Site-Loja. A release 0.4.1 é o estado publicado confirmado; 0.4.0 é a base
  anterior. Esta tarefa não fez mudança produtiva nem rollback.
- No início, o worktree de PROD-IMG-001 não tinha alterações rastreadas pendentes.
  Permanecem pastas de assets não rastreadas em docs/audits/assets; foram
  preservadas. Este fechamento acrescenta somente o relatório e os arquivos
  OpenSpec listados no diff final.

Worktrees relevantes encontrados, todos somente para leitura nesta tarefa:

- fix/produto-imagem-upload em 00e5d8ea, quatro commits à frente e 135 atrás da
  origin/main local. Seu histórico altera armazenamento, signer, controller,
  ProdutoService, frontend service e V80; não contém V86. Há sobreposição de
  backend de imagens, sem agente ativo identificado nesta sessão.
- feat/task-ux-12-produtos contém saídas de teste/log e assets não rastreados,
  sem alterações de código rastreadas no estado observado.
- feat/task-ux-13-2-1-publicacao contém assets não rastreados, sem alterações de
  código rastreadas no estado observado.
- hotfix/produto-kit-combo-edicao está limpa; docs/discovery-night-001-loja-imagens
  mantém discovery.zip não rastreado. Nenhum desses arquivos foi tocado.
- A sessão de colaboração reportou somente este agente como ativo.

## 2. Migration candidata V86

O único arquivo de migration V86 encontrado entre as referências locais
alcançáveis é V86__galeria_imagens_produto.sql neste branch. origin/main e
0.4.1 continuam em V85. A busca nos documentos acessíveis não encontrou
reserva oficial do integrador nem outra migration V86 concorrente. Portanto:
V86 continua candidata, sem renumeração; a reserva oficial pelo integrador
permanece pendente antes de qualquer integração.

O DDL é aditivo. Cria a relação produto_imagem, FK composta por empresa/produto,
posições de 0 a 2, unicidade diferida por posição, trigger diferida para limite
três e posições contíguas, e índice da chave do objeto. O backfill cria posição
zero a partir de imagem_path sem ler, reenviar, copiar ou excluir objetos. A
coluna legada continua sendo a projeção da principal.

A validação registrada em PostgreSQL 17.6 isolado aprovou migration, backfill,
reexecução da instrução de backfill, checks de integridade e rollback da
transação. A concorrência é serializada pelas rotas da aplicação com lock
PESSIMISTIC_WRITE na linha do produto e nova checagem do limite. O trigger SQL
verifica máximo e contiguidade no commit, mas não adquire sozinho o lock da
linha mestre. Todo novo escritor precisa usar o mesmo lock; escrita SQL direta
que o ignore não está coberta pela prova de concorrência existente.

A migration não transforma caminhos Supabase legados em objetos OCI. O
comportamento é preservar a referência existente. O teste PostgreSQL também
comprovou que um binário anterior pode alterar imagem_path sem atualizar
produto_imagem; isso é divergência esperada e exige congelamento de escrita e
reconciliação antes de reativar o binário novo.

## 3. Auditoria de URLs e cache

| Controle observado | Implementação e limite |
| --- | --- |
| Assinatura OCI | HMAC-SHA256 inclui empresa, produto, caminho, expiração e, para complementares, UUID da imagem. O verificador também exige a referência atual. |
| Validade | application.properties e application-prod.properties usam 900 segundos como padrão. ProdutoImagemLinkSigner aceita configuração entre 60 e 86.400 segundos. O limite máximo recomendado de 900 não é imposto pelo código. Não foi consultada configuração produtiva; a galeria não faz parte da release publicada 0.4.1. |
| Bytes | As rotas retornam Cache-Control private, max-age=300. Um navegador pode servir bytes já obtidos por até 300 segundos após a busca, inclusive depois do vencimento da URL. Com TTL de 900, o envelope calculado pode chegar a cerca de 1.200 segundos desde a emissão; com configuração de 86.400, pode chegar a cerca de 86.700 segundos. |
| Consulta pública | A cada cache miss, resolve publicId para loja ativa, procura publicação na mesma empresa/loja, valida empresa do produto e elegibilidade antes de assinar. Produto inelegível ou não publicado recebe 404 indistinguível. |
| Cache da consulta | Cache local limitado a 256 entradas e 60 segundos; invalidação por empresa após commit no processo que recebeu a mutação. HTTP usa ETag e public, max-age=60, must-revalidate. Não há invalidação distribuída entre instâncias comprovada. Um cache pode devolver a representação já emitida durante sua validade; em cache miss, a regra de elegibilidade é reavaliada. |
| Rota dos bytes | Revalida assinatura, empresa/produto e referência atual, mas não revalida publicação, elegibilidade, estado da loja ou loja de origem. A URL assinada é bearer e não carrega publicId/lojaId. A checagem de loja ocorre na emissão da consulta, não no acesso posterior aos bytes. |
| Referências Supabase legadas | Para caminhos legados, obterUrlPublica retorna a URL pública configurada do Supabase; o signer OCI não a assina e expiresAt fica nulo. Essa referência não tem o TTL do proxy ERP e depende dos controles existentes no storage legado. A principal já é servida pelo contrato antigo. |

Parecer técnico: o padrão local de 900 segundos e cache privado de 300 segundos
é compatível com expiração natural apenas para imagens OCI e enquanto a
configuração permanecer limitada a 900. O código atual não garante esse teto,
não expira a URL pública legada e não revoga bytes já cacheados. A recomendação
de PO para expiração natural segue pendente e precisa decidir explicitamente o
tratamento de referências Supabase e a semântica de isolamento por loja. Nenhum
mecanismo de revogação foi implementado.

Alternativas e custos:

1. Aceitar expiração natural reduz a complexidade e não acrescenta serviço ou
   leitura de banco por byte; mantém a janela residual descrita acima.
2. Reduzir cache privado aumenta GET ao ERP/OCI, tráfego e custo variável de
   leitura/saída, embora reduza a janela de cache local.
3. Revalidar publicação e loja em cada leitura de bytes acrescenta consultas,
   latência e dependência do banco; não remove bytes já baixados.
4. Uma revogação central exigiria versão/lista de revogação ou proxy com estado,
   mais implementação, operação e medição. Não faz parte desta tarefa.

Sem variantes de miniatura, três arquivos no limite WebP de 2 MiB ocupam até
6 MiB decimais aproximados por produto; 10 mil produtos no teto representam
aproximadamente 62,9 GB. Abrir a galeria pode gerar uma consulta de detalhe e
até três leituras de imagem em cache miss. O relatório de UI mediu cinco
amostras sintéticas: listas 5/5 requisições; edição 9/10, incluindo uma consulta
de galeria apenas na edição. As medianas variaram e não justificam alegar
ganho real ou estimar fatura OCI. O modelo de custo e seus pressupostos estão
no artefato de discovery imagens-custos.md.

## 4. Roteiro reproduzível para OCI isolado

Nenhum teste Oracle foi executado: não foi identificado bucket OCI isolado com
autorização confirmada para esta tarefa. O teste de integração existente usa
Instance Principals e exige a flag OCI_OBJECT_STORAGE_IT=true, bucket cujo nome
comece por novexa-image-test-, namespace e região. Recusa o nome exato
novexa-produto-imagens; isso não substitui a confirmação manual do compartment
e do ambiente isolado. O teste cobre upload, leitura, substituição e exclusão
de um objeto, não a galeria completa.

Pré-condições:

1. PostgreSQL 17.6 descartável com dados exclusivamente sintéticos e V86
   candidata reservada/qualificada.
2. VM de teste isolada, Instance Principal dedicado e acesso somente a objetos
   do bucket de teste; bucket privado, sem acesso público e sem credenciais
   produtivas.
3. Conferir namespace, região, nome e compartment por duas pessoas antes de
   executar. Registrar apenas identificadores sintéticos e códigos de resultado.
4. Executar o teste baixo nível no backend/novexa-api:

       $env:OCI_OBJECT_STORAGE_IT = 'true'
       $env:OCI_IMAGE_TEST_BUCKET = 'novexa-image-test-prod-img-001'
       $env:OCI_IMAGE_TEST_NAMESPACE = '<namespace de teste>'
       $env:OCI_IMAGE_TEST_REGION = '<região de teste>'
       mvn -Dtest=OracleObjectStorageIntegrationTest test

Roteiro da API da galeria contra esse backend e banco isolados:

1. Criar dois tenants, produtos e lojas sintéticos; verificar produto próprio,
   publicação/elegibilidade e referências privadas do bucket.
2. POST /produtos/{produtoId}/imagens para uma, duas e três imagens. Confirmar
   primeira principal e ordem. Tentar a quarta e duas inclusões simultâneas na
   última vaga: uma deve receber conflito, total final no máximo três e objeto
   perdedor encaminhado à limpeza.
3. PATCH /produtos/{produtoId}/imagens/{imagemId}/principal e
   PATCH /produtos/{produtoId}/imagens/{imagemId}/posicao. Conferir que os
   objetos não foram reenviados, posições contíguas e imagem_path igual à
   posição zero.
4. PUT de substituição e DELETE individual. Remover a principal com duas
   complementares, confirmar promoção da primeira, ordem relativa e
   placeholder após remoção da última. Confirmar que nenhum objeto ainda
   referenciado foi removido.
5. Consultar GET público usando publicId e productRef da mesma loja. Validar
   principal, complementares, ordem, 200 sem imagens, 404 para loja/produto
   inelegível ou de outra empresa, ETag, Cache-Control e ausência de chaves OCI
   no JSON.
6. Capturar URL e expiresAt; validar leitura antes do prazo e resposta de
   expiração após o prazo no ambiente isolado. Conferir limite configurado em
   900 segundos antes de aprovar a política. Exercitar navegador com cache
   privado e registrar que bytes previamente obtidos podem sobreviver ao prazo.
7. Provocar falha de PUT e falha de persistência após PUT. Confirmar que a
   galeria anterior permanece íntegra, erro por arquivo, fila de compensação,
   recuperação após reinício e retry somente do arquivo falho. Repetir usando
   falha controlada de rede se o ensaio puder garantir que afeta somente o
   bucket de teste.
8. Comparar IDs e objetos entre tenants/lojas; alterar elegibilidade e
   publicação e confirmar a resposta da consulta pública. Verificar se links
   anteriormente emitidos continuam utilizáveis apenas dentro da janela
   documentada.
9. Comparar inventário de objetos de teste com produto_imagem, imagem_path e
   fila de limpeza; confirmar zero exclusões de objetos referenciados e zero
   órfãos inexplicados. Drenar e conferir a fila antes de encerrar.
10. Confirmar ausência de objetos sintéticos restantes; se a execução foi
    interrompida, limpar somente as chaves e o tenant/produto de teste
    identificados. Guardar logs sem tokens, assinaturas completas ou segredos.

O teste OCI baixo nível não substitui esta matriz da API. Até existir ambiente
isolado, autorização e identidade OCI de teste, a homologação OCI permanece
bloqueada; nenhuma simulação local é evidência de infraestrutura Oracle.

## 5. Rollback de aplicação sobre V86

O rollback é somente do binário; não executar downgrade de V86 nem restaurar
backup de banco automaticamente. O artefato anterior atual confirmado é
0.4.1/640b97b0. Seu schema permanece V85; a compatibilidade com V86 é esperada
por se tratar de tabela aditiva, mas deve ser ensaiada com o artefato exato antes
de qualquer publicação.

Procedimento no ambiente sintético:

1. Registrar backup/restauração validada, contagens de produtos, imagens por
   tenant, fila de limpeza e inventário de objetos. Confirmar saúde do banco e
   disponibilidade de ambos os artefatos.
2. Colocar imagem em manutenção e bloquear POST/PUT/PATCH/DELETE de imagem no
   ingresso. A aplicação anterior só conhece imagem_path e pode alterar a
   coluna sem atualizar produto_imagem.
3. A fila de limpeza V80 da aplicação anterior verifica imagem_path, não a
   relação produto_imagem. O código atual não apresenta um interruptor
   comprovado para desabilitar o scheduler. Drenar a fila antes da troca e
   comprovar zero itens; manter as rotas de imagem bloqueadas para a fila
   permanecer vazia. Se a fila não puder ser drenada ou escritas não puderem
   ser bloqueadas, abortar o rollback.
4. Parar a aplicação nova e iniciar o artefato anterior sobre o schema V86.
   Não executar migration inversa. Validar health e fluxos não relacionados a
   imagem; manter a galeria e seus objetos sem escrita/limpeza.
5. A imagem principal legada pode continuar visível. Complementares não são
   entendidas pelo binário anterior, mas permanecem na tabela e no bucket.
6. Para retornar à aplicação nova, bloquear novamente escrita/limpeza e
   comparar produto.imagem_path com a linha posição zero:

       SELECT p.empresa_id, p.id, p.imagem_path, pi.objeto_path
       FROM produtos p
       LEFT JOIN produto_imagem pi
         ON pi.empresa_id = p.empresa_id AND pi.produto_id = p.id AND pi.posicao = 0
       WHERE p.imagem_path IS DISTINCT FROM pi.objeto_path;

       SELECT empresa_id, produto_id, count(*) AS total,
              min(posicao) AS primeira, max(posicao) AS ultima
       FROM produto_imagem
       GROUP BY empresa_id, produto_id
       HAVING count(*) > 3 OR min(posicao) <> 0 OR max(posicao) <> count(*) - 1;

7. Se houver divergência, objeto ausente, posição inválida, tenant incompatível
   ou mais de três referências candidatas, não apagar nem promover
   automaticamente. Preservar todos os objetos existentes, resolver cada
   produto manualmente mantendo as complementares e repetir as consultas.
   Se imagem_path legado não existir na galeria, confirmar existência e escopo
   do objeto antes de propor reconciliação; se inserir a referência exceder
   três imagens, abortar e pedir decisão operacional.
8. Só reativar aplicação nova e limpeza após zero divergências, integridade
   referencial válida, inventário OCI reconciliado, fila revisada e smoke
   sintético de leitura aprovado. Monitorar erros, fila e URLs.

Critérios para prosseguir: saúde do banco, artefato anterior identificado,
fila vazia, rotas de imagem bloqueadas durante rollback e invariantes da galeria
comprovados antes de reativar o código novo. Critérios de aborto: qualquer
divergência sem causa, objeto referenciado ausente, suspeita de objeto órfão,
fila não drenada, operação de imagem não bloqueável ou falha de saúde. O teste
PostgreSQL confirma a divergência possível de imagem_path em escritor antigo;
não qualifica leitura/exclusão OCI nem rollback de deployment real.

## 6. Contrato, Site-Loja e frontend compartilhado

O contrato CONTRACT READY continua sendo
GET /v1/public/lojas/{publicId}/catalogo/produtos/{productRef}/imagens. Ele
documenta IDs de entrada, ordenação, principal, complementares, vazio, erros,
ETag, cache, expiração, compatibilidade e exemplos. Testes existentes: cinco
para o serviço público e dois para bytes assinados. Listagens públicas,
administrativas, PDV e estoque não carregam complementares.

Um cuidado para o consumidor: o código pode devolver expiresAt nulo para a
principal legada Supabase; a URL é então a referência pública existente, não
um link OCI assinado. A documentação do contrato descreve null sem detalhar
essa origem. Não alterar unilateralmente o arquivo CONTRACT READY; registrar
essa observação para coordenação do contrato antes de integração real. O Site
deve usar URLs recebidas sem compor IDs/caminhos, tratar expiração como
recarregar uma vez a galeria, manter principal legada/fallback e não entrar em
loop quando uma imagem falha.

A implementação ERP pode ser iniciada no Site-Loja contra o contrato. A
integração online e publicação dependem de a galeria ERP estar integrada,
V86 reservada/qualificada e OCI isolado testado. O Site-Loja não foi alterado.

No ERP, ProdutoForm.tsx é o arquivo compartilhado com a futura UX-LOJA-001.
Galeria foi isolada em ProdutoGaleria.tsx e serviços de imagem em
produtoService.ts. Na frente UX, atribuir ownership temporário de ProdutoForm,
preservar estado dos demais campos, evitar refatoração ampla e integrar as
mudanças desse arquivo em sequência.

## 7. Regressões, evidências e decisões

- Duas falhas de EstoqueConcorrenciaTest reproduzidas na base autorizada e
  relatadas novamente no manifesto 0.4.1 como falhas de barreira preexistentes.
  Não dependem da galeria e não foram corrigidas.
- Uma falha em frontend/tests/produto-fornecedor.test.mjs:422, expectativa de
  opacidade do backdrop, reproduzida na base f2c4c72; sem relação com galeria.
- Duas advertências de lint já existentes; lint terminou sem erro.
- A suíte backend reportou 3.323 testes, duas falhas conhecidas e 1.264 testes
  ignorados. Os ignorados não comprovam comportamento e limitam a cobertura.
- Testes direcionados de galeria/contrato após a correção de compensação:
  backend 16/16; migration em PostgreSQL 17.6 isolado 1/1; Playwright 9/9;
  build frontend passou. O E2E usa API/imagens sintéticas, não OCI.
- Medição repetida cinco vezes: lista 5 requisições em ambas as versões;
  edição 9 na base e 10 na feature, com uma consulta de galeria sob demanda.
  Variação alta impede inferir ganho de latência.
- Capturas 1366x960 e 390x844 em tema claro/escuro estão em
  frontend/artifacts/prod-img-001.
- O diagnóstico BUG-EST-001 foi consultado. Já está publicado em 0.4.1 e
  documenta falhas de barreira de estoque como baseline. Nenhum registro
  duplicado foi criado.

## 8. Novexa Brain e OpenSpec

O branch remoto do ERP docs/novexa-brain-kb003 existe em babc5358189fe3325ddfc7b920eb92745bedcabb
e contém instruções atualizadas. Isso é distinto do repositório Vault:
novexa-brain está no checkout local docs/discovery-night-001-loja-imagens,
HEAD f735c46, e seu origin/main é 318f1cd. O Vault tem modificações locais em
Home, estado, protocolo e notas PROD/SITE, além do arquivo BUG-EST-001 não
rastreado. Os outros arquivos foram preservados.

O OpenSpec prod-img-001 permanece ativo, sem arquivamento antes da integração.
Os requisitos delta foram sincronizados com produto-cadastro. `openspec validate
--specs --strict` passou em 4/4 especificações; `openspec validate prod-img-001
--strict` considerou a change válida e emitiu apenas INFO: o arquivamento
recusaria a inclusão duplicada de Compatibilidade da imagem principal e
listagens porque o requisito ADDED já está sincronizado na spec principal. A
change fica ativa e não foi arquivada nesta tarefa. A decisão de URLs segue
separada e pendente em
openspec/changes/prod-img-001/decisions/PO-URL-REVOCATION.md. site-img-001
permanece proposta futura, sem implementação nesta tarefa.

## 9. Parecer individual

| Frente | Parecer |
| --- | --- |
| Homologação local sintética | GO; a evidência local existente permanece válida para o escopo testado. |
| Início de SITE-IMG-001 | GO para desenvolvimento do consumidor contra o contrato e mocks; NO-GO para integração online até fechar dependências ERP/OCI e esclarecer expiresAt nulo legado. |
| Integração da branch ERP | NO-GO até incorporar a origin/main eff40463 em worktree autorizado, reservar V86 e validar a composição integrada, coordenando as alterações sobre imagens. |
| Homologação OCI | NO-GO; falta ambiente isolado, identidade OCI autorizada e execução real. Usar o roteiro da seção 4. |
| Publicação | NO-GO; V86 sem reserva, OCI não testado, decisão PO de URLs pendente. Produção não foi alterada e a publicação atualmente confirmada é 0.4.1/V85. |

Próxima ação: integrador reservar V86 e disponibilizar OCI de teste isolado;
PO decidir a política de URLs com os limites e casos legados deste relatório.

## Addendum PROD-IMG-002 — decisão posterior do PO

Em 10/12/2026, o PO aprovou expressamente PO-IMG-01 a PO-IMG-07, substituindo a pendência de URLs registrada acima. A resolução está em `openspec/changes/prod-img-002-galeria-seguranca/decisions/PO-IMG-01-07.md`. A PROD-IMG-002 implementa o teto de 900 segundos, cache privado limitado à validade restante, revalidação da emissão pública e retirada emergencial auditada. A homologação final continua NO-GO até confirmação oficial da V86, ensaio com o artefato exato 0.4.1 sobre V86 e ambiente OCI isolado autorizado.
