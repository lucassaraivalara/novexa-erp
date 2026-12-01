-- Reforça a integridade tenant dos vínculos existentes sem reparar dados históricos.
-- Transacional: qualquer inconsistência/timeout aborta tudo, sem reparar dados.
-- Índice convencional: planejar janela de escrita antes de futura publicação.
SET LOCAL lock_timeout = '5s';
SET LOCAL statement_timeout = '60s';

ALTER TABLE vendas
    ADD CONSTRAINT fk_venda_usuario_empresa
        FOREIGN KEY (usuario_id, empresa_id) REFERENCES usuario(id, empresa_id) NOT VALID,
    ADD CONSTRAINT fk_venda_cliente_empresa
        FOREIGN KEY (cliente_id, empresa_id) REFERENCES clientes(id, empresa_id) NOT VALID;

ALTER TABLE movimentacoes_estoque
    ADD CONSTRAINT fk_mov_estoque_produto_empresa
        FOREIGN KEY (produto_id, empresa_id) REFERENCES produtos(id, empresa_id) NOT VALID,
    ADD CONSTRAINT fk_mov_estoque_usuario_empresa
        FOREIGN KEY (usuario_id, empresa_id) REFERENCES usuario(id, empresa_id) NOT VALID;

ALTER TABLE lancamentos_financeiros
    ADD CONSTRAINT fk_lancamento_venda_empresa
        FOREIGN KEY (venda_id, empresa_id) REFERENCES vendas(id, empresa_id) NOT VALID;

ALTER TABLE ajustes_estoque_lote
    ADD CONSTRAINT fk_ajuste_lote_usuario_empresa
        FOREIGN KEY (usuario_id, empresa_id) REFERENCES usuario(id, empresa_id) NOT VALID;

ALTER TABLE produto_auditoria
    ADD CONSTRAINT fk_produto_auditoria_produto_empresa
        FOREIGN KEY (produto_id, empresa_id) REFERENCES produtos(id, empresa_id) ON DELETE CASCADE NOT VALID,
    ADD CONSTRAINT fk_produto_auditoria_usuario_empresa
        FOREIGN KEY (usuario_id, empresa_id) REFERENCES usuario(id, empresa_id) NOT VALID;

ALTER TABLE consumos_kit_venda
    ADD CONSTRAINT fk_consumo_kit_movimento_empresa
        FOREIGN KEY (movimento_id, empresa_id) REFERENCES movimentacoes_estoque(id, empresa_id) NOT VALID,
    ADD CONSTRAINT fk_consumo_kit_reversao_empresa
        FOREIGN KEY (reversao_id, empresa_id) REFERENCES movimentacoes_estoque(id, empresa_id) NOT VALID;

ALTER TABLE produtos
    ADD CONSTRAINT fk_produto_revisor_empresa
        FOREIGN KEY (classificacao_online_revisor_id, empresa_id) REFERENCES usuario(id, empresa_id) NOT VALID;

ALTER TABLE vendas VALIDATE CONSTRAINT fk_venda_usuario_empresa;
ALTER TABLE vendas VALIDATE CONSTRAINT fk_venda_cliente_empresa;
ALTER TABLE movimentacoes_estoque VALIDATE CONSTRAINT fk_mov_estoque_produto_empresa;
ALTER TABLE movimentacoes_estoque VALIDATE CONSTRAINT fk_mov_estoque_usuario_empresa;
ALTER TABLE lancamentos_financeiros VALIDATE CONSTRAINT fk_lancamento_venda_empresa;
ALTER TABLE ajustes_estoque_lote VALIDATE CONSTRAINT fk_ajuste_lote_usuario_empresa;
ALTER TABLE produto_auditoria VALIDATE CONSTRAINT fk_produto_auditoria_produto_empresa;
ALTER TABLE produto_auditoria VALIDATE CONSTRAINT fk_produto_auditoria_usuario_empresa;
ALTER TABLE consumos_kit_venda VALIDATE CONSTRAINT fk_consumo_kit_movimento_empresa;
ALTER TABLE consumos_kit_venda VALIDATE CONSTRAINT fk_consumo_kit_reversao_empresa;
ALTER TABLE produtos VALIDATE CONSTRAINT fk_produto_revisor_empresa;

-- Igualdades por tenant/produto antes da ordenação com desempate estável.
CREATE INDEX idx_mov_estoque_empresa_produto_historico
    ON movimentacoes_estoque (empresa_id, produto_id, data_hora DESC, id DESC);
