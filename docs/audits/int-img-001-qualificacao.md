# INT-IMG-001 — Integração e qualificação da galeria

**Data:** 2026-12-11
**Estado:** qualificação local concluída; integração ERP e publicação ainda bloqueadas.
**Produção preservada:** 0.4.1 / PostgreSQL 17.6 / Flyway V85.

## 1. Parecer executivo

A composição local das alterações PROD-IMG-001 e PROD-IMG-002 foi qualificada em uma worktree independente. A migration candidata V86 foi endurecida com serialização por produto e compatibilidade bidirecional com `imagem_path`. Os testes reais em PostgreSQL 17.6 passaram duas vezes, e o artefato JAR 0.4.1 cujo hash corresponde ao manifesto iniciou sobre V86, permaneceu saudável durante o ciclo observado do scheduler legado e não alterou as referências sintéticas.

**Parecer geral:** GO para a composição e revisão técnica local; NO-GO para integração na main, homologação OCI real, rollback operacional completo e publicação. A V86 continua sem reserva oficial, não havia identidade/bucket OCI de homologação e o ensaio não incluiu bytes reais. A mudança de V86 permanece somente nesta branch isolada.

## 2. Branches e base efetiva

| Referência | Estado observado |
|---|---|
| Produção | 0.4.1, V85, PostgreSQL 17.6; sem alteração nesta tarefa |
| `origin/main` | `eff40463bd1c847010504de8b92959b228b4d77a`, confirmado por `git ls-remote origin refs/heads/main` |
| Branch base da composição | `integration/prod-img-galeria`, inicialmente `bc335f983f0f30f1749915ba327c4d7599750f1d` |
| PROD-IMG-001 | `feat/prod-img-001-galeria` em `de6f15df80d45336d3c8fc197f8e97fd1128df6e` |
| PROD-IMG-002 | `feat/prod-img-002-seguranca-galeria` em `241253543b1f4b1715afdcddac8955d3dd302317` |
| Composição anterior | merge local `bc335f98`; nenhuma branch fonte foi alterada |

A consulta específica da main teve sucesso. A enumeração ampla de heads remotos falhou por indisponibilidade intermitente de GitHub na porta 443. As branches/trabalhos locais relevantes foram preservados. Nenhuma reserva oficial de V86 foi localizada; portanto, a confirmação de colisão remota além da main permanece pendente com o integrador.

## 3. V86 e consistência da galeria

A main confirmada está em V85. As referências locais consultadas não mostraram uma segunda migration V86. A reserva oficial, o responsável e o checksum reservado não aparecem nos registros disponíveis. A migration não foi renumerada nem publicada; esta branch contém uma **alteração candidata provisória** para poder qualificar PO-IMG-06.
O SHA-256 da migration candidata nesta revisão é `E2FF92C9E02623654EA10E027665C17C1B398099EB8D432AD2E3BEB76CE15C8F`. Esse hash identifica o arquivo local a ser revisado; não representa reserva ou checksum oficial do integrador.

V86 candidata agora:

- bloqueia escritores legados de produto durante o backfill com `LOCK TABLE produtos IN SHARE ROW EXCLUSIVE MODE`;
- adquire lock `FOR UPDATE` na linha do produto antes de qualquer `INSERT`, `UPDATE` ou `DELETE` em `produto_imagem`;
- impede transferir uma imagem entre produtos ou empresas, mantendo uma ordem de lock por produto;
- mantém constraints diferíveis de posição 0–2, unicidade e contiguidade;
- sincroniza gravações legadas de `produtos.imagem_path` para a galeria e gravações diretas da galeria de volta para `imagem_path`;
- promove a primeira complementar ao limpar a principal e preserva a cascata de exclusão do produto.

O protocolo reduz a dependência de locks da aplicação e protege escritores SQL diretos. A alteração continua sujeita a revisão e reserva formal antes de qualquer integração. A estratégia não promete atomicidade com o Object Storage: a fila de limpeza e a reconciliação permanecem mecanismos de compensação.

## 4. PostgreSQL 17.6 e concorrência

Ambiente: Docker local descartável `novexa-int-img-001-pg176-20261210`, imagem PostgreSQL 17.6, porta publicada apenas em `127.0.0.1:55436`, volume isolado, credenciais sintéticas. Bancos de teste: `novexa_gallery` e `novexa_rollback_final`. Nenhuma conexão de produção foi usada.

