# Release 0.5.0 publicada — 21/12/2026

Backend novexa-api:0.5.0-a8302329 (ARM64, image ID sha256:9c8397d152b60edd889467afd3ed9c11c9fe5ddafbff99b17415b4d3b539f0f5) saudável, zero reinícios, health/readiness/liveness 200. Flyway V86, 78 sucessos, zero falhas, checksum 772778434; PostgreSQL 17.6. Backup imediato restaurado integralmente no clone e candidata validada; ver PUBLICACAO_0.5.0_2026-12-21.md e manifesto. Código ERP publicado f549c969 (funcional 62697b7c, fechamento a8302329); Site-Loja 773fe4b9. Deployment ERP dpl_Ex2HR6rrr9WqPNDP9hpKVhtuJb3X e Site dpl_6ngNtsQxUgPPMWGuHYpt1NHgUxyh READY; domínios oficiais HTTP200 e hashes principais conferidos. A versão interna 0.5.0-rc.1 foi preservada nos artefatos exatos qualificados; a versão de produto promovida é 0.5.0.

O PO autorizou expressamente publicar aceitando que integração OCI real e preservação dos arquivos no rollback NÃO FORAM HOMOLOGADAS; esses testes não estão aprovados. Rollback binário preparado para 0.4.1 mantendo V86, sem downgrade ou restore automático; congelar operações de imagens e impedir limpeza até reconciliação. Alterações e arquivos preexistentes foram preservados. Quadro pós-publicação em WORKTREES_POS_0.5.0_2026-12-21.md e plano GOV em PLANO_GOV_RELEASE_POS_0.5.0.md.

As seções antigas abaixo são registros históricos da preparação e não substituem este estado de publicação.
# Release candidate 0.5.0

## Estado

Release proposta `0.5.0`; candidata `0.5.0-rc.1`, branch isolada `release/0.5.0`, baseada no `main` remoto confirmado em `eff40463`. A release publicada mais recente continua 0.4.1. Esta candidata não foi enviada, integrada à `main`, promovida na Vercel ou aplicada em produção.

O ERP e o Site-Loja têm repositórios e commits separados. O contrato público da galeria é aditivo: listas legadas continuam usando a imagem principal, e o Site-Loja consulta complementares ao abrir o detalhe do produto.

## Snapshot de 2026-12-14 — complementado pelos gates abaixo

- Código candidato ERP após RC-050-PG-001: branch local `release/0.5.0`, commit `62697b7c1841faee352743278f36e24d214ef98c`, sobre a base integrada `eff40463bd1c847010504de8b92959b228b4d77a`. Site-Loja candidato local: `773fe4b9f079da3f972b0f324e30f9b100e478f5`.
- Auditoria somente de metadados fornecida pelo PO em 21/12/2026 00:08:41 BRT: PostgreSQL 17.6; `pg_database_size(current_database())` retornou 24.358.035 bytes (~23 MB); Flyway V85, 77/77 migrations com sucesso, zero falhas, nenhuma V86 aplicada. Os 77 checksums registrados coincidem com os arquivos da candidata. A V86 tem SHA-256 `E2FF92C9E02623654EA10E027665C17C1B398099EB8D432AD2E3BEB76CE15C8F` e reserva formal confirmada pelo PO.
- ERP Vercel `dpl_J89wgrSK8WEStiKxNTzKUWwayVz6` e Site-Loja Vercel `dpl_95yXa2yFTQSkJsN5zXqRU8nJWzVa` permanecem READY; nenhum deployment 0.5.0 foi iniciado.
- Backend focado: 55/55 aprovados (2 skips condicionados ao PostgreSQL); suíte completa offline: 3.363 testes, 2.097 aprovados, zero falhas/erros e 1.266 skips. O motor Docker local negou acesso ao pipe nesta sessão.
- ERP frontend: 859/864 aprovados, zero falhas, 5 skips. As duas falhas anteriores foram corrigidas sem desabilitar testes. Galeria ERP 9/9, UX-LOJA-001 3/3, Site-Loja provider 3/3, Site-Loja Playwright 4/4 e OpenSpec strict aprovados.
- O MCP `supabase-novexa-prod` foi validado em modo somente de metadados. O backup oficial `--no-prune` de 21/12/2026 (`novexa-postgres-20261221T031529Z-3450be35.dump`, 1.812.799 bytes, SHA-256 `676049804ee63cbd86f1f75f7fa1906266223eba71d25a45ec790475ec251ec8`, sidecar consistente, 1.477 entradas) restaurou integralmente no clone PostgreSQL 17.6. Baseline V85: 77 sucessos/0 falhas; candidata aplicou V86 somente no clone: 78/0, checksum V86 `772778434`, 204 FKs validadas e zero índices inválidos. JAR exato em perfil `local` no notebook retornou health/readiness/liveness 200 pelo túnel ao clone. OCI real e rollback com bytes seguem não homologados; decisão de publicação permanece com o PO.

