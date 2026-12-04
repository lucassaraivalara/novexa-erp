# Manifesto da candidata Novexa ERP 0.3.0-rc.1

**Estado:** candidata local; sem push, registry, Oracle Cloud, Vercel ou produção.
**Versão proposta:** 0.3.0-rc.1 (identificador local sujeito à política de versionamento vigente).
**Branch:** release/0.3.0-rc.1
**Commit de código e origem dos artefatos:** be88c72d4d17e507584c8840005a22efc58e12a9
**Base UX12:** 19f94b23245e4ffe41cb4e07b9984de24a7d992f
**Base produtiva V83:** fb9ea28481ed1a8a7c524dea58ab2ab3bee0541d
**Baseline UX 06.5:** 12cd9b7a8d9cbb3f012becdbf567db27da85f7ac

## Conteúdo

- Inclui Ondas 0, 1 e 2, TASK-UX-12 e correção restrita de CORS no profile local.
- Exclui TASK-UX-13.2.1; change permanece ativa e com gates legais/comerciais.
- Não inclui outras tarefas das Ondas 3 e 4.
- Zero migrations novas; schema esperado segue V83, sem reservar V84.
- TASK-UX-09, comportamento de pagamento padrão, permissões, regras financeiras e estoque preservados.
- O version interno do artefato Maven permanece 0.1.0-rc.1, conforme prática da candidata publicada 0.2.0; o identificador do release fica no manifesto e nos labels OCI.

## Artefatos

| Artefato | Identificação | SHA-256 |
|---|---|---|
| Backend JAR | backend/novexa-api/target/novexa-api-0.1.0-rc.1.jar; 76.318.555 bytes | a7fcaf5c2cd33034c7ab46e80bfdb21fc57cd94b7ba4ddcb94fb4b8b6499c9aa |
| Índice OCI do pacote | digest do índice OCI sha256:2d8f7d2e1c6c7dca8324d99eaf867f55b24ddde14b538a63788635283fa6e840; sem digest de registry | sha256:2d8f7d2e1c6c7dca8324d99eaf867f55b24ddde14b538a63788635283fa6e840 |
| Manifesto da plataforma | linux/arm64; sha256:00f6b9562b158057b043de25a5e286e27cee0ebb9168013d362f49be405d5ca6 | sha256:00f6b9562b158057b043de25a5e286e27cee0ebb9168013d362f49be405d5ca6 |
| Configuração da imagem / ID local | digest de configuração sha256:7cabccddef629d7857cffabbd6d574100f174aa57378f5e588c5f3419c6b23e7; distinto do digest do índice OCI | sha256:7cabccddef629d7857cffabbd6d574100f174aa57378f5e588c5f3419c6b23e7 |
| JAR dentro da imagem | Copiado sobre o runtime da imagem V83 sha256:2f352021534c54d625d02c784c76f206fa0a70a8ff8ceb90c7dfcd3e6f1a160b | a7fcaf5c2cd33034c7ab46e80bfdb21fc57cd94b7ba4ddcb94fb4b8b6499c9aa |
| Arquivo Docker save | novexa-api-release02-0.3.0-rc.1-arm64.tar; 233.454.592 bytes | 0621f4379c53d3d31baa2a3c4fdbea62b9f70328f0dd182b6905fe06c7d630eb |
| Frontend build local | frontend/dist; 110 arquivos, 2.135.982 bytes; API local 127.0.0.1:8091 | árvore sha256 ab1fd8e9704c7dadb61b7fbe8027199318ec0170e71b5972e6faa738897cbf21; index sha256 beb2405ca8c03137944002222b7f7e6eefe64a5ccfe2d71ad09ad73a9e83b23c |
| ZIP do frontend local | frontend-release02-0.3.0-rc.1-local-preview.zip; 710.021 bytes | 331ed830ae31961fd12a044f3753c4c67a503d37430f8a31800ea1e36ea3de44 |
| Dump sintético PG 17.6 | novexa-release02-pg176-v83.dump; 355.714 bytes; 778 entradas TOC conforme cabeçalho de pg_restore --list (789 foi erro documental de contagem) | 9d3a6e90ad46821b73f28e7ad4844cadc236b80f431f8bdd9bf50554cb92bf8b |

A imagem foi construída usando o runtime V83 local já qualificado, substituindo apenas /app/app.jar; o JAR extraído da imagem confere com o hash acima. O container linux/arm64 emulado iniciou contra PG 17.6 sintético; readiness HTTP 200/UP, login autenticado e leitura de produtos passaram. A imagem ainda não foi enviada a registry e, portanto, não há digest remoto. O ZIP frontend aponta para API loopback e serve apenas à homologação local; nunca promovê-lo à Vercel.

## Banco

PostgreSQL 17.6 sintético, sem dados reais. Flyway validou/aplicou 75 migrations até V83, sem falhas; checksum V83 1768329388; Hibernate validate passou. O banco clonado restaurado preservou checksum e registros sintéticos. Não há migration pendente ou reserva V84.

## Evidências

- OpenSpec strict: TASK-UX-12 válida; TASK-UX-13.2.1 válida mas permanece incompleta em branch/snapshot separado.
- LocalProfileConfigurationTest + ProductionConfigTest: 32/32.
- KitProdutoPostgresTest: 182 PASS de 184, dois testes concorrentes supridos por overrides PostgreSQL que passaram 2/2.
- Build e TypeScript frontend: PASS; lint sem erros e dois avisos anteriores.
- categorias-produtos.test.mjs: 7/7 em três rodadas seriais.
- API sintética: login, isolamento 2 empresas, produto, venda/cancelamento/estoque, Loja Virtual, catálogo e sacola.
- Runtime ARM64 emulado: readiness HTTP 200/UP, login autenticado e GET /produtos aprovados sobre PG 17.6.

## Arquivos locais

- Backend: C:\Users\lucas\AppData\Local\Temp\novexa-release02-candidate-20261204\backend\novexa-api\target\novexa-api-0.1.0-rc.1.jar
- Frontend: C:\Users\lucas\AppData\Local\Temp\novexa-release02-candidate-20261204\frontend\dist
- Imagem Docker: novexa-api:release02-0.3.0-rc.1-be88c72
- Export da imagem: C:\Users\lucas\AppData\Local\Temp\novexa-release02-artifacts\novexa-api-release02-0.3.0-rc.1-arm64.tar
- Preview local compactado: C:\Users\lucas\AppData\Local\Temp\novexa-release02-artifacts\frontend-release02-0.3.0-rc.1-local-preview.zip
- Manifesto detalhado de hashes frontend: C:\Users\lucas\AppData\Local\Temp\novexa-release02-frontend-artifact-sha256.json
- Dump/restore sintético: C:\Users\lucas\AppData\Local\Temp\novexa-release02-artifacts\novexa-release02-pg176-v83.dump

A revisão pontual deve conferir o HEAD atual da branch release/0.3.0-rc.1. O source revision dos binários é be88c72d4d17e507584c8840005a22efc58e12a9; commits posteriores da branch contêm apenas documentação/manifesto.