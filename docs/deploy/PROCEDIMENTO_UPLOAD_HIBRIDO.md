# Publicação coordenada do upload híbrido de imagens

## Situação da execução — 30/11/2026

A publicação foi concluída. Consulte [producao.md](./producao.md) para os identificadores efetivos, verificações, catálogo e rollback. Os passos abaixo registram a sequência aprovada antes do deploy; não os repita automaticamente.

## Estado e contrato de referência

Este procedimento foi preparado antes da publicação. Backend, Nginx e frontend foram publicados em 30/11/2026; não houve alteração de CORS nem gravação de dados de produto pelo agente.

- Hotfix frontend `61ef141ecf5700d0a0ef1848449127f4ded524de`: preservado como alternativa emergencial; não é a versão produtiva atual.
- Release híbrida publicada: branch de integração `copilot/product-image-upload-integration-20261130`, merge `de9d6e87ecb0ccfeb0facacd7fd293d3bb5a437f` (frontend `826fb36`, backend `f94584df`), HEAD documental `dbaf015092252a9d5606a962bba129fc79a0e645`.
- Backend final qualificado: commit `f94584df7318fde7029d428210864fa924117f4b`, baseado em `2e28510f`; **CONTRACT READY** confirmado pelo responsável.
- Contrato observado: `POST /produtos/{id}/imagem`, autenticado, multipart no campo `arquivo`; JPG/JPEG/PNG até 10 MiB para conversão server-side, WebP de entrada e WebP final de armazenamento limitados a 2 MiB.

A candidata codifica WebP no navegador quando o encoder produz uma imagem válida dentro do limite final. Se o encoder estiver indisponível ou o WebP resultante ultrapassar 2 MiB, envia o JPG/JPEG/PNG original, preservando bytes e MIME, para conversão pelo backend. Arquivos acima de 10 MiB e WebP explícito acima de 2 MiB são bloqueados antes do envio.

## Gates e ordem

1. **Backend primeiro:** usar o commit `f94584df` qualificado pelo Argon (107 testes aprovados, JNI Linux ARM64 validada na Oracle, concorrência e proteções de segurança). Ele não introduz migrations; manter V81.
2. Construir/identificar JAR e imagem ARM64 a partir desse commit. Registrar SHA-256 do JAR, arquitetura, referência do commit e identificação/digest da imagem. Usar o procedimento Oracle existente em [PROCEDIMENTO_PUBLICACAO_V80.md](./PROCEDIMENTO_PUBLICACAO_V80.md) e [producao.md](./producao.md); preservar a imagem atual, Compose, variáveis e configuração Nginx para rollback.
3. Publicar o backend retrocompatível e confirmar readiness/liveness HTTP 200, autenticação e API. Não alterar CORS produtivo.
4. O limite `client_max_body_size 11m;` foi aplicado somente à rota de imagem, validado com `nginx -t` e recarregado após preservar a configuração anterior.
5. A candidata frontend baseada em `826fb36`, integrada no HEAD documental `dbaf015`, foi publicada na Vercel Production. O deployment anterior permanece preservado. Preview não foi usada contra a API produtiva.
6. Após a publicação, o usuário confirmou o funcionamento do upload. Na verificação posterior, o catálogo ainda estava vazio naquele instante; depois, o responsável publicou um item elegível. A leitura final do endpoint retornou 1 produto e a imagem OCI assinada desse item foi servida com HTTP 200 e `image/webp`. O Site-Loja exibiu o produto e a imagem. O item estava `SOLD_OUT`, com ações de compra desabilitadas. Nenhum produto ou imagem real foi alterado para testar.

## Cobertura e limites de confirmação

- `ProdutoImagemOciApiIntegrationTest` cobre upload, referência no PostgreSQL, leitura assinada, substituição, exclusão, isolamento entre empresas e preservação do estoque usando fixture sintética e storage de teste.
- `OracleObjectStorageIntegrationTest` cobre put/get/replace/delete OCI com objetos sintéticos e bloqueia explicitamente o uso do bucket produtivo `novexa-produto-imagens`.
- O bucket isolado exigido pelo teste OCI real não estava disponível nesta rodada; não se executaram escritas, substituições ou exclusões em produção. Esses fluxos permanecem cobertos por testes existentes e não foram apresentados como operações reais feitas nesta verificação.
- A leitura real validada foi GET somente leitura: o catálogo forneceu a URL assinada, que respondeu 200, `image/webp`, 18.192 bytes e SHA-256 `73da40b3dc5cb3222e3729b02167396161ab6d1fc6d84e34c1452547bb836a57`. A interface administrativa autenticada não foi revalidada nesta rodada por ausência de sessão; o upload prático após a publicação foi previamente confirmado pelo usuário.

## Rollback

- Antes da janela, registrar a referência/digest da imagem ativa, Compose/variáveis vigentes, deployment Vercel anterior e cópia da configuração Nginx. Se o backend falhar antes da troca Vercel, manter o frontend atual, restaurar imagem/Compose e confirmar readiness/liveness.
- Se a candidata Vercel falhar, restaurar primeiro o deployment anterior ou o hotfix `61ef141e` e só então, se necessário, restaurar a imagem backend anterior. Isso evita que o frontend híbrido envie JPG/PNG original a um backend antigo que aceite apenas WebP. Restaurar também a configuração Nginx anterior depois que o frontend antigo estiver ativo.
- A publicação híbrida não adicionava migration e a base então continha V81; a V82 aditiva foi publicada posteriormente. O rollback atual é somente da aplicação para `novexa-api:hybrid-upload-f94584df`, mantendo V82, sem downgrade ou restore automático do banco.

## Validação local preparada

Na worktree integrada, os testes funcionais frontend sem screenshots podem ser executados em `frontend`:

```powershell
node --test tests/produto-imagem.test.mjs tests/produto-duplicacao.test.mjs
npm run build
npx eslint src/services/produtoService.ts src/pages/Produtos/ProdutoForm.tsx tests/produto-imagem.test.mjs tests/produto-imagem-browser.test.mjs
```

Os testes frontend usam arquivos sintéticos e API interceptada localmente. Para executar a integração HTTP opcional, instale as dependências frontend e, em PowerShell na pasta `backend/novexa-api`, habilite somente para o processo:

```powershell
$env:NOVEXA_FRONTEND_BACKEND_IT = "true"
.\mvnw.cmd -B -Dtest=ProdutoImagemFrontendBackendIntegrationTest test
$codigo = $LASTEXITCODE
Remove-Item Env:NOVEXA_FRONTEND_BACKEND_IT
exit $codigo
```

O teste inicia a API Spring em porta aleatória com H2 descartável, JWT de teste e storage mockado; o serviço frontend envia por HTTP um JPG sintético maior que 2 MiB e relê o produto para confirmar o caminho persistido. Nenhuma chamada OCI ou produto real é usada. Isso valida o contrato de serviço/API, não o preflight CORS de um browser real.