### Gate PostgreSQL RC-050-PG-001 — 2026-12-20

- Commit de código testado e consolidado: `62697b7c1841faee352743278f36e24d214ef98c`, criado sobre `23696fee6da62bf1f04a2f2dc23850a92026da98` com exatamente o conteúdo executado nas rodadas finais; nenhuma alteração de código ocorreu entre a última rodada aprovada e o commit. O commit contém somente `backend/novexa-api/mvnw.cmd` e os dois testes PostgreSQL abaixo.
- Runtime: Temurin Java 21.0.12.1, Maven Wrapper 3.3.4, Apache Maven 3.9.16, Flyway 11.7.2 e PostgreSQL 17.6.
- Isolamento: container descartável `postgres:17.6`, rede exclusiva `novexa-rc050-pg001-20261220`, banco sintético `novexa_prod_img_001_test`, bind somente em `127.0.0.1:55440`. V86 foi aplicada no banco sintético. Container, rede e volume anônimo foram removidos após a execução; containers preexistentes nas portas 55439 e 8092 permaneceram ativos e inalterados. Nenhuma conexão produtiva foi usada.
- Testes finais: `ProdutoGaleriaMigrationPostgresTest.v86BackfillaReferenciaSemCopiarObjetoEImpoeIntegridadeDaGaleria` (1 aprovado) e `ReleaseConsolidationMigrationPostgresTest.atualizaV83ParaV85SemReescreverHistorico` (1 aprovado); total 2 aprovados, 0 falhas, 0 erros e 0 skips. O segundo teste valida explicitamente V83→V85; o primeiro aplica e valida V86.
- A primeira execução encontrou duas expectativas obsoletas: a migração V83→V85 também aplicava V86 por não ter alvo explícito; e a assertion do teste V86 esperava a imagem principal antiga após o trigger sincronizar a escrita legada. As correções ficaram restritas aos testes; a repetição passou 2/2.
- O Wrapper agora trata `Target` nulo quando `.m2` é uma pasta comum. Como o processo Maven desta sessão inferiu `C:\.m2`, os testes usaram explicitamente o repositório local existente `C:\Users\lucas\.m2\repository`; nenhum Maven foi reinstalado.

**Resultado:** gate PostgreSQL **GO**. A release 0.5.0 permanece **NO-GO** pelos gates OCI, backup/restauração e aprovação final descritos abaixo.

### Gate OCI e rollback RC-050-OCI-001 — 2026-12-20

- Inventário local refeito: CLI `oci`, `~/.oci/config`, variáveis `OCI_*` e conector MCP OCI ausentes. O Docker Engine 29.9.3 respondeu após aprovação pontual de sandbox; os containers locais existentes são o API 0.3.0-rc.1 e seu PostgreSQL 17.6 na mesma rede, portanto não foram reutilizados nem alterados. Não havia configuração/identidade SSH padrão; a consulta autenticada do host não foi possível.
- Sem identidade OCI não foi possível confirmar bucket privado, região/namespace, runtime candidato, instance principal ou permissões. Os testes `OracleObjectStorageIntegrationTest` e `ProdutoImagemOciApiIntegrationTest` não foram executados; upload, leitura, checksum, substituição, ordenação, exclusão, limpeza, isolamento, elegibilidade, URL assinada e falhas permanecem sem evidência OCI nesta rodada.
- O GET público de readiness da VM Oracle documentada retornou HTTP 200/UP; `/actuator/info` retornou HTTP 401. O artefato atual continua sem confirmação ao vivo; 0.4.1 é a última versão documentada. O ensaio anterior do JAR exato 0.4.1 sobre schema V86 sintético comprova somente compatibilidade de schema e referências. Não cobre bytes reais, policy de exclusão, fila de limpeza ou rollback operacional. Nenhum recurso foi provisionado, nenhum bucket produtivo foi usado e nenhuma operação produtiva foi executada.

