# PROD-IMG-001 | Galeria de imagens do produto

**Estado:** decisões PO2–PO8 aprovadas; implementação local autorizada. A decisão de revogação de URLs permanece pendente.

## Why

O cadastro mestre armazena uma imagem, enquanto os catálogos e futuras integrações precisam de uma galeria pequena, ordenada e segura. As listagens operacionais devem continuar carregando apenas a principal.

## What Changes

- Adiciona uma relação dedicada de até três imagens por produto, com principal e duas complementares, preservando `Produto.imagem_path` como projeção compatível.
- Inclui backfill sem mover nem duplicar objetos, operações individuais de inclusão/substituição/remoção e ordenação concorrente segura.
- Integra a galeria à área de imagens existente do formulário, preservando o estado dos outros campos.
- Acrescenta consulta pública aditiva, sob demanda, com elegibilidade da loja e URLs assinadas; catálogos e DTOs legados permanecem inalterados.
- Prepara a change SITE-IMG-001 para consumir o contrato; não altera o repositório Site-Loja.

## Decisões aprovadas

- PO2: a primeira imagem vira principal; a troca preserva arquivos e ordem relativa.
- PO3: ao remover a principal, avisar e promover a primeira complementar; a última remoção usa o placeholder existente; complementares podem ser reordenadas.
- PO4: duplicação começa sem imagens; Kit/Combo tem galeria própria; permissões de produtos inativos permanecem as existentes.
- PO5: galeria única do produto mestre compartilhada pelas lojas; alterações invalidam consultas e refletem em até dois minutos nas novas consultas elegíveis.
- PO6: upload individual, sucesso parcial preservado e retry somente dos arquivos que falharam.
- PO7: galeria integrada à área atual do formulário; SITE-IMG-001 é consumidor separado.
- PO8: carregamento sob demanda, infraestrutura existente e invalidação adequada, mantendo controles atuais de acesso.

## Fora do escopo

Revogação imediata ou política nova de acesso a URLs emitidas, regras comerciais/permissões, herança de imagens e implementação do Site-Loja.

## Impact

Backend Produto, persistência/migration candidata V86, compatibilidade de DTOs/URLs, limpeza OCI existente, endpoint público de detalhe, serviços/componentes de imagem frontend e testes. V86 depende de confirmação e reserva pelo integrador; produção permanece em V85.

## Fontes

Discovery TASK-NIGHT-001: commit `6770c77f33765410dc038d69131e8d769e255218`, worktree `.worktrees/discovery-night-001-loja-imagens`, documentos de arquitetura, UX, custos e contrato. Base ERP: `f2c4c72de573753af09f2974af4ce456de21d4d6`; release funcional 0.4.0: `b6d046a23d2b977dc0d7dd81f0df187fd34ac046`, PostgreSQL 17.6/Flyway V85.
