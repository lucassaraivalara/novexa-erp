# SITE-IMG-001 | Apresentação da galeria no Site-Loja

**Estado:** contrato ERP em consolidação nesta tarefa. Desenvolvimento do consumidor é separado e não está autorizado nesta worktree.

## Why

O Site-Loja recebe hoje somente a imagem principal no snapshot do catálogo ERP, embora seu detalhe de produto suporte uma galeria.

## What Changes

- O ERP fornece consulta aditiva de imagens sob demanda por loja e `productRef`.
- O Site-Loja poderá carregar galeria no detalhe, mantendo a principal recebida na listagem como fallback.
- A listagem e os cartões permanecem sem carga complementar.

## Dependência e limite

O consumidor depende do contrato declarado CONTRACT READY em PROD-IMG-001. Nenhum arquivo/repositório Site-Loja é alterado por esta mudança. Cache/refetch usam expiração e invalidação documentadas pelo ERP.

## Decisão pendente

A política final de revogação de URLs previamente emitidas aguarda decisão do PO, registrada em PROD-IMG-001/`decisions/PO-URL-REVOCATION.md`; não bloqueia o contrato aditivo enquanto os controles vigentes forem preservados.
