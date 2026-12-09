ALTER TABLE produto_auditoria
    ADD COLUMN origem VARCHAR(40),
    ADD COLUMN motivo VARCHAR(255);

COMMENT ON COLUMN produto_auditoria.origem IS
    'Origem estruturada para eventos do histórico de preços; nulo nos registros legados e em auditorias de outros campos.';
COMMENT ON COLUMN produto_auditoria.motivo IS
    'Motivo opcional informado ou associado à alteração de preço.';

CREATE INDEX idx_produto_auditoria_preco_pagina
    ON produto_auditoria (empresa_id, produto_id, data_hora DESC, id DESC)
    WHERE origem IS NOT NULL AND campo IN ('preco_custo', 'preco_venda');