`ProductionPostgresTest` passou **5/5 testes em duas execuções independentes**, com V1–V86 aplicada pelo Flyway em schema de teste e PostgreSQL reportando versão 17.6. Os testes usam conexões JDBC distintas e transações concorrentes reais. Cobertura demonstrada:

- inclusão simultânea e bloqueio da quarta imagem (`SQLSTATE 23514`);
- promoções/ordenações simultâneas;
- substituições simultâneas em imagens principal e complementar;
- remoções simultâneas e ordem contígua;
- sincronização de `imagem_path` com posição zero;
- escritor legado de `imagem_path`, substituição e remoção da principal com promoção;
- referência entre empresas rejeitada (`SQLSTATE 23503`);
- backfill da referência existente e exclusão em cascata.

Não houve deadlock nem inconsistência final nos cenários exercitados. Os testes não exercitam concorrência com bytes reais nem uma fila de exclusão com objetos em OCI; os testes unitários de limpeza aprovados cobrem a retenção de referências no nível do serviço.

## 5. Retirada emergencial e compatibilidade pública

Os testes de controlador/serviço de retirada aprovados mantêm `204` quando o ERP bloqueia uma origem sob seu controle e `202` quando a origem Supabase ainda exige ação externa. Foi adicionado log de aviso após commit para `202`, com ID da auditoria, empresa, produto e imagem, indicando que o ERP bloqueou emissões/leituras e que a retirada na origem ainda precisa de acompanhamento. A auditoria persistida continua sendo a fonte rastreável.

O contrato CONTRACT READY não foi modificado. A API pública continua aditiva, com principal, complementares ordenadas, ausência de imagens, `expiresAt` e compatibilidade legada. Testes públicos focados passaram. O agente SITE-IMG-001 pode continuar contra os mocks/contrato. A integração online depende da integração ERP futura.

Nenhum fonte do Site-Loja ou da UX-LOJA-001 foi alterado. O componente compartilhado de edição é `frontend/src/pages/Produtos/ProdutoForm.tsx`; a galeria encapsulada está em `frontend/src/pages/Produtos/ProdutoGaleria.tsx` e o cliente em `frontend/src/services/produtoService.ts`. A UX-LOJA-001 deve continuar em branch/worktree independente, concentrando mudanças nos componentes/serviços de imagem e coordenando qualquer alteração inevitável em `ProdutoForm.tsx`.

## 6. Regressões de frontend

Na base publicada `eff40463`, `npm test` executou 862 testes: **854 passaram, 3 falharam e 5 foram ignorados**. A execução candidata focada reproduziu as mesmas três falhas, classificadas como preexistentes:

| Teste | Classificação | Evidência |
|---|---|---|
| `tests/minha-loja-virtual.test.mjs:520` — `.trim` em valor `undefined` | Preexistente | Reproduzida na base e no candidato |
| `tests/produto-fornecedor.test.mjs:201` — rótulo de saldo esperado difere do formulário | Preexistente | Reproduzida na base e no candidato |
| `tests/produto-fornecedor.test.mjs:422` — timeout de layout fornecedor | Preexistente | Reproduzida na base e no candidato |
| Duas falhas restantes do agregado PROD-IMG-002 | Não classificáveis | O relatório anterior preservou apenas contagens, sem nomes/logs para repetir os casos exatos |

O teste candidato `tests/entrada-mercadoria.test.mjs` falhou inicialmente porque seu mock não respondia ao novo `GET /produtos/55/imagens`. O mock foi atualizado para a resposta vazia do contrato e o arquivo passou **39/39**. Não foi corrigido nenhum problema independente. A execução integral do candidato foi concluída posteriormente; veja o adendo de 2026-12-11 ao final deste relatório.

A suíte backend completa de PROD-IMG-002 continua referenciada no relatório anterior: 3.350 testes, duas falhas conhecidas de barreira em `EstoqueConcorrenciaTest`, zero erros e 1.264 ignorados. Não foi repetida integralmente nesta tarefa; estes limites não são apresentados como teste novo.

## 7. Build, lint, navegador e consumo

- Build frontend candidato: aprovado.
- Lint frontend: zero erros; duas advertências já existentes de React Hook Form em `ConfiguracaoFormaPagamentoForm.tsx` e `ContaBancariaForm.tsx`.
- `produto-imagem-browser.test.mjs`: **8/8**, Chromium e WebKit.
- Playwright galeria candidata: **9/9**, incluindo inclusão até três, quarta bloqueada, promoção/ordenação/remoção, substituição, retry individual, duplicação sem imagens e capturas desktop/mobile em temas claro/escuro.
- Playwright contra a base sem galeria: 2 testes passaram e 7 cenários de galeria falharam pela ausência esperada da funcionalidade. A medição e a duplicação passaram.

