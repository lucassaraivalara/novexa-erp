# Publicação 0.5.0 — 21/12/2026

Galeria de imagens ERP/Site-Loja e edição contextual publicadas. Backend ARM64 novexa-api:0.5.0-a8302329 healthy/readiness200; PostgreSQL 17.6/Flyway V86 (78/0, checksum 772778434). ERP e Site-Loja READY, domínios HTTP200, hashes principais conferidos. Backup imediato restaurado integralmente, V86 e candidata validadas no clone. OCI real e preservação de arquivos no rollback não homologadas, risco expressamente aceito pelo PO. [Evidências e rollback](PUBLICACAO_0.5.0_2026-12-21.md).

## Publicação 0.4.1 — BUG-EST-001, 10/12/2026

Autorizada pelo PO e publicada. Backend ARM64 `novexa-api:0.4.1-640b97b0`, JAR `ebf4fb7deed816ef59e379b744aefa0360dba7f935bd7f5b1c56228e11f5a3e8`; frontend READY `dpl_BPgynmPh71UY7viUjoNScQhTNZor`, integração main `1d4666ea`, tag funcional `0.4.1` em `640b97b0`. Sem migration, V85/77 checksums intactos. Backup SHA-256 `c0148bd30874fb942c30d4741cf1edcd56c4f5c08469ba2fde3459c67b460dbb`, restore privado na VM e rollback 0.4.0 aprovados; somente imagem trocada no Compose. Readiness/liveness 200, proteção 401, CORS/SPA 200, bundle 0.4.1/API corretos. Nenhuma movimentação produtiva. [Manifesto e recuperação](RELEASE_MANIFEST_0.4.1.json).

# Publicação do Novexa: Oracle Cloud VM / Docker

## Produção 0.4.0 (09/12/2026)

Publicação autorizada após homologação da candidata `24fa6d0a`, com EVO-002/003, SEC-001 e EVO-005. Commit/tag funcional `b6d046a`/`0.4.0`. Backend ARM64 `novexa-api:0.4.0-b6d046a`, manifesto OCI `sha256:7c5dfa8855c1499c49449e7c4796261f57d9ca314890db659613d2ba06fc1e5d`, healthy/readiness 200; frontend Vercel `dpl_4eGbQ5YoX1HmkgjFhzK1yCsBj933` READY. PostgreSQL 17.6 com V84/V85 aplicadas e 77 migrations válidas. Backup fresco integral restaurado; rollback 0.3.3 validado mantendo V85. Sem vendas ou movimentações reais para testes, sem alteração do Site-Loja. [Manifesto e procedimento](RELEASE_CONSOLIDATION_001.md), [evidência estruturada](RELEASE_MANIFEST_0.4.0.json).

## Preflight anterior à publicação 0.4.0

Preflight live da RELEASE-CONSOLIDATION-001 confirmou backend `novexa-api:hotfix-0.3.3-33d7a91`, revisão OCI `33d7a91`, healthy/readiness 200, PostgreSQL 17.6 e 75 migrations até V83/checksum `1768329388`. Frontend Vercel 0.3.4, deployment `dpl_6VXap3UCX9nTarn1nrNp34BPXkWH`, SHA `ab6107d`. Nenhuma publicação 0.3.5/0.3.6 comprovada; tags remotas ausentes. A candidata consolidada 0.4.0-rc.1 ainda não foi publicada. [Manifesto e gates pendentes](RELEASE_CONSOLIDATION_001.md), [metadados sem credenciais](consolidation001-production-preflight.json).

## Registro histórico — Hotfix 0.3.2 (07/12/2026)

Publicado por fast-forward da `main` para o commit funcional `98784e1192f59d111b9669d4cb9eb5ffbeff45d9` e tag anotada `0.3.2`. Backend ARM64 `novexa-api:hotfix-0.3.2-98784e1`, config/Image ID `sha256:d5ed0a5296cde6e332bb5240d32d30d6865db7046a07dfe4702d147bd0b128e1`, JAR SHA-256 `7bcf4d605c954bf155d65236f57974a38a45a3dae4a3fcdc6138215da613a2a8`; readiness/liveness 200, Flyway V83 sem migration. Frontend Vercel `dpl_DyMY6af8KH6HHBwbwsd5pvTYXK5U` READY no domínio `https://novexa-erp.vercel.app`.

Backup `novexa-postgres-20261207T165254Z-97d73e17.dump` (1.775.317 bytes, SHA-256 `f7a4c4e7463b7158bd6345f5670988f136f3adecde7d63bf6b111dec4dd8cee7`); sidecar SHA-256 `526a3a3d4b7136e1898946d861735d9578ff2f020a7d2957abb35c152679e1c1`; `--no-prune`, zero remoções. Restore PostgreSQL 17.6 isolado aprovado, 75 migrations válidas, V83 checksum `1768329388`, 203 FKs validadas, zero índices inválidos. Smoke sem autenticação: frontend `/` e `/minha-loja-virtual`, API health e CORS oficial retornaram 200. Sem alterações comerciais, no Site-Loja ou Object Storage.

Rollback de aplicação: backend 0.3.1 `novexa-api:hotfix-0.3.1-02f3cf5` (Image ID `sha256:3ad7041575de3b8b8ee6d6c0b96320aa36c781f9ec40133b61c0a145debe274a`) e Vercel `dpl_9qQstfLVwFmjsgoySRqhz2G3KZbn`; manter o banco em V83, sem downgrade ou restauração automática.


## Publicação 05/12/2026 — Hotfix 0.3.1

O hotfix foi integrado por fast-forward e publicado após o backend ARM64 qualificado: `main` e tag anotada `0.3.1` apontam para `02f3cf5eaf34ffd7d904280b1de4abf1af330076`. Backend `novexa-api:hotfix-0.3.1-02f3cf5` (`linux/arm64`, config `sha256:3ad7041575de3b8b8ee6d6c0b96320aa36c781f9ec40133b61c0a145debe274a`, JAR `3f286e1ec92e5c7706fd297a1c00f012bb97ce698b149cc4567971e66557db57`) e Vercel `dpl_2GrZKmieuksEiChfauxoC7b8mS74` READY no alias `novexa-erp.vercel.app`. Backup fresco `novexa-postgres-20261205T044703Z-4b487a7e.dump`, 1.768.625 bytes, SHA-256 `803aea49f473afb827645bde4fef670d5f775bc4b207c6ce0d9c61e30024cec7`; `--no-prune`, sidecar e restore PG17.6 aprovados. Schema permaneceu V83/checksum `1768329388`; nenhuma migration aplicada. Rollback: imagem `novexa-api:release02-0.3.0-rc.1-be88c72`, Vercel `dpl_B2QBb8V65zCFKEMyKb8xX4CxxtDt`; manter V83 e não restaurar automaticamente. Smoke sem autenticação: probes UP, catálogo administrativo sem token 401, CORS oficial 200 e SPA `/minha-loja-virtual` HTTP 200. Não houve operações comerciais nem escrita no Object Storage; o Site-Loja não foi alterado. Não havia conta produtiva autorizada para validar a tela autenticada.
## Publicação 05/12/2026 — Release 0.3.0

A release 0.3.0 foi publicada a partir de release/0.3.0-rc.1, commit 86ed52986a67126f9b6cd8ad2c6d05bd28917e53, por fast-forward normal da main desde fb9ea28481ed1a8a7c524dea58ab2ab3bee0541d. A tag anotada 0.3.0 aponta para o commit publicado. A release inclui Ondas 0–2 e TASK-UX-12; TASK-UX-13.2.1 continua excluída.

