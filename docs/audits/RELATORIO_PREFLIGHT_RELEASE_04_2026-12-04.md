# RELEASE-04.1 — Finalização do pré-flight produtivo

**Data local:** 2026-12-04 (America/Sao_Paulo). **Último HEAD documental consultado:** `ccdbfeb308d4e09075f5b07bca031cdd93ac7a66`. **Commit funcional dos artefatos:** `be88c72d4d17e507584c8840005a22efc58e12a9`.

**Parecer:** gates de SSH, backup/restore, V83 e imagem ARM64 aprovados. **NO-GO para produção nesta sessão:** não houve autorização final para merge/publicação; o Preview Vercel isolado não é seguro com a configuração atual. As evidências locais substituem a qualificação funcional do frontend e os testes de integração, mas não simulam o domínio/build hospedado na Vercel.

A candidata segue em `release/0.3.0-rc.1`, escopo Ondas 0–2 + TASK-UX-12 + CORS local. TASK-UX-13.2.1 segue excluída. Não há migration nova. O bundle original qualificado permanece em `C:\Users\lucas\AppData\Local\Temp\novexa-release02-artifacts\novexa-release02-candidate.bundle`, SHA-256 `f8b63daaa8ed2371828e9eadea33d72bce4095600365132a8a514e7ec495fa71`.

## Referências e estado produtivo

- Referências GitHub `main` e `release/0.2.0-v83` consultadas anteriormente em `fb9ea28481ed1a8a7c524dea58ab2ab3bee0541d`; reconfirmar no início da janela.
- A identidade SSH nomeada pelo proprietário conectou ao host documentado `novexa-server`. Nenhuma outra chave foi enumerada e o conteúdo da chave não foi exibido.
- VM ARM64 `aarch64`, Docker `28.1.1 linux/arm64`; Docker e Nginx ativos.
- Container produtivo atual: `novexa-api:kit-combo-v83-220583fe`, image ID `sha256:ca8e2825e6dab9de0be3795a697d2b966373606680798950af72737714bb4926`, `running/healthy`, zero reinícios, política `unless-stopped`.
- Runtime atual informa `SPRING_PROFILES_ACTIVE=prod` e `SPRING_FLYWAY_TARGET=83`. A configuração produtiva é injetada por variáveis externas; foram lidos apenas nomes de chaves, nunca valores. Profile `prod` mantém Flyway habilitado, validação ligada e Hibernate `validate` conforme `application-prod.properties`.
- Readiness e liveness do backend produtivo retornaram HTTP 200. O endpoint de banco do host não oferece `pg_restore` nem cliente SQL; a confirmação do estado do schema veio do backup do mesmo host, restaurado e consultado em PG 17.6 isolado.

## Backup produtivo e restore

O procedimento oficial `/usr/local/sbin/novexa-postgres-backup --no-prune` concluiu em `2026-12-05T02:27:05Z` (`2026-12-04 23:27:05` local): `retencao=disabled removidos=0`. A contagem observada após a operação foi 14 dumps; nenhum backup anterior foi removido pelo job.

- Arquivo: `/var/backups/novexa-postgres/novexa-postgres-20261205T022705Z-33a0eab7.dump`.
- Tamanho: 1.768.625 bytes; `root:root`, modo `0600`.
- Sidecar: `.dump.json`, 671 bytes, modo `0600`; bytes e SHA conferem com o dump.
- SHA-256: `a7186332f51df2969d8856cba62a76791cc65955b200a73128b6b08166d12a9b`.
- `pg_restore --list` no PostgreSQL 17.6: formato CUSTOM, TOC 1.479 entradas, dump originado em PostgreSQL 17.6, gerado por `pg_dump` 17.11. A listagem foi lida com `pg_restore` 17.6.
- Restore integral passou com `--exit-on-error --single-transaction` em banco `template0` da imagem Supabase PostgreSQL 17.6, container local `--network none` e armazenamento `tmpfs`; nenhuma porta foi publicada. A imagem local do restore corresponde a `supabase/postgres@sha256:c282d393ae56fd165b7ada2ddbac55e582a601b86f3840aa2bbc112e43d3a570`.
- Para reproduzir o conjunto de roles do Supabase, foi criado somente no clone um placeholder `supabase_realtime_admin NOLOGIN`; nenhuma role produtiva foi modificada.
- Resultado do clone: PostgreSQL 17.6; Flyway 75/75 sucesso, zero falhas, máximo V83; V83 checksum `1768329388`. As 203 FKs estão validadas. Existe um CHECK não validado no schema externo `realtime.messages` (`messages_payload_exclusive`); não é FK nem constraint dos domínios do ERP e não foi alterado.

A cópia de trabalho do dump foi mantida fora do repositório em diretório temporário com ACL restrita. Ela e os containers de restore não têm rede pública; os containers foram parados após os testes. O dump original e seu sidecar permanecem no host produtivo.

## Importação e qualificação ARM64

O arquivo aprovado foi importado localmente sem rebuild e sem substituir o container produtivo. SHA-256 do tar: `0621f4379c53d3d31baa2a3c4fdbea62b9f70328f0dd182b6905fe06c7d630eb`.