**Resultado:** gate OCI **NO-GO** e gate de rollback **NO-GO**. O PO decidiu não executar homologação de bucket nem rollback de arquivos nesta release. A limitação fica registrada como risco pendente para avaliação expressa do PO antes da publicação; não representa aprovação dos gates e não gera solicitação de inventário adicional. A release permanece **NO-GO** até a decisão final do PO e o cumprimento dos demais gates.

### Recuperação de infraestrutura RC-050-INFRA-002 — 2026-12-20

- O arquivo da identidade explicitamente indicada pelo PO existia e a conexão SSH read-only foi concluída com verificação normal da identidade do host. A sessão confirmou `novexa-server`, Ubuntu 20.04.6 ARM64, região `sa-saopaulo-1`, shape `VM.Standard.A1.Flex`, 2 vCPUs, ~12,2 GB RAM (~10,2 GB disponíveis) e disco raiz ~48,3 GB (~18,0 GB livres). Docker e Nginx estavam ativos.
- A API produtiva efetiva está em `novexa-api:0.4.1-640b97b0`, image ID `sha256:1b6239a0f97bca349137a9fbedf271085002c7196ac33fcbe8fddbf9cf126e44`; container healthy, sem reinícios na coleta, bind loopback `127.0.0.1:8080`, readiness e liveness HTTP 200. O digest confere com `RELEASE_MANIFEST_0.4.1.json`.
- Configuração OCI não sensível observada: região `sa-saopaulo-1`, namespace `gr5dyfbsky1p`, bucket `novexa-produto-imagens`. Esse é o bucket produtivo, excluído de todos os testes. O perfil `prod` seleciona Instance Principals no cliente de Object Storage; a policy IAM efetiva não foi enumerada nem ampliada. PostgreSQL/Flyway não foram consultados por SSH; a última evidência read-only permanece 17.6/V85 em 14/12/2026.
- A identidade local de plano de controle OCI não está disponível. O bucket de teste informado pelo PO não comprova runtime ou principal de teste autorizado; por direção posterior do PO, não consultar compartments, runtime, identidade, policies, quotas ou custo para esta release.
- Nenhum runtime, bucket, policy, rota ou recurso foi criado para essa proposta histórica. A VM produtiva não foi usada para homologação.
- O JAR candidato local foi revalidado read-only: `backend/novexa-api/target/novexa-api-0.5.0-rc.1.jar`, 76.905.679 bytes, SHA-256 `B47281D34F590663ED3569F4E3A4EC5114EDED57507BD651DE6B5A06963CCD24`, igual ao manifesto. Recalcular o hash após a transferência antes de executar.
- Nenhum teste OCI/rollback foi executado e nenhum recurso foi provisionado ou alterado. O gate OCI e o gate rollback continuam **NO-GO**; a candidata permanece **NO-GO**.

**Direção posterior do PO:** a proposta histórica de inventário read-only foi encerrada para esta release. Não solicitar consulta de compartments, runtime, identidade ou policies para fechar o gate OCI. A integração real e o rollback continuam não homologados, sujeitos à avaliação expressa do PO antes da publicação.

### RC-050-OCI-RESOLUTION-001 — encerrada por direção do PO

A análise histórica acima foi encerrada pelo PO em 20/12/2026. O bucket privado `novexa-image-test-v80-20261127` foi identificado, mas não há evidência de uso anterior, identidade de teste autorizada ou negação efetiva de escrita/exclusão no bucket produtivo. Nenhum teste OCI foi executado.

Os guards locais agora exigem exatamente `novexa-image-test-v80-20261127`, namespace `gr5dyfbsky1p` e região `sa-saopaulo-1` antes de criar cliente OCI. Os dois arquivos de teste foram compilados; seus testes não foram executados. A existência do bucket não homologa a integração nem o rollback dos bytes.

