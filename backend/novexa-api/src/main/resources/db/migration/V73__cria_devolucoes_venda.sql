-- Estruturas-base para devolucoes; posterior a V72 (recuperacao de senha).
ALTER TABLE itens_venda
    ADD CONSTRAINT uk_item_venda_venda_id UNIQUE (venda_id, id);

ALTER TABLE movimentacoes_estoque
    ADD CONSTRAINT uk_mov_estoque_id_empresa UNIQUE (id, empresa_id);

ALTER TABLE movimentacoes_caixa DROP CONSTRAINT chk_mov_caixa_origem;
ALTER TABLE movimentacoes_caixa ADD CONSTRAINT chk_mov_caixa_origem CHECK (
    (tipo IN ('VENDA', 'ESTORNO_VENDA') AND pagamento_id IS NOT NULL)
    OR (tipo IN ('SUPRIMENTO', 'SANGRIA', 'REEMBOLSO_DEVOLUCAO') AND pagamento_id IS NULL)
);

CREATE TABLE devolucoes_venda (
    id BIGSERIAL PRIMARY KEY,
    empresa_id BIGINT NOT NULL,
    venda_id BIGINT NOT NULL,
    usuario_id BIGINT NOT NULL,
    sessao_caixa_id BIGINT NOT NULL,
    movimentacao_caixa_id BIGINT,
    chave_requisicao UUID NOT NULL,
    resumo_requisicao VARCHAR(64) NOT NULL,
    data_hora TIMESTAMP NOT NULL,
    motivo VARCHAR(500) NOT NULL,
    valor_reembolso NUMERIC(19,2) NOT NULL,
    CONSTRAINT uk_devolucao_venda_id_empresa UNIQUE (id, empresa_id),
    CONSTRAINT uk_devolucao_venda_id_empresa_chave UNIQUE (id, empresa_id, chave_requisicao),
    CONSTRAINT uk_devolucao_venda_empresa_chave UNIQUE (empresa_id, chave_requisicao),
    CONSTRAINT fk_devolucao_venda_empresa FOREIGN KEY (empresa_id) REFERENCES empresas(id),
    CONSTRAINT fk_devolucao_venda_origem FOREIGN KEY (venda_id, empresa_id)
        REFERENCES vendas(id, empresa_id),
    CONSTRAINT fk_devolucao_venda_operador FOREIGN KEY (usuario_id, empresa_id)
        REFERENCES usuario(id, empresa_id),
    CONSTRAINT fk_devolucao_venda_sessao FOREIGN KEY (sessao_caixa_id, empresa_id)
        REFERENCES sessoes_caixa(id, empresa_id),
    CONSTRAINT fk_devolucao_mov_caixa FOREIGN KEY (movimentacao_caixa_id, empresa_id)
        REFERENCES movimentacoes_caixa(id, empresa_id),
    CONSTRAINT ck_devolucao_venda_valor CHECK (valor_reembolso >= 0),
    CONSTRAINT ck_devolucao_venda_motivo CHECK (length(trim(motivo)) > 0)
);
CREATE INDEX idx_devolucao_venda_empresa_data
    ON devolucoes_venda(empresa_id, data_hora DESC, id DESC);
CREATE INDEX idx_devolucao_venda_origem
    ON devolucoes_venda(empresa_id, venda_id, data_hora, id);

CREATE TABLE itens_devolucao_venda (
    id BIGSERIAL PRIMARY KEY,
    devolucao_id BIGINT NOT NULL,
    empresa_id BIGINT NOT NULL,
    chave_requisicao UUID NOT NULL,
    venda_id BIGINT NOT NULL,
    item_venda_id BIGINT NOT NULL,
    condicao VARCHAR(24) NOT NULL,
    quantidade NUMERIC(19,3) NOT NULL,
    valor_elegivel NUMERIC(19,2) NOT NULL,
    movimentacao_estoque_id BIGINT,
    CONSTRAINT uk_item_devolucao_origem UNIQUE (devolucao_id, empresa_id, item_venda_id),
    CONSTRAINT fk_item_devolucao_cabecalho FOREIGN KEY (devolucao_id, empresa_id, chave_requisicao)
        REFERENCES devolucoes_venda(id, empresa_id, chave_requisicao),
    CONSTRAINT fk_item_devolucao_venda_original FOREIGN KEY (venda_id, item_venda_id)
        REFERENCES itens_venda(venda_id, id),
    CONSTRAINT fk_item_devolucao_mov_estoque FOREIGN KEY (movimentacao_estoque_id, empresa_id)
        REFERENCES movimentacoes_estoque(id, empresa_id),
    CONSTRAINT ck_item_devolucao_condicao CHECK (condicao IN ('PROPRIO_PARA_REVENDA', 'AVARIADO')),
    CONSTRAINT ck_item_devolucao_quantidade CHECK (quantidade > 0),
    CONSTRAINT ck_item_devolucao_valor CHECK (valor_elegivel >= 0)
);
CREATE INDEX idx_item_devolucao_origem
    ON itens_devolucao_venda(empresa_id, item_venda_id, devolucao_id);

COMMENT ON TABLE devolucoes_venda IS 'Registro imutavel de devolucao comercial vinculada a venda; nao representa documento fiscal.';
COMMENT ON COLUMN devolucoes_venda.valor_reembolso IS 'Valor elegivel reembolsado em dinheiro na sessao atual quando a operacao e confirmada.';
COMMENT ON COLUMN itens_devolucao_venda.movimentacao_estoque_id IS 'Movimento de retorno elegivel; nulo quando nao houve retorno ao estoque disponivel.';
