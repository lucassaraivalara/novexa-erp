-- Evolucao aditiva das devolucoes (Bloco 2): destinos financeiros rastreaveis.
-- Nao altera V73; exige V73 aplicada. Coexiste com V72 (recuperacao de senha), disjunta.
-- Abatimento de divida NAO e recebimento: valor_compensado e eventos proprios,
-- sem movimento financeiro, sem entrada em caixa e sem tocar valor_recebido.

ALTER TABLE devolucoes_venda
    ADD COLUMN valor_abatimento NUMERIC(19,2) NOT NULL DEFAULT 0,
    ADD COLUMN valor_credito NUMERIC(19,2) NOT NULL DEFAULT 0;
ALTER TABLE devolucoes_venda ADD CONSTRAINT ck_devolucao_venda_destinos CHECK (
    valor_abatimento >= 0 AND valor_reembolso >= 0 AND valor_credito >= 0);

ALTER TABLE contas_receber ADD COLUMN valor_compensado NUMERIC(19,2) NOT NULL DEFAULT 0;
ALTER TABLE contas_receber DROP CONSTRAINT chk_conta_receber_valores;
ALTER TABLE contas_receber ADD CONSTRAINT chk_conta_receber_valores CHECK (
    valor_original > 0 AND valor_recebido >= 0 AND valor_compensado >= 0
    AND valor_recebido + valor_compensado <= valor_original);
ALTER TABLE contas_receber DROP CONSTRAINT chk_conta_receber_status;
ALTER TABLE contas_receber ADD CONSTRAINT chk_conta_receber_status CHECK (
    (status = 'PENDENTE' AND valor_recebido = 0 AND valor_compensado = 0)
    OR (status = 'PARCIAL' AND valor_recebido + valor_compensado > 0
        AND valor_recebido + valor_compensado < valor_original)
    OR (status = 'RECEBIDA' AND valor_recebido = valor_original)
    OR (status = 'COMPENSADA' AND valor_compensado > 0 AND valor_recebido < valor_original
        AND valor_recebido + valor_compensado = valor_original)
    OR (status = 'CANCELADA' AND valor_recebido = 0 AND valor_compensado = 0));

CREATE TABLE devolucao_componentes_financeiros (
    id BIGSERIAL PRIMARY KEY,
    empresa_id BIGINT NOT NULL,
    devolucao_id BIGINT NOT NULL,
    chave_requisicao UUID NOT NULL,
    tipo VARCHAR(24) NOT NULL,
    valor NUMERIC(19,2) NOT NULL,
    meio_reembolso VARCHAR(20),
    evento_credito_id BIGINT,
    data_hora TIMESTAMP NOT NULL,
    CONSTRAINT uk_dev_comp_id_empresa UNIQUE (id, empresa_id),
    CONSTRAINT uk_dev_comp_devolucao_tipo UNIQUE (devolucao_id, empresa_id, tipo),
    CONSTRAINT fk_dev_comp_devolucao FOREIGN KEY (devolucao_id, empresa_id, chave_requisicao)
        REFERENCES devolucoes_venda(id, empresa_id, chave_requisicao),
    CONSTRAINT ck_dev_comp_tipo CHECK (tipo IN ('ABATIMENTO_DIVIDA', 'REEMBOLSO', 'CREDITO')),
    CONSTRAINT ck_dev_comp_valor CHECK (valor > 0),
    CONSTRAINT ck_dev_comp_meio CHECK (
        (tipo = 'REEMBOLSO' AND meio_reembolso IN ('DINHEIRO', 'PIX', 'CARTAO_DEBITO', 'CARTAO_CREDITO'))
        OR (tipo <> 'REEMBOLSO' AND meio_reembolso IS NULL))
);
CREATE INDEX idx_dev_comp_devolucao ON devolucao_componentes_financeiros(empresa_id, devolucao_id, id);