Não serão retomados inventário de compartments, runtime, identidade ou policies, nem provisionamento OCI nesta release. Integração OCI e preservação dos arquivos no rollback permanecem **NO-GO / não homologadas**, sujeitas à avaliação expressa do PO antes de qualquer publicação.

## Escopo

| Demanda | Conteúdo da candidata |
|---|---|
| PROD-IMG-001 | Galeria de até três imagens no produto mestre, migration V86 e consulta pública sob demanda |
| PROD-IMG-002 | Isolamento, consistência concorrente, expiração/cache e retirada emergencial conforme PO-IMG-01 a PO-IMG-07 |
| INT-IMG-001 | Composição ERP, reserva formal candidata V86 e qualificação local; OCI real permanece pendente |
| UX-LOJA-001 | Edição contextual pelo cadastro mestre com restauração de loja, filtros, página e foco; falha da unidade ausente corrigida |
| SITE-IMG-001 | Galeria consultada no detalhe do Site-Loja pelo contrato público ERP |

Funcionalidades e regras fora desses cinco itens ficam excluídas. Esta composição não altera publicação automática, elegibilidade comercial, estoque, pedidos, pagamento ou vendas.

## Proveniência e validação da candidata (snapshot de 12/12/2026; supersedido pela atualização vigente acima)

- ERP: branch `release/0.5.0`, baseada na `main` remota `eff40463bd1c847010504de8b92959b228b4d77a`; integração de galeria `e9f3ac05` e UX `6ccfcdb7` já compõem o merge local `5453e0ae`.
- Site-Loja: repositório separado, branch local `release/0.5.0`, base `1d3cdf3`, consumidor `773fe4b9f079da3f972b0f324e30f9b100e478f5`. O Vercel atual é CLI/manual e não expõe SHA do deployment.
- Backend: `mvn -DskipTests package` gerou `novexa-api-0.5.0-rc.1.jar`; 55 testes focados passaram sem falhas, com dois testes de PostgreSQL condicionados ao serviço isolado não disponível nesta execução.
- ERP: build Vite/TypeScript passou; `npm test` concluiu 864 casos (857 passaram, 2 falharam e 5 foram pulados). As duas falhas conhecidas de `produto-fornecedor.test.mjs` (rótulo de saldo desatualizado e timeout responsivo) são as falhas de baseline já documentadas em `eff40463`, fora das demandas desta release. O teste de Minha Loja afetado pela mudança do `aria-label` foi atualizado e passou isoladamente. Playwright da galeria passou 9/9; UX-LOJA-001 passou 3/3.
- Site-Loja: os dois TypeScript checks e build Vite passaram; provider 3/3 e Playwright 4/4 passaram com mocks, incluindo viewport móvel 390 px, teclado, ETag, fallback e renovação de URL expirada.
- OpenSpec estrito válido nas cinco changes ERP (`prod-img-001`, `prod-img-002-galeria-seguranca`, `int-img-001-integration-qualification`, `ux-loja-001`, `site-img-001`) e em `site-img-001` no repositório Site-Loja.
- Foram reutilizadas as evidências aprovadas de concorrência V86 em PostgreSQL 17.6 (5/5 em duas execuções) e do JAR exato 0.4.1 sobre schema V86 sintético. Elas não substituem a homologação OCI/rollback com bytes reais.

## Ordem de publicação

