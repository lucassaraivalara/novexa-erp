# Evidências PostgreSQL, 01/12/2026

- `performance.json`: ambiente, contagens SQL antes/depois, mediana/extremos de sete amostras e tamanho do índice.
- `stock-before.json` e `stock-after.json`: sete resultados brutos de EXPLAIN ANALYZE/BUFFERS/JSON; cada elemento contém o array retornado pelo PostgreSQL. Uma execução de aquecimento anterior foi descartada em cada fase.
- `catalog-local.tsv`: saída do diagnóstico READ ONLY sobre V82 sintética, com schema UUID normalizado para `audit_schema`. Roles, conexões, grants e estatísticas são exclusivamente locais; não representam Supabase.
- `validation.json`: baseline global, 13 classes direcionadas com PostgreSQL 17.6, skips explícitos e empacotamento. A comparação global final usa os defaults originais; a rodada intermediária com scheduler desativado não serve como baseline.

Consulta, distribuição da fixture, decisões e riscos no [relatório](../../postgres-audit-2026-12-01.md). Testes reprodutíveis em `PostgresAuditMigrationTest` e `PostgresAuditQueriesTest`. Sem dados de produção, senhas, tokens ou texto de consultas produtivas.
