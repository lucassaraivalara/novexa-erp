CREATE TABLE recuperacao_senha (
    hash_token VARCHAR(64) PRIMARY KEY,
    usuario_id BIGINT NOT NULL,
    empresa_id BIGINT NOT NULL,
    versao_token BIGINT NOT NULL,
    hash_email VARCHAR(64) NOT NULL,
    criado_em TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expira_em TIMESTAMPTZ NOT NULL,
    encerrado_em TIMESTAMPTZ,
    CONSTRAINT fk_recuperacao_usuario FOREIGN KEY (usuario_id, empresa_id) REFERENCES usuario(id, empresa_id),
    CONSTRAINT ck_recuperacao_validade CHECK (expira_em > criado_em)
);
CREATE UNIQUE INDEX uk_recuperacao_vigente ON recuperacao_senha(usuario_id) WHERE encerrado_em IS NULL;
CREATE INDEX ix_recuperacao_expira ON recuperacao_senha(expira_em);
CREATE TABLE recuperacao_limite (
    chave VARCHAR(64) PRIMARY KEY,
    inicio TIMESTAMPTZ NOT NULL,
    expira_em TIMESTAMPTZ NOT NULL,
    proxima TIMESTAMPTZ NOT NULL,
    quantidade INTEGER NOT NULL CHECK (quantidade > 0)
);
CREATE INDEX ix_recuperacao_limite_expira ON recuperacao_limite(expira_em);

-- Mesmo uma alteração seguida de reversão cadastral não revalida links antigos.
CREATE FUNCTION recuperacao_revogar_usuario() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF OLD.email IS DISTINCT FROM NEW.email OR OLD.senha IS DISTINCT FROM NEW.senha
       OR OLD.ativo IS DISTINCT FROM NEW.ativo OR OLD.perfil IS DISTINCT FROM NEW.perfil
       OR OLD.empresa_id IS DISTINCT FROM NEW.empresa_id OR OLD.versao_token IS DISTINCT FROM NEW.versao_token THEN
        UPDATE recuperacao_senha SET encerrado_em=CURRENT_TIMESTAMP WHERE usuario_id=NEW.id AND encerrado_em IS NULL;
    END IF;
    RETURN NEW;
END $$;
CREATE TRIGGER recuperacao_revogar_usuario AFTER UPDATE ON usuario
FOR EACH ROW EXECUTE FUNCTION recuperacao_revogar_usuario();
CREATE FUNCTION recuperacao_revogar_empresa() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF OLD.ativo IS DISTINCT FROM NEW.ativo THEN
        UPDATE recuperacao_senha SET encerrado_em=CURRENT_TIMESTAMP WHERE empresa_id=NEW.id AND encerrado_em IS NULL;
    END IF;
    RETURN NEW;
END $$;
CREATE TRIGGER recuperacao_revogar_empresa AFTER UPDATE OF ativo ON empresas
FOR EACH ROW EXECUTE FUNCTION recuperacao_revogar_empresa();
