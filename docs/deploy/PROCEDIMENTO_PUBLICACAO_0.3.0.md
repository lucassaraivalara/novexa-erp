# Procedimento de publicação — Release-02 / 0.3.0

**Status:** preparado; janela não executada. Este procedimento pressupõe aprovação posterior do Codex 01 e do proprietário.

## Pré-flight

1. Conferir branch release/0.3.0-rc.1, HEAD e bundle de revisão. O código dos artefatos foi construído de be88c72d4d17e507584c8840005a22efc58e12a9. Não incorporar alterações de outros worktrees.
2. Confirmar por leitura remota a origin/main e release/0.2.0-v83 autorizadas. A referência local main conhecida aponta para V82; não a usar como base implícita.
3. Confirmar que o diff contém Ondas 0–2 + UX12 + CORS local, não contém UX13.2.1 nem migrations. Se surgir migration, interromper, reconciliar baseline e reservar versão superior à V83; não presumir V84.
4. Conferir SHA-256 do JAR, digest/labels ARM64, hash do tar e hash do preview. A Vercel deve criar o Preview a partir do mesmo source revision usando sua variável VITE_API_URL já configurada. Não reutilizar o ZIP local, pois ele aponta para loopback.
5. Registrar deployment ID atual do ERP, deployment do Site-Loja, imagem/backend V83, estado Flyway e referência das imagens antes da janela.

## Backup e prova de recuperação

1. Imediatamente antes da janela, executar no host conforme o procedimento V83: sudo -n /usr/local/sbin/novexa-postgres-backup --no-prune.
2. Confirmar log sem retenção destrutiva, presença de dump e sidecar, SHA-256 concordante e pg_restore --list bem-sucedido.
3. Restaurar o dump em clone descartável PostgreSQL 17.6 com --exit-on-error --single-transaction; conferir versão, número máximo e checksums Flyway, integridade de FKs e dados. A validação sintética desta tarefa não substitui esse clone do backup atual.
4. Se backup, hash ou restore falhar, parar a publicação. Não usar Flyway repair, clean ou outOfOrder.

## Ordem de publicação

1. Transferir a imagem local novexa-api:release02-0.3.0-rc.1-be88c72 (image ID sha256:2d8f7d2e1c6c7dca8324d99eaf867f55b24ddde14b538a63788635283fa6e840) para o registry/VM pelo procedimento autorizado. Calcular e registrar o digest remoto após o push autorizado; não reconstruir na Oracle.
2. Manter profile prod, variáveis e configuração atual. Não usar profile local nem sobrescrever CORS produtivo. Como não há migration nova, banco permanece V83.
3. Publicar primeiro o backend; confirmar container ARM64 saudável, liveness/readiness HTTP 200, Flyway máximo V83, zero reinício/OOM e logs sem erro crítico.
4. Promover em seguida o frontend ERP na Vercel a partir do Preview validado e mesmas variáveis de produção. Não alterar nem redeployar Site-Loja: contrato e repositório externo não mudaram.
5. Executar smoke autorizado e não destrutivo: login de teste permitido, rotas SPA, CORS da origem Vercel, leitura de produto, imagem existente, catálogo público e validação de sacola. Não concluir venda, cancelar venda, movimentar estoque/caixa/financeiro ou publicar produto real durante o smoke.
6. Confirmar que os dados dos clientes, a loja, imagens/keys de Object Storage e o Site-Loja permanecem disponíveis. Registrar deployment IDs, imagem/digest, source revision, hashes e resultado dos health checks.

## Critérios de interrupção

- Branch remota ou baseline diferente do manifesto.
- Migration inesperada, Flyway diferente de V83, checksum divergente ou erro em restore.
- Imagem sem platform linux/arm64 ou label/revision/hash divergente.
- Falha de readiness/liveness, reinício, erro crítico, CORS inesperado ou incompatibilidade de contrato.
- Vercel Preview não usa a variável oficial VITE_API_URL ou Site-Loja não consegue consultar catálogo/sacola.
- Qualquer alteração inesperada em produtos, quantidades de estoque, vendas, Caixa, saldos, imagens ou vínculos de publicação.

## Rollback seguro

Como não há migration nova, o rollback normal é somente da aplicação:

1. Voltar a imagem/backend para o artefato V83 capturado no preflight e confirmar health.
2. Reverter a promoção frontend para o deployment Vercel ERP anterior registrado no preflight.
3. Manter o banco em V83; não executar downgrade nem restaurar dump para corrigir regressão de aplicação.
4. Não apagar/renomear objetos de Object Storage, imagens ou dados de cliente. Site-Loja permanece no deployment atual.
5. Se houver evidência de corrupção de dados, interromper operações e seguir recuperação aprovada usando backup verificado, não uma restauração automática como rollback comum.