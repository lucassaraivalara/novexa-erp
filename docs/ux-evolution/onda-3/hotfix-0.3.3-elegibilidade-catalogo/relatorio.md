# Hotfix 0.3.3 | Elegibilidade centralizada do catálogo

**Data:** 08/12/2026
**Branch candidata:** `hotfix/0.3.3-elegibilidade-catalogo`
**Baseline:** produção 0.3.2, commit `15555df63ed1269e5a19466343b5e4d2173843df`, Flyway V83
**Estado:** candidata técnica local; sem push, merge, tag ou deploy.

## Resumo executivo

A decisão de elegibilidade online passou a usar um resultado compartilhado no Novexa ERP para publicação individual/em lote, listagem e indicadores administrativos, catálogo público e validação da sacola. O catálogo só devolve produtos com vínculo ativo, operação válida e estado explícito `APPROVED`. Produtos `RESTRICTED` ou `INDETERMINATE` não chegam como itens ao Site-Loja.

Palavras no nome, descrição, categoria ou marca não inferem aprovação nem restrição. NCM ausente, isoladamente, não significa produto restrito. A classificação persistida `AUTOMATICA` fica `INDETERMINATE` até uma declaração expressa no ERP; uma ação pequena, inline, sem justificativa e com a mesma permissão de publicação muda somente `AUTOMATICA` para `PERMITIDO`. Ela registra usuário/data e auditoria existentes, não publica o produto e não pode superar NCM restrito ou histórico `RESTRITO`.

**GO** para homologação técnica local do código. **NO-GO** para publicação coordenada: falta qualificar em PostgreSQL 17.6 e revisar o conjunto de produtos legados que permanece `AUTOMATICA`. Nenhum dado produtivo foi consultado ou alterado nesta missão.

## Comportamento final

| Situação estruturada | `elegibilidadeOnline` | Resultado |
|---|---|---|
| Registro `PERMITIDO`, sem restrição conhecida | `APPROVED` | Pode ser publicado explicitamente se cumprir os demais critérios operacionais. |
| Registro `AUTOMATICA`, sem restrição conhecida | `INDETERMINATE` | Não entra no catálogo; usuário pode confirmar a elegibilidade no ERP. |
| Registro histórico `RESTRITO` | `RESTRICTED` | Confirmação recusada; classificação, justificativa e histórico preservados. |
| NCM coberto pela regra já existente | `RESTRICTED` | Bloqueio preservado mesmo que o registro tenha `PERMITIDO`. |
| NCM ausente e `PERMITIDO` | `APPROVED` | Ausência do NCM não cria bloqueio por si só. |
| Nome/categoria com termo antes sinalizado | Sem efeito próprio | Não muda a decisão; não há heurística textual. |

Bloqueios operacionais preexistentes, como produto inativo, preço inválido, composto ou loja inativa, continuam distintos da elegibilidade. Uma correção operacional não aprova automaticamente um produto `AUTOMATICA`.

Vínculos legados ativos não são alterados em lote. Se o produto ainda for indeterminado, a resposta administrativa mostra `publicado=false` e `publicacaoAtiva=true`, o catálogo o omite e a sacola o recusa. A tentativa de publicar não retorna sucesso nem `publicado=true`; o lojista pode despublicar o vínculo legado normalmente.

## Contrato API

