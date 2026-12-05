# Hotfix 0.3.1 | Produtos da Loja Virtual

**Parecer técnico** — GO; hotfix 0.3.1 publicado em produção em 05/12/2026, sem migrations e com rollback 0.3.0 preservado.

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

## Registro de publicação — 05/12/2026

- **Git:** fast-forward de `main` de `bd28dc481c9cecd260727302bc1d98e3a3cb7da4` para `02f3cf5eaf34ffd7d904280b1de4abf1af330076`. Tag anotada `0.3.1` aponta para esse commit.
- **Backend:** imagem ARM64 `novexa-api:hotfix-0.3.1-02f3cf5`; config/Image ID `sha256:3ad7041575de3b8b8ee6d6c0b96320aa36c781f9ec40133b61c0a145debe274a`; índice OCI local `sha256:de36e35978360df0a522c8de162a74f860070ddaca26093acaa02d28dc0cb931`; JAR SHA-256 `3f286e1ec92e5c7706fd297a1c00f012bb97ce698b149cc4567971e66557db57`; tar transferido SHA-256 `d527978814f8620456b7969085fe1cfd4181d2c32dc00c5890fc253b5943ca68`. O container está healthy, readiness/liveness UP, zero reinícios/OOM. Flyway validou 75 migrations e não aplicou migration.
- **Banco/backup:** PostgreSQL 17.6, V83 checksum `1768329388`. Backup `/var/backups/novexa-postgres/novexa-postgres-20261205T044703Z-4b487a7e.dump`, 1.768.625 bytes, SHA-256 `803aea49f473afb827645bde4fef670d5f775bc4b207c6ce0d9c61e30024cec7`; sidecar 671 bytes, ambos modo `0600`. `--no-prune` confirmou `removidos=0`; listagem e restore isolado passaram. Clone em `network none`/tmpfs: 75 migrations, V83 checksum correto, 203 FKs válidas.
- **Smoke API:** readiness/liveness HTTP 200; `GET /produtos` sem token 401; CORS preflight da origem oficial autorizada. Nenhuma operação comercial, alteração de estoque ou escrita em Object Storage.
- **Frontend:** Vercel deployment `dpl_2GrZKmieuksEiChfauxoC7b8mS74`, READY no commit `02f3cf5e`, alias oficial `https://novexa-erp.vercel.app`; `/minha-loja-virtual` respondeu HTTP 200. Sem credencial produtiva de teste, a tela autenticada e o console do navegador não foram verificados. O bypass temporário usado no GET foi revogado e `protectionBypass` confirmado vazio. Site-Loja permaneceu inalterado.
- **Rollback:** backend `novexa-api:release02-0.3.0-rc.1-be88c72` (config `sha256:7cabccddef629d7857cffabbd6d574100f174aa57378f5e588c5f3419c6b23e7`); frontend deployment `dpl_B2QBb8V65zCFKEMyKb8xX4CxxtDt`; PostgreSQL permanece V83, sem downgrade/restauração automática. Override ativo em `/home/ubuntu/novexa-hotfix-031/compose.hotfix.yml`; compose original e demais 16 overlays foram preservados.
- **OpenSpec:** change arquivada após publicação. O delta foi arquivado sem sincronização de specs porque a capability `publicacao-loja-virtual` ainda tem uma mudança fundacional ativa; ela foi preservada sem alteração para evitar incorporar requisitos pendentes fora deste hotfix.