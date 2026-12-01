# Auditoria PostgreSQL do Novexa ERP, 01/12/2026

## Resumo executivo e estado

Implementação na branch isolada `feat/postgres-audit`, sobre `06582d0d7b6a87d39d7722e1b96a2df66532996b`. HEAD, main e origin/main foram conferidos após fetch e eram idênticos. A documentação anterior ainda registrava consolidação Git pendente; essa descrição foi superada pelo Git consultado, sem mudar o manifesto produtivo V81.

Foram reproduzidos N+1 em Clientes/Transferências e vínculos entre empresas aceitos pelo schema V81. A implementação reduz SQL por página, reforça onze FKs e adiciona um índice medido para o histórico de estoque. Nenhuma migration aplicada foi editada. V54/V64–V70 continuam ausentes. Imagens, Object Storage, dados e configurações produtivas foram preservados. Não houve deploy, push ou merge.

Estado: implementação testada no escopo PostgreSQL e entregue para revisão com ressalva global, detalhada ao final. Esta auditoria não certifica dimensionamento, ACLs, ausência de dados inválidos ou performance do banco produtivo.

## Método, fontes e limites

- Skill obrigatória [supabase-postgres-best-practices](../../.agents/skills/supabase-postgres-best-practices/SKILL.md), lida integralmente; referências pertinentes de consultas/índices, conexões, segurança/RLS, schema, transações, padrões de acesso e diagnóstico consultadas.
- AGENTS, SYSTEM_CONTEXT, índice, CURRENT_STATE, arquitetura, roadmap, workflow, regras financeiras, estoque, paginação e procedimento de produção. O código/schema atual prevaleceu como evidência de implementação.
- Inventário dos 47 arquivos de repository, 85 arquivos no diretório de entidades e cadeia de 73 migrations até V81. Revisão aprofundada dos caminhos de Venda/faturamento/cancelamento, Estoque/Entrada/Kit, pagamentos/recebíveis/Contas a Pagar/Transferências, autenticação, Clientes e consultas nativas de análise/agenda. Inventário não equivale a medir todas as consultas existentes.
- PostgreSQL **17.6**, binários oficiais EDB para Windows x64, cluster novo em `127.0.0.1:55483`, banco `novexa_postgres_audit`, dados exclusivamente sintéticos e schemas UUID descartáveis. Hibernate `validate`, Flyway real, sem `repair`, `clean` ou `outOfOrder`. Java 21.0.12.1, Spring Boot 3.5.4, Maven 3.9.16.
- O PostgreSQL 18.6 instalado foi iniciado inicialmente em 55482, mas as validações relatadas usam 17.6. Não se usaram dumps ou credenciais de produção. O cluster local possui roles administrativas apenas para provisionamento/testes; seus grants não representam Supabase.
- Sem acesso a `pg_stat_statements`, tráfego, recursos/limites, ACLs, bloat, estatísticas ou logs produtivos. Nenhum ganho de faturamento, egress ou capacidade concorrente foi inferido das fixtures.

## Achados, criticidade e tratamento

