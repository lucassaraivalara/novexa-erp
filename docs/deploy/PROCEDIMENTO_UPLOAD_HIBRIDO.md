# Publicação coordenada do upload híbrido de imagens

## Estado e contrato de referência

Esta é uma preparação local; nenhum deploy, alteração de CORS ou dado produtivo foi realizado.

- Hotfix frontend compatível com o backend atual: commit `61ef141ecf5700d0a0ef1848449127f4ded524de`.
- Candidata híbrida: branch `copilot/product-image-upload-hybrid-20261130`, commit `826fb36eba63c319c19eebff6ad6cabf310ccac3`, baseada no hotfix. Está integrada para qualificação na branch isolada `copilot/product-image-upload-integration-20261130`; isso não significa publicação.
- Backend final qualificado: commit `f94584df7318fde7029d428210864fa924117f4b`, baseado em `2e28510f`; **CONTRACT READY** confirmado pelo responsável.
- Contrato observado: `POST /produtos/{id}/imagem`, autenticado, multipart no campo `arquivo`; JPG/JPEG/PNG até 10 MiB para conversão server-side, WebP de entrada e WebP final de armazenamento limitados a 2 MiB.

A candidata codifica WebP no navegador quando o encoder produz uma imagem válida dentro do limite final. Se o encoder estiver indisponível ou o WebP resultante ultrapassar 2 MiB, envia o JPG/JPEG/PNG original, preservando bytes e MIME, para conversão pelo backend. Arquivos acima de 10 MiB e WebP explícito acima de 2 MiB são bloqueados antes do envio.

## Gates e ordem

1. **Backend primeiro:** usar o commit `f94584df` qualificado pelo Argon (107 testes aprovados, JNI Linux ARM64 validada na Oracle, concorrência e proteções de segurança). Ele não introduz migrations; manter V81.
2. Construir/identificar JAR e imagem ARM64 a partir desse commit. Registrar SHA-256 do JAR, arquitetura, referência do commit e identificação/digest da imagem. Usar o procedimento Oracle existente em [PROCEDIMENTO_PUBLICACAO_V80.md](./PROCEDIMENTO_PUBLICACAO_V80.md) e [producao.md](./producao.md); preservar a imagem atual, Compose, variáveis e configuração Nginx para rollback.
3. Publicar o backend retrocompatível e confirmar readiness/liveness HTTP 200, autenticação e API. Não alterar CORS produtivo.
4. Antes de liberar o frontend híbrido, ajustar o bloco `server` Nginx para `client_max_body_size 11m;`, validar com `nginx -t`, guardar a configuração anterior e recarregar Nginx. Essa configuração é necessária para requests multipart de até 11 MiB; ela ainda não foi aplicada em produção.
5. Publicar na Vercel a candidata frontend exata `826fb36`. Preservar projeto, variáveis e deployment anterior. Não usar Preview contra a API produtiva: a origem Preview não está autorizada no CORS.
6. Fazer validação controlada nos dispositivos reais, com produto sintético: JPG/JPEG/PNG acima de 2 MiB e abaixo de 10 MiB, WebP até 2 MiB, prévia, persistência após releitura, mensagens de falha e retry sem duplicidade. Não usar produto de cliente.

## Rollback

- Antes da janela, registrar a referência/digest da imagem ativa, Compose/variáveis vigentes, deployment Vercel anterior e cópia da configuração Nginx. Se o backend falhar antes da troca Vercel, manter o frontend atual, restaurar imagem/Compose e confirmar readiness/liveness.
- Se a candidata Vercel falhar, restaurar primeiro o deployment anterior ou o hotfix `61ef141e` e só então, se necessário, restaurar a imagem backend anterior. Isso evita que o frontend híbrido envie JPG/PNG original a um backend antigo que aceite apenas WebP. Restaurar também a configuração Nginx anterior depois que o frontend antigo estiver ativo.
- O commit backend não adiciona migration e a base já contém V81; o rollback previsto é binário/configuração, sem downgrade ou restore de banco. Não executar migration nesta publicação.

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
