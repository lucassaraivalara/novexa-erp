# Design revisado

## Contexto

O ERP já centraliza as restrições estruturadas de publicação, mas a primeira versão desta change tratava toda classificação `AUTOMATICA` como indeterminada e acrescentava uma confirmação independente antes da ação normal de publicar. Isso exigiria revisar em massa o catálogo legado e poderia ocultar produtos já publicados por decisão do lojista.

## Decisão

`elegibilidadeOnline` descreve a autorização atual de exposição no ERP, não uma certificação jurídica.

1. `RESTRICTED` prevalece quando há classificação histórica `RESTRITO` ou NCM coberto pelas restrições já implementadas.
2. `PERMITIDO` histórico continua sendo decisão positiva explícita, salvo se uma restrição estruturada prevalecer.
3. Para `AUTOMATICA`, nome, descrição, categoria, marca, CEST ausente e NCM ausente não provam permissão ou proibição. Sem vínculo ativo, o estado informativo é `INDETERMINATE`.
4. A ação normal e explícita **Publicar** é a decisão operacional do lojista. Se os bloqueios estruturados e operacionais existentes não se aplicarem, o ERP ativa e audita o vínculo da loja sem alterar `classificacaoOnline`; enquanto esse vínculo estiver ativo, o estado efetivo é `APPROVED` com razão `PUBLICACAO_EXPLICITA`.
5. Vínculos legados já ativos representam a publicação explicitamente escolhida anteriormente e continuam elegíveis sob a mesma regra, sem atualização em massa. Uma restrição estruturada sempre os sobrepõe; produtos restritos são retirados do catálogo e sacola.
6. Despublicar não exige elegibilidade e continua disponível para permitir retirada imediata. Com o vínculo inativo, um produto `AUTOMATICA` volta a `INDETERMINATE`; a republicação é uma nova ação explícita.

## Decisão compartilhada

O serviço central recebe o contexto de autorização de exposição (`vínculo ativo` ou `ação de publicação solicitada`). Lista administrativa, filtros, publicação individual/lote, catálogo público e sacola usam a mesma decisão contextual. A consulta administrativa mantém `INDETERMINATE` para o item não publicado, mas oferece a ação normal de publicar quando não há bloqueio conhecido. O filtro Publicáveis estima o resultado da mesma avaliação com a ação explícita solicitada.

Avisos de imagem/categoria e disponibilidade permanecem distintos da elegibilidade. A publicação segue auditada pelo vínculo produto-loja existente. Nenhum produto recebe publicação automaticamente e nenhuma classificação persistida é reescrita.

## Transição e dados legados

Não há backfill nem migration. Os vínculos ativos mantêm a escolha histórica do lojista; vínculos inativos não recebem aprovação inferida. `RESTRITO` e NCM coberto continuam bloqueando inclusive vínculos ativos. No conjunto produtivo investigado, os 28 publicados estavam `AUTOMATICA`, sem NCM, e nenhum dos 625 registros estava `RESTRITO`; conforme esses fatos e a ausência de uma regra estruturada adicional, a transição mantém os 28 vínculos ativos sem alterar produto ou publicação. A conferência de IDs em produção permanece somente leitura e não é parte dos testes sintéticos desta change.

`APPROVED` significa que o ERP permite exposição segundo as regras estruturadas que possui e a decisão explícita de publicação do lojista; não declara conformidade legal geral. Se o negócio futuramente exigir validação legal além dos controles existentes, será necessária uma fonte cadastral estruturada e uma decisão própria, fora desta change.

## Contrato e compatibilidade

- Campo autoritativo: `elegibilidadeOnline`, enum JSON `APPROVED | RESTRICTED | INDETERMINATE`.
- Campo complementar `motivoElegibilidade` usa razões estáveis (`PERMITIDO_EXPLICITO`, `PUBLICACAO_EXPLICITA`, `NCM_RESTRITO`, `RESTRICAO_HISTORICA`, `AUTORIZACAO_AINDA_NAO_SELECIONADA`). Consumidores decidem pelo enum, não pela razão.
- O catálogo inclui somente vínculos ativos cuja decisão compartilhada seja `APPROVED` e cujos requisitos operacionais estejam atendidos. Não envia dados de produtos restritos/indeterminados.
- A validação da sacola usa a mesma decisão para o vínculo atual e continua validando publicação, preço e disponibilidade.
- Respostas são aditivas. Site-Loja 0.3.2 continua compatível quando o campo estiver ausente; quando presente, `ERP_AUTHORITATIVE` utiliza somente a decisão do ERP.

## Verificação de integração externa

Executar os testes oficiais do provider do checkout Gemini numa cópia temporária do app, com dependências somente leitura referenciadas e cache Vite gravável fora do repositório Site-Loja. Não alterar arquivos, lockfile, node_modules, cache ou Git desse checkout.

### Evidências da retomada (08/12/2026)

- Backend: 52/52 testes direcionados passaram em H2 sintético (`PublicacaoProdutoLojaHttpTest`, `ValidacaoSacolaLojaHttpTest`, `CatalogoPublicoLojaServiceTest` e `ElegibilidadePublicacaoServiceTest`). A cobertura inclui publicação individual/lote, preservação de vínculo legado ativo, restrição `RESTRITO`/NCM, catálogo, sacola, despublicação e isolamento.
- Frontend ERP: `npm run build` (inclui TypeScript) aprovado; `npm run lint` sem erros, com dois avisos preexistentes em formulários financeiros; `node --test tests/minha-loja-virtual.test.mjs` aprovado, 29/29.
- Site-Loja: suíte oficial de provider/publicação/sacola/checkout executada em cópia temporária gravável, 38/38 aprovada. Os casos com estado explícito do ERP verificaram `ERP_AUTHORITATIVE` sem avaliar o fallback. O repositório original permaneceu intacto.
- OpenSpec strict: válido após a revisão.
- A validação integrada do contrato está comprovada por testes de API backend e pela suíte de contrato do Site-Loja, mas não foi executado um par de servidores backend/frontend conectado por HTTP nesta retomada.
- PostgreSQL 17.6: pendente. O daemon Docker local não está disponível (pipe `dockerDesktopLinuxEngine` ausente), WSL retorna `E_ACCESSDENIED`, e a instalação local encontrada é PostgreSQL 18. Os 52 testes H2 não substituem esse gate. Nenhuma migration foi criada ou alterada; V83 permanece intacta.

### Transição legada esperada

O snapshot produtivo previamente consultado registrou 28 vínculos publicados, todos com produto `AUTOMATICA` e sem NCM; nenhum dos 625 produtos estava `RESTRITO`. Esses 28 vínculos ativos são tratados como decisões explícitas anteriores do lojista e seguem `APPROVED` sem escrita em produto/vínculo, desde que as restrições estruturadas e os bloqueios operacionais atuais não tenham mudado. Os outros produtos não são publicados automaticamente: cada novo vínculo exige ação normal explícita. A elegibilidade não é certificação jurídica; na ausência de NCM não há inferência textual ou declaração legal.

## Riscos e rollback

- Produtos sem autorização ativa e sem decisão explícita permanecem fora do catálogo até a ação normal de publicação.
- RESTRITO e NCM coberto sempre prevalecem e podem remover um vínculo do catálogo.
- Rollback de aplicação não requer downgrade de banco; Flyway permanece em V83.
