# RELEASE-04 — Pré-flight final de produção

**Data:** 2026-12-04
**Branch candidata:** release/0.3.0-rc.1
**Snapshot revisado:** 5deb24badad92c141d96b0bef7ccc0600754c628
**Commit de build:** be88c72d4d17e507584c8840005a22efc58e12a9
**Parecer:** NO-GO para publicação; pré-flight local e documental concluído, gates produtivos pendentes.

## Resumo

A candidata e artefatos locais foram conferidos sem mudança funcional. As refs remotas main e release/0.2.0-v83 apontam para o mesmo commit V83. O deployment Vercel de produção consultado está READY nesse commit. A candidata é descendente da V83 e do commit de build; não há migrations novas nem inclusão da TASK-UX-13.2.1.

O bundle validou com SHA-256 f8b63daaa8ed2371828e9eadea33d72bce4095600365132a8a514e7ec495fa71. O JAR e o export OCI mantêm seus hashes qualificados. A imagem contém revisão be88c72, plataforma linux/arm64, profile prod e o JAR esperado; não houve rebuild.

A autenticação SSH normal falhou por falta de identidade autorizada. Assim, não foram confirmados estado atual do backend/DB/container, backup produtivo ou restore atual. Também não foi criado Preview: não há ambiente customizado nem API candidata isolada, e VITE_API_URL é compartilhada entre Production e Preview. Apontar o Preview à configuração atual poderia conectá-lo à produção.

## Correções documentais

- O digest sha256:2d8f... é do índice OCI, não image ID.
- O manifesto linux/arm64 tem digest sha256:00f6...; a configuração da imagem/ID local tem digest sha256:7cab.... Digest de registry ainda não existe.
- pg_restore --list mostra TOC Entries: 778 no dump sintético. A contagem 789 era erro documental; dump e SHA não mudaram.
- O procedimento passou a registrar os gates pendentes, sequência de merge/publicação, critérios de parada e rollback.

## Estado remoto e produtivo

| Item | Evidência | Estado |
|---|---|---|
| GitHub main | fb9ea28481ed1a8a7c524dea58ab2ab3bee0541d | Confirmado |
| GitHub release/0.2.0-v83 | fb9ea28481ed1a8a7c524dea58ab2ab3bee0541d | Confirmado |
| Vercel produção | dpl_FGDbcJbzBDEF79b8DZJadkqX342g, READY, commit fb9ea28481ed1a8a7c524dea58ab2ab3bee0541d | Confirmado por metadados |
| Vercel rollback anterior | dpl_3aC2YYR1GdutMTh3v65mGn5YAzFY, READY, commit 7fac536f1c8bfc2cb942e767ab7f20d864fee1ad | Confirmado por metadados |
| Backend/imagem produtivos | Host não acessado | Não confirmado |
| PostgreSQL/Flyway/checksum efetivos | Host não acessado | Não confirmado |
| Variáveis produtivas | Não abertas nem registradas | Não reveladas |

Essas refs devem ser confirmadas novamente no início da janela autorizada.

## Git, baseline e conteúdo

- Snapshot release/0.3.0-rc.1 em 5deb24, limpo antes das correções documentais.
- 5deb24 descende de fb9ea284 e be88c72. O diff de be88c72 até 5deb24 só continha relatório, manifesto e procedimento.
- O diff V83..candidata não inclui migration ou arquivo da TASK-UX-13.2.1.
- Baseline V83, checksum 1768329388, regras de estoque/financeiro, composição/Kit-Combo e integração da loja permanecem conforme a qualificação técnica anterior.
- Esta missão altera apenas documentos da release; não modifica código, migrations, worktrees, banco ou serviços.

## Integridade dos artefatos

