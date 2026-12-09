# RELEASE-CONSOLIDATION-001

Estado final em 09/12/2026: **0.4.0 publicada, GO**. Homologação funcional de `24fa6d0a` formalmente aprovada pelo PO, incluindo EVO-005. Publicação autorizada e executada após os gates técnicos. Commit funcional e tag `0.4.0`: `b6d046a23d2b977dc0d7dd81f0df187fd34ac046`; somente a identificação de versão difere da candidata homologada. [Manifesto final verificável](RELEASE_MANIFEST_0.4.0.json).

## Resultado da publicação

- Backend Linux ARM64 publicado às 22:36 UTC: `novexa-api:0.4.0-b6d046a`, healthy, readiness/liveness 200, zero reinícios/OOM/erros na amostra pós-deploy.
- Digest OCI do manifesto: `sha256:7c5dfa8855c1499c49449e7c4796261f57d9ca314890db659613d2ba06fc1e5d`. Config/Image ID Oracle: `sha256:21dd29cca1592985a3e308fad2dfe3ad0560eee8e7b56974795696a7234a79b9`. JAR SHA-256: `259a6ae0bf39f8ecc943014b91bca315c9b655ce367041129fd64dfa82d81843`.
- Frontend 0.4.0: Vercel `dpl_4eGbQ5YoX1HmkgjFhzK1yCsBj933`, READY no SHA `b6d046a`, alias `https://novexa-erp.vercel.app`. HTML/rotas SPA 200, bundle confirma 0.4.0 e API produtiva correta. Commits documentais posteriores podem gerar novo deployment equivalente; a tag identifica o pacote funcional.
- PostgreSQL 17.6: 77 migrations bem-sucedidas, V84 checksum `-2029102426`, V85 checksum `-516166096`; 75 checksums anteriores preservados, nenhuma FK/índice inválido.
- Backup `novexa-postgres-20261209T222059Z-7e18c95a.dump`, 1.787.713 bytes, SHA-256 `1a7e9f0bb3b408da992c30550473eeb76857c2b5659e78cd185b0b5b770a7f47`; sidecar `94cf6bd18d6de1deb72818610d5d40bbcf072a0c049801274c54389849468614`. Sem prune, zero remoções. Restauração integral isolada aprovada com as mesmas extensões, 203 FKs válidas e zero índices inválidos. Nenhum dado do dump foi versionado.
- Imagem nova aplicou V84/V85 no restore e respondeu readiness 200/UP. Imagem anterior exata 0.3.3 também respondeu 200/UP sobre V85, preservando todas as migrations. O primeiro ensaio revelou proprietário diferente no banco restaurado; foi alinhado ao proprietário produtivo `postgres`, sem alterar produção ou migrations.
- Rollback validado: `/home/ubuntu/novexa-publication-0.4.0-b6d046a/rollback.sh`, imagem anterior `sha256:3ce8f9588ce0bf2dce8c0565cd3445228ce57f5d5f50f88bfb1cdd214ebbb830` e frontend 0.3.4 `dpl_6VXap3UCX9nTarn1nrNp34BPXkWH`. Manter V85; o Flyway anterior aceita as duas versões futuras com aviso. Não executar downgrade, repair ou restore automático. Durante rollback, suspender operações que dependam do novo histórico, pois o binário anterior não registra os eventos EVO-005.
- Smoke produtivo não destrutivo: probes 200; `/produtos` sem token e com token inválido 401; actuator privado 401; CORS da origem oficial 200. Autenticação positiva, permissões, tenant e regras funcionais têm as evidências integradas abaixo e equivalência binária do JAR; não foi utilizada credencial real para login/smoke autenticado em produção nem criada conta produtiva para teste.
- Main recebeu fast-forward após backend saudável. Tag oficial enviada após frontend READY e smoke. Site-Loja intacto; as 470 entradas do checkout original foram comparadas byte a byte e preservadas.

As seções seguintes preservam a composição e a qualificação anteriores à publicação. As pendências técnicas dessa etapa foram atendidas acima; permanecem somente os riscos residuais documentados da SEC-001 e a limitação de smoke autenticado produtivo.

## Produção identificada por consulta live