- **Backup imediatamente anterior:** novexa-postgres-20261205T031750Z-b7d06e22.dump, 1.768.625 bytes, SHA-256 8df065a0ad920a0ea4b6943a47d5046dae4fa9d490b1da70cc07fc077236e514, sidecar validado, criado com --no-prune e retenção sem remoções. Restore integral em PG 17.6 isolado aprovado; 75 migrations Flyway válidas, V83 checksum 1768329388, 203 FKs validadas, zero índices inválidos. Nenhuma migration foi aplicada na publicação.
- **Backend Oracle ARM64:** novexa-api:release02-0.3.0-rc.1-be88c72; digest de manifesto ARM64 sha256:00f6b9562b158057b043de25a5e286e27cee0ebb9168013d362f49be405d5ca6; Image ID sha256:7cabccddef629d7857cffabbd6d574100f174aa57378f5e588c5f3419c6b23e7; JAR SHA-256 a7fcaf5c2cd33034c7ab46e80bfdb21fc57cd94b7ba4ddcb94fb4b8b6499c9aa. Container d350963ce1fc7784ec0345d734d44cd8e4dca20f8b1c5600c6cfd35266034b04 healthy, sem reinícios/OOM; readiness/liveness local e HTTPS 200. Vercel foi publicado somente após esse health.
- **Vercel ERP:** deployment dpl_4FHkhci9dxq9Rr1ZU6uEC8iS9sZX READY no commit 86ed52986a67126f9b6cd8ad2c6d05bd28917e53; aliases https://novexa-erp.vercel.app e https://novexa-erp-orion-4009.vercel.app. Bundle usa a API oficial, sem referências de loopback. SPA /, /produtos e /financeiro retornaram 200; GET /produtos sem token retornou 401; preflight CORS da origem oficial retornou 200.
- **Site-Loja:** mantido sem deploy no deployment dpl_DjAhU6SYooHefjBLnEU5vntVE2vp READY; raiz pública retornou 200. Nenhuma escrita em produtos, pedidos, estoque, financeiro ou Object Storage. Upload real OCI e GET de URL assinada não foram exercitados nesta janela; preservação foi assegurada pelo não-manuseio de objetos e configurações.
- **Limitações:** sem conta produtiva autorizada para smoke autenticado e sem identificação sintética válida de loja para consultar catálogo/imagem; não se inferem resultados de dashboard ou CRUD real. A segurança jurídica da política V83 não foi reavaliada. O build Vercel reportou 12 advisories na árvore npm: 10 moderados, 1 alto e 1 crítico. O audit --omit=dev identificou React Router 7.18.3 em modo Vite SPA e o crítico cross-spawn 7.0.6 em dependência de tooling; atualizar em tarefa própria, sem alteração de escopo nesta publicação.
- **Rollback de aplicação:** backend V83 novexa-api:kit-combo-v83-220583fe, Image ID sha256:ca8e2825e6dab9de0be3795a697d2b966373606680798950af72737714bb4926; frontend V83 dpl_FGDbcJbzBDEF79b8DZJadkqX342g. Manter PostgreSQL em V83; não fazer downgrade nem restaurar o dump automaticamente.

## Publicação 01/12/2026 — auditoria PostgreSQL V82

Publicação concluída da candidata aprovada `integration/postgres-audit-v82`, commit `4e21908bd39d87b7fe894651d89359d941d63973`. Nenhum build foi feito durante o deploy; foi usada a imagem ARM64 existente `novexa-api:postgres-audit-v82-4e21908`, Image ID `sha256:0d66d3cbb0706cdfbf8c221ebd86150b917d50281424ee7c7c15d32a5940e284`, com revisão OCI correspondente ao commit e SHA-256 do JAR `dcfbca19c528d7a86de8ac4a045897bd4ce095cead5b4ed266eacca554e1dd85`.

- **Banco:** PostgreSQL 17.6; Flyway V82 aplicada, 74 migrations numéricas bem-sucedidas, nenhuma falha; checksums V81 `339491416` e V82 `663722805`. As 11 FKs compostas estão validadas e `idx_mov_estoque_empresa_produto_historico` está válido/pronto.
- **Backup pré-publicação:** `novexa-postgres-20261201T140247Z-2039a413.dump`, 1.721.739 bytes, SHA-256 `e52d615f463734b22dd205cc11bff2185a59465bf82318d921a8139b250a95a6`; sidecar correspondente, permissões `0600`, `pg_restore --list` aprovado com 1.460 entradas e retenção desabilitada. A restauração integral representativa já havia sido validada no preflight isolado.
- **Saúde:** readiness/liveness HTTP 200 localmente e readiness 200 via HTTPS público/Nginx; container healthy, zero reinícios/OOM. Na amostra pós-startup: CPU 0,12%, memória 1,132 GiB/2 GiB e zero marcadores de erro crítico nos logs.
- **Configuração preservada:** perfil `prod`, porta interna 8080 em loopback, limite 2 GiB e restart `unless-stopped`; `SPRING_FLYWAY_TARGET=82`. `nginx -t` aprovado; Nginx não foi alterado. Nenhuma publicação Vercel ou alteração de dados/produtos/Object Storage foi feita.
- **Rollback da aplicação:** overlay `/home/ubuntu/novexa-publication-postgres-audit-v82-20261201/compose.rollback-hybrid-upload.yml` seleciona `novexa-api:hybrid-upload-f94584df` (Image ID anterior `sha256:c5594eea05ac3386ad063bf267636f8a42ea06f081ba407ce186faf41f1ecd42`, alvo Flyway 81). Em rollback, preservar a V82 já aplicada; não executar downgrade nem restaurar o banco automaticamente.
- **Catálogo:** a consulta read-only do banco identificou nove vínculos de publicação, um publicado e elegível. O resultado público vazio era anterior à publicação desse item. Na verificação final, o endpoint retornou HTTP 200, ETag e um produto; a rota assinada `/imagens/produtos/1/613` retornou HTTP 200, `image/webp`, 18.192 bytes, SHA-256 `73da40b3dc5cb3222e3729b02167396161ab6d1fc6d84e34c1452547bb836a57`. O Site-Loja mostrou o produto e a imagem; o estado `SOLD_OUT` desabilita a compra. Nenhuma escrita em produto/imagem foi feita nesta verificação.
- **Git e Vercel:** a V82 publicada foi consolidada por fast-forward na `main` e na referência `release/0.2.0-v82`, preservando `release/0.2.0-v81` e a branch/worktree original do Codex. O deployment ERP anterior `dpl_3TRTuXiBzXNr5mzM7eS1x1tMnyJM` estava READY em `main`/commit `06582d0d` e foi preservado para rollback. O deployment Site-Loja `dpl_4j1o8nSbh1z3WcC1bPKeY7jcUm9f` estava READY; seu SHA de origem não foi exposto, portanto não se atribui a ele o commit `c309db8`. Nenhum deployment manual do Site-Loja foi feito. O resultado do deployment ERP automático após a sincronização e a URL/API de produção são confirmados no relatório final desta entrega.

O deploy de backend descrito nesta seção não alterou Vercel, produtos, dados ou Object Storage e não fez push/merge no seu momento. A sincronização Git autorizada foi uma etapa posterior, registrada acima.

## Publicação 30/11/2026 — upload híbrido de imagens

Publicação concluída a partir da candidata isolada `copilot/product-image-upload-integration-20261130`. O backend em produção corresponde ao merge `de9d6e87ecb0ccfeb0facacd7fd293d3bb5a437f` (pais `826fb36` e `f94584df`); o frontend foi implantado a partir do HEAD documental `dbaf015092252a9d5606a962bba129fc79a0e645`, único commit posterior ao merge e limitado à documentação.

