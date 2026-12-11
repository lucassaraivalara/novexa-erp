-- V86 candidata: integrar somente após reserva/validação do responsável pelo schema.
-- Stop legacy product writers while the initial references are copied into the gallery.
LOCK TABLE produtos IN SHARE ROW EXCLUSIVE MODE;

CREATE TABLE produto_imagem (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    empresa_id BIGINT NOT NULL,
    produto_id BIGINT NOT NULL,
    posicao SMALLINT NOT NULL,
    objeto_path VARCHAR(500) NOT NULL,
    tamanho_bytes BIGINT,
    largura INTEGER,
    altura INTEGER,
    criada_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizada_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_produto_imagem_produto_empresa
        FOREIGN KEY (produto_id, empresa_id) REFERENCES produtos (id, empresa_id) ON DELETE CASCADE,
    CONSTRAINT ck_produto_imagem_posicao CHECK (posicao BETWEEN 0 AND 2),
    CONSTRAINT ck_produto_imagem_tamanho CHECK (tamanho_bytes IS NULL OR tamanho_bytes > 0),
    CONSTRAINT ck_produto_imagem_dimensoes CHECK (
        (largura IS NULL OR largura > 0) AND (altura IS NULL OR altura > 0)
    ),
    CONSTRAINT uk_produto_imagem_posicao UNIQUE (empresa_id, produto_id, posicao)
        DEFERRABLE INITIALLY DEFERRED
);

CREATE INDEX idx_produto_imagem_objeto_path ON produto_imagem (objeto_path);

-- Serialize every authorized SQL writer for a gallery on its owning product row.
-- Ownership is immutable so a multi-row UPDATE cannot acquire product locks in
-- conflicting orders. The deferred aggregate check then observes a serial order.
CREATE FUNCTION bloquear_escrita_galeria_produto() RETURNS trigger AS $$
DECLARE
    v_empresa_id BIGINT;
    v_produto_id BIGINT;
BEGIN
    IF TG_OP = 'UPDATE' AND (OLD.empresa_id <> NEW.empresa_id OR OLD.produto_id <> NEW.produto_id) THEN
        RAISE EXCEPTION 'A imagem não pode ser transferida entre produtos ou empresas.'
            USING ERRCODE = '23514', CONSTRAINT = 'ck_produto_imagem_proprietario_immutavel';
    END IF;

    IF TG_OP = 'DELETE' THEN
        v_empresa_id := OLD.empresa_id;
        v_produto_id := OLD.produto_id;
    ELSE
        v_empresa_id := NEW.empresa_id;
        v_produto_id := NEW.produto_id;
    END IF;

    PERFORM 1
      FROM produtos
     WHERE id = v_produto_id AND empresa_id = v_empresa_id
       FOR UPDATE;
    IF NOT FOUND THEN
        IF TG_OP = 'DELETE' AND pg_trigger_depth() > 1 THEN
            RETURN OLD; -- Parent row is already being removed by ON DELETE CASCADE.
        END IF;
        RAISE EXCEPTION 'Produto proprietário da imagem não encontrado.'
            USING ERRCODE = '23503', CONSTRAINT = 'fk_produto_imagem_produto_empresa';
    END IF;

    IF TG_OP = 'DELETE' THEN
        RETURN OLD;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER tr_produto_imagem_bloquear_escrita
    BEFORE INSERT OR UPDATE OR DELETE ON produto_imagem
    FOR EACH ROW EXECUTE FUNCTION bloquear_escrita_galeria_produto();

-- Keep old writers that update only produtos.imagem_path in the same gallery
-- invariant. The value remains the compatibility pointer to position zero.
CREATE FUNCTION sincronizar_galeria_com_imagem_legada() RETURNS trigger AS $$
DECLARE
    v_promovida VARCHAR(500);
BEGIN
    IF pg_trigger_depth() > 1 THEN
        RETURN NEW;
    END IF;

    IF TG_OP = 'UPDATE' AND NEW.imagem_path IS NOT DISTINCT FROM OLD.imagem_path THEN
        RETURN NEW;
    END IF;

    IF TG_OP = 'INSERT' AND NULLIF(btrim(NEW.imagem_path), '') IS NULL THEN
        IF NEW.imagem_path IS NOT NULL THEN
            UPDATE produtos SET imagem_path = NULL WHERE id = NEW.id AND empresa_id = NEW.empresa_id;
        END IF;
        RETURN NEW;
    END IF;

    IF TG_OP = 'UPDATE' AND NULLIF(btrim(NEW.imagem_path), '') IS NULL THEN
        DELETE FROM produto_imagem
         WHERE empresa_id = NEW.empresa_id AND produto_id = NEW.id AND posicao = 0;

        UPDATE produto_imagem
           SET posicao = posicao - 1, atualizada_em = CURRENT_TIMESTAMP
         WHERE empresa_id = NEW.empresa_id AND produto_id = NEW.id AND posicao > 0;

        SELECT objeto_path INTO v_promovida
          FROM produto_imagem
         WHERE empresa_id = NEW.empresa_id AND produto_id = NEW.id AND posicao = 0;

        UPDATE produtos SET imagem_path = v_promovida
         WHERE id = NEW.id AND empresa_id = NEW.empresa_id
           AND imagem_path IS DISTINCT FROM v_promovida;
    ELSE
        UPDATE produto_imagem
           SET objeto_path = NEW.imagem_path, atualizada_em = CURRENT_TIMESTAMP
         WHERE empresa_id = NEW.empresa_id AND produto_id = NEW.id AND posicao = 0;

        IF NOT FOUND THEN
            INSERT INTO produto_imagem (empresa_id, produto_id, posicao, objeto_path)
            VALUES (NEW.empresa_id, NEW.id, 0, NEW.imagem_path);
        END IF;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE CONSTRAINT TRIGGER tr_produtos_sincronizar_galeria_imagem_path
    AFTER UPDATE OF imagem_path ON produtos
    DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW EXECUTE FUNCTION sincronizar_galeria_com_imagem_legada();

