# Publicação 0.5.0 — autorização e pré-flight 21/12/2026

O PO autorizou publicação completa após gates técnicos e aceitou expressamente a ausência de homologação OCI real e de preservação dos arquivos no rollback. Esses testes continuam NÃO HOMOLOGADOS; a autorização não altera seus resultados.

Pré-flight desta execução: backend 0.4.1-640b97b0, imagem sha256:1b6239a0f97bca349137a9fbedf271085002c7196ac33fcbe8fddbf9cf126e44, healthy, zero reinícios, readiness 200. Consulta SQL atual em modo read-only: PostgreSQL 17.6, 24.358.035 bytes, Flyway V85 / 77 sucessos / zero falhas, checksum V85 -516166096, V86 ausente. Backup novexa-postgres-20261221T031529Z-3450be35.dump: SHA-256 reconferido 676049804ee63cbd86f1f75f7fa1906266223eba71d25a45ec790475ec251ec8. Evidências de restore integral e V86 no clone reaproveitadas conforme manifesto.

Vercel: ERP novexa-erp conectado a lucassaraivalara/novexa-erp, root frontend, productionBranch main, Node 24.x; envio a main pode publicar automaticamente. Site-Loja sem repositório conectado, publicação manual, Node 26.x. Ordem: backend e V86/readiness; envio coordenado ERP main; Site-Loja manual. Referências anteriores READY: ERP dpl_J89wgrSK8WEStiKxNTzKUWwayVz6; Site dpl_95yXa2yFTQSkJsN5zXqRU8nJWzVa.

Composição funcional ERP 62697b7c e Site 773fe4b9. JAR exato qualificado 0.5.0-rc.1, SHA-256 B47281D34F590663ED3569F4E3A4EC5114EDED57507BD651DE6B5A06963CCD24. A promoção do pacote para release 0.5.0 preserva esses bytes e registra a versão interna rc.1. Sem alteração funcional desde os testes aprovados. Guards OCI somente de teste preservados; imagens locais, capturas e diretórios não rastreados excluídos da integração.

Estado de execução: PRÉ-FLIGHT EM CURSO; publicação ainda não comprovada. Organização das worktrees, GOV-RELEASE-001 e skill novexa-release dependem da conclusão e verificação da publicação.