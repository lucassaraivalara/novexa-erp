# Manifesto da candidata V83 — Conversão Simples → Kit/Combo na edição

**Estado:** Candidata local qualificada na branch `hotfix/produto-kit-combo-edicao` (sem push, merge, alteração de dados produtivos ou deploy).

## 1. Identidade e Artefatos

- **Branch:** `hotfix/produto-kit-combo-edicao` (baseada em `ce74133d` / `origin/main` / `release/0.2.0-v82`, `0 behind`, zero conflitos com `main` ou demais branches do repositório)
- **Commit funcional:** `220583fe5115ea798915d5b29a774b948ce91d3d` (`220583fe`)
- **Migration incluída:** `V83__flexibilizacao_conversao_kit_combo.sql` (checksum Flyway PostgreSQL `1768329388`)
- **Migrations excluídas:** `V54` e `V64–V70` (permanecem fora da sequência produtiva)
- **JAR local (`target/novexa-api-0.1.0-rc.1.jar`):** SHA-256 `2D4052E548F753A510102B401F5DEE759F4121FB4D217A3FEAB91EBC98C40623`
- **Imagem Docker ARM64:** `novexa-api:kit-combo-v83-220583fe` (`linux/arm64`, `541MB`, imagem local carregada via `--load`; digest de registry será atribuído somente após push autorizado ao registry)
  - Image ID: `sha256:2f352021534c54d625d02c784c76f206fa0a70a8ff8ceb90c7dfcd3e6f1a160b`
  - SHA-256 `/app/app.jar` dentro da imagem: `304d6bbf27a0a92a3f2fa0c9ddbaae007cdb50ede08e275725749f1e60637b8f` (construído diretamente do commit funcional `220583fe`; todas as `634` entradas de classes compiladas e migrations em `BOOT-INF/classes/*` possuem tamanho e `CRC32` idênticos ao JAR local; a diferença de hash decorre exclusivamente da exclusão de `application-local.properties` pelo `.dockerignore` linha 12 na imagem prod e dos timestamps de empacotamento sem `project.build.outputTimestamp`)
  - Labels OCI: `org.opencontainers.image.title="Novexa ERP API"`, `org.opencontainers.image.version="0.1.0-rc.1"`, `org.opencontainers.image.revision="220583fe5115ea798915d5b29a774b948ce91d3d"`, `com.novexa.flyway.migrations="V1-V63-except-V54,V71-V83"`
- **Compose override e procedimento:** [compose.release-v83.yml](../../backend/novexa-api/compose.release-v83.yml) (`SPRING_FLYWAY_TARGET: "83"`) e [PROCEDIMENTO_PUBLICACAO_V83.md](PROCEDIMENTO_PUBLICACAO_V83.md)
- **Frontend build produção (`frontend/dist/`):** 110 arquivos gerados via `npm run build` (`vite v8.3.5`, `built in 722ms`); `dist/index.html` SHA-256 `39DC248B79312413AE5E871A8CB46693BBC85E0EA2AECAFDC3F96B0903794718`

## 2. Escopo Incluído e Excluído

- **Incluído:**
  - Conversão de produto simples existente para `Kit/Combo` durante a edição (`PUT /produtos/{id}`), sem bloqueio por vendas, movimentações, entradas ou saldo físico residual, bloqueando com HTTP 409 apenas quando houver uso vigente como componente de outro Kit (`kitsDependentes`).
  - Endpoint `GET /produtos/{id}/conversao-kit`, orientações contextuais e diálogo de confirmação na aba `Kit/Combo`.
  - Preservação de cancelamentos, devoluções e reversões históricas pelo snapshot do item/movimento (`DevolucaoVendaService`, `CancelamentoVendaService`, `EntradaMercadoriaService`, `VendaService`).
  - Migration `V83` removendo `ck_composto_sem_saldo` (`lock_timeout = '5s'`, `statement_timeout = '60s'`), exposição de `saldoFisico` separado de `estoqueAtual` virtual e regularização auditada do residual via `AJUSTE` para `0` (individual ou lote) ou `SAIDA` manual dentro do residual positivo.
  - Despublicação automática na Loja Virtual mantida exclusivamente quando o produto se torna inelegível (`PublicacaoProdutoLojaService.invalidarSeInelegivel`).
