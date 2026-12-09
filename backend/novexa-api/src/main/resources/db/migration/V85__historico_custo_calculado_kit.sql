ALTER TABLE produto_auditoria
    ADD COLUMN componentes_responsaveis TEXT;

COMMENT ON COLUMN produto_auditoria.componentes_responsaveis IS
    'Snapshot JSON dos componentes responsáveis por uma alteração de custo calculado.';

CREATE INDEX idx_produto_auditoria_custo_calculado_pagina
    ON produto_auditoria (empresa_id, produto_id, data_hora DESC, id DESC)
    WHERE origem IS NOT NULL AND campo = 'preco_custo_calculado';