- **Backend:** imagem `novexa-api:hybrid-upload-f94584df`, Linux ARM64; ID qualificado `sha256:0103e90d6b54f5b9c6ef350e31aa1d3fe81612f4b85455d27cc75c94a3cc941b`; ID importado na Oracle `sha256:c5594eea05ac3386ad063bf267636f8a42ea06f081ba407ce186faf41f1ecd42` após `docker load`, com camadas e configuração conferidas; SHA-256 do JAR `2e5acfe3c83db8f57350b2ee05fd49f5043559439d989083c66fa66b9c52861d`.
- **Flyway:** 73 migrations validadas; schema V81 atualizado; nenhuma migration executada nesta publicação. O backup vigente `novexa-postgres-20261130T060002Z-a73d9dcc.dump` estava disponível, com SHA-256 `a5463e86b405a59bace9ecee58ab257979c328ed1f1bd661cc1d9966eb61ef80`; arquivo e sidecar conferidos, sem restore completo.
- **Saúde:** readiness/liveness HTTP 200; container healthy e zero reinícios. Na verificação final: CPU 0,07%, memória 1,071 GiB/2 GiB e zero entradas ERROR recentes.
- **Nginx:** `client_max_body_size 11m` limitado à rota de upload; `nginx -t` aprovado e serviço ativo. Configuração anterior preservada em `/var/backups/novexa-nginx/novexa-api.pre-hybrid-upload-20261130`, SHA-256 `1b5097304050922a891dd6a2af4b6b725dc4988b4d786d3d4366605cad5492e5`.
- **Frontend:** Vercel deployment `dpl_DwfYXw6Huzryy6beM9dKEw7pjA1u`, READY, alias `https://novexa-erp.vercel.app`; build de produção aprovado e bundle aponta para a API produtiva. O deployment anterior `dpl_6ZCNGe7gmcN57xcTnAGSMDozQkid` continua READY.
- **Validação:** qualificação ARM64 e testes direcionados aprovados (52 backend de integração e 16 frontend; build de produção aprovado). CORS e probes responderam corretamente. Após a publicação, o usuário realizou teste prático e confirmou o sucesso do upload. Nenhum produto foi alterado nem arquivo de teste gravado no bucket pelo agente.
- **Catálogo público — pendência:** resposta HTTP 200 com ETag, cache público e 304 condicional. O JSON tem a estrutura correta `{"produtos":[...]}`, confirmada também pelo DTO `CatalogoPublicoLojaDTO`; a lista retornou zero itens. A consulta usou o `publicId` configurado e o endpoint correspondente; portanto, zero não decorreu de leitura do campo errado. Sem produto elegível não houve URL de imagem para verificar. Investigar a causa sem alterar dados ou regras de publicação.
- **Rollback:** imagem anterior `novexa-api:v81-c6a4409` preservada; frontend pode voltar ao deployment anterior; configuração Nginx anterior arquivada. Sem downgrade do banco. O procedimento de publicação está em [PROCEDIMENTO_UPLOAD_HIBRIDO.md](PROCEDIMENTO_UPLOAD_HIBRIDO.md).

**Atualização histórica de Git (01/12/2026):** a regularização da base foi concluída em `06582d0d7b6a87d39d7722e1b96a2df66532996b`; `main`, `origin/main` e `release/0.2.0-v81` estão alinhadas. A V82 foi publicada posteriormente a partir da branch local `integration/postgres-audit-v82`, commit `4e21908bd39d87b7fe894651d89359d941d63973`; sua sincronização com GitHub/main permanece pendente e não foi autorizada nesta publicação.

## Publicação 23C/23D/23D.1 — 05/11/2026

Backend funcional `1d29b44`, imagem `sha256:7ccc3ee323b08383c2b1411b0c4a6990673c3c43a3e3c904b4c7020838541951`, V63/checksum `-1070743001`, probes UP, zero reinícios. Aos seis Compose anteriores soma-se `/home/ubuntu/novexa-sprint23cd-20261105/compose.sprint23cd.yml` (target63). Backup completo restaurado, V62→V63 e Hibernate validate qualificados; dados anteriores preservados. Recuperação: imagem compatível fixada `novexa-api:sprint23cd-v63-recovery-20261105`; não usar binário V62 após parciais nem reverter schema/restaurar automaticamente. Smoke autenticado pendente. [Evidências, frontend e estado final](../audits/publicacao-sprint23cd-contas-pagar.md). Procedimentos abaixo são históricos e não substituem a composição vigente.

## Publicação anterior — guardrails 19D, 27/10/2026

Backend `dafff828ba66db3c7dc022ff9cf9664263d507b9`, imagem `sha256:0f8ebbf6c87f3a0c16983d6df17ebae62a6e6a365216b013b7603b4102cbfa79`, apenas filtro HTTP alterado. Compose original mais `/home/ubuntu/novexa-release19d-20261027/compose.guardrails19d.yml`; Flyway V59, nenhuma migration aplicada. Health/probes UP. Recuperação direta para a imagem 19B abaixo, arquivada e íntegra; não restaurar banco para esta mudança. Frontend permanece funcionalmente 19B. Smoke autenticado pendente de sessão disponível. [Registro 19D](../audits/publicacao-performance-custos-tarefa19d.md).

## Horário oficial

Preservar `TZ=America/Sao_Paulo` no Compose e `-Duser.timezone=America/Sao_Paulo` nas opções da JVM da imagem. O bootstrap também fixa a zona antes do Spring iniciar; o startup registra `Horário oficial Novexa: America/Sao_Paulo; zona JVM: America/Sao_Paulo`. Conexões da aplicação executam `SET TIME ZONE 'America/Sao_Paulo'` somente na própria sessão; nenhuma alteração global no PostgreSQL é necessária. Não alterar timestamps históricos durante deploy. O relógio operacional explícito continua correto mesmo quando a máquina usa outra zona. Uma alteração de `JAVA_TOOL_OPTIONS` substitui os defaults completos e deve preservar a opção de timezone. Esta documentação não comprova o runtime da VM; confirmar o log no deploy manual.

Perfil implementado: `prod`, Java 21 / Spring Boot 3.5.4, PostgreSQL e migrations Flyway versionadas no repositorio. As instruções operacionais gerais abaixo não substituem o registro da publicação vigente acima.

Estrategia atual: **Vercel (React/Vite) -> Oracle Cloud VM Ubuntu (Nginx/HTTPS -> Docker/Spring Boot) -> Supabase (PostgreSQL e Storage legado) + OCI Object Storage (novas imagens)**. Render foi abandonado; `2b6a027` e `bc1ca42` sao historico, nao instrucoes atuais. Cloud Run tambem nao e destino desta etapa. Uma VM, um backend, sem PostgreSQL local, Redis, Kubernetes ou nova automacao CI/CD.

## Configuracao e secrets

Ativar `SPRING_PROFILES_ACTIVE=prod`. Sem perfil explicito, `application-default.properties` preserva a importacao local de `config/application-local.properties`; `prod` nao importa esse arquivo. Nao misturar os perfis `prod` e `default`. O Dockerfile ativa `prod` por padrao e nao copia `config`, `.env` ou credenciais.

| Variavel | Uso / regra |
|---|---|
| `DB_URL` | JDBC PostgreSQL, banco dedicado ao ambiente. Sem usuario/senha na URL. |
| `DB_USERNAME` | Usuario com privilegios somente no banco/schema Novexa. |
| `DB_PASSWORD` | Secret obrigatorio, nunca no Git, Dockerfile, argumento de build ou comando literal. |
| `JWT_SECRET` | Secret aleatorio de no minimo 32 bytes UTF-8; diferente por ambiente. |
| `JWT_EXPIRATION_MS` | Expiração positiva, padrão 3600000 (uma hora). Atividade no frontend solicita renovação autenticada; polling não renova. |
| `JWT_MAX_SESSION_MS` | Limite absoluto desde o login, padrão 28800000 (oito horas). Renovação não altera o início assinado nem ignora revogação. |
| `CORS_ALLOWED_ORIGINS` | Origem HTTPS real do frontend Vercel; multiplas origens separadas por virgula, sem caminho, barra final, wildcard ou credenciais. |
| `OCI_REGION` | Região OCI da VM e do bucket Object Storage. |
| `OCI_NAMESPACE` | Namespace Object Storage existente, obtido pelo administrador; não é credencial. |
| `OCI_BUCKET` | Bucket privado existente; padrão de aplicação `novexa-produto-imagens`. A aplicação não cria buckets. |
| `API_PUBLIC_URL` | Origem HTTPS pública da API, sem caminho ou barra final; usada nos links temporários de imagem. |
| `IMAGE_URL_TTL_SECONDS` | Validade dos links temporários, entre 60 e 86400 segundos; padrão 900. |
| `IMAGE_MAX_CONCURRENT_CONVERSIONS` | Opcional: máximo de conversões raster JPEG/PNG→WebP simultâneas na JVM (1 a 16; padrão 2). |
| `IMAGE_CONVERSION_ACQUIRE_TIMEOUT_MS` | Opcional: tempo máximo de espera na fila de conversão em ms (padrão 15000). |
| `MULTIPART_MAX_FILE_SIZE` / `MULTIPART_MAX_REQUEST_SIZE` | Opcionais: limites do Multipart Spring Boot para entrada bruta antes da conversão WebP (padrões `10MB` / `11MB`; o objeto WebP final armazenado no OCI permanece limitado a 2 MB). |
| `SUPABASE_URL` / `SUPABASE_BUCKET` | Opcionais e apenas para ler referências legadas; informar ambos ou nenhum. Não há chave Supabase de escrita. |
| `PORT` | Configuravel; Compose usa 8080 por padrao, mantendo publicacao somente em loopback. |
| `JAVA_TOOL_OPTIONS` | Opcional: substitui integralmente os defaults de memoria/GC da imagem. |
| `DB_POOL_MAX` / `DB_POOL_MIN` | Padroes 5 / 0 por instancia. Ajustar ao limite global do banco. |
| `DB_CONNECTION_TIMEOUT_MS` | Padrao 5000; deve ser maior que o timeout de validacao de 2000 ms. |
| `GEOCODING_URL` / `GEOCODING_USER_AGENT` | Opcionais, seguem contrato existente; URL vazia preserva preenchimento manual. |

