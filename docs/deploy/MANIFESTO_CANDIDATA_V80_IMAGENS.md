# Manifesto da candidata V80 — imagens de produtos

Qualificação de 28/11/2026: candidata pronta, mas **NO-GO produtivo nesta tentativa** porque o backup não passou todos os gates do procedimento. V79 foi restaurada e está operacional. V80 não foi migrada e nenhum artefato novo foi publicado.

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

## Resultado da janela autorizada (29/11/2026)

- Manutenção ativada e comprovada: Nginx respondeu HTTP 503 na URL pública e em loopback; API V79 foi parada para suspender schedulers enquanto o dump era criado.
- Backup produzido pelo `/usr/local/sbin/novexa-postgres-backup`: `novexa-postgres-20261129T004121Z-84462d6e.dump`, 1.714.568 bytes, SHA-256 `170e4f677990a851872cd556bbf763ccc857664ebff923be6e1df8c8cc5ed892`. O comando registrou OK e `pg_restore --list` passou.
- O restore integral em PostgreSQL 17.6 genérico descartável não concluiu porque esse runtime não possui a extensão Supabase `supabase_vault`. Isso demonstra incompatibilidade do ambiente de restauração usado, não corrupção do archive; ainda falta validar a restauração em imagem compatível Supabase antes de classificar o backup como recuperável.
- A saída sanitizada do procedimento registrou `removidos=1`, indicando que a rotina fez retenção/pruning de um item. O procedimento V80 proíbe remoção de backups anteriores e a identidade do item removido não foi capturada no preflight. Não houve exclusão manual por esta tarefa. O efeito de retenção deve ser reconciliado antes de nova janela; não se deve repetir a rotina de backup sem uma execução comprovadamente sem pruning.
- Como o gate de backup não foi satisfeito, V80, publicação backend/frontend e smoke de produto foram interrompidos. Nenhum dado de produto foi escrito.
- Recuperação concluída: container V79 original reiniciado com o mesmo image ID, health healthy, zero reinícios; configuração Nginx original restaurada, endpoint HTTPS `UP`; containers e banco descartáveis de validação removidos. Operação normal restabelecida.

**Resultado produtivo desta tentativa: NO-GO.** A candidata técnica e IAM estão aprovados. Bloqueios para nova autorização operacional: comprovar restore do backup em ambiente Supabase PostgreSQL 17.6 compatível e resolver a política de retenção que reportou `removidos=1`, preservando os backups anteriores requeridos. Nenhuma migration produtiva ou publicação ocorreu.
