# PROD-IMG-002 — Qualificação técnica e segurança da galeria

Data da qualificação: 2026-12-10

Estado: implementação na branch local; produção permanece em 0.4.1/V85.

## 1. Resumo executivo e parecer

Foram implementados o teto backend de 900 segundos para URLs ERP assinadas, o cache privado limitado à validade restante, revalidação de publicação/loja/elegibilidade antes de reutilizar snapshots públicos, retirada emergencial auditada, proteção de escritores de imagem por lock de produto e contenção da limpeza de objetos referenciados. O JSON CONTRACT READY e as referências Supabase com `expiresAt: null` foram preservados.

Após o ajuste final de expiração do snapshot legado, o conjunto focado passou com 143 testes. Depois da distinção HTTP para retirada Supabase, o regression set final dos caminhos alterados passou com 73 testes, zero falhas/erros/skips, incluindo `204` para origem controlada pelo ERP e `202` para origem externa. As contagens se sobrepõem. A suíte backend completa sobre o estado final executou 3.350 testes: duas falhas preexistentes de `EstoqueConcorrenciaTest`, zero erros e 1.264 ignorados. Frontend não foi alterado; build e lint passaram, e `npm test` apresentou cinco falhas e cinco skips fora dos arquivos alterados. PostgreSQL 17.6 para concorrência, artefato exato 0.4.1 para rollback, reserva formal V86 e OCI isolada não estão disponíveis.

**Parecer atual: NO-GO para integração ERP e publicação.** O código e contrato permitem que SITE-IMG-001 prossiga contra mocks; integração online, qualificação de rollback e OCI permanecem bloqueadas pelas dependências indicadas neste relatório.

## 2. Estado inicial e final das branches

- Worktree exclusiva: `.worktrees/feat-prod-img-002-seguranca-galeria`.
- Branch: `feat/prod-img-002-seguranca-galeria`.
- Base inicial/implementação da PROD-IMG-001: `de6f15df80d45336d3c8fc197f8e97fd1128df6e`.
- A branch `feat/prod-img-001-galeria` foi observada no mesmo HEAD e não foi editada.
- `origin/main` local: `eff40463bd1c847010504de8b92959b228b4d77a`; `merge-base` `f2c4c72de573753af09f2974af4ce456de21d4d6`; divergência observada 3 commits de cada lado.
- `git ls-remote origin refs/heads/main` não conseguiu conectar ao GitHub por rede indisponível. Portanto, `eff40463` é a referência remota local revalidada, não uma confirmação online feita neste encerramento.
- Worktrees simultâneas foram listadas. A worktree `fix/oci-public-catalog-compat` (`bdebee531682d2247e844498f5772868026cbf98`) está suja em oito arquivos e sobrepõe `CatalogoPublicoLojaService` e testes de publicação; ela não foi editada. O worktree raiz `preserve/main-local-20261130` (`6d299eb6c1d73e26106a7501add0f7e30fc612e8`) também está sujo em várias áreas; foi preservado. As demais worktrees foram preservadas.
- Estado final das alterações e commit local deve ser lido junto ao `git status` e ao commit apontado na entrega. Arquivos não rastreados de `docs/audits/assets/` foram preservados e excluídos do stage por não pertencerem à tarefa.

## 3. Base efetivamente utilizada

Implementação herdada: PROD-IMG-001 em `de6f15df`. Referências operacionais: publicação 0.4.1 (`640b97b0d9cb5c1047beaf887653de5420c6a288`), manifesto atualizado em `origin/main` `eff40463`, PostgreSQL 17.6 e Flyway V85. O schema local candidato contém `V86__galeria_imagens_produto.sql`; a V86 não foi alterada nesta tarefa.

O checkout trabalha em projeto identificado como `novexa-api 0.4.0`, mas o manifesto confirma a release produtiva 0.4.1. Essa diferença é relevante: o ensaio obrigatório exige o artefato binário exato publicado, e não uma recompilação da branch.

## 4. Alterações implementadas e justificativa

