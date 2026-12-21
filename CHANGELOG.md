# 0.5.0 — 2026-12-21

- Galeria de até três imagens por produto com integridade V86 e consulta sob demanda no Site-Loja.
- Edição contextual de produtos com restauração de loja, filtros, página e foco.
- Integração OCI real e preservação de arquivos em rollback não homologadas; publicação autorizada pelo PO com aceitação expressa dessa limitação.

## 0.4.1 — 2026-12-10

- BUG-EST-001: ajuste contextual aceita regularizar saldo anterior negativo, preservando referência concorrente e validação do saldo final.
- Mensagens junto aos campos, conflito sem repetição e diálogo legível em desktop/mobile claro/escuro; motivo continua opcional.
- Backend/frontend publicados, sem migration (V85). UX-LOJA-001, PROD-IMG-001 e Site-Loja excluídos. [Manifesto](docs/deploy/RELEASE_MANIFEST_0.4.1.json).

# Changelog

## 0.4.0 (09/12/2026)

- EVO-002: ajuste contextual de estoque no cadastro de produto, com proteção contra saldo desatualizado.
- EVO-003: estoque inicial opcional e movimentação transacional correspondente.
- SEC-001: atualizações de segurança de dependências e correção da fixture de teste preexistente.
- EVO-005: histórico de preços e custos calculados de Kit/Combo, incluindo componentes e alterações de composição; Flyway V84/V85.
- Homologação aprovada pelo PO; imagem ARM64, backup/restore e rollback qualificados. Sem EVO-004, Spring Boot 4 ou alterações do Site-Loja. Evidências em `docs/deploy/RELEASE_CONSOLIDATION_001.md`.

## 0.1.0-rc.1 (16/11/2026, candidata local, não publicada)

- Taxa de entrega opcional no PDV, preservada no rascunho, contratos e histórico.
- Total comercial inclui taxa; pagamentos/cancelamento usam o fluxo existente.
- V71 adiciona taxa zero ao legado e atualiza a constraint do total.
- Versionamento SemVer e manifesto de release.
- Não inclui Devoluções, recuperação de senha, Loja Virtual ou ativação ERP do Site-Loja.

A baseline anterior é o commit 33ef688; não se atribui versão retroativa à produção.

### Qualificacao adicional em 17/11/2026

- Concorrencia PostgreSQL e isolamento de empresas qualificados sem skips nos cenarios selecionados.
- Homologacao local preparada; smoke HTTP real aprovado. Sem deploy ou aprovacao operacional automatica.
- Imagens Linux ARM64 candidata e V71-aware empacotadas com o JAR qualificado; image ID e hashes constam do manifesto. Nenhuma imagem foi iniciada contra produção.