| ID | Criticidade / impacto | Evidência | Tratamento |
|---|---|---|---|
| PG-01 | Alta, integridade entre tenants | V81 aceita UPDATE de Venda para usuário/cliente externo, Estoque para produto/usuário externo e lançamento para Venda externa | V82 adiciona FKs compostas por empresa, validadas; INSERT/UPDATE rejeitados em PostgreSQL |
| PG-02 | Alta, rastreabilidade e integridade | Inventário e reprodução identificam a mesma lacuna em lote/usuário, auditoria/produto/usuário, kit/movimento/reversão e produto/revisor | Seis FKs adicionais na mesma V82; nulabilidade e cascata histórica preservadas |
| PG-03 | Média, custo crescente da listagem de Clientes | 23/53/203 SQL para páginas de 10/25/100 clientes com endereço/contato | BatchSize 100 em cada coleção; 5 SQL por página, sem fetch join de coleção |
| PG-04 | Média, custo crescente de Transferências | 24/54/204 SQL para páginas de 10/25/100 transferências com contas distintas | Projeção DTO no repository; 2 SQL por página, nomes/estorno/filtros preservados |
| PG-05 | Média, histórico de estoque | Plano V81 usa índice global de data, remove 190.003 linhas e faz Incremental Sort na fixture | Índice `(empresa_id,produto_id,data_hora DESC,id DESC)`, com Index Scan e sem Sort |
| PG-06 | Média, confiabilidade da validação | Baseline global: 136 erros em três fixtures H2 que omitiam `classificacao_online`, obrigatória desde V81 | Fixtures passam explicitamente `AUTOMATICA`, sem mudar Entity, migration histórica ou regras |
| PG-07 | Média, testes PostgreSQL opt-in obsoletos | Kit exige V59; Entrada exige PostgreSQL 18; contexto Comercial não registra limpeza de imagens hoje exigida | Expectativas atualizadas e bean simulado no teste, sem alterar armazenamento |
| PG-07b | Baixa, prevenção de bypass futuro | `VendaRepository.updateStatus` fazia bulk UPDATE apenas por ID, sem tenant/lock/efeitos do domínio; busca em src confirmou ausência de consumidores | Método sem uso removido; mudanças de estado continuam nos serviços transacionais existentes |
| PG-08 | Residual arquitetural, alta se houver escrita privilegiada incorreta | `itens_venda` não tem empresa própria para FK composta produto/Venda; a aplicação valida o tenant | Proposta separada, sem trigger/backfill/coluna nova automática; controles aplicacionais mantidos |
| PG-09 | Condicional, segurança operacional | Flyway e runtime compartilham configuração de datasource; RLS não é criado pela cadeia | Recomendações de roles/RLS separadas; ACL e exposição reais não foram verificadas |
| PG-10 | Condicional, desempenho/manutenção | Catálogo V82 local identifica 92 constraints de FK sem índice geral com prefixo suficiente e permite revisar sobreposição dos índices existentes | Não são 92 gargalos comprovados. Inventário read-only entregue; não criar/remover índices em massa sem volume, uso e plano comprovados |

PG-01/02 comprovam uma lacuna de **defesa no banco**, não um vazamento por endpoint. JWT, filtros por empresa e validações existentes já rejeitam diversos acessos cruzados. Os testes HTTP e as novas constraints complementam esses controles.

## Desempenho comprovado localmente

Boas práticas aplicadas da skill:

| Referência | Aplicação nesta entrega |
|---|---|
| `data-n-plus-one` | Batch das coleções de Clientes e projeção de Transferências, medidos por SQL real |
| `query-composite-indexes`, `query-missing-indexes`, `monitor-explain-analyze` | Índice tenant/produto/data/id justificado por plano antes/depois |
| `schema-constraints`, `schema-foreign-key-indexes` | FKs compostas, validação transacional e inventário com prefixo de índice correto, sem tratar INCLUDE como chave |
| `schema-data-types`, `schema-primary-keys` | Preservação de NUMERIC/BigDecimal, bigint e semântica temporal, sem migração de tipo por preferência |
| `lock-deadlock-prevention`, `lock-short-transactions` | Ordem de locks existente preservada; DDL com timeout local e regressão de rollback |
| `conn-pooling`, `conn-limits`, `conn-idle-timeout`, `conn-prepared-statements` | Avaliação Hikari/session/transaction pooling sem aumentar limites por hipótese |
| `security-privileges`, `security-rls-basics`, `security-rls-performance` | Tenant reforçado no banco e plano separado para roles/RLS compatível com JWT, jobs e pool |
| `monitor-vacuum-analyze`, `monitor-pg-stat-statements` | Diagnóstico read-only e requisitos de evidência para tuning/manutenção futura |