- Signer verifica TTL configurado (1–900 s), validade, tenant, produto, caminho WebP e HMAC; a URL da galeria vincula também o UUID da imagem.
- Bytes usam `private, max-age=min(300, validade restante)`; abaixo de um segundo usam `private, no-store`. Erros das rotas de imagem e catálogos públicos recebem `no-store`.
- Consultas públicas exigem revalidação HTTP, com `max-age=0, must-revalidate`; snapshots internos revalidam loja, empresa, publicação, elegibilidade, caminho atual da imagem e retirada antes de responder.
- Snapshots do catálogo legado vencem no menor prazo entre os 60 segundos internos e a expiração mais próxima das URLs assinadas de principal. URLs legadas sem assinatura seguem seu próprio contrato e não ganham data fictícia.
- Criado endpoint administrativo de retirada emergencial, restrito a ADMIN/GERENTE, com motivo obrigatório e registro na auditoria existente; a chave é empresa + produto + caminho exato do objeto.
- Upload/substituição/remoção pelo endpoint legado passam a usar lock do produto e sincronizam a posição principal com `imagem_path`, preservando complementares.
- Limpeza verifica referências no produto e na galeria sob o mesmo lock de produto e transação que cobre a exclusão remota; erros são mantidos na fila com retry. Exclusão OCI 404 é tratada idempotentemente.
- Controlador de bytes revalida a referência após o read do storage; uma substituição ocorrida durante a leitura resulta em 404 e não retorna os bytes obsoletos.
- Migration V86 e schema não foram alterados sem reserva pelo integrador. O trigger candidato valida estado final, mas não serializa escritores SQL concorrentes; isso segue explícito como gate para integração do schema.

## 5. Atendimento individual às decisões aprovadas pelo PO

| Decisão | Implementação / evidência | Estado |
| --- | --- | --- |
| PO-IMG-01 — teto 900 s | Configuração acima de 900 falha no startup; emissão usa TTL configurado; verificador recusa expiração futura acima do teto. Testes do signer cobrem limites e adulteração. | Implementado |
| PO-IMG-02 — cache até 300 s | `cachePrivadoMaxAge` calcula o menor entre 300 e segundos restantes; expirado/menos de um segundo não armazena. Testes HTTP e unitários direcionados passaram. | Implementado |
| PO-IMG-03 — expiração e emergência | Despublicação não revoga globalmente URLs já emitidas; novas emissões públicas revalidam autorização. Retirada específica registra marcador auditável, bloqueia emissores ERP e leituras futuras da origem. | Implementado; cópias previamente baixadas/cacheadas não são apagadas |
| PO-IMG-04 — Supabase | Caminhos legados continuam públicos sem expiração assinada; `expiresAt` permanece `null`. Plano de migração futura está na seção 9. Nenhum objeto produtivo foi copiado. | Compatibilidade preservada |
| PO-IMG-05 — multi-tenancy | Caminho assinado vincula tenant/produto; consultas públicas conferem loja/empresa/vínculo/publicação/elegibilidade; caches incluem empresa+loja e revalidam estado. Testes negativos de isolamento aprovados. URL pública legitimamente emitida continua compartilhável até expirar. | Testes sintéticos passaram; falta teste PostgreSQL/OCI real |
| PO-IMG-06 — concorrência | Escritores ERP conhecidos e limpeza serializam pelo lock pessimista da linha do produto; legacy `imagem_path` e posição 0 sincronizam na mesma transação. Trigger V86 não é suficiente para SQL concorrente independente. | Proteção dos writers da aplicação implementada; qualificação simultânea PG17.6 e proteção contra SQL fora do protocolo pendentes |
| PO-IMG-07 — rollback | Critério exige ensaio do artefato exato 0.4.1 sobre V86. Artefato e banco isolado compatível não estavam disponíveis. | Pendente; publicação NO-GO |

## 6. URLs assinadas, cache e revogação

O HMAC cobre empresa, produto, caminho, expiração e (na galeria) UUID da imagem. O backend também verifica que os UUIDs do caminho coincidam com o tenant/produto da referência carregada. Assinatura adulterada, parâmetro ou caminho trocado, assinatura vencida e assinatura de validade acima de 900 s são recusados antes de entregar bytes. TTL zero, negativo e acima de 900 falha na inicialização; valores de 1 a 900 continuam válidos.