- **Excluído:**
  - Conversão inversa (`Kit/Combo → simples`), alterações no `Site-Loja` e entregas da evolução UX/UI em andamento em outra frente.

## 3. Evidências de Qualificação Executadas

### PostgreSQL 17.6 Real Isolado (Docker efêmero removido ao final)
- **`AjusteEstoqueLotePostgresTest`:** `24` testes executados, `0` falhas, `0` erros, `0` skips.
- **`AjusteLoteVendaPostgresTest`:** `144` testes executados, `0` falhas, `0` erros, `2` skips pré-existentes herdados.
- **`ImportacaoEstoquePostgresTest`:** `4` testes executados, `0` falhas, `0` erros, `0` skips.
- **`KitProdutoPostgresTest`:** `184` testes executados, `0` falhas, `0` erros, `2` skips pré-existentes.
- **`EntradaMercadoriaPostgresTest`:** `67` testes executados, `0` falhas, `0` erros, `0` skips.
- **`ControleEstoqueHttpPostgresTest`:** `1` teste executado, `0` falhas, `0` erros, `0` skips.
- **Testes históricos de versão fixa no mesmo lote (`task-757`):** `VendaEstoquePostgresTest` (`142/144` aprovados, `2` falhas em asserções fixas de versão/contagem pré-V83 `V44`), `CancelamentoVendaMigrationTest` (`1` falha de contagem fixa `1 vs 61`), `ControleEstoqueMigrationTest` (`2` falhas de contagem fixa `1 vs 17`), `EntradaMercadoriaMigrationTest` (`1` falha de contagem fixa `1 vs 42`) — todos decorrentes de não fixarem `target` pré-V83 nas asserções legadas de migration única.
- **Container `linux/arm64` em profile `prod`:** Flyway aplicou `75` migrations até `v83` (`V82` checksum `663722805`, `V83` checksum `1768329388`), Hibernate `ddl-auto=validate` concluído, `/actuator/health/readiness` e `/actuator/health/liveness` responderam `HTTP 200` (`{"status":"UP"}`).
- **Atualização real V82 → V83 em base sintética populada:** base migrada até V82 (`74` migrations, `ck_composto_sem_saldo` ativa bloqueando `composto=true` com saldo `5.000`), populada com `produtos`, `vendas`, `itens_venda` e `movimentacoes_estoque`, atualizada via Flyway para V83 (`1` migration executada, `ck_composto_sem_saldo` removida, registros históricos intactos e saldos separados: `saldo_fisico=5.000` vs `saldo_virtual=10.000`).

### Suíte Global Backend e Frontend
- **Backend global (`./mvnw -B test`):** `3.250` executados, `0` erros, `1.250` skips (classes PostgreSQL/OCI opt-in e skips pré-existentes), `1` falha pré-existente já documentada no baseline V82 (`LojaVirtualRedeTest.fluxoAdministrativoPorRedeComTenantELoteParcial:52`); classes do escopo integralmente aprovadas (`KitProdutoHttpTest`: `174`/2 skips, `PublicacaoProdutoLojaHttpTest`: `15/15`, `MovimentacaoEstoqueHttpTest`: `25/25`, `EntradaMercadoriaHttpTest`: `49/49`, `VendaHttpTest`: `142`/2 skips, `DevolucaoVendaServiceTest`: `24/24`, `ProdutoServiceTest`: `17/17`).
- **Frontend (`npx tsc --noEmit`, `npm run lint`, `npm run build`):** tipagem OK, `0` erros ESLint (`2` warnings pré-existentes em `ConfiguracaoFormaPagamentoForm.tsx` e `ContaBancariaForm.tsx`), build produção OK (`110` arquivos).
- **Frontend testes de escopo direcionados (execução dedicada):** `68/68` aprovados em `estoque.test.mjs`, `estoque-saldo-ui.test.mjs`, `produto-fornecedor.test.mjs`, `kit-produtos.test.mjs`, `produto-duplicacao.test.mjs` e `ajuste-estoque-massa.test.mjs`.
- **Frontend suíte completa (`node --test --test-concurrency=2 tests/*.test.mjs`, `69` arquivos):** `828` testes executados, `774` aprovados, `4` skips, `50` falhas pré-existentes em suítes legadas fora do escopo (`correcoes-criticas`, `listagens-administrativas`, `paginacao`, `pdv-buscas`, `rotas-lazy` por ausência de `docs/audits/assets/sprint20h/`, módulos financeiros/usuários); zero falhas nas suítes de Produtos, Kit/Combo, Estoque, Fornecedor e Ajuste em Massa.