Cinco navegações com API mockada produziram estas medianas de interação (não são medições de rede real nem backend):

| Etapa | Base | Candidato | Requisições de galeria |
|---|---:|---:|---|
| Listagem | 601 ms | 581 ms | `GET /produtos/42/imagens`: 0 em ambos |
| Abrir edição | 222 ms | 239 ms | base: 0; candidato: 1 `GET /produtos/42/imagens` |

O candidato adicionou uma consulta de galeria somente ao abrir a edição; não houve carregamento de complementares na listagem. Evidências JSON e capturas estão em `frontend/artifacts/prod-img-001/`.

## 8. Artefato 0.4.1 e rollback

O manifesto publicado em `docs/deploy/RELEASE_MANIFEST_0.4.1.json` identifica o JAR por SHA-256 `ebf4fb7deed816ef59e379b744aefa0360dba7f935bd7f5b1c56228e11f5a3e8`, revisão `640b97b0d9cb5c1047beaf887653de5420c6a288`, imagem `novexa-api:0.4.1-640b97b0` e digest `sha256:1b6239a0f97bca349137a9fbedf271085002c7196ac33fcbe8fddbf9cf126e44`. O JAR local usado no ensaio corresponde exatamente ao hash do manifesto. A imagem de container local tinha digest diferente (`sha256:fd4d300aa0ddf66000948b95d5236b4005d34db555d673675fb8e9b2d6d4754a`); por isso, foi executado o JAR exato diretamente, sem afirmar equivalência do container/empacotamento de deployment.

Procedimento ensaiado em banco sintético novo:

1. JAR 0.4.1 aplicou V1–V85 e passou readiness.
2. Foram inseridos produtos sintéticos sem imagem e com imagem principal legada; o candidato aplicou V86 e o backfill preservou os caminhos sem copiar objetos.
3. O backend candidato fez a migration, passou Hibernate validation/readiness e os casos sintéticos exercitaram uma a três imagens, troca pela coluna legada e promoção após remoção.
4. As escritas foram congeladas e a fila `produto_imagem_limpeza_pendente` foi verificada vazia. O JAR exato 0.4.1 iniciou sobre V86; Flyway registrou que schema 86 é mais novo que a migration 85 disponível e não executou downgrade. Hibernate validation e readiness HTTP 200 passaram.
5. O processo legado permaneceu ativo por 145 segundos, acima do intervalo padrão de 60 s do scheduler. V86, cinco referências sintéticas e `imagem_path` permaneceram inalterados; a fila permaneceu vazia. O candidato novo foi reiniciado e voltou `UP` com os mesmos registros.

**Limite importante:** os caminhos eram strings sintéticas, sem bytes em OCI. O scheduler legado não consulta `produto_imagem`; se uma fila real contiver um caminho complementar que não esteja em `imagem_path`, ele pode remover um objeto ainda usado. Portanto, o procedimento operacional deve congelar escritas, drenar/verificar a fila vazia antes da troca e abortar se a fila/limpeza não puder ser controlada. O ensaio prova compatibilidade de schema e referência; não prova preservação de bytes, CRUD autenticado completo nem segurança de deployment real. Rollback operacional completo segue NO-GO.

## 9. OCI e custo indicativo

Não existe configuração OCI local (`~/.oci` ou credenciais de ambiente), identidade autorizada ou bucket isolado. OCI não foi acessado, nenhum recurso faturável foi provisionado e nenhum bucket/objeto produtivo foi usado.