| Leitura | Antes | Depois | Condições |
|---|---:|---:|---|
| Clientes, 10 / 25 / 100 itens | 23 / 53 / 203 SQL | 5 / 5 / 5 SQL | 101 clientes, duas linhas de endereço e um contato por cliente, contexto JPA limpo |
| Transferências, 10 / 25 / 100 itens | 24 / 54 / 204 SQL | 2 / 2 / 2 SQL | 101 transferências, contas distintas, nomes, estornador opcional, tenant externo |
| Histórico, LIMIT 25, mediana | 50,760 ms | 0,038 ms | Medição final, 200.002 movimentos, 7 amostras aquecidas, sem mudança de dados/estatísticas |
| Histórico, buffers shared hit na primeira amostra | 82.381 | 15 | Mesma consulta e distribuição sintética |

Os testes de regressão falharam com seis violações de orçamento antes da correção e passaram depois. Transferências compara o DTO completo com o caminho anterior; Clientes verifica coleções ordenadas, tenant e total. Paginação sobre coleção com fetch join é proibida no teste. Não foi ativado batch global, EAGER global ou cache para mascarar consultas.

SQL representativo do plano:

```sql
select * from movimentacoes_estoque
where empresa_id=1 and produto_id=1
order by data_hora desc,id desc limit 25;
```

A fixture concentra registros de outros produtos em datas recentes e o produto consultado em datas antigas. Isso revela o custo do índice global por data. Não representa uma distribuição produtiva conhecida. `EXPLAIN (ANALYZE, BUFFERS, FORMAT JSON)` executou apenas SELECT. Não se forçou `enable_seqscan` nem outro método do planejador. Planos brutos sintéticos, resumo e tamanho do índice ficam em [evidências](assets/postgres-audit/).

O novo índice ocupa 9.969.664 bytes (aproximadamente 9,51 MiB) na fixture, armazena quatro chaves e tem custo adicional em cada INSERT/DELETE de estoque e UPDATE das chaves. A V82 também adiciona verificações referenciais. Não foi medida regressão de throughput de escrita sob carga produtiva; não se promete ganho líquido para todos os workloads. Índices anteriores foram mantidos: um prefixo aparentemente redundante não prova desuso, e índices por produto/data globais não equivalem ao índice tenant.

## Cobertura técnica da auditoria

| Área | Resultado verificado / decisão |
|---|---|
| SQL/JPQL/nativas | Parâmetros usados em filtros; SQL de agenda e análise concatena fragmentos constantes, com valores vinculados. Sort por allowlist e paginação no banco. Login por CPF global e catálogo por publicId são caminhos intencionais, não consultas tenant omitidas por acidente |
| N+1 / entidades | Correções focadas em Clientes e Transferências. Produto usa EntityGraph de classificação/fornecedor; Extrato e contexto JWT já usam projeções. Enhancement existente de Empresa/logomarca preservado. Outros endpoints não receberam promessa de orçamento sem medição |
| Paginação | OFFSET e total/count preservados por contrato. Keyset pode beneficiar páginas profundas, mas exigiria evolução de contrato/UX e medição; não foi imposto indiscriminadamente |
| Índices | Tenant primeiro nas igualdades e data/id na ordenação medida. Índices únicos/parciais de documento, requisição, recebível e sessão aberta preservados. Sem GIN/trigram/covering/particionamento especulativos |
| Modelagem | Valores financeiros permanecem BigDecimal/NUMERIC, quantidades com três casas; PKs bigint e unicidades por tenant preservadas. Nenhuma conversão de moeda, identidade, enum ou timestamp |
| Exclusões | V82 preserva CASCADE de produto_auditoria, já presente na V53, e as referências sem cascata. Fila durável de imagens permanece sem novas FKs que impediriam limpeza após exclusão |
| Transações | Venda/faturamento/cancelamento e Entrada mantêm atomicidade, locks pessimistas e produtos ordenados. Transferências bloqueiam contas por ID; baixas e estornos mantêm saldo e movimento no agregado. Nenhum lock foi removido ou trocado por leitura otimista |
| Idempotência | Unicidades/chaves existentes de Venda, baixa, lote, transferência e recebível preservadas; testes críticos exercitam retry, concorrência e rollback. Não foi introduzido retry genérico que repetisse efeitos financeiros |
| Flyway | V81 com dados válidos atualiza apenas uma migration; banco novo aplica a cadeia completa; legado inválido aborta sem reparo. Timeouts locais e rollback transacional testados. Sem reinserção das lacunas históricas |
| Observabilidade | Script read-only para conexões, roles, ACLs públicas, RLS, FKs, índices, estatísticas/autovacuum e onze preflights. Não exporta senhas, dados cadastrais ou texto de queries, não reseta métricas |

