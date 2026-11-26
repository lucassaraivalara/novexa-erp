ALTER TABLE produtos DROP CONSTRAINT IF EXISTS ck_produto_modalidade_venda;
ALTER TABLE produtos DROP COLUMN modalidade_venda;
