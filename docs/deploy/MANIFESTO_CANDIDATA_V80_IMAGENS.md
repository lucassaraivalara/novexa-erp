# Manifesto da candidata V80 — imagens de produtos

Qualificação de backup de 29/11/2026: **GO para solicitar nova janela de publicação V80**, sujeita ao backup fresco com `--no-prune` imediatamente antes da migration e aos preflights normais. V79 permanece operacional; V80 ainda não foi migrada/publicada.

## Composição e artefatos

- Branch ERP `fix/oci-imagens-v79-integration`; commit funcional `3c98af9df1daae72fc3f0ebead8945176aa82175`, sobre `bbd890a`, baseado na V79 publicada `22fb557`. Commit documental posterior inclui manifesto, roteiro, override e ferramentas, sem alterar classes do JAR aprovado.
- Preservadas as quatro mudanças locais originais (invalidação por empresa após commit de troca/remoção e testes). Sete fixtures/condições de testes legados corrigidas. Nenhuma regra financeira/estoque ou migration anterior alterada; o delta de migrations contra `22fb557` contém somente V80. Remoção de `modalidade_venda` e unidades V79 preservadas.
- JAR executável `backend/novexa-api/target/novexa-api-0.1.0-rc.1.jar`, SHA-256 `01d2c664ea6b2db5b5cd3e0452ab7dc2080bdbba07b4ae4a581908edbd43e089`.
- `V80__cria_fila_limpeza_imagens_produto.sql`, SHA-256 `170187533f3240ef816a51437265bb982724d80f628821f0e94ba0c53a34383b`: somente tabela da fila durável e índice.
- Imagem nativa Linux ARM64 `novexa-api:v80-candidate-3c98af9`, image ID `sha256:ae499c45791277760ebf3ad319e47ed4f542a587f4223f05ca1c3b5c4b568781`. Construída na VM ARM64, sem emulação. Runtime V79 existente conferido por ID `4d0267c33062ff0925224480c0eb22b3616e4f7143c0193592d2e3eb89c32a5f`; somente JAR substituído. Java runtime 21.0.13. Sem publicação em registry e sem RepoDigest de registry; image ID não é manifest digest de registry.
- Archive Docker na VM `/tmp/novexa-v80-release-3c98af9/backend-arm64.tar`, SHA-256 `3cec896e033e28947a5655786a3bbeb28cb3b69021475dcc42a7138013d7dcf8`. Imagem Docker mantida; `/tmp` é staging temporário a conferir/preservar na janela.
- Frontend ERP: 109 arquivos, Production com URL HTTPS confirmada. ZIP `backend/novexa-api/target/v80-release-artifacts/frontend-erp-3c98af9.zip`, SHA-256 `0a7a10483644ffbcc374a6cf154f5b052aceab817c005213045bef2ed9d5e5b8`. Não publicado na Vercel.
- Site-Loja `feat/erp-v80-images`, commit `110355f3cd71a56aee622ef45ff0806d227e1eae`, checkout limpo e sem alterações nesta tarefa.

## IAM definitivo — PASS

Bucket privado `novexa-produto-imagens`, namespace `gr5dyfbsky1p`, região `sa-saopaulo-1`, policy existente `novexa-produto-imagens-policy`, grupo informado `Default/novexa-backup-vm`. Nenhuma alteração IAM necessária. Não houve acesso administrativo à definição da policy; o acesso efetivo foi comprovado por CRUD.

Container OCI temporário ARM64, SDK Python OCI 2.192.0, Instance Principal, rede `novexa_default`. IMDSv2 confirmou a identidade `ocid1.instance.oc1.sa-saopaulo-1.antxeljryr4zdvycocjuvl32d4a6ywdgm3uevzj4jdrakpyd2wlkd65tfafa`.

Única chave sintética: `empresas/2b53f898-52a3-462d-8f02-1f5ff1714be3/produtos/d0e86219-7f1c-42ec-ae3b-77c318148e99/694a7ba8-ceb0-4a43-a300-cdb037a582bd.webp`.

- PutObject HTTP 200.
- GetObject HTTP 200, `image/webp`, bytes iguais por SHA-256 `c90cff659645a312a28804965f3dbc34061338f7234ff5d6ddb2c57e9eadec15`.
- DeleteObject HTTP 204.
- GetObject após exclusão HTTP 404, código `ObjectNotFound`. Nenhum objeto desse teste permanece.