## Conexões, Supabase e infraestrutura

Os defaults versionados de produção já são conservadores: pool máximo 5, mínimo 0, espera 5.000 ms, validação 2.000 ms, idle 600.000 ms, lifetime 1.800.000 ms e fail-fast 10.000 ms. `open-in-view=false` e SQL/binds sem logs produtivos. Não há evidência disponível de saturação ou vazamento que justifique aumentar o pool ou ativar leak detection global.

O orçamento deve incluir `DB_POOL_MAX × instâncias simultâneas`, sobreposição de releases, Flyway, jobs e manutenção, com margem para limites do banco e pooler. O timeout do Hikari limita **espera por conexão**, não duração de consulta, lock ou transação. Statement/idle-in-transaction timeout de runtime devem ser definidos com métricas de relatórios/importações e teste de rollback, sem impor um limite arbitrário a operações financeiras nesta auditoria.

Para a VM persistente, conexão direta ou session pooler mantêm a semântica da sessão. O procedimento existente exige isso para Flyway. Transaction pooling não deve ser ativado apenas trocando a porta: exigiria datasource de migration separado, avaliação dos locks de sessão Flyway, `prepareThreshold=0` quando exigido pelo Supavisor e abandono de dependência em `connection-init-sql` de sessão para timezone/contexto tenant. O código atual usa `SET TIME ZONE` na inicialização Hikari; sua persistência não é garantida entre transações em modo transaction. Não se alteraram URL, TLS, Supabase ou Oracle.