CREATE CONSTRAINT TRIGGER tr_produtos_inserir_galeria_imagem_path
    AFTER INSERT ON produtos
    DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW EXECUTE FUNCTION sincronizar_galeria_com_imagem_legada();

-- Keep the compatibility pointer in sync even for SQL writers that mutate the gallery directly.
CREATE FUNCTION sincronizar_imagem_path_com_galeria() RETURNS trigger AS $$
DECLARE
    v_empresa_id BIGINT;
    v_produto_id BIGINT;
    v_imagem_path VARCHAR(500);
BEGIN
    IF pg_trigger_depth() > 1 THEN
        IF TG_OP = 'DELETE' THEN
            RETURN OLD;
        END IF;
        RETURN NEW;
    END IF;

    IF TG_OP = 'DELETE' THEN
        v_empresa_id := OLD.empresa_id;
        v_produto_id := OLD.produto_id;
    ELSE
        v_empresa_id := NEW.empresa_id;
        v_produto_id := NEW.produto_id;
    END IF;

    SELECT objeto_path INTO v_imagem_path
      FROM produto_imagem
     WHERE empresa_id = v_empresa_id AND produto_id = v_produto_id AND posicao = 0;

    UPDATE produtos
       SET imagem_path = v_imagem_path
     WHERE id = v_produto_id AND empresa_id = v_empresa_id
       AND imagem_path IS DISTINCT FROM v_imagem_path;

    IF TG_OP = 'DELETE' THEN
        RETURN OLD;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE CONSTRAINT TRIGGER tr_produto_imagem_sincronizar_imagem_path
    AFTER INSERT OR UPDATE OR DELETE ON produto_imagem
    DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW EXECUTE FUNCTION sincronizar_imagem_path_com_galeria();

CREATE FUNCTION validar_posicoes_galeria_produto() RETURNS trigger AS $$
DECLARE
    v_empresa_id BIGINT;
    v_produto_id BIGINT;
    v_total BIGINT;
    v_min SMALLINT;
    v_max SMALLINT;
BEGIN
    IF TG_OP = 'DELETE' THEN
        v_empresa_id := OLD.empresa_id;
        v_produto_id := OLD.produto_id;
    ELSE
        v_empresa_id := NEW.empresa_id;
        v_produto_id := NEW.produto_id;
    END IF;

    SELECT COUNT(*), MIN(posicao), MAX(posicao)
      INTO v_total, v_min, v_max
      FROM produto_imagem
     WHERE empresa_id = v_empresa_id AND produto_id = v_produto_id;

    IF v_total > 3 OR (v_total > 0 AND (v_min <> 0 OR v_max <> v_total - 1)) THEN
        RAISE EXCEPTION 'Galeria do produto deve ter posições contíguas começando em zero e no máximo três imagens.'
            USING ERRCODE = '23514', CONSTRAINT = 'ck_produto_imagem_galeria_contigua';
    END IF;
    RETURN NULL;
END;
$$ LANGUAGE plpgsql;

CREATE CONSTRAINT TRIGGER ck_produto_imagem_galeria_contigua
    AFTER INSERT OR UPDATE OR DELETE ON produto_imagem
    DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW EXECUTE FUNCTION validar_posicoes_galeria_produto();

-- Backfill only the existing reference. No object is read, copied, uploaded, or removed.
INSERT INTO produto_imagem (empresa_id, produto_id, posicao, objeto_path)
SELECT p.empresa_id, p.id, 0, p.imagem_path
  FROM produtos p
 WHERE p.imagem_path IS NOT NULL
   AND btrim(p.imagem_path) <> ''
   AND NOT EXISTS (
       SELECT 1
         FROM produto_imagem pi
        WHERE pi.empresa_id = p.empresa_id
          AND pi.produto_id = p.id
          AND pi.posicao = 0
   );
