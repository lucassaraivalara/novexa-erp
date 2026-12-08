# Proposal

## Why

ERP, banco e API pública concordam sobre os 28 produtos publicados, mas o Site-Loja ainda os reclassifica localmente e exibe somente 11. O Novexa precisa ser a fonte autoritativa de elegibilidade, de forma que catálogo e validação da sacola não dependam de heurísticas paralelas.

## What Changes

- Formalizar `elegibilidadeOnline` como contrato autoritativo do ERP com `APPROVED`, `RESTRICTED` ou `INDETERMINATE`.
- Reaproveitar a classificação persistida existente para declarar `PERMITIDO` somente por ação explícita e auditada do usuário que já pode publicar; não exigir ADMIN ou justificativa.
- Reutilizar a decisão única de elegibilidade em publicação individual/em lote, consulta administrativa, catálogo público e validação da sacola.
- Fazer o catálogo público devolver somente itens publicados e aprovados, e comunicar restrição ou indeterminação na validação da sacola.
- Preservar os impedimentos operacionais, restrições de NCM cobertas e registros históricos `RESTRITO`; não inferir por texto nem converter dados existentes automaticamente.
- Preservar os filtros, indicadores e avisos da tela Minha Loja Virtual da versão 0.3.2.
- Validar o contrato contra o checkout candidato do Site-Loja sem editar seu repositório.

## Capabilities

### New Capabilities

Nenhuma.

### Modified Capabilities

- `publicacao-loja-virtual`: acrescentar a elegibilidade online explícita e tornar coerentes publicação, catálogo, sacola e consulta administrativa.

## Impact

- Backend Novexa: serviço compartilhado de elegibilidade, publicação, DTOs administrativos e públicos, catálogo e validação da sacola.
- Frontend Novexa: apresentação de pendências/status na Minha Loja Virtual, mantendo o layout e filtros atuais.
- Contrato consumido pelo Site-Loja em `GET /v1/public/lojas/{publicId}/catalogo` e `POST /v1/public/lojas/{publicId}/validacao-sacola`.
- Sem novas entidades, schema ou migrations e sem alteração de dados reais; nenhuma alteração no repositório Site-Loja.
