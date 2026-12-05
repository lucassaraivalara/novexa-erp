# Hotfix 0.3.1 | Produtos da Loja Virtual

**Parecer técnico** — GO para homologação local em 05/12/2026. A publicação depende da aprovação do proprietário.

## Origem do aviso e contrato de descrição

Na 0.3.0, `ElegibilidadePublicacaoService.avaliar` criava `DESCRICAO_AUSENTE` quando `ProdutoEntity.descricao` era nula ou em branco. O aviso era confirmável, entrava no resumo e no filtro de pendências, e a publicação exigia confirmação. O hotfix retira essa condição na origem.

O cadastro continua armazenando `descricao` e expondo o campo na API administrativa em [ProdutoResponseDTO.java](../../backend/novexa-api/src/main/java/br/com/novexa/erp/dto/ProdutoResponseDTO.java#L51). A API pública da 0.3.0 não serializa descrição do ERP. O DTO [CatalogoPublicoLojaDTO.java](../../backend/novexa-api/src/main/java/br/com/novexa/erp/dto/CatalogoPublicoLojaDTO.java#L11) e a projeção [CatalogoPublicoLojaService.java](../../backend/novexa-api/src/main/java/br/com/novexa/erp/service/CatalogoPublicoLojaService.java#L122) mostram os campos publicados. O hotfix preserva esse contrato.

No Site-Loja, consultado somente para leitura no commit `85ae1d129f86c6d3a27aa8f357a86191eafd4c1c`, `app/src/lib/catalog-provider.ts:552` aproveita a propriedade opcional `description` quando a fonte devolve texto. `app/src/components/ProductCard.tsx:116` e `app/src/sections/ProductDetailsModal.tsx:536` renderizam o texto condicionalmente. `app/src/lib/site.ts:190` usa o campo para metadados do produto e tem texto alternativo. O produto pode ser exibido e publicado sem essa informação. Imagens ausentes seguem o fallback em `app/src/components/ProductCard.tsx:46` e `app/src/sections/ProductDetailsModal.tsx:452`.

## Comportamento homologado

- Os quatro cards consultam Publicados, Não publicados, Avisos e bloqueios e Sem imagem. Os totais consideram a loja inteira, mesmo com busca ou paginação.
- Não publicados reúne vínculos inativos e produtos ainda sem vínculo ativo. Publicáveis reúne produtos elegíveis, ainda não publicados, de loja ativa. Avisos confirmáveis continuam permitidos nesse filtro. Bloqueios e revisão administrativa foram preservados.
- Pesquisa por nome, código interno ou código de barras combina com a situação ativa. A troca de filtro volta à primeira página. Clicar novamente no card retorna a Todos e mantém a pesquisa.
- A coluna Publicação usa estados neutro e de sucesso, com contagens distintas de aviso e bloqueio. O popover abre pelo teclado ou ponteiro, fecha com Escape e mantém a altura da linha. A ação Editar cadastro permanece na linha.
- Sem imagem tem a mensagem “O produto será exibido com a imagem padrão da loja.” A publicação continua possível mediante a confirmação existente.

## Evidência e ambiente local

- Referências remotas verificadas antes do trabalho. `main` em `bd28dc481c9cecd260727302bc1d98e3a3cb7da4`, tag anotada `0.3.0` em `86ed52986a67126f9b6cd8ad2c6d05bd28917e53`. Branch `hotfix/loja-virtual-avisos-filtros` em clone isolado.
- Backend 34 testes direcionados aprovados, incluindo autorização por empresa, regras de publicação, paginação e catálogo público. Build Maven aprovado. JAR local SHA-256 `3f286e1ec92e5c7706fd297a1c00f012bb97ce698b149cc4567971e66557db57`.
- Frontend 27 cenários Playwright aprovados e rodada direcionada após ajuste visual. Build com TypeScript aprovado. Lint com zero erros e dois avisos preexistentes no Financeiro. OpenSpec strict aprovado.
- Navegador autenticado com a baseline e a candidata sobre o mesmo PostgreSQL 17.6 sintético. Flyway validou 75 migrations, V83 com checksum `1768329388`, sem migration nova. Readiness UP. A consulta de outra empresa respondeu 404.
- Na loja sintética, a candidata apresentou 1 publicado, 5 não publicados, 4 com avisos ou bloqueios e 4 sem imagem. Na baseline, Atenção somava 5. Testes reais confirmaram publicação sem descrição, confirmação de imagem, lote, atualização do catálogo e retorno aos estados iniciais após despublicação. Upload e remoção no armazenamento local atualizaram o indicador Sem imagem e o filtro correspondente.
- Capturas em `%TEMP%/novexa-hotfix-031-evidencias/comparativo`, com pastas `antes` e `depois`. Incluem 1366×768, 1920×1080 e 390×844 em claro e escuro, os quatro cards selecionados, detalhes e busca com filtro.
- Candidata em `http://127.0.0.1:5185/minha-loja-virtual`, API em `http://127.0.0.1:8095`, PostgreSQL em loopback na porta 55451. O acesso usa `UX_ADMIN_CPF` e `UX_ADMIN_PASSWORD` do arquivo sintético já documentado `%TEMP%/novexa-release02-synthetic-credentials.env`.

## Roteiro do proprietário

1. Abra Minha Loja Virtual e selecione **Gerenciar produtos** em **Loja Sintetica Release02**.
2. Selecione cada card e compare os totais acima. No card **Não publicados**, procure o detergente bloqueado por preço. No card **Sem imagem**, procure o café publicado.
3. Com **Sem imagem** ativo, pesquise `UX03-003`. Abra **1 aviso** e feche com Escape. Selecione o card novamente e confira que a pesquisa continua preenchida.
4. Limpe a busca e confirme que **Arroz integral 1 kg** tem apenas **Publicar**, apesar de estar sem descrição. **Água mineral 1 L**, sem imagem, ainda pede confirmação. Os dados são sintéticos.

## Janela de publicação após aprovação

Reaplicar o [procedimento da 0.3.0](../deploy/PROCEDIMENTO_PUBLICACAO_0.3.0.md) com as referências da janela e artefatos produzidos do commit aprovado. Preparar a imagem ARM64 do backend para a Oracle e conferir as origens da configuração oficial do frontend na Vercel. Levar o backend à prontidão antes de permitir que a integração do Git com a Vercel disponibilize o frontend que envia `NAO_PUBLICADOS` e `SEM_IMAGEM`. Validar V83 e o smoke de leitura. Para rollback, reverter primeiro o frontend para o deployment 0.3.0 registrado na janela, depois o backend para a imagem 0.3.0. Preservar PostgreSQL V83 e Object Storage.

Imagem produtiva, Vercel e smoke produtivo ficam para a janela autorizada. O build frontend local aponta somente para loopback.