Secrets ficam em `/etc/novexa/novexa-api.env` na VM, fora do checkout, com acesso somente root (arquivo 600, diretorio 700). Usar Compose via sudo; acesso ao Docker equivale a privilegios root e permite inspecionar o ambiente do container. Nao distribuir secrets em terminal, logs, tickets ou saida de `docker inspect`/`compose config`. Rotacionar secrets editando o arquivo e recriando o container; trocar `JWT_SECRET` invalida tokens anteriores. Arquivos ignorados nao protegem um secret ja commitado: revisar diff/historico e rotacionar qualquer credencial exposta.

Antes de inicializar datasource/Flyway, startup rejeita propriedades obrigatorias vazias, JWT curto, banco nao PostgreSQL, CORS nao HTTPS/generico e overrides inseguros de Hibernate/Flyway. A mensagem de validacao informa a propriedade, nunca seu valor. Hikari e JwtService validam seus limites adicionais.

## Banco / migrations

- Usar banco exclusivo por ambiente; testar primeiro em staging, nunca contra producao para homologar.
- Garantir backup e restauracao testada antes de publicar. Em base antiga, conferir CPFs normalizados duplicados antes da V32; nao apagar usuarios nem realizar backfill automatico para contornar a constraint.
- Antes da V33, conferir documentos de fornecedores normalizados duplicados dentro do mesmo tenant. Havendo conflito, regularizar explicitamente; nao deduplicar/apagar fornecedores automaticamente. Conferir a compatibilidade do consumidor frontend em [fornecedores.md](../architecture/fornecedores.md).
- `ddl-auto=validate`, Flyway habilitado, `validate-on-migrate=true`, `baseline-on-migrate=false`, `clean-disabled=true`. Schema desconhecido, checksum divergente ou incompatibilidade Hibernate deve impedir startup.
- Nunca editar migration aplicada, usar `clean` ou `repair` para esconder divergencia. Baseline de banco preexistente exige procedimento revisado fora do startup automatico.
- O MVP migra durante startup usando a coordenacao existente do Flyway. Provisionar permissoes DDL no schema para o usuario usado nessa etapa; nao conceder superuser. Futuramente separar usuario de migration/runtime requer mudar o procedimento de deploy, nao desligar validacao silenciosamente.
- Usar conexao PostgreSQL direta ou pooler em modo session para migrations; nao usar pooler transaction com locks de sessao do Flyway. Manter rede privada quando disponivel ou TLS com verificacao de certificado para banco publico. Configurar CA/`sslmode=verify-full` conforme o provedor; nao usar conexao publica sem protecao.
- Dimensionar `DB_POOL_MAX * containers simultaneos` mais jobs/manutencao abaixo do limite de conexoes. O Compose usa um backend; nao aumentar pool/replicas sem medir. Defaults 5/0 preservados.
- `minimum-idle=0`, timeout de conexao 5s, validacao 2s, idle 10min e max-lifetime 30min sao valores iniciais, nao tuning homologado de carga. Revisar timeouts de rede do provedor.

## Seguranca / erros

JWT, perfis e isolamento tenant existentes permanecem. Sem HTTP Basic, formulario/session ou usuario de seguranca gerado em `prod`. CORS nao substitui autenticacao e nao bloqueia chamadas diretas fora do browser.

API envia CSP restritiva, Referrer-Policy, nosniff, frame DENY e headers de cache existentes. HSTS e emitido quando a requisicao e reconhecida como HTTPS. `server.forward-headers-strategy=native` permite reconhecer TLS terminado no Nginx confiavel; nao expor o container diretamente a proxies nao confiaveis nem ampliar `internal-proxies` para `.*`. O proxy sobrescreve headers encaminhados; conferir reconhecimento de HTTPS/HSTS na VM sem relaxar seguranca.

Erros funcionais e status 400/401/403/404/409 permanecem; JSON/tipos malformados retornam 400. Erro inesperado retorna 500 generico com orientacao para informar `X-Request-ID`, sem SQL, senha, stacktrace ou mensagem interna. Os detalhes automaticos de erro do servidor estao desabilitados. Logs de infraestrutura/startup podem conter diagnostico interno: restringir acesso SSH/Docker e copias dos logs.

## Health / observabilidade

Endpoints GET publicos, na mesma porta da API e sem JWT:

- `/actuator/health`: status agregado, sem componentes/detalhes de banco.
- `/actuator/health/liveness`: estado da aplicacao, sem dependencia de banco para evitar reinicios em cascata.
- `/actuator/health/readiness`: estado da aplicacao + banco; DOWN retorna 503.

Somente health e exposto; env/configprops/loggers/metrics nao sao publicados. Os grupos podem aparecer por nome no health agregado, sem dados internos. Verificar readiness apos startup e liveness para o estado do processo. `restart: unless-stopped` reinicia por saida/reboot, nao por health DOWN: nao criar reinicio automatico por indisponibilidade compartilhada do banco. SecurityConfig permanece intacta.

Toda resposta recebe `X-Request-ID`: um valor de 1..64 caracteres `[A-Za-z0-9._-]` recebido e reutilizado; ausente/invalido gera UUID. Nao e identificador de autenticacao nem de idempotencia financeira. CORS permite/expoe esse header. MDC e limpo/restaurado ao terminar a requisicao.

Logs JSON em stdout possuem `severity`, `requestId`, metodo, template da rota, status e duracao. Negacoes antes do controller usam `route=unmapped`. Nao registrar bodies, query strings, Authorization, CPF, senha ou tokens. Usar logs Docker/Compose e acompanhar 5xx, probes, reinicios e conexoes esgotadas. Erros inesperados registram tipo da excecao, nao sua mensagem/payload.

## VM Ubuntu e instalacao Docker

Provisionar Ubuntu Server 24.04 LTS em Oracle Cloud, Ampere A1 (`aarch64`) ou x86_64. Planejar pelo menos 4 GiB de RAM para SO, Nginx, runtime limitado a 2 GiB e build Maven; isso e ponto inicial, nao dimensionamento homologado. Reservar disco para imagens/build e logs. Usar IP publico estavel, subnet com rota para Internet Gateway e SSH por chave, com acesso administrativo restrito.

Comandos abaixo sao para executar **na VM nova**, nao na maquina local. Se ja houver Docker/containerd, revisar conflitos conforme documentacao oficial antes de instalar; nao remover dados/servicos existentes automaticamente.

```bash
sudo apt-get update
sudo apt-get install -y ca-certificates curl git nginx ufw certbot python3-certbot-nginx
sudo install -d -m 0755 /etc/apt/keyrings
sudo curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
sudo chmod a+r /etc/apt/keyrings/docker.asc
. /etc/os-release
sudo tee /etc/apt/sources.list.d/docker.sources > /dev/null <<EOF
Types: deb
URIs: https://download.docker.com/linux/ubuntu
Suites: ${UBUNTU_CODENAME:-$VERSION_CODENAME}
Components: stable
Architectures: $(dpkg --print-architecture)
Signed-By: /etc/apt/keyrings/docker.asc
EOF
sudo apt-get update
sudo apt-get install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin
sudo systemctl enable --now docker nginx
sudo docker version
sudo docker compose version
uname -m
```

