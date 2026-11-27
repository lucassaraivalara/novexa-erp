# Migração de imagens de produtos para OCI Object Storage — 27/11/2026

## Escopo e segurança

Implementação local na worktree `.worktrees/fix-produto-imagem-upload`, branch `fix/produto-imagem-upload`, baseada no commit `b5ea28b` sobre `origin/main` (`33ef688`, contexto V78). A branch conserva a correção anterior de estoque negativo e mensagens de erro. Nenhum bucket, policy IAM, configuração de produção, registro PostgreSQL ou imagem real foi alterado. Não houve push, merge ou deploy.

## Fluxo e armazenamento

- O React mantém a pré-visualização local. `produtoService.ts` envia `POST /produtos/{id}/imagem` como multipart (`arquivo`) com JWT; formatos de imagem aceitos no formulário são normalizados para WebP. Limite da API: 2 MB.
- `ProdutoController` e `ProdutoService` continuam autenticados. A empresa vem do principal JWT; o produto é consultado por `id + empresaId` antes do armazenamento. UUID novo por operação produz `empresas/{empresaId}/produtos/{produtoId}/{uuid}.webp`.
- `OracleObjectStorageService` usa o SDK Java oficial (`oci-java-sdk-objectstorage` 3.97.2), Instance Principal, região/namespace/bucket configurados. OCI recebe `image/webp`; `Produto.imagem_path` persiste apenas a chave, sem binário/Base64 e sem migration. Substituição/exclusão também recebe `empresaId` e `produtoId` e recusa chaves OCI que não pertençam ao par consultado.
- `ProdutoMapper` preserva `imagemUrl`. Imagens novas usam `GET /imagens/produtos/{empresaId}/{produtoId}?expires=...&signature=...`: endpoint não exige JWT, valida HMAC temporário e consulta o produto pela empresa indicada e pela referência atual antes de ler o bucket. A URL assinada não expõe namespace, bucket ou chave OCI. Chaves que não seguem a partição do produto são recusadas.
- Referências antigas continuam gerando a URL pública Supabase somente para leitura, quando `SUPABASE_URL` e `SUPABASE_BUCKET` estão configurados. Não há escrita/exclusão no Supabase nem migração automática de arquivos. `imagem_path` e o campo `imagemUrl` mantêm o contrato de leitura existente.

## Causas e erros

A evidência anterior continua válida: a edição cadastral validava indevidamente `estoqueAtual` e agora preserva saldo histórico negativo; ela não corrige nem movimenta saldo. A mensagem genérica de Axios sem `response` não identificava status nem causa de rede, e não havia HAR/logs correlacionados. Portanto o erro operacional original (CORS, rede, HTTP ou armazenamento) segue **não comprovado** por evidência produtiva. A migração evita credencial de serviço Supabase para novas gravações, mas não prova que esse era o motivo da falha anterior.

Respostas HTTP do SDK OCI são identificadas no erro (por exemplo `HTTP 403`); timeout e falha de conexão do cliente são descritos separadamente. O handler da API retorna `502` para falhas do storage sem expor payload OCI. Arquivo inválido retorna `400`, limite excedido `413`; JWT ausente/inválido `401`; produto fora da empresa autenticada `404`. A API não emite `415` para MIME/conteúdo inválido: usa `400` com mensagem específica. Erros de imagem assinada inexistente/expirada/alterada são `404`.

## Integridade, legado e catálogo

A gravação é store-first: salva objeto novo, faz `saveAndFlush` da referência e remove objeto antigo somente após commit. Em rollback, tenta excluir o objeto novo; em falha ambígua da chamada OCI, também tenta compensar a chave gerada. Substituição de objeto legado Supabase preserva o arquivo antigo. Essas compensações mantêm a referência consistente nos casos testados, mas não tornam PostgreSQL e OCI uma transação atômica: se a própria remoção compensatória falhar, pode sobrar objeto órfão. Não existe fila/outbox durável de retry/reconciliação. Acrescentá-la exige migration coordenada após a V79; esta branch não cria uma migration conflitante. Por isso a garantia total de ausência de órfãos ainda é pendência para integração.

O contrato `imagemUrl` continua presente para o consumidor externo. O repositório do Site-Loja Mustache não está nesta worktree, então não houve validação HTTP/browser cross-repo, da elegibilidade pública do produto nem do prazo de cache/renovação do link temporário. O bucket deverá permanecer privado e o proxy/HTTPS precisa encaminhar tanto o POST existente quanto o GET `/imagens/produtos/...` preservando query `expires` e `signature`. Se o catálogo usar `fetch`/canvas entre origens, também será necessário autorizar sua origem no CORS; `<img src>` simples não usa CORS para exibir pixels.