Sem listagem do bucket ou acesso a objetos de terceiros. O 404 anterior em operação de inspeção não comprova falha no CRUD do sistema; não é necessário ampliar permissões de inspeção para fechar o gate. Teste Java/API integrado isolado previamente aprovado não foi repetido.

## Testes e alcance

| Verificação | Resultado |
|---|---|
| `mvn verify` | Baseline aprovada: 3.201 casos reportados, 0 falhas/erros, 1.232 skips opt-in |
| PostgreSQL opt-in | Baseline aprovada: 116 casos, 0 falhas/erros, 1 skip; PG18.6 descartável |
| Cache após commit | Baseline: ProdutoService 17/17, CatalogoPublicoLojaService 3/3 |
| API→OCI→PostgreSQL, tenants, limpeza, legados | Evidências sintéticas anteriores preservadas; não repetidas indiscriminadamente |
| Artefato ARM64 final, perfil prod, PG17.6 | PASS nesta etapa: schema descartável até V79, V80 via Flyway, Hibernate validate, readiness/liveness UP |
| Integridade V79 | Fingerprint das colunas existentes `ae11ba3f9d77a8d2715069f7960fa70e` preservado antes/depois; V79/V80 success=true; fila nova vazia |
| ERP frontend | Nesta etapa 3/3 testes multipart/JWT, conversão WebP e erros; build Production aprovado |
| Site-Loja 110355f | Baseline: 31 provider + 2 E2E direcionados/build/lint; handoff Argon informa 34 E2E completos aprovados |
| HTTPS público | GET readiness em `https://163-176-231-214.sslip.io` retornou UP nesta etapa |
| Produção após ensaios | Mesmo image ID V79, healthy, zero reinícios |

Falhas anteriores da suíte: fixtures sem `principal_quitado`, `valor_compensado`/`taxa_entrega`, senhas de teste abaixo do mínimo, classes PostgreSQL sem URL e alvo Flyway legado sem limite V63. Ajustadas somente nos testes, sem reduzir regras de negócio. Sem regressão V80 detectada. Skips não são cenários executados.

O primeiro smoke do empacotamento tentou health pelo host e falhou por causa da rede Docker internal; o health interno já estava UP. Script corrigido e ensaio completo repetido com sucesso pela rede sem saída. Containers, banco sintético e rede temporária removidos; staging e imagem candidata mantidos. Não houve migration ou escrita no banco produtivo.

## Contrato HMAC e Site-Loja

`imagemUrl` HTTPS do ERP: `/imagens/produtos/{empresaId}/{produtoId}?expires=...&signature=...`, HMAC-SHA256 que inclui empresa/produto/expiração/chave atual. Não é PAR OCI. O Site-Loja preserva URL e query string como string opaca e suporta WebP. Nenhuma incompatibilidade adicional encontrada.

TTL HMAC 900 s, cache interno/HTTP do catálogo 60 s, imagem privada 300 s, Content-Type image/webp e nosniff. ETag SHA-256 do JSON inclui imagemUrl. Troca/remoção invalida cache da empresa após commit. Uma entrada com assinatura expirada já excedeu o TTL interno; revalidação recompõe URL/ETag e não conserva essa assinatura via 304. O teste sintético HMAC complementou os testes Argon com PAR simulada; não se alega smoke visual produtivo V80.

Site-Loja 110355f renova catálogo após erro de imagem com deduplicação/controle de repetição e atualiza vitrine/categoria/sacola, preservando bloqueio comercial. Smoke publicado pertence à janela autorizada.

## Configuração e procedimento

Override `backend/novexa-api/compose.release-v80.yml`, mantendo segredos atuais e referências Supabase legadas:

```text
OCI_REGION=sa-saopaulo-1
OCI_NAMESPACE=gr5dyfbsky1p
OCI_BUCKET=novexa-produto-imagens
API_PUBLIC_URL=https://163-176-231-214.sslip.io
IMAGE_URL_TTL_SECONDS=900
SPRING_FLYWAY_TARGET=80
```

Roteiro único: [PROCEDIMENTO_PUBLICACAO_V80.md](PROCEDIMENTO_PUBLICACAO_V80.md). Inclui preflight V79, backup recuperável na janela, backend antes do frontend, V80 via Flyway, smoke sintético e publicação coordenada Site-Loja. Após novas referências OCI, não voltar automaticamente ao backend V79; recuperação mantém código compatível com V80. Preservar objetos e referências Supabase.

**Pendências:** autorização explícita para deploy; backup/preflight e smoke durante a publicação; publicação coordenada Site-Loja 110355f. Nenhuma pendência conhecida de desenvolvimento ou IAM. Sem push, merge, deploy ou migration produtiva.