- OCI index: `sha256:2d8f7d2e1c6c7dca8324d99eaf867f55b24ddde14b538a63788635283fa6e840`.
- Manifesto `linux/arm64`: `sha256:00f6b9562b158057b043de25a5e286e27cee0ebb9168013d362f49be405d5ca6`.
- Config blob: `sha256:7cabccddef629d7857cffabbd6d574100f174aa57378f5e588c5f3419c6b23e7`.
- SHA-256 dos três blobs foi recalculado a partir do arquivo e confere com cada digest.
- Labels conferidas: revisão `be88c72d4d17e507584c8840005a22efc58e12a9`, release `0.3.0-rc.1`, migrations `V1–V63 exceto V54; V71–V83`; profile de imagem `prod`; hash do JAR label e JAR extraído: `a7fcaf5c2cd33034c7ab46e80bfdb21fc57cd94b7ba4ddcb94fb4b8b6499c9aa`.
- A imagem iniciou com profile `prod` e configuração sintética apontada somente ao clone restaurado. OCI/URLs eram dummy e a rede do container compartilhava apenas o namespace `network none` do PostgreSQL.
- Flyway validou 75 migrations, reconheceu schema V83 e declarou “No migration necessary”; Hibernate inicializou JPA. Startup ARM64 emulado levou 288,866 s, sem reinícios. Readiness e liveness retornaram HTTP 200; `GET /produtos` sem token retornou 401. Flyway permaneceu em 75/75 e checksum V83, sem alteração.
- Não houve chamada ao Object Storage, ao Supabase produtivo ou a outro endpoint externo. A tabela de limpeza de imagens no clone estava vazia.

## Vercel: impedimento e alternativa

O projeto oficial `orion-4009/novexa-erp` é Vite, Node 24.x, com SSO habilitado. Deployment de produção observado: `dpl_FGDbcJbzBDEF79b8DZJadkqX342g`, READY no commit V83 `fb9ea28481ed1a8a7c524dea58ab2ab3bee0541d`. Esse deployment é a referência de rollback da próxima publicação. O deployment anterior `dpl_3aC2YYR1GdutMTh3v65mGn5YAzFY` também permanece READY.

A busca não encontrou Preview para `release/0.3.0-rc.1`. A variável sensível `VITE_API_URL` está configurada para `production` e `preview`, sem override por branch; o valor não foi descriptografado. Não há endpoint candidato público e isolado. Um Preview pela configuração atual poderia apontar para o backend produtivo; por isso não foi criado e nenhuma variável compartilhada foi alterada.

Alternativa funcional executada/reutilizada:

- Frontend candidato: build e TypeScript aprovados; lint sem erros (dois avisos preexistentes); teste de categorias 21/21 em três rodadas seriais.
- Preview local `http://127.0.0.1:5181/`: HTTP 200; API sintética `http://127.0.0.1:8091`: readiness HTTP 200.
- Imagem ARM64 candidata: boot completo e health checks contra o restore da cópia produtiva, com perfil `prod` e sem chamadas externas.

Isso cobre build, assets, fluxo frontend/API sintético, autenticação protegida, Flyway e schema. Não cobre build/deployment hospedado na Vercel, CORS de origem Vercel, nem o comportamento do domínio oficial após promoção. Esses checks devem ocorrer na janela autorizada após o backend estar saudável, por smoke somente de leitura. O ZIP local de loopback não deve ser usado nem promovido.

## Escopo, mudanças e gates

Esta sessão não alterou código funcional, migrations, permissões, variáveis da Vercel, containers produtivos, banco produtivo, Object Storage, imagens ou Site-Loja. A única escrita operacional em produção foi o arquivo do backup oficial; não houve push, merge ou deploy. TASK-UX-09, pagamentos, regras financeiras/estoque, composição/Kit-Combo e isolamento multiempresa permanecem como qualificados anteriormente.

| Gate | Estado |
|---|---|
| SSH e leitura do host/serviços produtivos | PASS |
| Backend ARM64 V83, profile prod, readiness/liveness | PASS |
| Backup `--no-prune`, sidecar, SHA e preservação | PASS (`removidos=0`) |
| `pg_restore --list` e restore PG 17.6 isolado | PASS |
| Flyway V83/checksum e integridade FK no snapshot | PASS; um CHECK externo não validado registrado |
| Importação OCI ARM64, digests, labels e JAR | PASS |
| Startup da candidata ARM64 contra restore V83 | PASS |
| Preview hospedado na Vercel | Não criado com segurança; alternativa local cobre core funcional |
| Build/Preview/CORS no domínio Vercel e smoke de leitura pós-backend | Pendente para a janela |
| Reconfirmar refs remotas, backup fresco e aprovação final | Pendente para a janela |

## Parecer

**GO técnico para solicitar a autorização da janela final. NO-GO para publicação agora.** A candidata, backup, restore e imagem estão prontos; não há motivo para reservar V84. O último bloqueio operacional é executar o fluxo oficial Vercel/rotas/CORS na janela depois do backend, sem usar Preview conectado à produção, e obter a autorização final antes de merge ou promoção. Se a integração Vercel publicar automaticamente todo merge em `main`, confirmar esse comportamento e manter o backend pronto antes do merge, ou usar o mecanismo de staging aprovado sem atribuir o domínio antes de readiness.