As rotas de bytes são `GET /imagens/produtos/{empresaId}/{produtoId}` e `GET /imagens/produtos/galeria/{imagemId}`. A resposta de erro não fica cacheável. As rotas JSON públicas usam revalidação obrigatória; o snapshot interno de até 60 s não autoriza uma emissão por si só, pois loja, empresa, publicação, elegibilidade, referência e marcador emergencial são consultados novamente. O catálogo legado também expira antes se sua URL assinada principal tiver validade menor que 60 s; o teste de relógio controlado cobre essa renovação antecipada.

O cache privado não poderá manter bytes além da expiração assinada, desde que o consumidor respeite `Cache-Control`. Arquivos já baixados e caches que ignorem headers não podem ser apagados pelo ERP. A expiração natural de URL comum permite entrega até vencer, salvo substituição/remoção do caminho ou retirada emergencial. O bloqueio emergencial impede futuras respostas da origem ERP; não apaga cópias já obtidas. Uma URL pública Supabase emitida antes da migração é um link externo sem assinatura ERP e pode seguir acessível conforme as políticas do Supabase, independentemente do TTL de 900 s.

## 7. Multi-tenancy e publicação

Emissão pública reconsulta o UUID da loja ativa, empresa associada, registro de publicação e produto elegível no catálogo da própria loja. A chave do cache público contém empresa e loja. Emissões administrativas partem do tenant da autenticação; caminhos de objeto e imagens são vinculados à empresa e ao produto no backend. Identificadores conhecidos isoladamente não autorizam emitir links. Uma URL pública de imagem legitimamente emitida é bearer e pode ser compartilhada durante sua validade, conforme PO-IMG-05; isso não confere poder de emitir URLs em outro contexto.

Cobertura incluída: isolamento HTTP de produtos, publicação e elegibilidade, cache entre lojas/empresas e referências de imagem. Sem ambiente com dois tenants executando contra Oracle real, o teste de ponta a ponta OCI permanece pendente.

## 8. Concorrência e protocolo de locks

Mutação de galeria, endpoint legado de principal e retirada emergencial obtêm primeiro lock pessimista na linha do produto `(empresa, produto)` e depois leem/alteram a galeria. Limpeza adquire o mesmo lock antes de verificar `produtos.imagem_path` e `produto_imagem.objeto_path`, mantendo-o até a tentativa de exclusão remota. O protocolo serializa esses escritores autorizados na aplicação; evitar tomar locks de linhas de imagem antes do lock de produto reduz ciclos de deadlock. A fila de limpeza usa transação independente e repete falhas.

O teto de três posições e a unicidade diferível por posição protegem contra estado duplicado; a constraint de posições entre 0–2 impede posição fora do limite. Contudo, o trigger deferred de V86 apenas consulta o estado agregado e não serializa transações concorrentes independentes. Ele não é considerado uma garantia de banco suficiente para escritores SQL que contornem o lock da aplicação. Não alterar V86 sem reserva; o integrador deverá reservar a migration e decidir/qualificar o protocolo DB-level (lock explícito da linha `produtos`, mais verificação diferida e constraints). PostgreSQL local observado é 18.6 e o daemon Docker está inacessível; logo, a matriz simultânea obrigatória em PG 17.6 não foi executada. Não se declara prova de concorrência PG nesta entrega.

## 9. Supabase legado e plano de migração futura

Leitura legada reconhece somente referências Supabase no formato esperado para empresa/produto; não são convertidas pelo signer ERP e não recebem uma data artificial. A API continua `expiresAt: null` quando não existe expiração assinada. A origem pública legada não pode ser revogada pelo TTL do ERP.

Plano futuro, sem execução nesta tarefa:

