# UX-LOJA-001 | Edição contextual de produtos na Minha Loja Virtual

## Status

Implementado na branch isolada `feat/ux-loja-001`, sobre a composição local `integration/prod-img-galeria` (`e9f3ac05`). O escopo desta release é abrir o cadastro mestre existente a partir da gestão de qualquer produto listado e retornar à loja com o contexto da consulta.

## Why

A ação para editar o produto mestre só aparecia quando uma pendência do catálogo recomendava `EDITAR_PRODUTO`. Isso impedia uma edição contextual de produtos publicados ou sem pendências, apesar de a tela já poder abrir o cadastro mestre existente.

## What Changes

- Oferecer a ação contextual em cada produto apresentado ao usuário que já consegue acessar a gestão da loja e o cadastro de produtos.
- Reutilizar a tela, o endpoint, as validações e as permissões existentes do cadastro mestre.
- Preservar loja, busca, situação, página, tamanho da página e foco ao cancelar ou concluir a edição, quando produto e página ainda existirem.
- Tratar `unidadeMedida` ausente em uma resposta parcial sem derrubar o formulário, usando o valor padrão atual `UN`.

## Capabilities

### Modified Capabilities

- `publicacao-loja-virtual`: edição contextual sem alterar publicação automática, elegibilidade ou dados por loja.

## Impact

Somente frontend e especificação. Sem endpoint, schema, migration, cópia de Produto por loja ou mudança de autorização. A gravação continua sendo do produto mestre e a reavaliação de publicação usa as regras existentes.
