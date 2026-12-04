# Procedimento de publicação — Release 0.3.0

**Status:** janela não executada. Documento operacional; não autoriza push, merge, deploy, alteração de container ou operação produtiva.
**Candidata auditada:** release/0.3.0-rc.1, snapshot 5deb24badad92c141d96b0bef7ccc0600754c628; artefatos construídos de be88c72d4d17e507584c8840005a22efc58e12a9.
**Schema:** V83, checksum 1768329388; nenhuma migration nova.
**Escopo:** Ondas 0–2 e TASK-UX-12; TASK-UX-13.2.1 excluída.

## Status RELEASE-04 — 2026-12-04

- GitHub main e release/0.2.0-v83 foram consultadas e ambas apontaram para fb9ea28481ed1a8a7c524dea58ab2ab3bee0541d.
- A candidata descende da base V83 e do commit de build. Entre be88c72 e o snapshot 5deb24 há somente os documentos de auditoria, manifesto e procedimento. Não há migration nem arquivo da TASK-UX-13.2.1.
- Vercel produção observada: dpl_FGDbcJbzBDEF79b8DZJadkqX342g, READY, commit fb9ea28481ed1a8a7c524dea58ab2ab3bee0541d. Rollback V83 observado: dpl_3aC2YYR1GdutMTh3v65mGn5YAzFY, READY, commit 7fac536f1c8bfc2cb942e767ab7f20d864fee1ad.
- Não há deployment Preview da branch candidata ou ambiente customizado. VITE_API_URL é sensível e compartilhada entre Production e Preview; o valor não foi aberto. Não existe backend candidato isolado confirmado. Não criar Preview que possa acessar produção.
- SSH normal ao host falhou sem identidade autorizada. Backend, container, PostgreSQL, Flyway e configuração produtiva não foram confirmados. Backup --no-prune e restore atual não foram executados.
- A integração real com Oracle Object Storage segue sem homologação. Não criar/remover objetos de teste no bucket produtivo.

## Gates obrigatórios antes da janela

1. Usar somente a identidade SSH autorizada pelo procedimento e validar a chave do host. Fazer leituras sem exibir segredos; não enumerar chaves privadas nem testar identidades não indicadas.
2. Confirmar estado efetivo do backend, imagem, arquitetura, profile, datasource, CORS, Object Storage, readiness, PostgreSQL 17.6, Flyway e checksum V83. Se as refs produtivas divergirem, interromper e reconciliar.
3. Preparar ambiente Preview realmente isolado, com backend candidato, banco clonado protegido, credenciais próprias e VITE_API_URL de Preview apontando somente para esse backend. A variável atual compartilhada não satisfaz o gate.
4. Importar o tar ARM64 existente em runtime isolado; validar labels, revisão, JAR e digests OCI; iniciar contra clone PG 17.6. Não reconstruir sem causa comprovada.
5. Criar Preview Vercel oficial da branch revisada; validar rotas e autenticação em dados do clone e confirmar que nenhum endpoint aponta a produção. Não usar o ZIP local, que aponta para loopback.
6. Repetir todas as referências e registrar IDs atuais de Vercel, backend, Site-Loja, banco, imagem e Object Storage no início da janela.

Qualquer falha mantém a publicação parada.

## Backup e recuperação

1. Imediatamente antes da janela, executar no host autorizado: sudo -n /usr/local/sbin/novexa-postgres-backup --no-prune.
2. Preservar backups anteriores. Verificar arquivo novo e sidecar, tamanho, SHA-256 concordante e sucesso de pg_restore --list. Guardar a cópia em local protegido.
3. Restaurar para banco vazio em PostgreSQL 17.6 isolado, sem acesso de rede a serviços externos e sem credenciais produtivas, usando pg_restore --exit-on-error --single-transaction.
4. Validar versão, integridade referencial, flyway_schema_history, V83/checksum 1768329388, contagens e inicialização da candidata contra o clone.
5. Se backup, hash, sidecar, restore, integridade ou checksum falhar, interromper. Não executar Flyway repair, clean, outOfOrder, downgrade ou restore sobre produção.

## Merge e publicação após autorização final

1. Reconfirmar main, release/0.2.0-v83, a candidata e o diff final. Se main avançou, se houver migration ou mudança não qualificada, parar e reconciliar.
2. Abrir ou validar PR controlado para main, revisar o diff e os checks. Merge somente após backup e restore aprovados; não fazer merge direto local nem incluir worktrees independentes.
3. Transferir/importar a imagem existente novexa-api:release02-0.3.0-rc.1-be88c72 pelo procedimento autorizado. Registrar digest remoto de registry após envio autorizado e compará-lo aos digests locais. Não reconstruir na Oracle.
4. Manter profile prod, datasource e variáveis oficiais; não imprimir segredos nem substituir CORS produtivo. Iniciar backend candidato sobre V83; Flyway valida, sem migration para aplicar.
5. Confirmar ARM64, liveness/readiness HTTP 200, estabilidade sem reinício/OOM, logs sem erro crítico, Flyway máximo V83 e checksum 1768329388.
6. Com backend saudável e Preview isolado aprovado, promover o frontend ERP pela configuração oficial Vercel. Não usar o ZIP local. Não alterar/redeployar Site-Loja.
7. Smoke não destrutivo: login autorizado, rotas SPA, CORS, leitura de produto, imagem existente, catálogo e validação de sacola sem concluir pedido. Não testar upload no bucket produtivo nem publicar/despublicar produtos reais.
8. Confirmar dados, estoque, Caixa/Financeiro, vínculos, composição, imagens/URLs assinadas e Site-Loja sem mudanças inesperadas. Registrar IDs, commits, hashes e health checks.

## Critérios de sucesso

- Referências compatíveis com a candidata e V83.
- Backup, sidecar, hash, listagem e restore PG 17.6 aprovados.
- Imagem importada corresponde ao artefato ARM64 qualificado e inicia em profile prod.
- Backend saudável e Flyway validando V83/checksum esperado.
- Preview validado contra API/banco isolados; frontend oficial compatível.
- Smoke de leitura/autenticação passa sem alteração comercial.
- Dados e Object Storage existentes permanecem disponíveis; Site-Loja continua no deployment atual.

## Interrupção

Interromper em divergência de refs, falta de acesso/autorização, backup/restore inválido, erro de checksum ou integridade, falha de importação/readiness, Preview sem API isolada, incompatibilidade de contrato, erro crítico ou qualquer alteração inesperada em dados, estoque, vendas, Caixa, imagens ou publicação.

## Rollback

Como não há migration nova, rollback normal é de aplicação:

1. Restaurar a imagem/backend V83 registrada antes da janela e confirmar health.
2. Reverter o alias frontend para o deployment Vercel V83 registrado.
3. Manter banco em V83; não executar downgrade, repair/outOfOrder, restore automático ou alteração de dados como rollback comum.
4. Preservar Site-Loja, URLs assinadas, objetos do Object Storage e dados de clientes.
5. Em evidência de corrupção, interromper operações e seguir recuperação aprovada com backup verificado.

**Parecer atual: NO-GO para publicação.** SSH produtivo, backup/restore atual e Preview isolado ainda não concluídos. A publicação requer conclusão dos gates e autorização final do proprietário.