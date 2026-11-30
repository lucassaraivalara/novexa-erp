ALTER TABLE produtos
    ADD COLUMN classificacao_online VARCHAR(20) NOT NULL DEFAULT 'AUTOMATICA',
    ADD COLUMN classificacao_online_justificativa VARCHAR(1000),
    ADD COLUMN classificacao_online_revisor_id BIGINT,
    ADD COLUMN classificacao_online_revisado_em TIMESTAMP;

ALTER TABLE produtos
    ADD CONSTRAINT ck_produtos_classificacao_online
        CHECK (classificacao_online IN ('AUTOMATICA', 'PERMITIDO', 'RESTRITO')),
    ADD CONSTRAINT fk_produtos_classificacao_online_revisor
        FOREIGN KEY (classificacao_online_revisor_id) REFERENCES usuarios(id);

CREATE INDEX idx_produtos_classificacao_online
    ON produtos (empresa_id, classificacao_online);