- `origin/main`: `ab6107d421890fa10ccabb330de75c1174bea61d`. Fetch e ls-remote confirmados.
- Frontend ERP 0.3.4: Vercel `dpl_6VXap3UCX9nTarn1nrNp34BPXkWH`, READY, SHA `ab6107d`, domínio `https://novexa-erp.vercel.app`.
- Oracle: `novexa-api:hotfix-0.3.3-33d7a91`, revisão OCI `33d7a91fd4daabec916eab88e3add90cf32a2bcb`, image ID `sha256:3ce8f9588ce0bf2dce8c0565cd3445228ce57f5d5f50f88bfb1cdd214ebbb830`, healthy, readiness 200. JAR SHA-256 `5a5dd47a8f3752543deb4166766e88cee66da18f45f1da09a68cd8e3db72d3a2`.
- PostgreSQL 17.6: 75 migrations numéricas bem-sucedidas até V83, checksum V83 `1768329388`. Os 75 checksums coincidem com o banco sintético. [Metadados somente leitura](consolidation001-production-preflight.json).
- Nenhuma tag remota 0.3.5/0.3.6; nenhuma publicação dessas versões comprovada. Nenhuma tag 0.4 existente na consulta. Nenhum deployment novo/em curso nos registros recentes do ERP e nenhum lock de release ativo observado no Oracle. Revalidar concorrência e adquirir lock imediatamente antes de publicar; esta fotografia não reserva produção.
- Divergência documental: os registros anteriores ainda apresentavam backend 0.3.2. A leitura live comprova backend 0.3.3 e frontend 0.3.4, sem atribuir publicação da candidata.

## Composição e versionamento

Base: main remota 0.3.4. Worktree `.worktrees/release-consolidation-001`, branch `release/consolidation-001`.

| Entrega | Commit incorporado | Integração |
|---|---|---|
| EVO-002 | `5fc1391021a0180fe30fa0e48ea076607d4b34f6` | Fast-forward desde main; preserva ancestrais, sem replay de commits equivalentes já publicados. |
| EVO-003 | `00ce1559ec3431ce99a5f11d0ac8708f3b1967d4` | Fast-forward, descendente da EVO-002. |
| SEC-001 | `db143417a2b20cf05ce31e6ed1ddc29658caa152` | Merge `db24eaf3fb4a91860381223697d7ba7492439b69`, incluindo atualização `70be9332` e correção do stub. |
| EVO-005 | `2b4eceb3dcd3fe6504c5fa867abf9754cd384200` | Merge `198bdf354fbd22a66a2bc14aca44f82140009729`, incluindo `ee669480`. |

Os quatro commits são ancestrais da candidata. Conflitos limitados a ProdutoService e ProdutoForm: preservados estoque inicial, autoria, lock de custo/composição, ajuste contextual, proteção de carregamento e histórico. Ajustes de qualificação: mock de MovimentacaoEstoqueService na fixture de auditoria; stub `saveAndFlush` na fixture de saldo negativo; sincronização de estado React sem efeitos que disparavam erros de lint. Nenhuma regra de negócio foi alterada.

Versão publicada: **0.4.0**, originada da candidata **0.4.0-rc.1**, por acrescentar funcionalidades compatíveis segundo RELEASE_POLICY. POM, package e lock receberam somente a identificação estável em `b6d046a`. Os commits acima identificam a integração funcional homologada.

Excluídos: EVO-004, Spring Boot 4, Site-Loja, funcionalidades de outras branches e alterações do checkout original. DEV-STATUS-001/002 foram consultados na branch documental e preservados, sem merge integral dessa branch.

## Migrations e testes

- V84: origem/motivo e índice parcial da auditoria de preço. V85: snapshot textual dos componentes responsáveis e índice parcial de custo calculado. Exclusivamente aditivas, sem backfill.
- Nenhuma migration anterior modificada. V84/V85 estão livres no baseline produtivo V83 e entram somente com EVO-005. Sem repair, clean ou outOfOrder.
- PostgreSQL descartável `postgres:17.6`, container `novexa-consolidation001-pg`, tmpfs, loopback 55446, banco `consolidation001`. Dados de homologação exclusivamente sintéticos, reutilizados da EVO-005; nenhuma cópia de dados produtivos.
- 692 casos backend distintos nos relatórios finais: **688 aprovados, 0 falhas, 0 erros, 4 skips**. Incluem Produto, auditoria, ajuste, estoque inicial transacional, Kit HTTP/PostgreSQL, entradas manual/XML HTTP e PostgreSQL, isolamento de Empresa, autenticação JWT e perfil prod. [Resumo por suíte, skips e hash do JAR](consolidation001-test-evidence.json).
- `ReleaseConsolidationMigrationPostgresTest`: aplica V83 em schema próprio, atualiza com exatamente V84/V85 e valida 77 migrations numéricas, preservando os 75 checksums. O primeiro ensaio contou indevidamente o marcador de schema; a contagem foi corrigida para versões numéricas e o teste passou.
- Testes de Kit cobrem alterações de componentes/composição, concorrência, rollback, venda, pagamento, Caixa, cancelamento, tenant e idempotência. Reutilizada a qualificação SEC-001 dos fluxos financeiros e dependências não alterados pela integração.
- Frontend inicial: 66 aprovados, 0 falhas, 3 skips em 69 casos. Após ajustes React: 57 aprovados, 0 falhas, 3 skips em 60 casos de Produto/Kit/Entradas; os nove casos de estoque anteriores permanecem válidos. Skips opcionais não contam como aprovação de fluxo real.
- Build backend/JAR e frontend/TypeScript aprovados. Lint: 0 erros, 2 avisos preexistentes de react-hook-form em formulários financeiros. OpenSpec EVO-005 e SEC-001 válidos.
- Preservadas as seis asserções versionadas documentadas na SEC-001: expectativas PostgreSQL 18 e versões/quantidades antigas de migrations. Não foram modificadas nem apresentadas como aprovadas. Riscos residuais JJWT e futura avaliação de Spring Boot 4 permanecem no design SEC-001; nenhuma nova atualização de dependência nesta consolidação.