| Artefato | Identificação verificada | Resultado |
|---|---|---|
| Bundle | SHA-256 f8b63daaa8ed2371828e9eadea33d72bce4095600365132a8a514e7ec495fa71; bundle verify válido | PASS |
| JAR | 76.318.555 bytes; SHA-256 a7fcaf5c2cd33034c7ab46e80bfdb21fc57cd94b7ba4ddcb94fb4b8b6499c9aa | PASS |
| OCI tar ARM64 | 233.454.592 bytes; SHA-256 0621f4379c53d3d31baa2a3c4fdbea62b9f70328f0dd182b6905fe06c7d630eb | PASS |
| OCI index | sha256:2d8f7d2e1c6c7dca8324d99eaf867f55b24ddde14b538a63788635283fa6e840 | Digest de índice |
| Manifesto linux/arm64 | sha256:00f6b9562b158057b043de25a5e286e27cee0ebb9168013d362f49be405d5ca6 | PASS |
| Configuração da imagem/ID local | sha256:7cabccddef629d7857cffabbd6d574100f174aa57378f5e588c5f3419c6b23e7 | PASS |
| Labels e JAR embarcado | revision be88c72; release 0.3.0-rc.1; profile prod; hash do JAR a7fcaf5c...; declara migrations até V83 | PASS |
| Digest remoto de registry | A imagem não foi enviada | Ainda inexistente |
| ZIP frontend local | API loopback 127.0.0.1:8091 | Não usar em produção |

A qualificação anterior contra PG 17.6 sintético e readiness ARM64 emulado é reutilizada. Nesta sessão a importação não foi repetida: o runtime/daemon local não estava acessível. Fica registrada como gate operacional antes da janela.

## Vercel, backup e SSH

- Não existe deployment Preview da branch release/0.3.0-rc.1 nem ambiente customizado.
- VITE_API_URL é sensível e possui targets Production e Preview. O valor não foi decriptado nem registrado. Não há endpoint candidato isolado confirmado.
- Não foi criado Preview contra configuração possivelmente produtiva, e o ZIP loopback não foi reutilizado.
- O backup oficial --no-prune não foi executado; portanto não há arquivo, sidecar, tamanho, SHA ou listagem pg_restore deste pré-flight. Nenhum restore produtivo ocorreu.
- O pg_restore disponível é 18.6 e confirmou apenas a leitura do dump sintético anterior, criado por PG 17.6, com TOC Entries: 778. Isso não substitui backup nem restore atual de produção em PG 17.6.
- SSH normal retornou Permission denied (publickey); NOVEXA_SSH_KEY não estava configurada e não havia identidade autenticada disponível. A solicitação para enumerar chaves privadas locais e testá-las contra o host foi rejeitada pela revisão automática como credential probing de fonte não autorizada. Não haverá tentativa alternativa. O proprietário/operador autorizado precisa configurar a identidade indicada pelo procedimento; não enviar segredo no chat ou em logs.

## Integrações e riscos

Nenhuma mudança foi feita no banco, OCI, bucket, Object Storage, URLs assinadas, registros de imagens, Site-Loja, dados comerciais ou permissões. A integração real de upload Oracle permanece sem homologação; não realizar upload de teste em bucket produtivo. Site-Loja permanece no deployment atual. O rollback recomendado é de aplicação, mantendo V83; sem downgrade ou restore automático.

## Gates

| Gate | Estado |
|---|---|
| Bundle, ancestralidade e refs Git consultadas | PASS |
| Ausência de TASK-UX-13.2.1 e migration nova | PASS |
| Hashes, labels e nomenclatura OCI | PASS |
| Contagem TOC 778 e correção documental | PASS |
| Estado atual de backend, container, PG e Flyway | BLOQUEADO: SSH |
| Backup --no-prune e restore atual em PG 17.6 | BLOQUEADO: sem acesso ao host |
| Importação da imagem em runtime isolado nesta sessão | PENDENTE: runtime local indisponível |
| Preview Vercel com backend e banco isolados | BLOQUEADO: endpoint/env isolados ausentes |
| Object Storage real | Não testado deliberadamente |

## Parecer final

**NO-GO para publicação.** Os artefatos e referências consultados são coerentes, mas faltam leitura autorizada do host, backup/restore atual em PostgreSQL 17.6, importação em runtime isolado e Preview Vercel isolado. A variável compartilhada poderia expor operações contra produção, então nenhum Preview foi criado.

Não houve push, merge, deploy, troca de container, escrita em banco ou alteração de dados reais. Concluir os gates e atualizar este relatório antes de solicitar a autorização final de publicação.