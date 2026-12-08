# Proposal

## Why

ERP, banco e API pública concordam sobre os 28 produtos publicados, mas o Site-Loja ainda reclassifica o catálogo e exibe somente 11. O Novexa precisa ser a fonte autoritativa de elegibilidade, sem exigir uma classificação manual independente para todo o catálogo legado.

## What Changes

- Formalizar `elegibilidadeOnline` como contrato autoritativo do ERP com `APPROVED`, `RESTRICTED` ou `INDETERMINATE`.
- Dispensar aprovação cadastral de produtos comuns: `AUTOMATICA` e `PERMITIDO` não diferem como requisito de publicação. Preservar `RESTRITO` e NCM coberto; ausência de NCM isolada não bloqueia. Publicar controla o vínculo, sem comprovar conformidade nem alterar a decisão sobre restrições específicas.
- Reutilizar a decisão única em publicação individual/em lote, consulta administrativa, catálogo público e validação da sacola.
- Retornar do catálogo somente produtos autorizados e com publicação ativa; preservar vínculos legados ativos, salvo restrição estruturada ou bloqueio operacional.
- Preservar os impedimentos operacionais e restrições estruturadas existentes; nunca inferir por texto nem converter classificações em massa.
- Preservar os filtros, indicadores e avisos da tela Minha Loja Virtual 0.3.2.
- Validar o contrato contra o checkout candidato do Site-Loja sem editar seu repositório.

## Capabilities

### New Capabilities

Nenhuma.

### Modified Capabilities

- `publicacao-loja-virtual`: tornar coerentes a publicação explícita, o catálogo, a sacola e a consulta administrativa.

## Impact

- Backend Novexa: serviço compartilhado, publicação, DTOs, catálogo e validação da sacola.
- Frontend Novexa: remoção da confirmação redundante; publicação normal continua simples.
- Contratos `GET /v1/public/lojas/{publicId}/catalogo` e `POST /v1/public/lojas/{publicId}/validacao-sacola`.
- Sem entidade, schema, migration, mudança de dados reais ou alteração no repositório Site-Loja.