## Kit/Combo: HTTP 400 e prova persistida

A criação com o contrato vigente retornou **201**. A requisição original que produziu 400 não consta das evidências anteriores; sua causa exata não pode ser afirmada. Não se reproduziu regressão no contrato válido e nenhuma regra foi relaxada para aceitar payload inválido.

- [Script API restrito à homologação](../../scripts/consolidation001_homolog.py): cria componente com estoque inicial 10, cria Kit com quantidade 2, altera custo 3→4 e composição 2→3. Custo calculado 6→8→12, eventos com autoria/origem/componentes. [Evidência API](consolidation001-api-evidence.json).
- Frontend real no Edge: login, edição de componente sintético id 3 de R$4 para R$5, salvamento, abertura do Kit id 4 e histórico: **R$12→R$15**, componente responsável id 3, variação 25%. [Consulta API após gravação pelo frontend](consolidation001-ui-api-evidence.json), [árvore do navegador](consolidation001-browser-evidence.txt). Há três pares sintéticos de provas de execução; todos ficam exclusivamente no banco descartável.
- As evidências desta consolidação usam PostgreSQL e API reais; as capturas antigas com fixture visual são apenas evidência histórica. O Chrome de testes foi bloqueado pelo Windows; o Edge instalado permitiu a verificação. Um wait de texto do CLI expirou, mas a inspeção subsequente e a API confirmaram o evento.

## Homologação final do PO

- Frontend: **http://127.0.0.1:5286**; API: **http://127.0.0.1:8087**.
- CPF sintético: **02360684663**; senha: **Evo005-Homolog-Only-2026!**.
- Kit para conferir o fluxo frontend: `CONSOL-KIT-001-ADA0C9`, id 4; componente `CONSOL-001-ADA0C9`, id 3. Kit API independente: id 6.
- Roteiro: consultar histórico Custo/Venda; editar custo do componente e conferir novo evento calculado; alterar composição e conferir evento; conferir estoque inicial de produto novo e ajuste contextual em produto simples, incluindo preservação dos dados não salvos.
- Aceite final da candidata `24fa6d0a`, incluindo EVO-005, formalmente registrado pelo PO antes da publicação 0.4.0.

## Procedimento de publicação qualificado

1. Reconfirmar main, alias Vercel, imagem/health, PostgreSQL/Flyway e ausência de publicação concorrente; adquirir o lock operacional de release.
2. Construir imagem backend ARM64 imutável a partir do SHA candidato aprovado, com APP_VERSION, OCI revision, cadeia real de migrations e hash do JAR. A 0.4.0 reutilizou o runtime ARM64 produtivo exato e substituiu apenas o JAR; classes/recursos/dependências são idênticos aos homologados. Todos os blobs OCI foram verificados e o arquivo transferido teve SHA-256 conferido.
3. Backup produtivo fresco sem prune e restauração integral em ambiente isolado compatível. Registrar hashes, checksums, FKs/índices e saúde. A base sintética desta homologação não comprova restauração produtiva.
4. Qualificar rollback de aplicação sobre schema V85. Preservar imagem produtiva 0.3.3/image ID e deployment frontend 0.3.4 acima. Não presumir que o binário anterior valida V85 sem ensaio; não remover colunas, reescrever histórico, executar downgrade ou restaurar dados automaticamente. Eventual restauração exige decisão sobre transações posteriores.
5. Publicar backend com V84/V85 e confirmar readiness; somente então integrar main e permitir o frontend automático na Vercel. Não fazer push prematuro: main aciona produção.
6. Smoke não destrutivo: health/readiness, CORS, versões/deployments e consultas autorizadas. Nenhuma venda, estoque, Caixa ou Financeiro real para teste.
7. Após comprovação, registrar tag estável, release, SHA, imagem/digest/JAR, backup/restore, deployment, horários e resultado; atualizar este manifesto, CURRENT_STATE, produção e OpenSpec para o estado efetivamente publicado.

Se EVO-005 for bloqueada na homologação, é possível preparar candidata separada a partir de `db24eaf3` (EVO-002/003/SEC-001, sem V84/V85), qualificando sua composição e versão próprias. Não publicar automaticamente uma composição diferente da homologada.

## Continuidade

Publicação concluída; não iniciar nova funcionalidade. Preservar artefatos e rollback. O checkout original e as demais worktrees permanecem preservados; nenhuma limpeza das 470 entradas foi executada. Riscos JJWT, seis asserções versionadas e futura avaliação Spring Boot 4 continuam registrados, sem alterações nesta publicação.
