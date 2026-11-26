-- Operacao unica aprovada para padronizar UN. em UN em todas as empresas.
-- Executar somente apos autorizacao especifica, com backup confirmado.
-- Usar psql com ON_ERROR_STOP habilitado; guardar a saida fora do repositorio.
\set ON_ERROR_STOP on

BEGIN;
SET LOCAL lock_timeout = '5s';
SET LOCAL statement_timeout = '30s';

-- Bloqueia escritas concorrentes apenas durante a leitura, atualizacao e verificacao.
LOCK TABLE public.produtos IN SHARE ROW EXCLUSIVE MODE;

DO $normalizar_un$
DECLARE
    un_ponto_antes BIGINT;
    un_antes BIGINT;
    cx_antes BIGINT;
    linhas_alteradas BIGINT;
    un_ponto_depois BIGINT;
    un_depois BIGINT;
    cx_depois BIGINT;
BEGIN
    SELECT
        count(*) FILTER (WHERE unidade_medida = 'UN.'),
        count(*) FILTER (WHERE unidade_medida = 'UN'),
        count(*) FILTER (WHERE unidade_medida = 'CX')
    INTO un_ponto_antes, un_antes, cx_antes
    FROM public.produtos;

    IF un_ponto_antes <> 598 OR un_antes <> 11 OR cx_antes <> 4 THEN
        RAISE EXCEPTION 'Precondicao divergente: UN. %, UN %, CX %. Operacao cancelada.',
            un_ponto_antes, un_antes, cx_antes;
    END IF;

    UPDATE public.produtos
       SET unidade_medida = 'UN'
     WHERE unidade_medida = 'UN.';
    GET DIAGNOSTICS linhas_alteradas = ROW_COUNT;

    SELECT
        count(*) FILTER (WHERE unidade_medida = 'UN.'),
        count(*) FILTER (WHERE unidade_medida = 'UN'),
        count(*) FILTER (WHERE unidade_medida = 'CX')
    INTO un_ponto_depois, un_depois, cx_depois
    FROM public.produtos;

    IF linhas_alteradas <> 598
       OR un_ponto_depois <> 0
       OR un_depois <> 609
       OR cx_depois <> 4 THEN
        RAISE EXCEPTION 'Pos-condicao divergente: alteradas %, UN. %, UN %, CX %. Transacao cancelada.',
            linhas_alteradas, un_ponto_depois, un_depois, cx_depois;
    END IF;

    RAISE NOTICE 'Normalizacao validada: antes UN. %, UN %, CX %; alteradas %; depois UN. %, UN %, CX %.',
        un_ponto_antes, un_antes, cx_antes, linhas_alteradas,
        un_ponto_depois, un_depois, cx_depois;
END;
$normalizar_un$;

COMMIT;