## OCI e infraestrutura necessária

Configuração preparada: `OCI_REGION`, `OCI_NAMESPACE`, `OCI_BUCKET` (padrão `novexa-produto-imagens`), `API_PUBLIC_URL` HTTPS e `IMAGE_URL_TTL_SECONDS` (60–86400; padrão 900). `SUPABASE_URL`/`SUPABASE_BUCKET` são opcionais e só atendem leitura legada.

Política IAM proposta (não aplicada), para Dynamic Group exclusiva da VM/container Novexa no compartimento isolado do bucket:

```text
Allow dynamic-group <NovexaApiInstances> to manage objects in compartment <ImageStorageCompartment> where all {target.bucket.name='novexa-produto-imagens', target.object.name='empresas/*', any {request.permission='OBJECT_CREATE', request.permission='OBJECT_READ', request.permission='OBJECT_DELETE'}}
```

`OBJECT_CREATE` grava os UUIDs únicos; `OBJECT_READ` atende leitura assinada; `OBJECT_DELETE` é necessário para substituição e compensação. Não incluir `BUCKET_UPDATE`, `PAR_MANAGE`, `OBJECT_INSPECT/listagem` ou buckets de backup. A condição por bucket limita a política ao bucket dedicado; o backend restringe chaves a empresa/produto. Referência da sintaxe/permissões: [políticas comuns OCI para Object Storage](https://docs.oracle.com/en-us/iaas/Content/Identity/Concepts/commonpolicies.htm) e [permissões por operação Object Storage](https://docs.oracle.com/en-us/iaas/Content/Identity/Reference/objectstoragepolicyreference.htm).

O SDK obtém credenciais por Instance Principal. A aplicação em Docker bridge ainda precisa provar acesso ao IMDS `169.254.169.254:80` a partir do container e aos endpoints OCI por HTTPS; verificar IMDSv2 e regras locais de firewall sem mudar a rede/prod neste trabalho. A Oracle documenta o endpoint e recomenda IMDSv2 em [Getting Instance Metadata](https://docs.oracle.com/en-us/iaas/Content/Compute/Tasks/gettingmetadata.htm) e Dynamic Groups/Instance Principals em [Calling Services from an Instance](https://docs.oracle.com/en-us/iaas/Content/Identity/Tasks/callingservicesfrominstances.htm). Não foi feito teste na VM, política, proxy ou bucket real.

## Verificações locais

- Backend direcionado: 92 testes, zero falhas/erros e um skip (inclui H2, service, SDK mock, configuração de produção e integração OCI gated). O teste de OCI real só roda com `OCI_OBJECT_STORAGE_IT=true`, `OCI_IMAGE_TEST_BUCKET` iniciado por `novexa-image-test-`, namespace e região isolados. Sem esse bucket/configuração, fica skipped; nenhum bucket é criado pelo teste.
- Fluxos H2 comprovam multipart, JWT, referência no banco isolado após limpar o contexto e reabrir, endpoint HMAC com retorno WebP, edição com estoque legado `-4`, isolamento, arquivo inválido, limite 2 MB, erro storage 403 e preservação da referência antiga. Testes unitários SDK verificam put/get/delete, path de tenant, leitura legada, substituição, timeout e compensação de resposta 403.
- Frontend: `node --test tests/produto-imagem.test.mjs` — 3 testes passaram (multipart/JWT, conversão para WebP, erros HTTP/rede/timeout). `npm run build` — TypeScript e Vite passaram.
- Nenhum produto real foi usado. As evidências de persistência/recuperação usam H2 e storage simulado; a integração real OCI não foi executada.

## Parecer

**GO para revisão local do código. NO-GO para integração/publicação** até: (1) aprovar provisionamento privado do bucket e a policy IAM mínima, (2) validar Instance Principal/IMDSv2 e saída HTTPS do container em ambiente isolado, (3) executar o round-trip do teste contra bucket isolado, (4) validar o consumidor e prazo/caching de `imagemUrl` com Site-Loja, e (5) coordenar mecanismo durável de limpeza/reconciliação com a migration subsequente à V79. A origem produtiva da falha Axios não foi determinada; não há evidência de upload persistido em OCI real.