Fontes primárias: [Supabase, métodos de conexão](https://supabase.com/docs/guides/database/connecting-to-postgres), [pgJDBC, prepared statements](https://jdbc.postgresql.org/documentation/server-prepare/), [HikariCP, configuração](https://github.com/brettwooldridge/HikariCP#configuration-knobs-baby). A compatibilidade efetiva do endpoint produtivo não foi testada.

## RLS, privilégios e mudanças que exigem aprovação separada

1. **RLS:** o JWT é validado pelo Spring, não por `auth.uid()` do Supabase. Projetar role sem bypass/ownership, contexto `SET LOCAL` por transação, políticas USING/WITH CHECK e índices, ausência de contexto fail-closed, reuso de conexão, caminhos públicos e jobs globais. Não usar SET de sessão que possa vazar tenant no pool. Só ativar depois de testes de todos os fluxos e plano de implantação.
2. **Roles:** separar owner/migrator de runtime sem DDL/CREATEROLE/BYPASSRLS; conceder DML e uso de sequences apenas no necessário. Alterar configuração/grants do Supabase exige autorização própria. Se public/anon/authenticated tiver acesso direto às tabelas ERP sem política adequada, tratar como prioridade de segurança após evidência; não presumir grants produtivos a partir do cluster local.
3. **Itens de venda:** avaliar tenant explícito e FKs compostas ou outro mecanismo consistente para produto/movimento/Kit. Backfill, locks, modelo Hibernate e histórico requerem design próprio. A importação histórica `importacoes_produtos`, sem uso pela aplicação, também mantém FK simples de usuário; não foi reativada nem alterada.
4. **Manutenção:** usar estatísticas reais de `n_dead_tup`, `n_mod_since_analyze`, últimas análises, locks, tamanho e pg_stat_statements. Não instalar extensão, reiniciar serviço, alterar autovacuum/work_mem/max_connections ou executar VACUUM FULL por inferência. Avaliar ANALYZE após cargas grandes em janela autorizada.
5. **Tempo e escala:** timestamps operacionais seguem LocalDateTime/América São Paulo; converter para timestamptz exige interpretação do legado. Particionamento, UUIDv7, alteração de PK, sequences para batching, GIN/trigram e keyset permanecem sem justificativa de carga/contrato nesta entrega.

Essas propostas não representam autorização para modificar produção. As referências da skill são princípios de análise; percentuais genéricos dela não foram apresentados como ganhos do Novexa.

## Migrations e procedimento de integração

Reserva local única **V82**, Codex, `feat/postgres-audit`, registrada no [design OpenSpec](../../openspec/changes/postgres-audit/design.md). Nenhuma V82 foi encontrada nas referências/arquivos dos worktrees conferidos antes da criação. Copilot deve reconferir origin/main, reservas externas e numeração antes de integrar. Nenhuma intervenção nos outros worktrees foi realizada.

Arquivo: `backend/novexa-api/src/main/resources/db/migration/V82__integridade_tenant_e_historico_estoque.sql`. Onze FKs aproveitam UNIQUEs existentes. Adição NOT VALID e VALIDATE ocorrem na mesma transação: inconsistência cancela tudo; não resta constraint parcial. `lock_timeout=5s` por espera e `statement_timeout=60s` por statement são locais à transação, sem mudar o role/banco.

Criação convencional do índice e DDL mantêm locks até o commit. **Não é uma migration online sem bloqueio.** Antes de qualquer rollout futuro: preflight read-only com onze contagens zeradas; medir DDL e tamanho em cópia representativa; confirmar janela, backup restaurável, folga de espaço e timeouts. Se exceder a janela, propor mudança de estratégia ao integrador antes da publicação. Não substituir automaticamente por criação concurrent com resíduos e execução não transacional.

Rollback operacional: manter o schema aditivo e reverter o backend, se necessário. Não apagar histórico, remover constraints ou fazer downgrade automático. Falha de migration deve levar à investigação do dado/lock, sem `repair`/outOfOrder.

## Reprodução local e evidências

Os testes novos só habilitam com `novexa.test.audit.jdbc-url` no formato loopback e banco exato `novexa_postgres_audit`. Usam role sintética `audit_admin`, senha vazia e schemas `audit_*` UUID. Provisionar em cluster descartável, nunca em banco existente com esse nome por conveniência.

Em `backend/novexa-api`:

```powershell
.\mvnw.cmd -B '-Dtest=PostgresAuditMigrationTest,PostgresAuditQueriesTest' '-Dnovexa.test.audit.jdbc-url=jdbc:postgresql://127.0.0.1:55483/novexa_postgres_audit' test
```

Os resultados brutos dos planos são gerados em `target/postgres-audit`. O script [auditoria_postgres_readonly.sql](../../scripts/operacoes/auditoria_postgres_readonly.sql) usa o schema do search_path e transação READ ONLY. Sua inclusão não autoriza execução em produção.

## Entrega e parecer ao Copilot

**Commits de implementação:** `b4d0eb8b` (fixtures e infraestrutura dos testes) e `03fc366d` (consultas, onze FKs, índice, regressões e OpenSpec). O commit documental final é o HEAD da branch entregue; identificável por `git log -3 --oneline feat/postgres-audit`. Base: `06582d0d`; nenhuma mudança em main.

Manifesto do incremento:

- Produção de código: `ClienteEntity.java`, `TransferenciaFinanceiraRepository.java`, `TransferenciaFinanceiraService.java`, `VendaRepository.java`.
- Schema: somente `V82__integridade_tenant_e_historico_estoque.sql` nova.
- Novas regressões: `PostgresAuditQueriesTest.java`, `PostgresAuditMigrationTest.java`.
- Testes existentes ajustados: `BuscaPaginadaHttpTest.java`, `PaginacaoHttpTest.java`, `ProdutoAuditoriaServiceTest.java`, `EntradaMercadoriaPostgresTest.java`, `ComercialPostgresTest.java`, `KitProdutoPostgresTest.java`.
- Diagnóstico: `scripts/operacoes/auditoria_postgres_readonly.sql`.
- Documentação: esta auditoria/evidências, CURRENT_STATE, arquitetura, roadmap e `openspec/changes/postgres-audit/{proposal,design,tasks,specs/postgres-audit/spec}.md`.
- Alterações prévias da instalação da skill e `skills-lock.json` continuam fora dos commits. Nenhum frontend, dependência, imagem/OCI ou configuração produtiva foi incluído.

Testes PostgreSQL finais, sem somar execuções sobrepostas:

| Rodada | Resultado | Abrangência |
|---|---|---|
| Persistência/comercial | 299 casos, zero falhas/erros, 2 skips | 17 testes de migration/diagnóstico/lock/cascade, 7 de consultas, 177 de kits, 31 Comercial e 67 Entrada |
| Financeiro/configuração | 215 casos, zero falhas/erros, 1 skip | Contas a Pagar parcial/multiorigem, Recebíveis/liquidação concorrente, paginação, Clientes concorrentes, 29 transferências HTTP em PostgreSQL e 3 com perfil prod local |

São **511 aprovações em 514 casos de 13 classes**, com três skips preexistentes: dois cenários de fechamento concorrente herdados e explicitamente desabilitados em Kit, e um teste opcional de navegador HTTP em Contas a Pagar. Os nomes/motivos exatos estão no resumo de evidências. Esses cenários ignorados não são apresentados como validados. Testes executados de Venda/Kit, saldos, reversões, precisão, tenant, retries e concorrência foram preservados. A execução prod usou apenas o cluster local e serviços externos sintéticos, sem publicar ou qualificar imagem ARM64.

Compilação/empacotamento: `mvn -B -DskipTests package` aprovado. O flag serve somente para separar o empacotamento das rodadas já executadas; não representa suíte global aprovada. JAR local `target/novexa-api-0.1.0-rc.1.jar`, SHA-256 `97ca6153eea5f86e6952be48b4c5653d047a8404dbc5eb7b70209eb0a54192d1`, sem publicação. Frontend não executado, pois não houve alteração correspondente.

Uma rodada global intermediária com scheduler desativado por propriedade apresentou uma falha adicional em `LiquidacaoAutomaticaCartaoSchedulerConditionTest`, que exige o padrão habilitado. Esse override era inadequado para o teste de defaults e foi removido; a rodada com os defaults originais é a comparação global válida registrada nas evidências finais.

Comparação global com defaults originais:

| Execução | Casos | Aprovados | Falhas | Erros | Skips |
|---|---:|---:|---:|---:|---:|
| Baseline, `mvn -B test` | 3.225 | 1.855 | 1 | 136 | 1.233 |
| Final, `mvn -B verify` | 3.235 | 1.991 | 1 | 0 | 1.243 |

A única falha final é `LojaVirtualRedeTest.fluxoAdministrativoPorRedeComTenantELoteParcial:52`, também reproduzida no baseline, esperando sucesso em uma resposta de publicação em lote. A regra da Loja Virtual e esse teste não foram alterados. Resolver o contrato/fixture cabe à frente responsável pela Loja, sem mudar publicação para deixar a auditoria verde. Os novos testes opt-in acrescentam skips à execução global sem propriedades; suas execuções PostgreSQL efetivas foram contabilizadas separadamente acima. `verify` **permanece vermelho**; o JAR empacotado e os testes direcionados aprovados não substituem esse gate.

**Parecer:** incremento apto à revisão técnica do Copilot. Integração condicionada à avaliação/aceite da falha global preexistente, revisão das FKs/locks e reconferência da reserva V82; não há parecer de prontidão produtiva. RLS, roles, itens de venda e tuning dependente de métricas ficam como propostas separadas, não como funcionalidades implementadas.

Após aprovação aplicável, Copilot deve revisar `git diff 06582d0d...feat/postgres-audit`, integrar os commits em ordem e repetir a validação da composição final no PostgreSQL descartável. Se main avançar ou V82 for reservada por outra frente, reconciliar pelo integrador antes da incorporação; não renumerar/reparar histórico aplicado. O futuro rollout exige o preflight e a janela de DDL descritos acima. Esta entrega não executa integração nem publicação.
