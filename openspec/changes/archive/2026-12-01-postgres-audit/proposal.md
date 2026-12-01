# Proposal

## Why

Auditar o acesso PostgreSQL da base oficial V81, corrigindo apenas problemas reproduzidos de isolamento, integridade e custo de consultas. A solicitação do usuário autoriza implementação e commits nesta branch, sem publicação.

## What Changes

- Medir e corrigir N+1 nas páginas de Clientes e Transferências sem mudar seus contratos.
- Reforçar vínculos antigos de Venda, Estoque e lançamento financeiro com FKs compostas por empresa.
- Medir o histórico de estoque e adicionar índice somente se o plano comprovar benefício.
- Entregar diagnóstico de conexões, privilégios/RLS, concorrência, migrations e manutenção, distinguindo evidências locais e limitações produtivas.

## Capabilities

### New Capabilities

- `postgres-audit`: garantias de persistência e orçamento de consultas nas leituras auditadas.

## Impact

Backend e Flyway, testes PostgreSQL reais e documentação. Sem frontend, imagens/Object Storage, produção, deploy, push ou merge.