Exigir Compose >= 2.30 para `env_file.format: raw` e Docker Engine atualizado (>= 28 para protecao de portas publicadas em loopback). Nao conceder grupo Docker indiscriminadamente. O build seleciona a arquitetura nativa da VM; nao fixar amd64 no Ampere. Tags atuais `maven:3.10.0-eclipse-temurin-21-noble` e `eclipse-temurin:21-jre-jammy` declaram `arm64v8`/amd64 nos metadados oficiais. Build ARM64 real ainda precisa ser validado na VM; preservar Java 21/Maven Wrapper/non-root/ENTRYPOINT exec-form. Nao assumir tags imutaveis; registrar imagem/digest e revisar vulnerabilidades antes de liberar trafego.

## Checkout e ambiente externo

```bash
git clone https://github.com/lucassaraivalara/novexa-erp.git
cd novexa-erp
git checkout main
git pull --ff-only origin main
cd backend/novexa-api
sudo install -d -m 700 /etc/novexa
sudo touch /etc/novexa/novexa-api.env
sudo chmod 600 /etc/novexa/novexa-api.env
sudoedit /etc/novexa/novexa-api.env
```

Se repositorio privado, configurar acesso Git autorizado na VM sem token na URL ou no historico do shell. Preencher o arquivo externo privadamente: linhas `CHAVE=valor`, **sem aspas**, sem comentarios no fim da linha. `raw` preserva `$` e aspas literalmente, evitando interpolacao das senhas. Exemplo abaixo nao contem valores secretos e nao e suficiente para iniciar a aplicacao:

```dotenv
SPRING_PROFILES_ACTIVE=prod
DB_URL=
DB_USERNAME=
DB_PASSWORD=
JWT_SECRET=
CORS_ALLOWED_ORIGINS=
OCI_REGION=
OCI_NAMESPACE=
OCI_BUCKET=novexa-produto-imagens
API_PUBLIC_URL=
IMAGE_URL_TTL_SECONDS=900
SUPABASE_URL=
SUPABASE_BUCKET=
```

Usar valores reais do Supabase existente, sem alterar banco/schema. `DB_URL` deve ser JDBC (`jdbc:postgresql://HOST:PORT/DATABASE`), nao URI `postgres://`; usuario/senha separados. Para VM IPv4-only, usar o endpoint **session pooler** fornecido pelo painel quando a conexao direta exigir IPv6; nao adivinhar host/usuario e nao trocar para transaction pooler. Preservar contrato Flyway e TLS com verificacao do servidor. Se precisar de CA, armazenar fora do Git e montar somente o certificado publico read-only via override Compose, com `sslrootcert` apontando para caminho interno; nunca desativar validacao do banco para contornar rede.

`CORS_ALLOWED_ORIGINS` recebe a origem HTTPS definitiva do Vercel; `API_PUBLIC_URL` recebe a origem HTTPS pública da API. OCI usa Instance Principal: não definir API keys, config files ou chaves privadas no env_file. Para imagem containerizada, validar que o container alcança o IMDS da VM em `169.254.169.254` e o endpoint regional de Object Storage por TLS/443. O Compose atual mantém bridge e bind de API em loopback; não ativar `network_mode: host` para contornar IMDS. Se o bridge não alcançar o endpoint, ajustar a rota/regras de egress de forma restrita e qualificar no ambiente isolado antes de produção. Supabase permanece somente como leitura de referências antigas; informar `SUPABASE_URL` e `SUPABASE_BUCKET` juntos quando ainda houver imagens legadas.

## Bucket OCI de teste isolado

Para qualificar a candidata sem tocar no bucket produtivo, criar manualmente um bucket separado chamado `novexa-image-test-v80-20261127` (se já existir, escolha outro nome e atualize a policy e as variáveis de teste). Usar a região `sa-saopaulo-1`, o compartimento raiz `lucasslsistemas`, acesso privado (`NoPublicAccess`), tier Standard, chave gerenciada pela Oracle e versionamento desativado. Não criar regra de retenção ou lifecycle para o teste. O bucket de produção e os buckets de backup ficam fora desta validação.

Reutilizar a Dynamic Group existente `novexa-backup-vm` no domínio `Default`; não criar nem alterar grupo e não editar políticas de backup. Esta declaração não revoga permissões concedidas por políticas existentes. Criar uma policy na raiz da tenancy, usando esta única declaração para o bucket de teste:

```text
Allow dynamic-group novexa-backup-vm to manage objects in tenancy where all {target.bucket.name='novexa-image-test-v80-20261127', target.object.name='empresas/*', any {request.permission='OBJECT_CREATE', request.permission='OBJECT_READ', request.permission='OBJECT_DELETE'}}
```

