-- Diagnóstico sob demanda, sem dados cadastrais, senhas ou texto de consultas.
-- Executar apenas no ambiente explicitamente autorizado. Não muda configuração.
-- O search_path deve apontar para o schema da aplicação.
BEGIN TRANSACTION READ ONLY;
SET LOCAL statement_timeout = '10s';
SET LOCAL lock_timeout = '2s';

SELECT current_schema() AS schema, current_setting('server_version') AS versao,
       current_setting('max_connections') AS max_connections,
       current_setting('superuser_reserved_connections') AS reservadas,
       current_setting('statement_timeout') AS statement_timeout_diagnostico,
       current_setting('idle_in_transaction_session_timeout') AS idle_em_transacao,
       current_setting('autovacuum') AS autovacuum;

SELECT state, wait_event_type, count(*) AS conexoes,
       max(clock_timestamp() - xact_start) AS maior_transacao
FROM pg_stat_activity WHERE datname = current_database()
GROUP BY state, wait_event_type ORDER BY conexoes DESC;

SELECT rolname, rolsuper, rolbypassrls, rolcreatedb, rolcreaterole, rolcanlogin
FROM pg_roles WHERE rolname = current_user;

SELECT table_name, grantee, privilege_type
FROM information_schema.table_privileges
WHERE table_schema = current_schema() AND grantee IN ('PUBLIC','anon','authenticated','service_role')
ORDER BY table_name, grantee, privilege_type;

SELECT c.relname, c.relrowsecurity, c.relforcerowsecurity,
       pg_get_userbyid(c.relowner) AS dono
FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace
WHERE n.nspname = current_schema() AND c.relkind IN ('r','p') ORDER BY c.relname;

-- FK sem índice geral válido cujo prefixo contenha TODAS as colunas da FK.
-- Coluna apenas em INCLUDE ou no meio/fim do índice não prova cobertura.
-- Índices parciais requerem análise específica e não contam como cobertura geral.
SELECT c.conrelid::regclass AS tabela, c.conname, pg_get_constraintdef(c.oid) AS definicao
FROM pg_constraint c JOIN pg_class t ON t.oid = c.conrelid
WHERE c.contype = 'f' AND t.relnamespace = current_schema()::regnamespace
  AND NOT EXISTS (
    SELECT 1 FROM pg_index i WHERE i.indrelid = c.conrelid
      AND i.indisvalid AND i.indisready AND i.indpred IS NULL
      AND i.indnkeyatts >= cardinality(c.conkey)
      AND c.conkey <@ ARRAY(SELECT k.attnum FROM unnest(i.indkey) WITH ORDINALITY k(attnum,ord)
                           WHERE k.ord <= cardinality(c.conkey))
  )
ORDER BY c.conrelid::regclass::text, c.conname;

-- Relações entre tabelas tenant que ainda têm apenas FK simples por ID.
-- Candidato para inspeção, não prova de vazamento por endpoint.
SELECT c.conrelid::regclass AS origem, c.conname, c.confrelid::regclass AS destino
FROM pg_constraint c
WHERE c.contype='f' AND cardinality(c.conkey)=1
  AND c.connamespace=current_schema()::regnamespace
  AND EXISTS (SELECT 1 FROM pg_attribute a WHERE a.attrelid=c.conrelid AND a.attname='empresa_id' AND NOT a.attisdropped)
  AND EXISTS (SELECT 1 FROM pg_attribute a WHERE a.attrelid=c.confrelid AND a.attname='empresa_id' AND NOT a.attisdropped)
  AND NOT EXISTS (SELECT 1 FROM pg_constraint composta WHERE composta.contype='f'
      AND composta.conrelid=c.conrelid AND composta.confrelid=c.confrelid
      AND cardinality(composta.conkey)>1 AND c.conkey <@ composta.conkey)
ORDER BY c.conrelid::regclass::text, c.conname;

SELECT s.relname, pg_size_pretty(pg_total_relation_size(s.relid)) AS tamanho,
       s.n_live_tup, s.n_dead_tup, s.n_mod_since_analyze,
       s.last_autovacuum, s.last_autoanalyze, s.last_analyze
FROM pg_stat_user_tables s WHERE s.schemaname=current_schema()
ORDER BY pg_total_relation_size(s.relid) DESC;

SELECT s.relname, s.indexrelname, s.idx_scan,
       pg_size_pretty(pg_relation_size(s.indexrelid)) AS tamanho,
       i.indisunique, i.indisprimary, pg_get_indexdef(s.indexrelid) AS definicao
FROM pg_stat_user_indexes s JOIN pg_index i ON i.indexrelid=s.indexrelid
WHERE s.schemaname=current_schema() ORDER BY s.relname,s.indexrelname;

-- Pré-requisitos de dados da V82: todos devem retornar zero.
SELECT 'venda_usuario' AS vinculo, count(*) AS inconsistencias FROM vendas v
JOIN usuario u ON u.id=v.usuario_id WHERE v.empresa_id IS DISTINCT FROM u.empresa_id
UNION ALL SELECT 'venda_cliente',count(*) FROM vendas v
JOIN clientes c ON c.id=v.cliente_id WHERE v.empresa_id IS DISTINCT FROM c.empresa_id
UNION ALL SELECT 'estoque_produto',count(*) FROM movimentacoes_estoque m
JOIN produtos p ON p.id=m.produto_id WHERE m.empresa_id IS DISTINCT FROM p.empresa_id
UNION ALL SELECT 'estoque_usuario',count(*) FROM movimentacoes_estoque m
JOIN usuario u ON u.id=m.usuario_id WHERE m.empresa_id IS DISTINCT FROM u.empresa_id
UNION ALL SELECT 'lancamento_venda',count(*) FROM lancamentos_financeiros l
JOIN vendas v ON v.id=l.venda_id WHERE l.empresa_id IS DISTINCT FROM v.empresa_id
UNION ALL SELECT 'ajuste_lote_usuario',count(*) FROM ajustes_estoque_lote a
JOIN usuario u ON u.id=a.usuario_id WHERE a.empresa_id IS DISTINCT FROM u.empresa_id
UNION ALL SELECT 'auditoria_produto',count(*) FROM produto_auditoria a
JOIN produtos p ON p.id=a.produto_id WHERE a.empresa_id IS DISTINCT FROM p.empresa_id
UNION ALL SELECT 'auditoria_usuario',count(*) FROM produto_auditoria a
JOIN usuario u ON u.id=a.usuario_id WHERE a.empresa_id IS DISTINCT FROM u.empresa_id
UNION ALL SELECT 'kit_movimento',count(*) FROM consumos_kit_venda k
JOIN movimentacoes_estoque m ON m.id=k.movimento_id WHERE k.empresa_id IS DISTINCT FROM m.empresa_id
UNION ALL SELECT 'kit_reversao',count(*) FROM consumos_kit_venda k
JOIN movimentacoes_estoque m ON m.id=k.reversao_id WHERE k.empresa_id IS DISTINCT FROM m.empresa_id
UNION ALL SELECT 'produto_revisor',count(*) FROM produtos p
JOIN usuario u ON u.id=p.classificacao_online_revisor_id WHERE p.empresa_id IS DISTINCT FROM u.empresa_id;

SELECT extname FROM pg_extension WHERE extname='pg_stat_statements';
-- Se já disponível, consultar apenas queryid/calls/total_exec_time/mean_exec_time/
-- rows/shared_blks_hit/shared_blks_read. Não exportar query nem resetar estatísticas.
-- idx_scan=0 em uma janela curta NÃO autoriza remover um índice.
ROLLBACK;
