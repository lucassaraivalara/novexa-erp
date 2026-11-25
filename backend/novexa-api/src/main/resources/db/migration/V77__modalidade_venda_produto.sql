ALTER TABLE produtos ADD COLUMN modalidade_venda VARCHAR(20);
ALTER TABLE produtos ADD CONSTRAINT ck_produto_modalidade_venda
    CHECK (modalidade_venda IN ('INTEIRA', 'FRACIONADA'));