O contrato definitivo e exemplos JSON estão em [design.md](../../../../openspec/changes/hotfix-0-3-3-elegibilidade-catalogo/design.md#definitive-api-contract).

- Campo autoritativo único: `elegibilidadeOnline`, string enum `APPROVED | RESTRICTED | INDETERMINATE`.
- Campo auxiliar estável: `motivoElegibilidade`; não substitui o enum e não é parecer jurídico.
- `GET /v1/public/lojas/{publicId}/catalogo`: cada produto retornado traz `APPROVED`; restringidos/indeterminados são omitidos.
- `POST /v1/public/lojas/{publicId}/validacao-sacola`: produto resolvido traz o mesmo status e divergência `PRODUTO_RESTRITO` ou `ELEGIBILIDADE_INDETERMINADA`; preço/quantidade seguem validação independente.
- Sem campos novos removendo ou renomeando os anteriores. Clientes antigos podem ignorar as propriedades adicionais. O Site-Loja candidato usa o fallback defensivo apenas quando recebe a resposta legada sem decisão do ERP.
- O ERP não envia o alias booleano `elegivelOnline`, evitando conflito com a enumeração.

## Implementação e regras reaproveitadas

- `ElegibilidadePublicacaoService` é a única fonte dos estados online e dos bloqueios operacionais; não foi criado motor paralelo.
- A classificação existente (`AUTOMATICA`, `PERMITIDO`, `RESTRITO`), campos de usuário/data e tabela atual de auditoria foram reutilizados. Não houve entidade, tabela ou migration nova.
- A confirmação usa o lock de produto e escopo empresa/loja existentes, recusa NCM restrito e histórico `RESTRITO`, persiste a decisão e invalida o cache após commit.
- Publicação individual/em lote, resumo, filtros, consulta administrativa, catálogo e sacola agora compartilham a mesma decisão. A confirmação não muda o vínculo de publicação.
- O catálogo preserva allowlist por loja, isolamento multiempresa, `productRef`, ETag e disponibilidade.
- A tela reaproveita o popover de avisos da Minha Loja Virtual e mantém os filtros/cards da 0.3.1. Há uma ação inline somente para `INDETERMINATE`; nenhum modal ou confirmação ADMIN foi reintroduzido.

## Arquivos principais

- Backend: `ElegibilidadePublicacaoService`, `PublicacaoProdutoLojaService`, `CatalogoPublicoLojaService`, `ValidacaoSacolaLojaService`, `PublicacaoProdutoLojaController` e DTOs relacionados.
- Frontend: `ProdutosLojaVirtual.tsx`, `lojaVirtualService.ts` e `types/lojaVirtual.ts`.
- Testes: elegibilidade, catálogo, publicação HTTP, sacola HTTP e fluxo de Minha Loja Virtual.
- Especificação OpenSpec ativa: `openspec/changes/hotfix-0-3-3-elegibilidade-catalogo/`.

## Validação

- Backend: **53 testes direcionados passaram** em H2 sintético (Java 21, Spring Boot 3.5.4), incluindo publicação individual/lote, confirmação por usuário OPERADOR, histórico `RESTRITO`, NCM, catálogo, sacola, cache, isolamento multiempresa e vínculo antigo. Não foi executada suíte integral.
- Frontend: `npm run build` passou (inclui TypeScript); ESLint passou nos três arquivos fonte alterados; **29 testes Playwright** de Minha Loja Virtual passaram, incluindo confirmação sem publicação e regressão dos cards/filtros/acessibilidade mobile.
- Integração Site-Loja: o `ErpCatalogProvider` real do checkout candidato do Gemini foi transpiliado e executado em memória, sem escrita no repositório externo. Com três estados explícitos sintéticos, somente o ID `APPROVED` ficou em `byId`; `RESTRICTED` e `INDETERMINATE` foram filtrados e `fallbackEvaluatedCount=0`.
- Uma tentativa da suíte Node/Vite do Site-Loja foi bloqueada por `EPERM` ao tentar gravar cache em `site-loja/app/node_modules`. O checkout permaneceu com as alterações prévias do Gemini e HEAD `85ae1d1`; não foi alterado pela missão.
- `openspec validate hotfix-0-3-3-elegibilidade-catalogo --strict`: aprovado. `git diff --check`: sem apontamentos.
- Flyway V83 preservada, checksum de referência `1768329388`; nenhuma migration criada.
- PostgreSQL 17.6: **não validado**. Docker daemon indisponível e só havia instalação PostgreSQL 18; H2 não é substituto para qualificação de produção. Sem acesso a produção.

## Produtos legados e limite operacional

Os números fornecidos pelo proprietário (28 publicados no ERP/API e 11 exibidos pelo Site-Loja) não incluem uma lista de identificadores, e esta tarefa não autorizou leitura ou modificação de dados produtivos. Portanto, nenhum dos 28 produtos foi individualmente classificado nesta execução.

Na nova versão, registros atuais `AUTOMATICA` ficam indeterminados e não serão enviados ao catálogo até confirmação individual no ERP. Isso preserva a decisão do lojista e evita aprovação automática, mas pode reduzir temporariamente a vitrine após o deploy. Antes da publicação coordenada, o proprietário deve organizar a revisão desse conjunto em ambiente autorizado ou aceitar a liberação gradual pela interface; não se deve converter em lote os 28 nem todos os 625 registros `AUTOMATICA`.

## Implantação coordenada e rollback

1. Qualificar este backend/frontend contra PostgreSQL 17.6 isolado, Flyway V83/checksum `1768329388`, incluindo os testes de catálogo/sacola e restore sintético.
2. Após homologação, publicar primeiro o Site-Loja Gemini, que mantém compatibilidade com respostas antigas; confirmar READY e o fallback legado antes da troca do ERP.
3. Publicar Novexa 0.3.3 com backend e frontend coordenados; validar API pública, catálogo, sacola e permissão normal sem publicar produtos reais.
4. No rollback, retornar o ERP para 0.3.2 primeiro. O Site-Loja candidato tolera ausência de `elegibilidadeOnline`; reverter o Site-Loja somente se houver falha própria. Manter PostgreSQL V83, sem downgrade ou restore destrutivo.

Não houve push, merge, tag, build de imagem produtiva ou deploy.

## Estado Git/OpenSpec

- Baseline da candidata: `15555df63ed1269e5a19466343b5e4d2173843df`.
- Branch: `hotfix/0.3.3-elegibilidade-catalogo`.
- Commit candidato: registrado localmente nesta branch; o hash final está no handoff e no HEAD; sem push.
- Change OpenSpec permanece ativa e não arquivada, aguardando homologação e a publicação coordenada dos dois sistemas.
- Checkout `preserve/main-local-20261130` preservado; nenhuma outra worktree foi sincronizada.
