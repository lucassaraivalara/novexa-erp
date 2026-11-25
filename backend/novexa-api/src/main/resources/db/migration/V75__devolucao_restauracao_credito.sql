-- Bloco 3 (credito no PDV): restauracao rastreavel do credito consumido em devolucoes.
-- Aditiva; exige V74 e preserva as migrations ja aplicadas.

ALTER TABLE devolucoes_venda ADD COLUMN valor_restauracao NUMERIC(19,2) NOT NULL DEFAULT 0;
ALTER TABLE devolucoes_venda DROP CONSTRAINT ck_devolucao_venda_destinos;
ALTER TABLE devolucoes_venda ADD CONSTRAINT ck_devolucao_venda_destinos CHECK (
    valor_abatimento >= 0 AND valor_reembolso >= 0 AND valor_credito >= 0 AND valor_restauracao >= 0);

ALTER TABLE devolucao_componentes_financeiros DROP CONSTRAINT ck_dev_comp_tipo;
ALTER TABLE devolucao_componentes_financeiros ADD CONSTRAINT ck_dev_comp_tipo CHECK (
    tipo IN ('ABATIMENTO_DIVIDA', 'REEMBOLSO', 'CREDITO', 'RESTAURACAO_CREDITO'));

COMMENT ON COLUMN devolucoes_venda.valor_restauracao IS 'Credito do cliente restaurado por devolucao de venda que o consumiu.';