1. Inventariar as referências no PostgreSQL, atribuindo cada URL/chave a empresa, produto e slot da galeria; classificar formato e apontar referências ambíguas/inválidas para revisão manual.
2. Gerar relatório imutável de contagem/tamanho por tenant, estimativa de bytes e custo OCI; excluir qualquer leitura de credenciais produtivas do procedimento.
3. Copiar por chave idempotente tenant/produto/imagem para bucket OCI isolado. Registrar job, estado, checksum SHA-256, comprimento, content-type, origem e destino; usar chave determinística ou índice idempotente para evitar duplicatas.
4. Retomar em `PENDENTE/FALHA/VALIDADO`, com tentativas limitadas e fila de erro recuperável; validar WebP, tamanho, checksum e isolamento de caminho antes de marcar o destino válido.
5. Fazer corte condicional da referência somente se a referência de origem ainda for a mesma, sob lock de produto; persistir auditoria de origem/destino e manter o objeto antigo durante janela de rollback.
6. Fazer rollback trocando a referência de volta por condição/versionamento, mantendo objeto OCI e Supabase; não remover origem até reconciliação integral, aprovação e janela de retenção expirada.
7. Acompanhar leituras, falhas, duplicatas, objetos órfãos e custo. URLs públicas Supabase previamente emitidas continuam acessíveis conforme controles externos até serem removidas no próprio Supabase; esta migração não promete revogação retroativa.

Riscos: custo de leitura/egress e armazenamento duplicado; dados órfãos em falhas entre copy e update; URLs legadas sem controle de expiração; variação/ausência de checksum na API de origem; migração parcial. A estratégia de retomar por estado, validar checksum e não apagar origem no mesmo corte reduz o impacto sem sugerir atomicidade distribuída.

## 10. PostgreSQL e Object Storage

PostgreSQL e OCI não participam de transação atômica comum. O fluxo cria o objeto com chave nova e única; se a gravação DB falhar, a compensação cria/usa a fila durável para limpeza. Falha em upload remoto tenta exclusão compensatória e agenda retry quando necessário. Substituição e remoção preservam a referência anterior até commit; após commit, o objeto antigo é limpo somente depois de verificar todas as referências, sob lock. Delete OCI 404 é idempotente; timeout/erro mantém a tarefa e agenda nova tentativa.

Se o estado DB ou storage for ambíguo, a referência e o objeto são preservados até reconciliação. A operação de limpeza mantém um lock/transaction aberto durante a chamada remota para não permitir que um writer autorizado crie referência entre a verificação e o delete; trade-off: transação mais longa e contenção durante falhas OCI. O teste unitário usa mocks e não prova comportamento OCI real, resiliência de credenciais ou política de bucket. Objetos compartilhados são protegidos por consulta global de referência em ambos os campos. Não se afirma atomicidade distribuída.

## 11. Migration V86

V86 continua candidata. A busca nos refs locais acessíveis encontrou o arquivo `V86__galeria_imagens_produto.sql` na branch PROD-IMG-001; `origin/main` local ainda está em V85; não houve confirmação oficial de reserva. A consulta online foi bloqueada por indisponibilidade de rede. Foi solicitada confirmação ao integrador, sem resposta disponível ao fechar este relatório. A branch não foi renumerada e a migration não foi editada.

O arquivo atual preserva o caminho legado no backfill sem reupload, tem FK composta produto+empresa, posições 0–2, unicidade diferível por produto/posição e trigger deferred para contiguidade. A trigger, por si só, não serializa transações. Antes de integrar V86, o integrador deve reservar o número, definir o lock DB-level e executar backfill/restrições/rollback e concorrência no PostgreSQL 17.6 isolado. O qualification histórica da PROD-IMG-001 da migration original não prova o novo ensaio concorrente solicitado pela PROD-IMG-002.

## 12. Homologação Oracle Object Storage

**Situação: NO-GO; não foi encontrado bucket/identidade de testes autorizados nem configuração isolada `OCI_OBJECT_STORAGE_IT`. Nenhuma credencial, bucket ou objeto produtivo foi utilizado.** O teste unitário Oracle usa cliente mock e não é homologação OCI.

