# PROD-IMG-001 — medição de requisições e carregamento

Data: 2026-12-10. Base: `f2c4c72de573753af09f2974af4ce456de21d4d6` (0.4.0). Feature: `feat/prod-img-001-galeria`.

## Método

Playwright percorreu a lista de produtos e a edição do produto sintético `42` em cinco navegações por cenário. A comparação usa o mesmo fixture de API e imagem, em builds de produção servidos por Vite Preview. A duração mede o tempo até o formulário/cenário ficar utilizável no navegador de homologação local; não representa latência de API ou Oracle Object Storage.

## Resultados

| Cenário | Base: requisições | Feature: requisições | Base: mediana | Feature: mediana |
| --- | ---: | ---: | ---: | ---: |
| Lista | 5 | 5 | 1.573 ms | 552 ms |
| Editar produto | 9 | 10 | 465 ms | 236 ms |

Cada navegação da lista faz zero consultas de galeria nas duas versões. A edição adiciona exatamente uma consulta `GET /produtos/42/imagens`, sob demanda, depois de montar a área de imagens. As contagens foram iguais em todas as cinco amostras. As medianas variam entre execuções e não sustentam uma conclusão de ganho de desempenho; a comparação serve para registrar o custo observado neste ambiente local.

Os dados completos por amostra estão em [`requisicoes-baseline.json`](../../frontend/artifacts/prod-img-001/requisicoes-baseline.json) e [`requisicoes-feature.json`](../../frontend/artifacts/prod-img-001/requisicoes-feature.json). O cenário e a instrumentação estão em [`prod-img-001-galeria.spec.mjs`](../../frontend/e2e/prod-img-001-galeria.spec.mjs).

## Interface

Playwright aprovou nove testes: medição, adição até três, promoção/ordenação/remoção, substituição individual, retry apenas do upload que falhou, duplicação sem imagens e quatro capturas em 1366 px e 390 px com tema claro e escuro:

- [Desktop — claro](../../frontend/artifacts/prod-img-001/desktop-claro.png)
- [Desktop — escuro](../../frontend/artifacts/prod-img-001/desktop-escuro.png)
- [Mobile — claro](../../frontend/artifacts/prod-img-001/mobile-claro.png)
- [Mobile — escuro](../../frontend/artifacts/prod-img-001/mobile-escuro.png)

O backend e as imagens deste E2E foram respostas sintéticas interceptadas pelo navegador. O ambiente não dispunha de Object Storage Oracle isolado; nenhum resultado é apresentado como validação real da OCI. A migration V86 foi exercitada separadamente em PostgreSQL 17.6 descartável com dados sintéticos.

## Qualificação e limites

- Testes direcionados de galeria/contrato, incluindo compensação de rollback e cenários multiloja/inativo/Kit-Combo: 16 aprovados; migration PostgreSQL: 1 aprovado; Playwright: 9 aprovados.
- A suíte completa do backend executou 3.323 testes: 0 erros, 2 falhas e 1.264 ignorados. As duas falhas de `EstoqueConcorrenciaTest.cadastroAntigoNaoSobrescreveEntradaCommitada` também ocorrem isoladamente na base autorizada; os testes direcionados deste escopo passaram.
- `npm test` construiu o frontend e executou a suíte: uma falha existente em `tests/produto-fornecedor.test.mjs:422` (espera pela opacidade do backdrop), reproduzida isoladamente na base autorizada. `npm run build` e `npm run lint` passaram; lint reportou duas advertências preexistentes.
- PostgreSQL sintético: `127.0.0.1:55486`, banco `novexa_prod_img_001_test`, usuário `novexa_test`, senha `NovexaProdImgLocal_2026`, versão 17.6. O contêiner foi encerrado e removido após o teste.
- A V86 é candidata e ainda precisa ser reservada pelo integrador. A infraestrutura OCI não foi exercitada. A decisão do PO sobre revogação de URLs segue pendente, conforme `openspec/changes/prod-img-001/decisions/PO-URL-REVOCATION.md`.

Parecer: **GO para homologação local controlada**, usando serviço de armazenamento sintético; **NO-GO para homologação final com Oracle/produção** até reserva coordenada da V86 e validação em ambiente OCI isolado. A janela atual de URLs assinadas e cache está descrita no [contrato público](../architecture/contrato-publico-galeria-imagens.md).
