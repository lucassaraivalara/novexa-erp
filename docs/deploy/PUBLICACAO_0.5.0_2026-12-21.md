# Publicação 0.5.0 — autorização e pré-flight 21/12/2026

O PO autorizou publicação completa após gates técnicos e aceitou expressamente a ausência de homologação OCI real e de preservação dos arquivos no rollback. Esses testes continuam NÃO HOMOLOGADOS; a autorização não altera seus resultados.

Pré-flight desta execução: backend 0.4.1-640b97b0, imagem sha256:1b6239a0f97bca349137a9fbedf271085002c7196ac33fcbe8fddbf9cf126e44, healthy, zero reinícios, readiness 200. Consulta SQL atual em modo read-only: PostgreSQL 17.6, 24.358.035 bytes, Flyway V85 / 77 sucessos / zero falhas, checksum V85 -516166096, V86 ausente. Backup novexa-postgres-20261221T031529Z-3450be35.dump: SHA-256 reconferido 676049804ee63cbd86f1f75f7fa1906266223eba71d25a45ec790475ec251ec8. Evidências de restore integral e V86 no clone reaproveitadas conforme manifesto.

Vercel: ERP novexa-erp conectado a lucassaraivalara/novexa-erp, root frontend, productionBranch main, Node 24.x; envio a main pode publicar automaticamente. Site-Loja sem repositório conectado, publicação manual, Node 26.x. Ordem: backend e V86/readiness; envio coordenado ERP main; Site-Loja manual. Referências anteriores READY: ERP dpl_J89wgrSK8WEStiKxNTzKUWwayVz6; Site dpl_95yXa2yFTQSkJsN5zXqRU8nJWzVa.

Composição funcional ERP 62697b7c e Site 773fe4b9. JAR exato qualificado 0.5.0-rc.1, SHA-256 B47281D34F590663ED3569F4E3A4EC5114EDED57507BD651DE6B5A06963CCD24. A promoção do pacote para release 0.5.0 preserva esses bytes e registra a versão interna rc.1. Sem alteração funcional desde os testes aprovados. Guards OCI somente de teste preservados; imagens locais, capturas e diretórios não rastreados excluídos da integração.

Estado de execução: PRÉ-FLIGHT EM CURSO; publicação ainda não comprovada. Organização das worktrees, GOV-RELEASE-001 e skill novexa-release dependem da conclusão e verificação da publicação.
## Interrupção do pré-flight — 21/12/2026 01:28 BRT

Novo backup oficial imediatamente anterior: `novexa-postgres-20261221T042741Z-d3619fab.dump`, 1.812.799 bytes, SHA-256 `3fcf9f3b543e2c288422a6722d65ba492df5e721129849a207143354d9711fc0`; `retencao=disabled removidos=0`, sidecar contém o hash correto, TOC com 1.477 entradas. O backup anterior restaurado integralmente permanece preservado. O novo backup não é declarado inválido: seu restore nesta execução NÃO PASSOU.

Imagem preparada, sem promoção: `novexa-api:0.5.0-a8302329`, linux/arm64, image ID `sha256:9c8397d152b60edd889467afd3ed9c11c9fe5ddafbff99b17415b4d3b539f0f5`. Empacota o JAR exato qualificado sobre o runtime anterior 0.4.1, com versão interna 0.5.0-rc.1 e revision a8302329. Hash de `/app/app.jar` confere com o manifesto. Não foi iniciada como aplicação na VM.

O restore do novo dump no clone foi interrompido por `FATAL: terminating connection due to administrator command` durante a criação de `uk_produto_imagem_limpeza_chave`. Causa confirmada nos logs: `pg_isready` respondeu durante o servidor temporário de bootstrap; o entrypoint recebeu fast shutdown às 04:28:47 UTC e reiniciou o PostgreSQL definitivo. Sem OOM, sem restart do container. O restore usou single-transaction; consulta posterior confirmou ausência de public.flyway_schema_history no clone, portanto a transação não foi confirmada. A V86 NÃO foi aplicada nesta nova cópia; a aprovação V86 anterior permanece como evidência separada.

Publicação INTERROMPIDA antes da troca produtiva, conforme instrução do PO de parar em falha técnica relevante. Backend continua 0.4.1-640b97b0, healthy, zero reinícios, readiness 200. Nenhum push, merge, alteração no banco produtivo ou deployment Vercel ocorreu. O clone permanece ligado e pronto após o bootstrap para diagnóstico; nenhum container, volume, arquivo ou branch foi removido.

Próxima ação técnica: repetir o restore no banco vazio do clone após confirmar o processo definitivo e o término do bootstrap; exigir exit 0 e baseline V85/77/0, mantendo a autorização e as referências de rollback registradas. Depois revalidar a candidata e prosseguir com a sequência autorizada. A organização das 58 worktrees e a revisão GOV-RELEASE-001/novexa-release/GIT-GOV-002/protocolo 13 foram adiadas porque o PO as condicionou à publicação concluída e verificada.
## Retomada e backend publicado — 21/12/2026 01:33 BRT

Após confirmar postmaster definitivo como PID 1, o restore do backup imediato terminou com exit 0; baseline V85/77/0. JAR exato iniciou novamente no notebook em perfil local, aplicou V86 apenas no clone e retornou readiness 200. Foi superada a falha transitória de bootstrap registrada acima.

Backend promovido para novexa-api:0.5.0-a8302329, image ID sha256:9c8397d152b60edd889467afd3ed9c11c9fe5ddafbff99b17415b4d3b539f0f5, versão interna 0.5.0-rc.1. Flyway produtivo validou 78 migrations e aplicou somente V86. Leitura independente: PostgreSQL 17.6, V86/78 sucessos/0 falhas, checksum V85 -516166096 e V86 772778434; zero FKs não validadas e zero índices inválidos. Docker healthy, zero reinícios, health/readiness/liveness 200.

A cadeia de 22 arquivos Compose foi preservada, com override exclusivo de imagem e SPRING_FLYWAY_TARGET=86. A variável histórica NOVEXA_V79_TARGET=79 é exigida para interpolação de arquivo antigo, mas o alvo final é 86. Referências completas estão em compose.publish.args.json e compose.rollback.args.json no diretório exclusivo da publicação. Rollback deve manter alvo 86, sem downgrade/restauração automática; congelar escritas de imagem e impedir limpeza conforme plano.

Estado: backend publicado e verificado; frontends e organização ainda em execução. OCI real e preservação dos bytes no rollback continuam NÃO HOMOLOGADOS e aceitos expressamente pelo PO.

## Publicação concluída e verificada

ERP dpl_Ex2HR6rrr9WqPNDP9hpKVhtuJb3X e Site-Loja dpl_6ngNtsQxUgPPMWGuHYpt1NHgUxyh READY nos domínios oficiais. JS/CSS principais correspondem integralmente aos hashes do manifesto. API produtiva compilada no ERP confirmada como https://163-176-231-214.sslip.io; readiness HTTPS e /minha-loja-virtual retornaram 200. Não foi realizado fluxo autenticado/comercial ou teste de bucket OCI. Backup imediato integralmente restaurado e V86/78/0 no clone; clone parado após qualificação, sem remoção. Rollback binário validado em config mantendo alvo 86: compose.rollback-v86.yml e compose.rollback-v86.args.json no diretório da publicação; não executado. Manifesto final, inventários e plano GOV acompanham este registro. Capturas e árvores alheias preservadas.