Roteiro reproduzível, após provisionamento explícito do integrador: (a) conferir conta/compartment, bucket vazio dedicado, região/namespace e principal de teste com permissões mínimas de object read/write/delete somente nesse bucket; não imprimir chaves em logs; (b) com empresa/produto sintéticos e autenticação de teste, chamar `POST /produtos/{produtoId}/imagens` com `arquivo` multipart uma, duas e três vezes; validar caminho tenant/produto, tamanho e bytes por `GET /produtos/{produtoId}/imagens`; confirmar quarta inclusão retorna conflito; (c) usar `PATCH /produtos/{produtoId}/imagens/{imagemId}/principal`, `PATCH /produtos/{produtoId}/imagens/{imagemId}/posicao?posicao=1|2`, `PUT /produtos/{produtoId}/imagens/{imagemId}` com arquivo multipart e `DELETE /produtos/{produtoId}/imagens/{imagemId}`, conferindo ordem e `imagem_path` após cada commit; (d) tentar quarta inclusão simultânea com dois clientes autenticados; (e) interromper após upload e antes/depois do commit, provocar falha parcial e timeout, observar compensação/fila e retomar; (f) repetir delete/404 e garantir que objeto ainda referenciado não seja removido; (g) pedir URLs, testar expiração e `Cache-Control` de assinatura recém-emitida e quase expirada; (h) retirar emergencialmente por `POST /produtos/{produtoId}/imagens/{imagemId}/retirada-emergencial` com motivo, provar que não há URL nova e URL ERP antiga recebe 404; (i) executar inclusão simultânea e limpeza simultânea de chaves distintas; (j) tentar trocar IDs/empresa/loja e validar negação; (k) reconciliar objetos órfãos e referências via inventário antes de limpar; (l) apagar somente os dados sintéticos e confirmar que o bucket volta ao estado inicial. URLs diretas Supabase antigas requerem ação de retirada na própria origem e não devem ser declaradas revogadas pelo teste ERP.

Gate de entrada OCI: credencial temporária de identidade não produtiva, bucket isolado sem objetos de cliente, permissões mínimas aprovadas, autorização de custo, endpoint e política de expiração/cache registrados, logs sem segredo e janela de teste acordada.

## 13. Rollback sobre V86 e artefato 0.4.1

**Resultado: ensaio não executado; gate NO-GO.** O artefato exato publicado é `novexa-api:0.4.1-640b97b0`, imagem `sha256:1b6239a0f97bca349137a9fbedf271085002c7196ac33fcbe8fddbf9cf126e44`, JAR `ebf4fb7deed816ef59e379b744aefa0360dba7f935bd7f5b1c56228e11f5a3e8` e archive `b849a1d3fadcb54372e0867d741abca9544da628ddf7aa5b8c6db0a16c8e7164`, conforme `origin/main:docs/deploy/RELEASE_MANIFEST_0.4.1.json`. O artefato exato não estava disponível localmente, a release GitHub não expôs assets e o daemon Docker não estava acessível. Recompilar código antigo não substitui o binário exato. O banco de teste PostgreSQL 17.6 isolado também não estava disponível.

Procedimento de ensaio obrigatório após disponibilizar artefato e banco descartável: aplicar V85 em PostgreSQL 17.6; aplicar V86 candidata reservada; inserir fixtures sintéticas com zero a três imagens; executar add/substitute/promote/reorder/remove com backend novo; parar ingress e scheduler novo; congelar todas as escritas de imagem, aguardar requisições em voo e drenar/verificar a fila de limpeza; copiar ou snapshotar somente o banco/objetos sintéticos; iniciar o artefato exato 0.4.1 sobre V86; verificar health/readiness, CRUD de produto legado, leitor de `imagem_path`, scheduler legado e ausência de exclusão de complementares; reconciliar `imagem_path` com posição 0 sem apagar complementares/objetos; reiniciar o backend novo e conferir contiguidade, principal única, URLs, referência do objeto e retries antes de liberar escritas.

Prosseguir apenas se escritor e scheduler de imagem puderem permanecer suspensos durante a troca, V86 for compatível, fila estiver drenada ou formalmente retida, todos os paths referenciados existirem, `imagem_path` corresponder à principal e as imagens complementares permanecerem intactas. Abortar e reativar backend novo com escritas ainda suspensas se o artefato não iniciar, acessar/sobrescrever referências não reconciliáveis, remover complemento, alterar V86, executar limpeza não controlável ou revelar objeto DB/storage divergente. Rollback da aplicação não desfaz V86 nem apaga objetos. A reativação do backend novo só ocorre após nova checagem de invariantes; se houver ambiguidade, manter escrita e limpeza suspensas e escalar para reconciliação.

