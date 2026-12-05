## Context

O backend gerava DESCRICAO_AUSENTE como aviso confirmável. A change aberta de publicação descrevia essa confirmação e o hotfix a dispensa apenas para descrição. CatalogoPublicoLojaDTO.Produto e a projeção em CatalogoPublicoLojaService não expõem a descrição do ERP. O consumidor Site-Loja aceita o campo opcional description e usa o texto no modal de detalhe e nos metadados quando a fonte o oferece.

## Goals / Non-Goals

A lista deve permitir localizar produtos publicados e não publicados, com pendências ou sem imagem. Preservar classificação, loja, permissões, estoque, imagens, auditoria e contrato público.

## Decisions

- Usar uma situação ativa por vez e preservar a busca ao trocar de situação. O resumo continua independente de busca e página.
- Filtrar vínculo inativo ou inexistente no banco. Compartilhar o predicado de ausência de imagem com o resumo para manter a semântica de valores nulos ou brancos.
- Manter Publicáveis como produtos ainda não publicados na loja ativa, elegíveis segundo o ERP. Avisos confirmáveis não excluem um item desse filtro.
- Usar botões pressionáveis nos cards e um popover para manter a altura da linha estável.
- Preservar a confirmação dos avisos restantes, inclusive imagem.

## Risks / Trade-offs

O filtro Sem imagem usa o mesmo mecanismo existente de filtrar o catálogo completo antes da paginação, sem avaliar elegibilidade dos itens descartados. O frontend e o backend devem ser homologados juntos. Publicar o backend primeiro para disponibilizar as duas novas situações à interface.