A condição limita operações ao bucket e às chaves de imagens sob `empresas/*`; não concede criação/listagem/alteração de buckets, `OBJECT_OVERWRITE`, PAR nem acesso adicional aos buckets de backup. O upload usa chaves UUID novas ao substituir uma imagem, então não exige overwrite. Para o domínio `Default`, a referência da policy usa o nome do dynamic group sem prefixo de domínio. A sintaxe de condições por bucket/objeto e permissões está documentada pela [Oracle para políticas do Object Storage](https://docs.oracle.com/en-us/iaas/Content/Identity/policyreference/objectstoragepolicyreference.htm) e há exemplos de restrição por bucket e prefixo nos [common policies da Oracle](https://docs.oracle.com/en-us/iaas/Content/Identity/Concepts/commonpolicies.htm).

No backend de teste, configurar somente estas variáveis (namespace é o identificador do Object Storage, não segredo):

```dotenv
OCI_OBJECT_STORAGE_IT=true
OCI_IMAGE_TEST_BUCKET=novexa-image-test-v80-20261127
OCI_IMAGE_TEST_NAMESPACE=<namespace exibido no console OCI>
OCI_IMAGE_TEST_REGION=sa-saopaulo-1
```

Executar `mvn -Dtest=OracleObjectStorageIntegrationTest test` na VM `novexa-server` em checkout isolado da candidata, sem iniciar a aplicação nem conectar ao PostgreSQL. O teste gera chaves aleatórias no prefixo, faz upload/leitura/substituição/exclusão e tenta remover os objetos em `finally`. Para qualificar o caminho Docker separadamente, confirmar que o container do backend alcança o IMDS `169.254.169.254` e a API regional OCI por HTTPS/443 antes de ativar a configuração no runtime. Não testar com `novexa-produto-imagens`.

## Limpeza e cliente OCI de imagens

A migration V80 cria `produto_imagem_limpeza_pendente`, uma fila durável para exclusões OCI que falharam. Aplicá-la somente na release composta após confirmar a versão Flyway real e gerar/validar o backup previsto no procedimento. O scheduler tenta tarefas vencidas a cada 60 segundos (ajustável por `produto.imagens.limpeza.intervalo-ms`), com backoff de 1 a 60 minutos. Ele valida a chave e os IDs da empresa/produto e consulta `produtos.imagem_path` antes da exclusão; tarefas não apagam referências ainda usadas. A fila não inclui links legados Supabase.

O runtime Java também precisa da dependência oficial `oci-java-sdk-common-httpclient-jersey` na mesma versão do SDK OCI. Sem provider HTTP, o cliente OCI não consegue consultar IMDS nem assinar chamadas. O cliente é lazy; a primeira operação de storage exige Instance Principal funcional no container, bucket/namespace/região configurados e egress HTTPS para Object Storage.

## Memoria e Compose

Defaults runtime: `-Xms256m -Xmx1g -XX:+UseG1GC -XX:+ExitOnOutOfMemoryError`. Heap explicito nao cresce conforme toda a RAM da VM; G1 e apropriado como ponto inicial Java 21, sem tuning adicional. Foram removidos heap 64/256 MiB, metaspace 128 MiB, code cache 32 MiB, direct memory 16 MiB e Serial GC do Render Free.

Para override completo, adicionar `JAVA_TOOL_OPTIONS=...` no arquivo externo, incluindo limites desejados e `-XX:+ExitOnOutOfMemoryError`; recriar o container com `up -d --force-recreate`. O Compose nao redefine essa variavel. Seu limite inicial de container e 2 GiB (heap + memoria nativa); nao equivale a teste de carga nem garante startup se a VM estiver sem recursos. Medir RSS, pausas e latencia antes de ajustar. Maven build nao recebe os limites/secrets do runtime.

`compose.prod.yml` sobe somente `novexa-api`, com restart `unless-stopped`, logs rotacionados 10 MiB x 3, stop grace 20s e mapeamento `127.0.0.1:8080:8080`. Propriedades Spring continuam `server.port=${PORT:8080}` e bind `0.0.0.0` dentro do container. Compose fixa perfil prod e sincroniza PORT com a porta interna; nao confiar em PORT divergente no env_file.

Overrides operacionais do Compose sao variaveis do shell (nao do env_file): `NOVEXA_ENV_FILE` (default `/etc/novexa/novexa-api.env`), `NOVEXA_MEMORY_LIMIT` (default `2g`) e `NOVEXA_CONTAINER_PORT` (default `8080`, host continua loopback:8080). Com sudo, usar `sudo env NOVEXA_MEMORY_LIMIT=... docker compose -f compose.prod.yml ...`; manter os mesmos overrides em todos os comandos de deploy. Nao aumentar heap sem deixar margem nativa e recursos para o SO.

Primeiro validar com Supabase de staging e variaveis corretas; iniciar o container executa Flyway automaticamente. Nao fazer smoke contra banco produtivo. Em `backend/novexa-api`:

```bash
sudo docker compose -f compose.prod.yml config --quiet
sudo docker compose -f compose.prod.yml build --pull
sudo docker compose -f compose.prod.yml up -d
sudo docker compose -f compose.prod.yml ps
sudo docker compose -f compose.prod.yml logs --tail=100 novexa-api
curl --fail http://127.0.0.1:8080/actuator/health/readiness
```

`config --quiet` valida sem imprimir secrets. Aguardar startup antes do curl; 503/readiness exige investigar banco/configuracao. Nao iniciar sem variaveis obrigatorias. Runtime non-root e shutdown graceful Spring 8s por fase preservados; validar SIGTERM/requisicao em andamento na VM, sem presumir que 20s cobrem qualquer transacao.

## Firewall Oracle e Ubuntu

Na Security List ou NSG da VNIC: permitir ingress TCP 22 somente do CIDR administrativo; 80/443 das redes publicas atendidas. Se IPv6 estiver habilitado, revisar regras IPv6 tambem. Nao abrir ingress 8080 nem 5432. Permitir egress necessario para DNS, HTTPS (Supabase Storage/apt/registries/Let's Encrypt) e PostgreSQL no endpoint externo escolhido; nenhuma regra torna PostgreSQL local necessario.

Revisar `sudo ufw status verbose`, `sudo iptables -S` e regras existentes da imagem Oracle antes de mudar firewall. Nao limpar/resetar regras Oracle ou bloquear servicos reservados. Manter sessao SSH atual e console de recuperacao disponiveis; liberar seu IP correto antes de habilitar UFW. Na VM nova usando UFW:

```bash
read -r -p 'CIDR administrativo real para SSH: ' ADMIN_CIDR
sudo ufw allow from "$ADMIN_CIDR" to any port 22 proto tcp
sudo ufw allow 80/tcp
sudo ufw allow 443/tcp
sudo ufw default deny incoming
sudo ufw default allow outgoing
sudo ufw enable
sudo ufw status verbose
```

Regras UFW nao substituem NSG/Security List nem regras preexistentes da VM; confirmar acesso externo e remover permissoes genericas de SSH somente apos testar uma segunda conexao. Docker pode contornar regras UFW para portas publicadas: manter bind `127.0.0.1`, nunca `0.0.0.0:8080`. Sem 5432 publico/local.

## Nginx e HTTPS

Criar DNS A do **dominio real da API** para o IP publico da VM. Publicar AAAA somente com IPv6 funcionando ponta a ponta. Substituir `API_DOMAIN` abaixo antes de usar; nao ha dominio ficticio configurado na aplicacao. Criar `/etc/nginx/sites-available/novexa-api` com `sudoedit`:

```nginx
server {
    listen 80;
    server_name API_DOMAIN;
    server_tokens off;
    client_max_body_size 11m;
    access_log off;

    location / {
        proxy_pass http://127.0.0.1:8080;
        proxy_http_version 1.1;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $remote_addr;
        proxy_set_header X-Forwarded-Host $host;
        proxy_set_header X-Forwarded-Proto $scheme;
        proxy_set_header X-Forwarded-Port $server_port;
        proxy_set_header Forwarded "";
    }
}
```

O proxy sobrescreve headers enviados pelo cliente; nao adicionar CORS no Nginx, pois a API ja o controla. O limite `client_max_body_size 11m;` acomoda a requisição multipart de até 11 MiB exigida pelo upload híbrido (arquivo de até 10 MiB mais o multipart). Esta é a configuração versionada candidata; aplicar no Nginx produtivo somente na publicação autorizada, validar com `nginx -t` e manter cópia da configuração anterior para rollback. Access log desabilitado neste site para nao registrar query strings/PII; diagnostico continua em stdout da API. O bloco HTTP e apenas bootstrap de certificado: **nao publicar uso da API/frontend antes do HTTPS**.

```bash
sudo ln -s /etc/nginx/sites-available/novexa-api /etc/nginx/sites-enabled/novexa-api
sudo nginx -t
sudo systemctl reload nginx
read -r -p 'Dominio real da API: ' API_DOMAIN
sudo certbot --nginx -d "$API_DOMAIN" --redirect
sudo nginx -t
sudo systemctl reload nginx
sudo systemctl enable --now certbot.timer
sudo certbot renew --dry-run
curl --fail "https://$API_DOMAIN/actuator/health/readiness"
```

O symlink e criado uma unica vez; se ja existir, revisar em vez de sobrescrever. Certbot emite certificado Let's Encrypt e configura redirect HTTP -> HTTPS. DNS/80/443 precisam estar acessiveis para validacao/renovacao. Confirmar certificado valido, renovacao automatica, HTTPS/HSTS e porta 8080 inacessivel externamente. No Vercel, a URL da API deve ser HTTPS do dominio real; nenhuma alteracao frontend nesta tarefa. Nao adicionar autenticacao basica que quebre CORS/probes nem relaxar SecurityConfig.

## Logs, reboot e novas versoes

```bash
sudo docker logs --tail=100 -f novexa-api
sudo docker compose -f compose.prod.yml logs --tail=100 -f novexa-api
sudo docker stats --no-stream novexa-api
sudo systemctl is-enabled docker nginx
```

Docker habilitado + `unless-stopped` recuperam o container apos reboot. Um container parado manualmente continua parado; usar `compose up -d` para retomar. Confirmar reboot controlado na homologacao, TLS e readiness apos retorno. Nao adicionar systemd separado para a aplicacao nem stack de observabilidade.

Atualizar a partir do checkout limpo na VM, preservando o arquivo externo e validando backup/compatibilidade das migrations antes de publicar:

```bash
git status -sb
git pull --ff-only origin main
cd backend/novexa-api
sudo docker compose -f compose.prod.yml build --pull
sudo docker compose -f compose.prod.yml up -d --force-recreate
sudo docker compose -f compose.prod.yml logs --tail=100 novexa-api
curl --fail http://127.0.0.1:8080/actuator/health/readiness
```

Executar git a partir da raiz (se estiver no backend, retornar antes do `cd`). Recriar aplica mudancas no env_file; `restart` sozinho nao atualiza variaveis. Build ocorre antes de substituir o container; este fluxo tem breve indisponibilidade e nao promete zero downtime. Registrar commit/imagem anterior para rollback revisado; rollback de imagem nao desfaz migration. Nao usar reset/clean/rebase/force para atualizar. Nenhum CI/CD novo.

## Checklist de publicacao

- [ ] Branch/commit revisado; testes direcionados, package e diff check aprovados; confirmar limitacoes da suite completa.
- [ ] Build Docker, scan e execucao como non-root aprovados no ambiente com Docker.
- [ ] Secrets fora do Git/imagem/frontend; permissoes 600/700 e acesso SSH/Docker restritos.
- [ ] Banco correto, backup/restauracao, rede/TLS, permissoes, CPFs e capacidade de conexoes conferidos.
- [ ] Migrations Flyway versionadas e Hibernate validate aprovados em staging; nenhuma alteracao de migration antiga.
- [ ] Empresa e ADMIN inicial provisionados por procedimento autorizado, sem seed de senha/secrets em Git; login e acesso administrativo conferidos.
- [ ] CORS permite apenas dominio aprovado; origem nao permitida negada; header X-Request-ID acessivel no browser.
- [ ] Probes 200 em banco disponivel; readiness 503 com banco indisponivel e liveness nao reinicia por falha compartilhada de banco.
- [ ] Confirmar loopback:8080, NSG/firewall, DNS, HTTPS/HSTS, renovacao TLS, memoria e graceful shutdown sob SIGTERM.
- [ ] Login, JWT real, perfis, tenant e E2E operacional/financeiro homologados com frontend real em staging.
- [ ] Logs/alertas e acesso ao suporte por request ID revisados, sem payload/PII ou secrets.
- [ ] Reboot/restart testados; observar 5xx, latencia, conexoes e integridade; plano de rollback revisado.

### Checklist Preventivo de Performance e Custos (Tarefas com Impacto Operacional)

Aplicavel a alteracoes em fluxos operacionais, consultas frequentes, banco de dados ou timers frontend (nao obrigatorio para tarefas cosmeticas/triviais):

1. **A alteracao introduz consultas frequentes?** Justificar a cadencia operacional e assegurar que leituras frequentes utilizem projecoes enxutas, sem trazer entidades completas.
2. **Existe carregamento desnecessario de dados?** Assegurar que colunas pesadas (Base64, BLOBs, textos longos, JSONs complexos) nao sejam carregadas sem solicitacao explicita (fetch LAZY com enhancement ou DTOs especificos).
3. **O numero de usuarios multiplica o custo?** Avaliar se 10, 50 ou 100 caixas/usuarios concorrentes manterao o trafego de egress, o pool de conexoes (Hikari/Supavisor) e a CPU dentro das cotas planejadas.
4. **Existem polling, retries ou timers?** Garantir intervalos minimos adequados (>= 10s), suspensao quando a aba estiver oculta (document.hidden), ausencia de requisicoes sobrepostas e limpeza no unmount.
5. **Ha risco de N+1 ou listagens sem limite?** Verificar SQL executado, acessos EAGER e paginacao com limites sanitizados.
6. **Os testes relevantes protegem contra regressoes?** Testes automatizados (ex.: PerformanceGuardrailsH2Test e caixa-performance.test.mjs) verificam ausencia de colunas pesadas em SQL e estabilidade de polling.
7. **O backend continua seguro sob concorrencia?** Locks e transacoes em escritas financeiras/estoque permanecem integros; leituras operacionais utilizam snapshots sem locks pessimistas desnecessarios.
8. **E possivel identificar problemas apos publicacao?** Rotas mapeadas no RequestIdFilter com alertas http_lento para duracoes elevadas (> 2000ms) e metricas http.server.requests no Actuator.
9. **Existe recuperacao compativel com a alteracao?** Procedimento de rollback (imagem Docker anterior qualificada e compatibilidade de schema Flyway) validado antes do deploy.

### Acompanhamento mínimo de recursos e egress (19D)

Sem novo serviço: `http.server.requests` já coleta contagem, tempo total/máximo e status por template de rota; a taxa de erro é a proporção de 4xx/5xx no período. Métricas Micrometer são locais ao processo e reiniciam com ele; não há exportador/histórico central instalado. Produção expõe somente health, sem detalhes; **não abrir `/actuator/metrics` na internet**. Hikari acompanha conexões ativas/ociosas/pendentes quando disponível.

Para acompanhamento operacional, usar os logs privados já existentes (`http` e `http_lento`, duração > 2.000 ms), agrupando por método/template/status em janelas equivalentes. Priorizar Caixa, Produtos e autenticação; comparar contagem, duração e erros antes/depois. Não coletar corpo, query string, CPF, tokens ou identificadores de empresa/usuário como tags. Request ID permite correlação. Agregação de durações fornece tendência; percentis não estão pré-configurados.

Polling: referência por aba visível e ociosa do Caixa é até 6 chamadas/minuto (intervalo após resposta), zero periódicas em aba oculta. Ações e retorno à aba produzem atualizações extras legítimas; volume agregado depende do número de abas. Crescimento inesperado exige conferir versão do bundle/abas antigas e timers, sem concluir duplicidade apenas pelo agregado. Não há bloqueio automático nem novo rastreamento de usuários.

Consultas lentas: no painel privado do PostgreSQL, usar Query Performance/`pg_stat_statements` quando disponível. Comparar deltas de `calls` e `total_exec_time`, média, máximo e linhas por `queryid`, sem exportar texto SQL/parâmetros ou dados pessoais. Se a extensão não estiver disponível, registrar a lacuna; esta entrega não instala extensão nem habilita logs de binds. `http_lento` identifica HTTP lento, não prova que o banco é a causa. Nenhuma consulta produtiva é necessária para executar os testes locais.

Egress: responsável operacional deve consultar **Organization → Usage**, selecionar ciclo e **cada projeto**, mantendo também o total da organização. No primeiro dia após release e diariamente durante operação, registrar data/hora/fuso, ciclo, projeto, acumulado, consumo diário e distribuição disponível (Shared Pooler, Database, Storage, cached e demais serviços). Comparar períodos completos equivalentes, considerando atraso de atualização. O limite é compartilhado pela organização: não atribuir toda a cota a cada projeto.

| Cota de referência uncached: 5 GB | Ação |
|---|---|
| 50% — 2,50 GB | Atenção: revisar variação diária e tendência do ciclo. |
| 75% — 3,75 GB | Investigar crescimento por projeto/serviço e requisições anormais. |
| 90% — 4,50 GB | Risco de restrição: comunicar responsável e decidir regularização oficial; não alterar plano automaticamente. |

Projeção simples = acumulado + média dos últimos dias completos × dias restantes; rotular como **estimativa**, sem garantia. Cached e uncached têm franquias próprias: cache não significa tráfego ilimitado/gratuito. Supavisor aparece como Shared Pooler; PostgREST como Database Egress. Os contadores JDBC locais e `docker stats` não equivalem a egress faturado nem comprovam percentual de redução no provedor.

A referência pública da Management API consultada não oferece um contrato de consumo faturado por serviço suficiente para esta automação; usar o painel oficial, sem scraping ou integrações artificiais. O 402 histórico por cota excedida requer verificar ciclo/restrições e opções oficiais com o responsável/Supabase; correção de código não garante desbloqueio nem zera o acumulado. Mudança de plano/cobrança exige autorização específica.

Referências: [egress e categorias oficiais](https://supabase.com/docs/guides/platform/manage-your-usage/egress), [Management API](https://supabase.com/docs/reference/api/introduction), [restrições e cobrança](https://supabase.com/docs/guides/platform/billing-faq).

## Tarefa 10 — registro de publicação e validação, 2026-10-22

- Git: `main`, push normal de `2189ec4e6825901e29f405bc27f28148415b2f01`; `fe3b69b`, `9e2a6e7` e `7abb43a` já estavam no remoto. Somente os seis arquivos aprovados de estabilização/documentação estavam nesse push; untracked paralelos preservados.
- Vercel: deploy `EDTT9rNDirPQQLgT9vEfgkzmg8S1`, Production/Ready, commit `2189ec4`, em `https://novexa-erp.vercel.app`. Build automático concluído; bundle público aponta para `https://163-176-231-214.sslip.io`. Frontend HTTPS 200; CORS da origem aprovada 200 e origem não permitida 403.
- Oracle: checkout limpo em `7abb43a`, Docker Compose existente, container `novexa-api`, Java 21, Nginx válido, loopback:8080 e `unless-stopped`, sem reinícios. As 387 classes publicadas coincidem byte a byte com o backend validado; recursos coincidem após normalizar CRLF/LF (arquivo local de desenvolvimento não existe na imagem). O commit `2189ec4` não altera backend. Não houve rebuild, troca de imagem ou reinicialização desnecessária. Health readiness/liveness HTTPS UP.
- Banco Supabase PostgreSQL 17.6: já estava na V58 antes desta execução; histórico registra aplicação bem-sucedida em 22/10 às 17:25:49, checksum `-2121122710`, igual ao PostgreSQL descartável. Startup publicado validou 57 migrations, sem pendências, e iniciou com Hibernate validate. Ambas as colunas novas nullable; nenhum dos 111 pagamentos anteriores à V58 possui parcelas preenchidas. Consultas READ ONLY encontraram zero movimentos duplicados por recebível, parcelas de recebíveis duplicadas ou vínculos incompatíveis de empresa em pagamentos, recebíveis e destinos configurados. Nenhuma migration foi executada por esta auditoria.

Validação adicional: 14 testes HTTP real/PostgreSQL 18.6 aprovados, zero falhas/skips, incluindo banco vazio e atualização V57→V58 com legado. Venda sintética de R$ 300 em crédito 3x/D+0 gerou taxa R$ 9, líquido R$ 291, um recebível e um crédito; retry não duplicou. Cancelamento preservou 3x, cancelou recebível, estornou o movimento original e devolveu saldo a zero. Cluster descartável encerrado. Demais evidências de autorização (13), configuração/H2 (37), políticas (35), liquidação (70), frontend (145), builds, TypeScript e lint foram reaproveitadas sem mudanças nos arquivos validados; são 169 testes backend distintos, não 183. Permanecem dois avisos anteriores de React Hook Form e aviso de bundle grande.

Smoke publicado sem escrita transacional: sessão existente, busca/inclusão apenas no rascunho do PDV, diálogo de pagamento, mistura crédito/dinheiro e reabertura preservando valores, consultas de recebíveis/contas e abertura/cancelamento do formulário administrativo. Rascunho do teste limpo, sem concluir venda ou salvar configuração. Sem autenticação, consulta de configurações retornou 401. Console observado sem erros; configuração empresarial real continua em 1x, sem mudança para habilitar 2x/3x. Matriz ADMIN/GERENTE/OPERADOR/USUARIO e isolamento por HTTP real continuam comprovados no ambiente descartável, mas não foram repetidos em produção por falta de contas de teste autorizadas. Login com senha não foi repetido; foi utilizada a sessão existente.

Monitoramento amostral: nenhum 5xx nas mensagens HTTP consultadas; um ERROR `AsyncRequestNotUsableException` em GET de vendas por sessão, correlacionado a resposta registrada como 200, durante navegação do navegador. Sem erro de Flyway, conexão ou scheduler observado. Ausência de log do scheduler não comprova uma nova liquidação automática; nenhuma foi provocada em produção.

**Pendências para encerramento:** Supabase informa plano Free sem backups do projeto; nenhum backup externo com restauração testada foi comprovado. Não executar novo deploy com impacto no banco/serviço sem resolver essa condição ou obter autorização específica prevista na tarefa. Disponibilizar contas de teste para smoke por perfil; validar 2x/3x em homologação com frontend real, ou tenant de teste explicitamente autorizado, sem alterar a configuração da empresa real. **TAREFA 10 BLOQUEADA** para encerramento como PRODUCTION READY; publicação do frontend concluída e backend existente preservado. Não houve modificação de dados/configurações reais, repair, rollback ou reprocessamento financeiro.

## Release V83 — flexibilização da conversão simples → Kit/Combo (03/12/2026)

- **Git e OpenSpec:** `main`, `release/0.2.0-v83` e `hotfix/produto-kit-combo-edicao` integrados a partir de `ce74133d` (`220583fe` funcional, `2b30a118` manifesto/compose, `7fac536f` procedimento); `release/0.2.0-v81` e `release/0.2.0-v82` preservadas. Change `fix-kit-combo-existing-product` sincronizada em `openspec/specs/produto-kit-combo-conversao/spec.md` e arquivada em `2026-12-03-fix-kit-combo-existing-product`.
- **Backup e ensaio isolado:** `/usr/local/sbin/novexa-postgres-backup --no-prune` gerou `/var/backups/novexa-postgres/novexa-postgres-20261204T012807Z-7eceaef9.dump` (1.757.663 bytes, SHA-256 `011bd80d706458b3f5ba50ccf6ede9d7e19ed5bcbd767b5c40454eb1589e8236`, 14 dumps mantidos). Restore isolado em PostgreSQL 17.6 (`PG_RESTORE_PUBLIC_RC=0`) e upgrade Flyway V82→V83 com `novexa-api:kit-combo-v83-220583fe` passaram antes do deploy produtivo (`/actuator/health/readiness` e `/liveness` HTTP 200, `ck_composto_sem_saldo` removida, `624` produtos preservados).
- **Backend VM Oracle (`163.176.231.214`):** container `novexa-api` em `novexa-api:kit-combo-v83-220583fe` (`linux/arm64`, Image ID VM `sha256:ca8e2825e6dab9de0be3795a697d2b966373606680798950af72737714bb4926`, `/app/app.jar` SHA-256 `304d6bbf27a0a92a3f2fa0c9ddbaae007cdb50ede08e275725749f1e60637b8f`), override `/home/ubuntu/novexa-publication-v83-kit-combo-20261203/compose.release-v83.yml` (`SPRING_FLYWAY_TARGET="83"`). Flyway validou 75 migrations e aplicou `V83` (`checksum=1768329388`, `success=t`). Probes local e HTTPS retornaram HTTP 200; rollback V82 preservado em `novexa-api:postgres-audit-v82-4e21908` (`sha256:0d66d3cbb0706cdfbf8c221ebd86150b917d50281424ee7c7c15d32a5940e284`) via `compose.rollback-v82.yml` somente se não houver produtos compostos com saldo físico residual.
- **Frontend Vercel (`orion-4009/novexa-erp`):** deploy `dpl_3aC2YYR1GdutMTh3v65mGn5YAzFY` (`https://novexa-ajx1r2cxm-orion-4009.vercel.app`, Ready) no alias `https://novexa-erp.vercel.app`. Verificação read-only pós-deploy aprovada (rotas SPA `/`, `/login`, `/produtos`, `/estoque`, `/vendas` HTTP 200; chunk `ProdutoForm` com `conversao-kit` e `saldoFisico`; CORS preflight HTTP 200; `/api/produtos` e `/api/produtos/1/conversao-kit` sem token retornaram 401). Não foram realizadas escritas sintéticas em dados produtivos por ausência de empresa sintética autorizada em produção; a validação E2E completa foi homologada no ambiente PostgreSQL 17.6 isolado antes da janela.

## Referencias oficiais

- [Opcoes JVM Java 21](https://docs.oracle.com/en/java/javase/21/docs/specs/man/java.html): heap, metaspace, code cache, buffers diretos e GC.
- [Docker Engine no Ubuntu](https://docs.docker.com/engine/install/ubuntu/).
- [Compose: services](https://github.com/compose-spec/compose-spec/blob/main/05-services.md): env_file raw, memoria, portas e restart.
- [Portas Docker](https://docs.docker.com/engine/network/port-publishing/): loopback e limites de versoes antigas.
- [Imagens oficiais Maven](https://github.com/docker-library/official-images/blob/master/library/maven) e [Temurin](https://github.com/docker-library/official-images/blob/master/library/eclipse-temurin): arquiteturas das tags.
- [Oracle: regras de rede](https://docs.oracle.com/en-us/iaas/Content/Network/Concepts/securityrules.htm).
- [Nginx reverse proxy](https://nginx.org/en/docs/http/ngx_http_proxy_module.html).
- [Certbot](https://github.com/certbot/certbot/blob/master/certbot/docs/using.rst): Nginx, renovacao e dry-run.
- [Supabase: conexao PostgreSQL](https://supabase.com/docs/guides/database/connecting-to-postgres).
- [Spring Boot 3.5: Actuator](https://docs.spring.io/spring-boot/3.5/reference/actuator/endpoints.html), [logging](https://docs.spring.io/spring-boot/3.5/reference/features/logging.html) e [graceful shutdown](https://docs.spring.io/spring-boot/3.5/reference/web/graceful-shutdown.html).
