# Investigação: upload de imagem de produto — 27/11/2026

## Base e escopo

Branch `fix/produto-imagem-upload`, criada de `origin/main` (`33ef688`, base publicada da produção 0.2.0/V78 indicada no contexto do projeto). Trabalho isolado da worktree suja e sem dependência da V79. Nenhuma consulta ou escrita de dados produtivos foi feita.

## Fluxo encontrado

- `ProdutoForm.tsx` pré-visualiza localmente o arquivo. `Produtos.tsx` salva primeiro o cadastro (`POST`/`PUT /produtos`) e, depois, envia a imagem.
- `produtoService.ts` usa Axios e `POST /produtos/{id}/imagem`, com `FormData` no campo `arquivo`. `api.ts` monta `baseURL` de `VITE_API_URL` e injeta `Authorization: Bearer <JWT>`.
- `ProdutoController` recebe multipart. `ProdutoService` valida imagem até 2 MB, procura produto pela empresa autenticada e delega ao storage.
- `SupabaseStorageService` envia `POST /storage/v1/object/{bucket}/empresa-{empresaId}/produto-{produtoId}/{uuid}.{ext}` com chave de serviço e retorna o caminho. `imagem_path` é coluna existente (V14); `ProdutoMapper` mantém o campo `imagemUrl` consumido pelo catálogo, sem mudança de contrato ou de storage. O repositório Mustache não faz parte desta worktree, portanto não houve smoke cross-repo.
- Produção exige `VITE_API_URL`, `CORS_ALLOWED_ORIGINS`, `SUPABASE_URL`, `SUPABASE_SECRET_KEY` e `SUPABASE_BUCKET`; a origem de frontend documentada é `https://novexa-erp.vercel.app`. Os valores efetivos do runtime e a política do bucket não foram consultados. O arquivo do produto não passa pelo proxy Vercel do frontend quando `VITE_API_URL` aponta diretamente à API; regras de proxy/reverse proxy da API continuam dependência externa.

## Diagnóstico

**Estoque negativo (causa comprovada no código):** edição copiava o saldo persistido para a entidade e chamava `validarValorNaoNegativo` também na atualização. Assim, um campo cadastral qualquer falhava antes de qualquer upload. Agora a validação não negativa do saldo é aplicada somente na criação; a edição preserva o saldo legado e segue sem autoridade para alterá-lo.

**Falha de upload no produto com saldo válido (causa operacional não comprovada):** a mensagem antiga era gerada sempre que Axios não tinha `response`. Isso prova somente que o browser não expôs resposta ao frontend; não diferencia erro de rede, CORS, timeout ou proxy. A confirmação de `PUT` não basta para concluir que o `POST` multipart alcançou o controller. Não havia HAR, X-Request-ID ou log do servidor/Supabase junto à evidência recebida e não se consultou produção. Portanto, não se atribui 401/403/404/413/415/500 nem se declara Supabase/API indisponível.

O frontend agora identifica timeout separadamente e, sem resposta, orienta conferir conexão/CORS/proxy; respostas HTTP preservam o status e corpo útil. Erros HTTP do Supabase são registrados como 502 com o status upstream (sem corpo upstream na resposta); falha de conexão ao storage também se torna 502 identificável. Isso melhora o próximo diagnóstico, mas a causa externa original requer captura de rede e correlação do `X-Request-ID` no backend.

## Integridade e compatibilidade

Upload agora roda em transação. Persiste e descarrega a nova referência antes de agendar remoção da imagem anterior após commit; em falha/rollback, remove o novo objeto sem mascarar a exceção. Remoção também espera commit. Se a própria exclusão posterior no Supabase falhar, o registro permanece íntegro e a imagem antiga pode ficar órfã; o código registra esse caso, mas não existe fila durável de retry nem migration nesta branch. Produto e caminho continuam tenant-scoped pelo JWT e UUID por upload conserva URLs distintas. `imagem_path`, `imagemUrl`, tabela e migrations não mudam. Nenhum arquivo real foi enviado ao Supabase; a prova local usa storage simulado.

## Verificações

- Backend: `ProdutoIsolamentoTest`, `ProdutoServiceTest`, `SupabaseCacheControlTest` — 52 testes, 0 falhas/erros; H2 simula upload, persistência/GET após limpar o contexto, isolamento de empresa, ausência de JWT, arquivo inválido, limite 2 MB (413), storage 403 (502) e edição com saldo histórico negativo. Serviço unitário cobre compensação se a referência não puder ser gravada e valida limites.
- Frontend: `node --test tests/produto-imagem.test.mjs` — 2 testes passaram; request local confirma multipart com boundary, campo `arquivo`, JWT e endpoint; mensagens HTTP, rede e timeout cobertas.
- `npm run build` — passou.
- Evidência externa pendente: resposta efetiva do incidente, upload no Supabase real e GET subsequente em sessão autenticada. Nenhum teste usa produto real.

## Parecer

Status desta implementação inicial supersedido: a migração para OCI e o parecer atual estão em [auditoria OCI](migracao-imagens-oci-2026-11-27.md).

**GO para revisão e integração futura do código. NO-GO para deploy/declaração de causa produtiva** até verificar no runtime a origem CORS, resposta/`X-Request-ID` de um upload controlado e leitura da imagem no bucket. Não é necessária nova infraestrutura nem migration para esta correção. Site-Loja Mustache não foi alterado.