1. Fixar no registro de publicação o ERP `62697b7c1841faee352743278f36e24d214ef98c`, o Site-Loja `773fe4b9f079da3f972b0f324e30f9b100e478f5` e os hashes reproduzíveis atuais do manifesto. Resolver os arquivos locais modificados por revisão/commit seletivo autorizado; não incluir artefatos ou documentos alheios automaticamente.
2. Imediatamente antes da janela autorizada, reler backend, PostgreSQL e Flyway pelo canal somente leitura autorizado. No pré-flight de 21/12, SSH estrito confirmou backend `0.4.1-640b97b0` healthy/readiness/liveness 200; o PO confirmou PostgreSQL 17.6, 24.358.035 bytes e Flyway V85 (77/77, zero falhas).
3. O PO registra se aceita expressamente o risco de OCI e rollback de arquivos não homologados. Essa aceitação mantém os gates como **NO-GO**, não como testes aprovados.
4. O pré-flight de 21/12 foi concluído: backup fresco restaurado integralmente em clone PostgreSQL 17.6 com `pg_restore --exit-on-error --single-transaction`; baseline V85 e 77 checksums conferidos; V86 aplicada somente no clone; estado final 78/0, checksums anteriores preservados, 204 FKs validadas e zero índices inválidos. O JAR exato foi executado apenas no notebook com perfil `local`, storage local e túnel SSH ao IP interno do clone; health/readiness/liveness 200 e nenhum acesso OCI. Para uma janela posterior, gerar outro backup `--no-prune` imediatamente antes e validar seu sidecar, SHA e TOC; o backup do pré-flight não substitui automaticamente o snapshot fresco da publicação.
5. Após autorização específica, publicar primeiro o backend compatível com V86 e confirmar Flyway V86/readiness; depois promover o frontend ERP; publicar o Site-Loja por último e registrar o commit, hashes e deployment IDs, pois o fluxo atual do Site usa CLI/manual.
6. Fazer somente smoke tests não mutáveis e monitorar saúde. Não testar upload, substituição ou exclusão OCI em produção.

## Backup e rollback

- O backup oficial `--no-prune` já foi gerado e validado em 21/12/2026 às 00:15:32 BRT: 1.812.799 bytes, SHA-256 `676049804ee63cbd86f1f75f7fa1906266223eba71d25a45ec790475ec251ec8`; 1.477 entradas em `pg_restore --list`. A margem demonstrada foi aproximadamente 10,75 GiB após reservar 2 GiB para dump e 4 GiB para restore/WAL/temporários. Se a janela ocorrer depois, gerar backup fresco imediatamente antes; não reutilizar o backup 0.4.1.
- O procedimento `/usr/local/sbin/novexa-postgres-backup --no-prune` concluiu com `retencao=disabled removidos=0`; tamanho, SHA-256, sidecar e listagem foram conferidos. Na janela final, repetir somente pelo procedimento oficial e exigir o mesmo log sem remoções, integridade de dump/sidecar, SHA e `pg_restore --list`; não usar a retenção operacional padrão.
- O clone vazio é `novexa-rc050-pg176-clone-20261220`, imagem `postgres:17.6` (`sha256:fd0bfa08287c27c8dc5187c93e041d60e6dac623a65117d3ac7f7e7988e01608`), volume exclusivo `novexa-rc050-pg176-clone-data-20261220` e rede exclusiva internal `novexa-rc050-pg176-clone-20261220`. Tem limite de 1 vCPU/2 GiB, nenhuma porta publicada; foi iniciado brevemente, confirmou health e versão 17.6 e ficou parado. Não reutiliza containers/bancos existentes e não recebeu dump.
- Restore integral no clone PostgreSQL 17.6 aprovado usando `supabase/postgres:17.6.1.178@sha256:c282d393ae56fd165b7ada2ddbac55e582a601b86f3840aa2bbc112e43d3a570`, inicializada com `supabase_admin`; `supabase_vault` 0.3.1 disponível. `pg_restore` terminou com código 0. Baseline V85: 77 migrations bem-sucedidas, zero falhas e checksums anteriores íntegros. A candidata aplicou V86 no clone: 78 sucessos, zero falhas, checksum `772778434`, 204 FKs validadas e zero índices inválidos. A candidata local retornou health/readiness/liveness 200 via túnel SSH e não usou OCI.
- Em rollback, reverter Site-Loja, depois o frontend ERP e por último o backend. Congelar escritas da galeria; confirmar fila de limpeza vazia e impedir exclusão de objetos/versões antes de iniciar o artefato exato 0.4.1.
- Manter V86 e todos os objetos. Não executar downgrade, `repair`, `clean` ou restore automático do banco. Reconciliar `imagem_path`, referências complementares, bytes e fila antes de reativar a candidata e liberar exclusões.
- O backend de rollback disponível é a imagem `novexa-api:0.4.1-640b97b0`, image ID `sha256:1b6239a0f97bca349137a9fbedf271085002c7196ac33fcbe8fddbf9cf126e44`; para os frontends, as referências anteriores registradas são ERP `dpl_J89wgrSK8WEStiKxNTzKUWwayVz6` e Site-Loja `dpl_95yXa2yFTQSkJsN5zXqRU8nJWzVa`. Manter V86 e não restaurar o banco automaticamente. Compatibilidade sintética de schema/referências não substitui o ensaio operacional com bytes OCI.

