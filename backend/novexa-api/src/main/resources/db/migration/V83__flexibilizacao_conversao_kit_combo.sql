-- Permite converter produtos simples existentes em Kit/Combo preservando o saldo fisico residual (estoque_atual).
-- A disponibilidade virtual do Kit/Combo e calculada pelos componentes; o saldo fisico residual permanece isolado e auditavel.
SET LOCAL lock_timeout = '5s';
SET LOCAL statement_timeout = '60s';

ALTER TABLE produtos DROP CONSTRAINT IF EXISTS ck_composto_sem_saldo;
