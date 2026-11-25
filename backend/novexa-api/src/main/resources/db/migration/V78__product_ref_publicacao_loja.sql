ALTER TABLE publicacao_produto_loja
    ADD COLUMN product_ref VARCHAR(120);

ALTER TABLE publicacao_produto_loja
    ADD COLUMN product_ref_exposto_em TIMESTAMP WITHOUT TIME ZONE;

UPDATE publicacao_produto_loja
SET product_ref = gen_random_uuid()::text
WHERE product_ref IS NULL;

ALTER TABLE publicacao_produto_loja
    ALTER COLUMN product_ref SET DEFAULT gen_random_uuid()::text;

ALTER TABLE publicacao_produto_loja
    ALTER COLUMN product_ref SET NOT NULL;

ALTER TABLE publicacao_produto_loja
    ADD CONSTRAINT uk_publicacao_produto_loja_product_ref
        UNIQUE (loja_id, product_ref);

CREATE FUNCTION impedir_alteracao_product_ref_exposto()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
    IF OLD.product_ref_exposto_em IS NOT NULL
       AND NEW.product_ref IS DISTINCT FROM OLD.product_ref THEN
        RAISE EXCEPTION 'productRef já exposto publicamente não pode ser alterado'
            USING ERRCODE = '23514';
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_publicacao_product_ref_imutavel
    BEFORE UPDATE OF product_ref ON publicacao_produto_loja
    FOR EACH ROW
    EXECUTE FUNCTION impedir_alteracao_product_ref_exposto();