## Smoke tests pós-publicação

Após publicação expressamente autorizada, limitar o smoke em produção a health/readiness, alias Vercel e GETs públicos não mutáveis usando referência pública já existente e aprovada pelo PO. Não criar fixtures nem gravar dados. A validação OCI de upload, substituição, exclusão, expiração, isolamento e rollback permanece pendente e não será feita nesta release; essa limitação deve constar da decisão expressa do PO. Não criar venda, receber pagamento ou movimentar estoque em produção.

## GO / NO-GO

GO para publicação exige: commits e hashes finais revisados; build backend/ERP/Site e validações focadas aplicáveis verdes; Playwright e OpenSpec estrito válidos; V86 validada em clone PostgreSQL 17.6 restaurado de backup fresco; leitura atual de produção; decisão expressa do PO sobre o risco OCI/rollback não homologado; compatibilidade ERP/Site; autorização final específica do PO.

NO-GO até que esses itens sejam registrados. A integração OCI e a preservação de arquivos no rollback não foram homologadas e não são apresentadas como aprovadas. Nenhum push, merge ou deploy foi feito nesta preparação; nenhum teste foi executado no bucket produtivo e nenhum recurso faturável foi provisionado.

## Revalidação final da candidata — 2026-12-20

- ERP permanece em `release/0.5.0`, HEAD `62697b7c1841faee352743278f36e24d214ef98c`. As únicas alterações de código no worktree são os dois arquivos de teste OCI, com guards exatos para bucket/namespace/região. O test-compile compilou 188 fontes; nenhum teste OCI foi executado. O JAR de produção candidato tem 76.905.679 bytes e SHA-256 `B47281D34F590663ED3569F4E3A4EC5114EDED57507BD651DE6B5A06963CCD24`, igual ao manifesto.
- Site-Loja está limpo em `feat/site-img-001`, HEAD `773fe4b9f079da3f972b0f324e30f9b100e478f5`; a ref local `release/0.5.0` aponta ao mesmo commit. TypeScript app/node e build Vite passaram.
- Builds atuais ERP e Site-Loja foram escritos em diretórios temporários isolados; contagens 113 e 175. Hashes de main JS/CSS do Site-Loja correspondem aos hashes declarados. O manifesto registra agora SHA-256 agregado canônico de ambos os diretórios. Os `frontend/dist` e `app/dist` preexistentes não foram modificados e divergem das builds novas; usar a composição reproduzida do manifesto na publicação, não esses diretórios antigos.
- Reutilizados os gates PostgreSQL aprovados em 20/12: V83→V85 e V86 em PostgreSQL 17.6 descartável, 2/2 aprovados; nenhum teste PostgreSQL foi repetido. Os checks TypeScript/Vite foram executados nesta revalidação. OCI real e rollback de bytes continuam não homologados.
- SSH estrito confirmou backend `0.4.1-640b97b0` healthy, zero reinícios, health/readiness/liveness 200. O PO confirmou PostgreSQL 17.6, banco de 24.358.035 bytes e Flyway V85 (77/77, zero falhas). Backup fresco `--no-prune`, sidecar/hash e 1.477 entradas foram verificados; antes/depois havia 17.985.921.024/17.983.631.360 bytes livres. A causa inicial foi a imagem vanilla sem `supabase_vault`; a imagem Supabase 17.6.1.178 já disponível, com inicialização `supabase_admin`, disponibilizou a extensão. Restore integral passou. A candidata em perfil `local`, somente no notebook por túnel ao clone interno, aplicou V86 e retornou HTTP 200 em health/readiness/liveness; final Flyway V86, 78/0, 204 FKs válidas, zero índices inválidos. Candidata e túnel foram encerrados; o container do clone foi parado sem remoção, descartando o banco temporário em `tmpfs`. OCI real e preservação de bytes no rollback continuam não homologadas.