## 14. Compatibilidade SITE-IMG-001

Forma de resposta, rota e semântica do contrato CONTRACT READY foram preservadas. `primary` pode ser nula; `gallery` contém complementares ordenadas; `expiresAt` continua por URL e no topo, e nula quando todas as referências são legado sem assinatura/galeria sem imagens. Respostas públicas inelegíveis usam o erro genérico existente. O consumidor deve usar as URLs recebidas como bearer, renovar a consulta uma vez após expiração/erro de imagem, não compor identificadores, manter fallback para principal/placeholder e evitar loop. A cache API exige revalidação. Supabase público legado não passa pelo endpoint ERP de bytes e pode sobreviver ao TTL.

Não houve alteração no repositório Site-Loja nem na UX-LOJA-001. No ERP, `ProdutoForm.tsx` segue componente compartilhado da UX-LOJA-001; PROD-IMG-001 isolou a galeria em `ProdutoGaleria.tsx` e serviços de imagem em `produtoService.ts`. Evitar refatorar `ProdutoForm`, preservar campos durante ações de imagem e coordenar ownership se ambos os trabalhos precisarem alterar o formulário. SITE-IMG-001 pode desenvolver contra mocks; não deve modificar unilateralmente o contrato.

## 15. Testes e evidências

- Backend direcionado, rodada anterior incluindo smoke de inicialização após correção de revalidação pós-storage: **144 testes, 0 falhas, 0 erros, 0 skips**.
- A primeira rodada focada identificou a corrida `complementarSubstituidaDuranteLeituraNaoEntregaReferenciaAntiga`; o controller passou a reler e comparar caminho/tenant/produto após ler bytes. Reexecução integral direcionada passou.
- Backend geral no estado final: **3.350 testes, 2 falhas, 0 erros, 1.264 ignorados**. As duas falhas são os casos parametrizados conhecidos de `EstoqueConcorrenciaTest.cadastroAntigoNaoSobrescreveEntradaCommitada` (`[barreira entre transacoes]`); classificadas como baseline, sem relação com imagem. O processo terminou `BUILD FAILURE` somente por essas duas falhas.
- Build/package backend (`mvn -DskipTests package`): **BUILD SUCCESS**; compilação principal, compilação de testes e empacotamento Boot concluídos.
- Backend focado após o ajuste do snapshot do catálogo: **143 testes, 0 falhas, 0 erros, 0 skips**; inclui os dois serviços de catálogo e segurança/galeria.
- Regressão final após o ajuste de status da retirada emergencial: **73 testes, 0 falhas, 0 erros, 0 skips**; inclui teste do controller para 204 (origem ERP) e 202 (origem externa), serviço, catálogo, galeria, storage, assinatura e produto.
- Composição temporária `origin/main` local + branch da tarefa, após merge sem conflitos: **143 testes, 0 falhas, 0 erros, 0 skips**.
- OpenSpec: change validada em modo strict; `openspec validate --specs --strict` passou 4/4; `git diff --check` sem erros antes do commit.
- Frontend: worktree sem modificações frontend; nesta sessão `npm run build` e `npm run lint` terminaram com sucesso (dois avisos conhecidos de hooks em `ConfiguracaoFormaPagamentoForm.tsx:104` e `ContaBancariaForm.tsx:53`); `npm test` executou 862 testes: 852 aprovados, 5 falharam, 5 foram ignorados. Falha conhecida e reproduzida na base: `tests/produto-fornecedor.test.mjs:422` (opacity do backdrop). Há também falhas preexistentes de formulário/layout/entrada de mercadoria; nenhum arquivo frontend mudou nesta branch. Não foi executado `npm run test:e2e` com navegador contra API isolada e identidade sintética.
- OpenSpec strict e `git diff --check`: revalidados ao final das alterações de documentação.
- PostgreSQL 17.6 simultâneo: não executado. O único PostgreSQL local é 18.6; daemon Docker inacessível.
- OCI real: não executado, sem ambiente isolado autorizado.
- Rollback com artefato exato: não executado, artefato e ambiente ausentes.