## Backup e resolução do gate (29/11/2026)

- Manutenção ativada e comprovada: Nginx respondeu HTTP 503 na URL pública e em loopback; API V79 foi parada para suspender schedulers enquanto o dump era criado.
- Backup produzido pelo `/usr/local/sbin/novexa-postgres-backup`: `novexa-postgres-20261129T004121Z-84462d6e.dump`, 1.714.568 bytes, SHA-256 `170e4f677990a851872cd556bbf763ccc857664ebff923be6e1df8c8cc5ed892`. O comando registrou OK e `pg_restore --list` passou.
- O restore integral em PostgreSQL 17.6 genérico descartável inicialmente parou por ausência de `supabase_vault`. Em seguida o mesmo dump foi restaurado com `pg_restore --exit-on-error --single-transaction` na imagem já qualificada `supabase/postgres:17.6.1.178@sha256:c282d393ae56fd165b7ada2ddbac55e582a601b86f3840aa2bbc112e43d3a570`, ARM64, rede `none`, volume `tmpfs`, dump montado somente leitura. `supabase_vault`, `pgcrypto`, `uuid-ossp` e `pg_stat_statements` estavam disponíveis. Restore integral: PASS.
- Consultas sintéticas após restore: Flyway máximo V79; 55 tabelas base públicas; 683 colunas; 161 FKs, 0 não validadas; `supabase_vault` presente; 616 produtos; 7.978 linhas totais no schema `public`. Não foram emitidos valores ou dados pessoais. O `imagem_path` tem 0 valores não nulos nesse snapshot; isso confirma que o dump não continha referências OCI de produto antes da V80.
- A exclusão local foi identificada como `novexa-postgres-20261122T060001Z-f6f240de.dump` e seu sidecar `.dump.json`. A rotina `/usr/local/sbin/novexa-postgres-backup` corresponde ao fonte `scripts/operacoes/backup_postgres.py` (SHA antes da correção `8489e58380c0bee7d891e8e82ee3e69828fda444161b39fea4fb71774238ccc3`). `prune()` mantinha os sete dumps próprios mais recentes e o baseline com restore comprovado; `removidos=1` aconteceu por `Path.unlink()` e não fez chamadas OCI. Era um dump diário produtivo de 22/11, sem cópia redundante comprovada. O ponto histórico exato não é recuperável do inventário atual; snapshots de 23–29/11 e o baseline 23/10 permanecem íntegros, então o estado atual V79 continua recuperável. A perda reduz um ponto diário de PITR, sem perda de dados produtivos atuais.
- O backup 29/11 continua no destino definitivo `/var/backups/novexa-postgres/novexa-postgres-20261129T004121Z-84462d6e.dump`, 1.714.568 bytes, SHA-256 `170e4f677990a851872cd556bbf763ccc857664ebff923be6e1df8c8cc5ed892`. Arquivo e sidecar batem; `pg_restore --list` e restore integral passaram. A cópia validada usada no restore estava read-only; o volume de banco era temporário e foi removido.
- A rotina corrigida está instalada em `/usr/local/sbin/novexa-postgres-backup` com SHA-256 `c1cf9f6899128575500f8b64764dd28d3375785d11fc14b9b5caec265a184a81`. A cópia anterior foi preservada em `/var/backups/novexa-release-v80/novexa-postgres-backup.pre-no-prune` (SHA-256 `8489e58380c0bee7d891e8e82ee3e69828fda444161b39fea4fb71774238ccc3`); a CLI remota confirma `--no-prune`. O modo pula completamente `prune()`; a retenção existente segue disponível no modo operacional padrão. Os dois testes sintéticos passaram localmente e na VM, cobrindo preservação sem prune e a política de retenção em arquivos temporários. Nenhum backup ou retenção foi executado ao instalar/verificar a correção.
- A janela de 29/11 foi encerrada sem V80: backend V79 original reiniciado, mesmo image ID, health healthy, Nginx original reaberto e HTTPS `UP`. Nenhum dado de produto ou migration foi escrito.

**Gate de recuperação: PASS para nova janela.** O arquivo removido era um ponto diário antigo, não o baseline de recuperação; não há cópia exata comprovada e seu estado histórico pontual foi perdido. O backup V79 atual permanece íntegro e restaurável. No pre-deploy seguinte é obrigatório gerar um novo arquivo com `--no-prune`, validar restore na imagem Supabase 17.6 e confirmar zero remoções. Nenhuma migration produtiva ou publicação ocorreu.