Requisitos para autorização/provisionamento: compartment não produtivo, bucket exclusivo e claramente nomeado, identidade do runtime por instance principal/dynamic group (sem chaves locais), policy limitada a objetos naquele bucket, storage prefix exclusivo de teste, quotas/alertas, arquivos sintéticos com checksum, teste de falha/retry/concorrência, reconciliação de órfãos e encerramento revogando policy/identity e removendo bucket após aprovação. A policy deve limitar `target.bucket.name`; permissões de exclusão ficam restritas ao runtime de homologação e responsáveis autorizados, conforme as [diretrizes de segurança do Object Storage](https://docs.oracle.com/en-us/iaas/Content/Security/Reference/objectstorage_security.htm) e [referência de policy](https://docs.oracle.com/en-us/iaas/Content/Identity/policyreference/objectstoragepolicyreference.htm).

Como referência de custo, a página atual de preços OCI lista Object Storage em US$ 0,0334203 por GB-mês e requests em US$ 0,00445604 por 10.000 requests. Um cenário ilustrativo de 100 GB-mês e 100.000 requests fica em torno de **US$ 3,39/mês**, sem impostos, saída de dados, compute, diferenças regionais ou créditos. A lista global em PDF apresenta free tier para 10 GB e 50.000 requests; confirmar região/tenancy e usar o OCI Cost Estimator antes de provisionar, pois preços e créditos dependem da conta. Fontes: [preços OCI atuais](https://www.oracle.com/cloud/iaas-paas/) e [lista global de preços de 12/03/2026](https://www.oracle.com/pl/a/ocom/docs/corporate/pricing/oracle-paas-and-iaas-global-price-list.pdf#page=71).

## 10. OpenSpec, Brain e artefatos

- `openspec/changes/prod-img-002-galeria-seguranca/` foi sincronizada com a migration provisória, concorrência PostgreSQL, rollback JAR e limites de OCI.
- `openspec/changes/int-img-001-integration-qualification/` registra escopo, decisões técnicas, tarefas concluídas e bloqueios. `skip_specs: true` evita duplicar requisitos de produto já cobertos por PROD-IMG-001/002.
- As duas changes passaram `openspec validate --strict`.
- A demanda INT-IMG-001 foi criada no Novexa Brain como registro de status/relacionamentos. O branch/HEAD do Brain é distinto do ERP; detalhes e estado final serão registrados no relatório do trabalho.
- Alterações simultâneas em `docs/audits/assets/loja-virtual-redesign/` foram preservadas e não incluídas nesta tarefa.

## 11. Testes executados

| Área | Resultado |
|---|---|
| Backend direcionado de assinatura, retirada, limpeza, catálogo e controladores | 38 testes, 0 falhas/erros, 1 ignorado |
| Backend Maven Wrapper `-DskipTests package` | BUILD SUCCESS; compilou backend, testes e gerou JAR candidato |
| PostgreSQL 17.6 `ProductionPostgresTest` | 5/5 em duas execuções |
| Migration V86 | Aplicada de V85 em PostgreSQL 17.6 isolado; Flyway registrou versão 86 |
| Backend completo | Não repetido; ver regressões baseline registradas acima |
| Frontend image browser | 8/8 |
| Playwright galeria | candidato 9/9; base 2/9 com 7 cenários ausentes pela falta da galeria |
| Frontend build | Aprovado; também executado pelo `pretest` da suíte completa |
| Frontend `npm test` full | Base 862/854/3/5; candidato 862/853/4/5; ver classificação no adendo |
| Frontend lint | Aprovado com 2 advertências preexistentes |
| OpenSpec strict | PROD-IMG-002 e INT-IMG-001 válidas |
| `git diff --check` | Aprovado; avisos apenas de conversao LF/CRLF nos JSON de medicao, sem erro de whitespace |

## 12. Decisões e recomendações ao integrador

As sete decisões PO-IMG-01 a PO-IMG-07 permanecem aprovadas e implementadas nas branches compostas. O contrato e os limites assinados/cache não foram alterados nesta tarefa. A homologação prova comportamento com os testes sintéticos descritos, não OCI real.

| Frente | Parecer | Condição/limite |
|---|---|---|
| Integração ERP na main | **NO-GO** | Registrar reserva/revisão de V86 e repetir composição contra a main no momento da integração; nenhum merge/push foi feito |
| Desenvolvimento Site-Loja contra contrato/mocks | **GO** | CONTRACT READY permanece estável; não modifica esta branch ERP |
| Integração online Site-Loja | **NO-GO** | Requer integração ERP, ambiente e teste do serviço online |
| Homologação OCI real | **NO-GO** | Falta bucket/identity isolados e autorização específica |
| Rollback operacional completo | **NO-GO** | Compatibilidade JAR/schema sintética passou; objetos reais e suspensão controlada da limpeza não foram provados |
| Publicação | **NO-GO** | Requer reserva V86, OCI, rollback completo e aprovação final do PO |

Próxima sequência recomendada: reservar oficialmente V86; revisar o diff da migration e o checksum; provisionar OCI isolado com mínimo privilégio; executar o roteiro com bytes sintéticos e concorrência; repetir rollback exato 0.4.1 com objetos; então atualizar parecer técnico para o integrador e PO. Não executar a publicação a partir desta branch.

## Adendo — suíte frontend completa — 2026-12-11

- `npm test` na composição candidata executou **862 testes: 853 passaram, 4 falharam e 5 foram ignorados** (duração aproximada de 16m54s). O `pretest` também compilou o frontend com sucesso.
- Comparação disponível na base publicada `eff40463`: **862 testes, 854 passaram, 3 falharam e 5 foram ignorados**. As três falhas coincidentes são preexistentes:
  - `tests/minha-loja-virtual.test.mjs` — edição da Loja Virtual recebe exceção `.trim` em valor `undefined` no `ProdutoForm`.
  - `tests/produto-fornecedor.test.mjs:201` — teste espera o rótulo antigo `Saldo atual:`; a interface já exibe `Saldo após cadastro:`.
  - `tests/produto-fornecedor.test.mjs:422` — timeout no cenário de fornecedor e layout responsivo.
- A quarta falha ocorreu em `tests/categorias-produtos.test.mjs:64` somente durante a suíte paralela. A repetição isolada no candidato passou **7/7**; classificada como **instabilidade do teste sob concorrência**, sem alteração de código nessa área. A execução full da base não registrou essa falha.
- O relatório P2 mencionava cinco falhas, mas os dois casos excedentes não tinham identificadores reproduzíveis anexados. Nas execuções comparáveis atuais não apareceram como falhas adicionais; permanecem sem classificação histórica conclusiva.
- `tests/entrada-mercadoria.test.mjs` passou 39/39 após correção do mock de galeria. Os oito testes Chromium/WebKit e o Playwright da galeria passaram 8/8 e 9/9, respectivamente.
- Nenhuma das quatro falhas candidatas é regressão confirmada da galeria. A diferença de uma falha entre as suítes completas é explicada pela instabilidade isolada de categorias.
- Commit local de implementação/testes/evidências: `249e67e88ec5015b9e9d808b465e728b68a9e221` na branch `integration/prod-img-galeria`. Este relatório e OpenSpec são consolidados no commit documental local subsequente; nenhum push/merge/deploy foi executado.

## Complementação — reserva, OCI e rollback — 2026-12-11

### Reserva local da migration V86

- Revalidação do GitHub: `origin/main` em `eff40463bd1c847010504de8b92959b228b4d77a`; 15 branches remotas consultadas, nenhuma contém migration V86 ou superior. As buscas por issues/PRs de reserva V86 não localizaram conflito. O manifesto publicado continua em 0.4.1/V85.
- Há quatro refs locais com a linhagem V86 da galeria; três conservam o arquivo anterior e a branch de integração contém a candidata endurecida. Não há migration concorrente de outro escopo. A migration não foi renumerada nem alterada nesta complementação.
- Com a delegação do PO nesta tarefa e a autoridade de integração confirmada, a reserva técnica local de V86 fica atribuída à galeria PROD-IMG-001/002 na branch `integration/prod-img-galeria`. Ela permanece local a esta worktree; não foi sincronizada ou publicada remotamente.
- Identidade da candidata: `backend/novexa-api/src/main/resources/db/migration/V86__galeria_imagens_produto.sql`; SHA-256 `E2FF92C9E02623654EA10E027665C17C1B398099EB8D432AD2E3BEB76CE15C8F`. O valor `37fefd3c` citado anteriormente é o prefixo do commit que registrou o checksum, não o SHA-256 da migration. Esta distinção resolve a divergência documental.

### Homologação OCI econômica

Não há CLI OCI, configuração local ou credenciais OCI no ambiente. Não foi possível consultar créditos/quota da tenancy e nenhum recurso foi criado. Para uma execução pequena, usar 10 produtos sintéticos × 3 imagens de até 2 MiB (60 MiB base), limite operacional de 100 MB e aproximadamente 1.000 chamadas; verificar primeiro se o crédito/quota gratuita e a região têm capacidade. A preços públicos consultados, 0,1 GB-mês mais 1.000 requests ficam perto de US$ 0,0038, sem egress, compute, impostos ou variação regional. Dentro da franquia disponível o consumo pode ficar coberto; isso precisa ser confirmado pelo PO no Console/Cost Estimator.

Procedimento proposto: (1) aprovar um compartment não produtivo e confirmar orçamento/quota; (2) reutilizar somente compute não produtivo já isolado — se não existir, obter autorização de custo antes de criar; (3) criar bucket privado Standard exclusivo, por exemplo `novexa-img-hml-20261211`, sem acesso público; (4) incluir somente o OCID dessa instância em um dynamic group com regra `All {instance.id = '<instance_ocid>'}`; (5) conceder acesso somente aos objetos desse bucket, sem permissão de administrar buckets; (6) configurar região, namespace e bucket pelo ambiente, mantendo instance principals; (7) registrar checksums, manter os dados sintéticos abaixo do limite e monitorar custo; (8) apagar os objetos e o bucket após reconciliar referências, revogando policy/dynamic group na sequência aprovada. O backend atual usa instance principals fora do perfil `local`, portanto execução OCI requer runtime OCI autorizado. Não usar bucket, compute, policy ou credenciais produtivos.

Policy temporária de teste, criada no compartment não produtivo pelo administrador de IAM: `Allow dynamic-group <GaleriaHmlRuntime> to manage objects in compartment <GaleriaHml> where all {target.bucket.name = 'novexa-img-hml-20261211', any {request.permission = 'OBJECT_CREATE', request.permission = 'OBJECT_READ', request.permission = 'OBJECT_INSPECT', request.permission = 'OBJECT_DELETE'}}`. Ela permite o CRUD necessário somente no bucket exclusivo. Durante o rollback, substituir pelo fence `Allow dynamic-group <GaleriaHmlRuntime> to manage objects in compartment <GaleriaHml> where all {target.bucket.name = 'novexa-img-hml-20261211', request.permission != 'OBJECT_DELETE', request.permission != 'OBJECT_VERSION_DELETE'}`. Como as permissões OCI são aditivas, verificar antes que outra policy não conceda delete ao mesmo principal; validar leitura permitida e exclusão negada antes do JAR antigo. Após reativar o backend novo, restaurar a policy de teste somente para limpeza autorizada e removê-la ao encerrar.

### Rollback e imagem publicada

O ensaio aceito com o JAR exato 0.4.1 permanece válido nos limites já registrados: compatibilidade de schema, readiness e referências sintéticas. A release GitHub não contém assets; o digest da imagem no manifesto (`sha256:1b6239a0...126e44`) não corresponde à imagem local (`sha256:fd4d300a...d4754a`). A disponibilidade do digest exato em registry não foi confirmada; não foi usado acesso ou credencial de produção. O JAR com SHA-256 do manifesto continua sendo a única evidência exata disponível.

Para o ensaio OCI futuro, antes de iniciar o JAR legado: bloquear no gateway as rotas de escrita de imagens/produto e drenar requisições; comprovar que não restam escritores; conferir a fila `produto_imagem_limpeza_pendente`; em policy exclusiva da identidade de homologação, retirar `OBJECT_DELETE` preservando leitura e verificar que uma exclusão de objeto sintético é negada enquanto leitura funciona. O scheduler legado executa `reprocessarPendentes` periodicamente; ao receber erro de storage, o código registra retry e mantém a tarefa, de modo que o bloqueio no IAM preserva bytes mesmo que o scheduler rode. Confirmar ausência de qualquer outra policy que conceda delete. Manter V86; comparar referências, contagem e SHA-256 dos bytes antes/depois; abortar se o freeze, o deny de delete, a fila ou os checksums não puderem ser demonstrados. Após o rollback, iniciar o backend novo, conferir as mesmas referências/checksums e só então restaurar permissões/rotas conforme plano aprovado. A proposta descreve controle para ambiente isolado e não autoriza mudança IAM ou teste produtivo.

### Regressões e próxima qualificação

As três falhas frontend coincidentes na base publicada e na candidata continuam registradas como preexistentes; a falha de paginação de categorias permanece instabilidade, pois passou isolada 7/7 e não prova ausência definitiva de regressão. A exceção `.trim` de Minha Loja Virtual fica vinculada à investigação de UX-LOJA-001, fora desta integração. Executar as suítes completas novamente somente após consolidar a branch contra a base de integração autorizada; não repetir agora os resultados já aceitos.

OCI real, bytes, rollback operacional completo e publicação continuam **NO-GO**. A reserva V86 está registrada localmente; sua sincronização ao registro compartilhado e qualquer merge/push requerem aprovação correspondente. Produção permanece 0.4.1/V85.