Os testes ignorados da suíte backend (1.264) não comprovam os comportamentos ignorados e limitam a qualificação.

## 16. Regressões preexistentes e novas

- As duas falhas de barreira em `EstoqueConcorrenciaTest` constam da qualificação anterior/manifesto e foram reproduzidas na base autorizada; não há dependência de imagem e não foram corrigidas.
- A falha `frontend/tests/produto-fornecedor.test.mjs:422` (opacidade do backdrop) foi reproduzida na base autorizada e não toca código de galeria.
- Duas advertências de lint preexistentes: `ConfiguracaoFormaPagamentoForm.tsx:104`, `ContaBancariaForm.tsx:53`.
- `npm test`: 5 de 862 falharam e 5 foram ignorados; a saída preservada identifica `tests/entrada-mercadoria.test.mjs`, `tests/layout.test.mjs:279` e `tests/produto-fornecedor.test.mjs:422`. Os nomes das outras duas falhas não foram retidos no log resumido disponível; não atribuo causa. O diff frontend desta tarefa é vazio, e essas falhas foram relatadas na qualificação da base; não foram corrigidas por serem fora do escopo.
- Uma falha nova de teste foi encontrada e corrigida nesta tarefa: leitura de imagem complementar substituída durante I/O não era revalidada após a leitura. Reexecução direcionada passou.
- Não foi criado registro duplicado para BUG-EST-001; a falha de estoque está documentada nele e na baseline publicada.

## 17. Novexa Brain e OpenSpec

OpenSpec `prod-img-002-galeria-seguranca` registra as sete decisões aprovadas em `decisions/PO-IMG-01-07.md`, riscos, desenho e gates; não arquivar change. A pendência histórica de revogação em PROD-IMG-001 foi marcada como supersedida pela aprovação PO e aponta para o registro atual.

O checkout Novexa Brain observado é branch `docs/discovery-night-001-loja-imagens`, HEAD `f735c46fd51cbc86e8d7fd5410415a22241d5810`, com `origin/main` local `318f1cd7432cb64c4afd42cf6dff1b05259ebec7`. Está sujo em Home, estado atual, protocolo, PROD-IMG-001 e SITE-IMG-001, e contém `BUG-EST-001` não rastreado. Todas essas alterações foram preservadas. A referência `docs/novexa-brain-kb003` / `babc5358` é do ERP e distinta do HEAD do Vault. Foi criada somente a nota nova `Novexa ERP/Backlog/PROD-IMG-002 - Seguranca e consistencia da galeria.md`; nenhuma página existente foi alterada.

## 18. Arquivos modificados

Backend: controllers de catálogo público e bytes, filtro de cache de erros, endpoint/service/DTO de retirada emergencial, repositories de loja/produto/imagem/auditoria, serviços de catálogo, galeria, limpeza e produto, storage OCI/local, signer e testes correspondentes, inclusive `ProdutoImagemRetiradaEmergencialControllerTest` para `204`/`202`. Documentação: contrato público, fechamento PROD-IMG-001, change OpenSpec PROD-IMG-001 (estado da decisão), nova change OpenSpec PROD-IMG-002 e este relatório. Nenhum fonte frontend, migration V86 ou repositório Site-Loja foi alterado.

## 19. Commits e worktrees

- Base recebida: `de6f15df80d45336d3c8fc197f8e97fd1128df6e`.
- Branch de trabalho: `feat/prod-img-002-seguranca-galeria`.
- Commit de implementação local: `086fa5f538802e63b622adc2298c354a46aae57d` (`fix(product): harden product image gallery security`).
- Push, merge na main e deploy: não realizados.
- Composição local em worktree temporária `qual/prod-img-002-origin-main`, base `eff40463`, commit de teste `6aa8db1b2c3db1b52fc1ea19d32619322fdbe4d5`: merge limpo, 143 testes focados passaram. A referência remota online não pôde ser buscada. Há sobreposição concorrente não integrada na worktree suja `fix/oci-public-catalog-compat` (`CatalogoPublicoLojaService` e testes de publicação), que requer coordenação antes da integração definitiva.
- Worktree PROD-IMG-001 e worktrees de outros agentes preservadas.
- Sete diretórios não rastreados preexistentes em `docs/audits/assets/` foram preservados e excluídos do staging.

