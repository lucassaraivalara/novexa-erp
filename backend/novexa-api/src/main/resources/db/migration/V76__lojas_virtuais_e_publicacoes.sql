CREATE TABLE lojas_virtuais (
    id BIGSERIAL PRIMARY KEY,
    empresa_id BIGINT NOT NULL,
    public_id UUID NOT NULL,
    tipo_integracao VARCHAR(30) NOT NULL DEFAULT 'SITE_LOJA',
    nome VARCHAR(120) NOT NULL,
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    data_cadastro TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    data_atualizacao TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_loja_virtual_public_id UNIQUE (public_id),
    CONSTRAINT uk_loja_virtual_id_empresa UNIQUE (id, empresa_id),
    CONSTRAINT ck_loja_virtual_tipo_integracao CHECK (tipo_integracao = 'SITE_LOJA'),
    CONSTRAINT fk_loja_virtual_empresa FOREIGN KEY (empresa_id) REFERENCES empresas(id)
);

CREATE INDEX idx_loja_virtual_empresa_ativo
    ON lojas_virtuais (empresa_id, ativo);

CREATE TABLE publicacao_produto_loja (
    id BIGSERIAL PRIMARY KEY,
    empresa_id BIGINT NOT NULL,
    loja_id BIGINT NOT NULL,
    produto_id BIGINT NOT NULL,
    publicado BOOLEAN NOT NULL DEFAULT FALSE,
    data_cadastro TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    data_atualizacao TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_publicacao_produto_loja_par UNIQUE (loja_id, produto_id),
    CONSTRAINT fk_publicacao_produto_loja_empresa FOREIGN KEY (empresa_id) REFERENCES empresas(id),
    CONSTRAINT fk_publicacao_produto_loja_loja
        FOREIGN KEY (loja_id, empresa_id) REFERENCES lojas_virtuais(id, empresa_id),
    CONSTRAINT fk_publicacao_produto_loja_produto
        FOREIGN KEY (produto_id, empresa_id) REFERENCES produtos(id, empresa_id)
);

CREATE INDEX idx_publicacao_produto_loja_empresa_loja_publicado
    ON publicacao_produto_loja (empresa_id, loja_id, publicado);

CREATE INDEX idx_publicacao_produto_loja_empresa_produto
    ON publicacao_produto_loja (empresa_id, produto_id);
