# Aditamento — catálogo público e composição OCI — 27/11/2026

Este aditamento complementa a continuidade da migração OCI. A composição está na worktree isolada `fix/oci-public-catalog-compat`, baseada em `integration/pos-release-0.2.0` (`0a745ac`, schema V78), com a implementação `fix/produto-imagem-upload` (`00e5d8e`). Não alterei a worktree de integração original, o checkout principal, o Site-Loja, dados de produção ou configurações Oracle.

## Catálogo e isolamento

- `CatalogoPublicoLojaService` deriva a empresa da loja encontrada pelo `publicId` e o produto do vínculo publicado. Passa empresa e produto para `obterUrlPublica(caminho, empresaId, produtoId)`; não existe URL sem escopo.
- Vínculo inconsistente entre empresa da loja, publicação e produto é omitido do catálogo. O endpoint de leitura de imagem valida a assinatura temporária e consulta o produto por `empresaId` e `produtoId`; ele fica público no Spring Security porque a assinatura controla o acesso e o bucket permanece privado.
- `PublicacaoProdutoLojaService` também usa a empresa autorizada da loja ao compor `imagemUrl`. O contrato público `imagemUrl` e o formato WebP permanecem compatíveis. URLs expiram em 900 s; catálogo e snapshot Site-Loja revalidam em 60 s; resposta de imagem usa cache privado por 5 min.
- A API requer que `CORS_ALLOWED_ORIGINS` inclua a origem HTTPS real do Site-Loja para o `fetch` do catálogo. O valor de produção não está acessível neste ambiente; o endpoint de imagem em `<img src>` usa URL assinada e não exige leitura pública do bucket.

## Migrations

O candidato contém V78. `V79__remove_modalidade_venda_produto.sql` está numa linha de trabalho separada (`feat/unidade-medida-sem-modalidade`, commit `bc49c8a`) e não foi alterada nem integrada aqui. V80 (`V80__cria_fila_limpeza_imagens_produto.sql`) é a fila durável de limpeza OCI. A sequência de schema é **V79 antes de V80**. Não publicar V80 sem trazer a migration V79 e sua mudança funcional compatível na composição, nem aplicar versões fora de ordem. O estado de V79 na base produtiva não foi confirmado.

## Validação local

- Backend direcionado: 43 testes passaram, cobrindo catálogo multiempresa, vínculo cruzado, upload e recuperação da referência, substituição, limpeza/retry, limites, autorização, saldo negativo histórico e migration V80.
- Frontend ERP: teste de imagem 3/3; `npm run build` passou (TypeScript e Vite).
- Suíte completa limpa na base V78: 3.191 testes, 54 falhas, 249 erros e 1.145 skips. Na composição OCI: 3.226 testes, as mesmas 54 falhas e 249 erros por classe, 1.146 skips. Não houve falhas/erros novos; o skip adicional é o teste de integração OCI real, que exige bucket isolado configurado. As falhas de suite são reproduzidas sem a mudança OCI; os erros incluem casos que dependem de PostgreSQL de teste indisponível.
- Os slices `EstoqueConcorrenciaTest` (15/15) e `ProdutoAuditoriaServiceTest` (4/4) passaram depois de registrar mock para `ProdutoImagemLimpezaService`, dependência nova da aplicação.
- O teste de integração real espera `OCI_OBJECT_STORAGE_IT=true`, bucket `novexa-image-test-*`, namespace e região. Não foi executado contra OCI. Os testes de storage usam SDK mockado.

## Acesso OCI pendente

Neste ambiente não há OCI CLI instalado nem conector Oracle. Foi detectada a janela VS Code intitulada `Cloud Sign In (idcs-a0f2...identity.oraclecloud.com) - site-loja`, que exige autenticação humana. Nenhum bucket, Dynamic Group, policy IAM, rota de IMDS, egress ou deployment foi criado ou alterado. O backend ainda precisa provar, de dentro do container na VM, acesso ao IMDSv2 e ao Object Storage por HTTPS.

Próximo passo do usuário: abrir essa janela **Cloud Sign In** no VS Code e concluir o SSO da tenancy Novexa; não enviar senha, token ou chave OCI no chat. Depois, informar apenas que o login terminou. Se a janela não for a tenancy correta, abrir o Oracle Cloud Console da tenancy autorizada e deixar a sessão autenticada disponível para continuar. Para o teste real, provisionar apenas o bucket isolado `novexa-image-test-*`; o bucket produtivo não será usado como fixture.

## Parecer

**GO** para revisão do código, build e testes locais direcionados. **NO-GO** para publicação até confirmar V79→V80, acessar OCI para validar bucket privado/Dynamic Group/policy mínima e Instance Principal do container, executar round-trip isolado e qualificar imagem no ERP e no Site-Loja. Nenhuma imagem Supabase antiga foi migrada ou excluída; nenhum saldo foi alterado.