## 20. Riscos, dependências e bloqueios

1. `origin/main` não pôde ser confirmado online por bloqueio de rede; referência local é `eff40463`.
2. Integrador precisa confirmar/reservar V86 e aprovar protocolo de serialização DB-level.
3. Ausência de PostgreSQL 17.6 isolado impede teste simultâneo real.
4. Ausência do artefato exato 0.4.1 e ambiente impede gate de rollback obrigatório PO-IMG-07.
5. Ausência de tenancy/bucket OCI isolados impede homologação real, custo/credenciais/ACLs ainda não validados.
6. URLs públicas Supabase não são revogáveis pelo signer ERP; retirada ERP impede novas emissões ERP e bytes ERP, mas não apaga URL externa nem cópias baixadas.
7. Limpeza com chamada remota sob lock prolonga transação; dimensionar timeout/contenda na homologação OCI.
8. O trigger atual de V86 não protege SQL externo que contorne o protocolo do backend.
9. Testes gerais existentes têm falhas e skips preexistentes; não usar como evidência de comportamento não exercitado.

## 21. Recomendações ao integrador

- Confirmar por escrito o dono/reserva da V86 antes de consolidar qualquer migration; não renumerar esta candidata.
- Resolver a serialização DB-level em migration coordenada e provar com transações concorrentes no PostgreSQL 17.6.
- Atualizar/fetch remoto quando rede permitir e compor esta branch sobre `origin/main` atual em worktree própria.
- Disponibilizar o artefato 0.4.1 verificável por manifesto/SHA e ambiente PG17.6 para o ensaio literal de rollback.
- Provisionar OCI isolado com política de acesso mínimo, custos aprovados e credenciais descartáveis; executar a seção 12 e registrar logs/checksums sem segredos.
- Revisar os dois locks de produto e tempo máximo de operação remota antes de produção; preservar V86/objetos no rollback.
- Manter o contrato público CONTRACT READY e passar este relatório/nota ao agente SITE-IMG-001.

## 22. Parecer GO/NO-GO

| Frente | Parecer | Condições |
| --- | --- | --- |
| Integração ERP | **NO-GO** | Falta confirmar origin/main online, composição temporária qualificada, reserva V86 e concorrência DB-level PG17.6. |
| Desenvolvimento SITE-IMG-001 contra contrato/mocks | **GO** | Contrato JSON preservado; consumir bearer URLs, manter fallback e `expiresAt: null`; coordenar se surgir mudança de contrato. |
| Integração online Site-Loja com ERP | **NO-GO** | Aguardar integração ERP, credenciais/sandbox e homologação completa do endpoint/expiração. |
| Homologação OCI | **NO-GO** | Sem identidade e bucket isolados autorizados. |
| Rollback de aplicação sobre V86 | **NO-GO** | Falta ensaio com artefato exato 0.4.1 em PG17.6/V86. |
| Publicação | **NO-GO** | PO-IMG-07 exige rollback qualificado; também faltam reserva V86, concorrência PG17.6 e OCI real. Produção segue 0.4.1/V85 sem alteração. |

## Addendum operacional — retirada emergencial Supabase

O endpoint administrativo retorna HTTP 204 quando o ERP controla a origem e bloqueou a entrega. Para uma referência Supabase externa, o ERP grava o marcador que bloqueia novas emissões ERP e responde HTTP 202 Accepted. O 202 sinaliza que a retirada na origem externa está pendente; não declara revogada uma URL Supabase já compartilhada. A ação na origem Supabase requer credencial e autorização específicas, não disponíveis nesta tarefa. O controller possui teste unitário explícito dos status 204 e 202.
