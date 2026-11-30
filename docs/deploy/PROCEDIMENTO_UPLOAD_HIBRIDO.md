# Publicação coordenada do upload híbrido de imagens

## Estado e contrato de referência

Esta é uma preparação local; nenhum deploy, alteração de CORS ou dado produtivo foi realizado.

- Hotfix frontend compatível com o backend atual: commit `61ef141ecf5700d0a0ef1848449127f4ded524de`.
- Candidata híbrida: branch `copilot/product-image-upload-hybrid-20261130`, baseada no hotfix.
- Referência backend: `2e28510f`; snapshot de qualificação disponível em `f94584df`. A liberação depende da confirmação do commit final e de **CONTRACT READY** pelo responsável backend.
- Contrato observado: `POST /produtos/{id}/imagem`, autenticado, multipart no campo `arquivo`; JPG/JPEG/PNG até 10 MiB para conversão server-side, WebP de entrada e WebP final de armazenamento limitados a 2 MiB.

A candidata codifica WebP no navegador quando o encoder produz uma imagem válida dentro do limite final. Se o encoder estiver indisponível ou o WebP resultante ultrapassar 2 MiB, envia o JPG/JPEG/PNG original, preservando bytes e MIME, para conversão pelo backend. Arquivos acima de 10 MiB e WebP explícito acima de 2 MiB são bloqueados antes do envio.

## Gates e ordem

1. **Backend primeiro:** aguardar commit final qualificado pelo Argon, confirmação de ARM64/Linux, segurança, limites e consumo de recursos, testes aprovados e contrato estável. Conferir no diff final se há migrations; o snapshot `f94584df` não inclui migration.
2. Construir/identificar JAR e imagem ARM64 a partir do commit backend aprovado. Registrar SHA-256 do JAR e identidade/digest da imagem. Usar o procedimento Oracle existente em [PROCEDIMENTO_PUBLICACAO_V80.md](./PROCEDIMENTO_PUBLICACAO_V80.md) e [producao.md](./producao.md); manter imagem anterior, Compose e configurações para rollback.
3. Publicar o backend retrocompatível. Aguardar readiness e liveness HTTP 200; verificar autenticação e o endpoint de imagem com o teste local isolado e produto sintético autorizado antes de avançar. Não alterar CORS produtivo.
4. Publicar na Vercel a candidata híbrida identificada pelo commit exato. Preservar o deployment anterior, o projeto, as variáveis e a configuração existente. Não usar Preview contra a API produtiva: a origem Preview não está autorizada no CORS.
5. Fazer validação controlada em dispositivos reais com produto sintético: JPG/JPEG/PNG acima de 2 MiB e abaixo de 10 MiB, WebP até 2 MiB, prévia, persistência após releitura, mensagens de falha e retry sem duplicidade. Não usar produto de cliente.

## Rollback

- Se o backend falhar antes da troca da Vercel, manter o frontend atual e restaurar a imagem/Compose Oracle previamente preservados, seguindo o procedimento existente; confirmar readiness/liveness após a recuperação.
- Se a candidata Vercel falhar, restaurar primeiro o deployment Vercel anterior ou o hotfix `61ef141e`. Só depois, se necessário, restaurar a imagem backend anterior. A ordem evita que o frontend híbrido envie JPG/PNG original a um backend antigo que aceite apenas WebP.
- Não executar migrations nesta publicação sem evidência de migration no commit backend final e autorização específica. Confirmar compatibilidade do rollback com o estado do banco antes de trocar imagens.

## Validação local preparada

Na worktree híbrida, executar em `frontend`:

```powershell
node --test tests/produto-imagem.test.mjs tests/produto-imagem-browser.test.mjs tests/produto-duplicacao.test.mjs
npm run build
npx eslint src/services/produtoService.ts src/pages/Produtos/ProdutoForm.tsx tests/produto-imagem.test.mjs tests/produto-imagem-browser.test.mjs
```

Esses testes usam arquivos sintéticos e API interceptada localmente. A integração contra o backend final permanece pendente até a confirmação de **CONTRACT READY**; não apontar os testes a produção.