CREATE TABLE reembolsos_externos_devolucao (
    id BIGSERIAL PRIMARY KEY,
    empresa_id BIGINT NOT NULL,
    componente_id BIGINT NOT NULL,
    meio VARCHAR(20) NOT NULL,
    valor NUMERIC(19,2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDENTE',
    solicitado_em TIMESTAMP NOT NULL,
    operador_solicitacao_id BIGINT NOT NULL,
    confirmado_em TIMESTAMP,
    operador_confirmacao_id BIGINT,
    evidencia VARCHAR(500),
    CONSTRAINT uk_reemb_ext_id_empresa UNIQUE (id, empresa_id),
    CONSTRAINT fk_reemb_ext_componente FOREIGN KEY (componente_id, empresa_id)
        REFERENCES devolucao_componentes_financeiros(id, empresa_id),
    CONSTRAINT fk_reemb_ext_operador_sol FOREIGN KEY (operador_solicitacao_id, empresa_id)
        REFERENCES usuario(id, empresa_id),
    CONSTRAINT fk_reemb_ext_operador_conf FOREIGN KEY (operador_confirmacao_id, empresa_id)
        REFERENCES usuario(id, empresa_id),
    CONSTRAINT ck_reemb_ext_meio CHECK (meio IN ('PIX', 'CARTAO_DEBITO', 'CARTAO_CREDITO')),
    CONSTRAINT ck_reemb_ext_valor CHECK (valor > 0),
    CONSTRAINT ck_reemb_ext_status CHECK (status IN ('PENDENTE', 'CONFIRMADO', 'REJEITADO')),
    CONSTRAINT ck_reemb_ext_confirmacao CHECK (
        status = 'PENDENTE'
        OR (confirmado_em IS NOT NULL AND evidencia IS NOT NULL AND length(trim(evidencia)) > 0))
);
CREATE INDEX idx_reemb_ext_pendentes ON reembolsos_externos_devolucao(empresa_id, status, id);

CREATE TABLE conta_receber_compensacoes (
    id BIGSERIAL PRIMARY KEY,
    empresa_id BIGINT NOT NULL,
    conta_receber_id BIGINT NOT NULL,
    componente_id BIGINT NOT NULL,
    devolucao_id BIGINT NOT NULL,
    valor NUMERIC(19,2) NOT NULL,
    data_hora TIMESTAMP NOT NULL,
    operador_id BIGINT NOT NULL,
    chave_requisicao UUID NOT NULL,
    resumo_requisicao VARCHAR(64) NOT NULL,
    CONSTRAINT uk_cr_comp_id_empresa UNIQUE (id, empresa_id),
    CONSTRAINT uk_cr_comp_chave UNIQUE (empresa_id, chave_requisicao),
    CONSTRAINT fk_cr_comp_conta FOREIGN KEY (conta_receber_id, empresa_id)
        REFERENCES contas_receber(id, empresa_id),
    CONSTRAINT fk_cr_comp_componente FOREIGN KEY (componente_id, empresa_id)
        REFERENCES devolucao_componentes_financeiros(id, empresa_id),
    CONSTRAINT fk_cr_comp_devolucao FOREIGN KEY (devolucao_id, empresa_id)
        REFERENCES devolucoes_venda(id, empresa_id),
    CONSTRAINT fk_cr_comp_operador FOREIGN KEY (operador_id, empresa_id)
        REFERENCES usuario(id, empresa_id),
    CONSTRAINT ck_cr_comp_valor CHECK (valor > 0)
);
CREATE INDEX idx_cr_comp_conta ON conta_receber_compensacoes(empresa_id, conta_receber_id, id);

CREATE TABLE credito_cliente_eventos (
    id BIGSERIAL PRIMARY KEY,
    empresa_id BIGINT NOT NULL,
    cliente_id BIGINT NOT NULL,
    tipo VARCHAR(20) NOT NULL,
    valor NUMERIC(19,2) NOT NULL,
    devolucao_id BIGINT,
    venda_origem_id BIGINT,
    venda_destino_id BIGINT,
    evento_origem_id BIGINT,
    chave_requisicao UUID NOT NULL,
    resumo_requisicao VARCHAR(64) NOT NULL,
    data_hora TIMESTAMP NOT NULL,
    operador_id BIGINT NOT NULL,
    CONSTRAINT uk_cred_cli_id_empresa UNIQUE (id, empresa_id),
    CONSTRAINT uk_cred_cli_chave UNIQUE (empresa_id, chave_requisicao),
    CONSTRAINT fk_cred_cli_cliente FOREIGN KEY (cliente_id, empresa_id)
        REFERENCES clientes(id, empresa_id),
    CONSTRAINT fk_cred_cli_devolucao FOREIGN KEY (devolucao_id, empresa_id)
        REFERENCES devolucoes_venda(id, empresa_id),
    CONSTRAINT fk_cred_cli_venda_origem FOREIGN KEY (venda_origem_id, empresa_id)
        REFERENCES vendas(id, empresa_id),
    CONSTRAINT fk_cred_cli_venda_destino FOREIGN KEY (venda_destino_id, empresa_id)
        REFERENCES vendas(id, empresa_id),
    CONSTRAINT fk_cred_cli_evento_origem FOREIGN KEY (evento_origem_id, empresa_id)
        REFERENCES credito_cliente_eventos(id, empresa_id),
    CONSTRAINT fk_cred_cli_operador FOREIGN KEY (operador_id, empresa_id)
        REFERENCES usuario(id, empresa_id),
    CONSTRAINT ck_cred_cli_tipo CHECK (tipo IN ('EMISSAO', 'CONSUMO', 'RESTAURACAO', 'COMPENSACAO')),
    CONSTRAINT ck_cred_cli_valor CHECK (valor > 0),
    CONSTRAINT ck_cred_cli_vinculos CHECK (
        (tipo = 'EMISSAO' AND devolucao_id IS NOT NULL AND venda_origem_id IS NOT NULL)
        OR (tipo <> 'EMISSAO' AND devolucao_id IS NULL))
);
CREATE INDEX idx_cred_cli_cliente ON credito_cliente_eventos(empresa_id, cliente_id, data_hora, id);

COMMENT ON TABLE conta_receber_compensacoes IS 'Compensacoes por devolucao; reduzem saldo sem representar recebimento em dinheiro.';
COMMENT ON COLUMN contas_receber.valor_compensado IS 'Total compensado por devolucoes; saldo = valor_original - valor_recebido - valor_compensado.';
COMMENT ON TABLE reembolsos_externos_devolucao IS 'Obrigacao de reembolso ao cliente por meio externo; PENDENTE ate confirmacao efetiva com evidencia.';
COMMENT ON TABLE credito_cliente_eventos IS 'Ledger imutavel de credito do cliente; saldo disponivel e derivado dos eventos.';