## 4. Compatibilidade de Rollback para V82 e Operação

- **Flyway 11.7.2 (`V83` aplicado no banco ↔ binário V82):** validado empiricamente em PostgreSQL 17.6 com `validateOnMigrate=true` e `target="82"` (bem como `ignoreMigrationPatterns="*:future"` e `latest`): Flyway reconhece `V83` como aplicada acima do catálogo local V82, emite advertência e **inicia sem erro** (`migrationsExecuted=0`), mantendo `V82` íntegra sem `repair`, `outOfOrder` ou downgrade.
- **Hibernate `ddl-auto=validate`:** `V83` apenas remove a constraint `ck_composto_sem_saldo`, sem alterar colunas, tipos, tabelas ou índices; o schema V83 permanece 100% compatível com o modelo JPA da versão `4e21908` (V82).
- **Comportamento da V82 caso haja Kits convertidos com saldo físico residual (`estoque_atual != 0`):**
  - Leitura, PDV, disponibilidade virtual (`saldoDisponivel`), edição de Kit existente, venda de Kit e cancelamento de vendas/entradas anteriores (`reverterSaidaVenda` / `reverterEntradaCompra`) continuam funcionando sem violação de constraint e sem alterar o saldo residual indevidamente.
  - Em rollback para V82, a regularização manual do saldo residual via `AJUSTE`/`SAIDA` e a devolução de vendas simples antigas desses produtos convertidos voltam a ficar bloqueadas com HTTP 409 até nova subida de versão compatível com V83 — preservando integridade de estoque sem corrupção de dados.
- **Despublicação na Loja Virtual:** `ProdutoService.atualizar` aciona `PublicacaoProdutoLojaService.invalidarSeInelegivel`, que retorna imediatamente quando `elegibilidade.avaliar(produto).elegivel()` é `true` e despublica (`publicado=false`) apenas quando o produto se torna inelegível (ex.: conversão para `composto=true`).

## 5. Gates para Publicação Autorizada (Parecer: GO)

**Parecer técnico:** **GO** para integração e publicação controlada mediante autorização explícita do proprietário:
1. Revisar e autorizar integração da branch `hotfix/produto-kit-combo-edicao` em `main` / criação de `release/0.2.0-v83`.
2. Executar backup pré-publicação do PostgreSQL produtivo e validar `pg_restore --list` / restore em clone antes de aplicar `V83`.
3. Transferir/carregar `novexa-api:kit-combo-v83-220583fe` (`sha256:2f352021534c54d625d02c784c76f206fa0a70a8ff8ceb90c7dfcd3e6f1a160b`) na VM ARM64 e aplicar com `compose.release-v83.yml` (`SPRING_FLYWAY_TARGET="83"`), validando readiness/liveness HTTP 200 e `flyway_schema_history` na V83 antes de promover o frontend Vercel.
4. Após publicação confirmada, arquivar a OpenSpec change `fix-kit-combo-existing-product` e atualizar `docs/deploy/producao.md` / `CURRENT_STATE.md`.
