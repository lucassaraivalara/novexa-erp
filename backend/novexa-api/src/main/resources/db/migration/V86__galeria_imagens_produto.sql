-- V86 candidata: integrar somente após reserva/validação do responsável pelo schema.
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
