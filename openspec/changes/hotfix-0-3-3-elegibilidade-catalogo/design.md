# Design revisado

## Contexto

O ERP já centraliza as restrições estruturadas de publicação, mas a primeira versão desta change tratava toda classificação `AUTOMATICA` como indeterminada e acrescentava uma confirmação independente antes da ação normal de publicar. Isso exigiria revisar em massa o catálogo legado e poderia ocultar produtos já publicados por decisão do lojista.

## Decisão

`elegibilidadeOnline` descreve a autorização atual de exposição no ERP, não uma certificação jurídica.

1. `RESTRICTED` prevalece quando há classificação histórica `RESTRITO` ou NCM coberto pelas restrições já implementadas.
2. `AUTOMATICA` e `PERMITIDO` não exigem aprovação cadastral: sem restrição específica registrada o estado é `APPROVED`, razão `SEM_RESTRICAO_ESPECIFICA`, mesmo sem NCM ou vínculo ativo. Os valores persistidos são preservados.
3. Nome, descrição, categoria, marca e ausência de NCM não são classificadores. Não há inferência textual nem exigência universal de NCM.
4. A ação normal **Publicar** ativa e audita o vínculo da loja, sem alterar classificação, estoque ou a decisão sobre restrições específicas. Não é prova de conformidade regulatória.
5. Vínculos legados permanecem intactos. Uma restrição estruturada prevalece na leitura do catálogo e da sacola, inclusive sobre `PERMITIDO` e vínculo ativo.
6. Despublicar continua disponível. A despublicação não altera o estado sobre restrições; republicar exige apenas nova ação operacional explícita.

## Decisão compartilhada

Lista administrativa, filtros, publicação individual/lote, catálogo e sacola usam a mesma decisão centralizada, independente de publicação. A assinatura interna com booleano permanece compatível, mas delega à mesma avaliação sem contexto de vínculo. Preço, produto ativo, composição, estoque e disponibilidade mantêm suas regras atuais.

Avisos de imagem/categoria e disponibilidade permanecem distintos da elegibilidade. A publicação segue auditada pelo vínculo produto-loja existente. Nenhum produto recebe publicação automaticamente e nenhuma classificação persistida é reescrita.

## Transição e dados legados

Não há backfill, migration ou escrita automática. O cadastro dos 625 produtos não precisa de revisão generalizada. A simplificação não resolve informações insuficientes de casos concretos já sinalizados: os sinais persistidos conhecidos não distinguem esses itens dos comuns. Antes de disponibilizá-los, o responsável deve registrar a restrição comprovada pelo NCM real ou controle `RESTRITO` existente, ou retirar pontualmente a exposição pelo controle Despublicar enquanto esclarece a documentação. Não executar essas ações automaticamente nem inferir NCM; a pendência é direcionada aos casos concretos, sem classificador novo.

`APPROVED` significa ausência de restrição específica registrada nos controles existentes. Não certifica conformidade legal nem resulta da ação de publicar. Evidência externa concreta não deve ser ignorada por falta de preenchimento cadastral; permanece condição operacional direcionada antes da publicação dos itens afetados.

## Contrato e compatibilidade

- Campo autoritativo: `elegibilidadeOnline`, enum JSON `APPROVED | RESTRICTED | INDETERMINATE`.
- Campo complementar `motivoElegibilidade`: `SEM_RESTRICAO_ESPECIFICA`, `NCM_RESTRITO` ou `RESTRICAO_HISTORICA`. Consumidores decidem pelo enum, não pela razão. O enum `INDETERMINATE` é preservado por compatibilidade, sem impor revisão generalizada a `AUTOMATICA`.
- O catálogo inclui somente vínculos ativos cuja decisão compartilhada seja `APPROVED` e cujos requisitos operacionais estejam atendidos. Não envia dados de produtos restritos/indeterminados.
- A validação da sacola usa a mesma decisão para o vínculo atual e continua validando publicação, preço e disponibilidade.
- Respostas são aditivas. Site-Loja 0.3.2 continua compatível quando o campo estiver ausente; quando presente, `ERP_AUTHORITATIVE` utiliza somente a decisão do ERP.

## Histórico de verificação anterior à simplificação final

Os números e limitações desta seção registram a etapa anterior. A regra vigente é a decisão acima; os resultados finais estão em `docs/ux-evolution/onda-3/hotfix-0.3.3-elegibilidade-catalogo/simplificacao-final.md`.

Executar os testes oficiais do provider do checkout Gemini numa cópia temporária do app, com dependências somente leitura referenciadas e cache Vite gravável fora do repositório Site-Loja. Não alterar arquivos, lockfile, node_modules, cache ou Git desse checkout.

### Evidências da retomada (08/12/2026)

- Backend: 52/52 testes direcionados passaram em H2 sintético (`PublicacaoProdutoLojaHttpTest`, `ValidacaoSacolaLojaHttpTest`, `CatalogoPublicoLojaServiceTest` e `ElegibilidadePublicacaoServiceTest`). A cobertura inclui publicação individual/lote, preservação de vínculo legado ativo, restrição `RESTRITO`/NCM, catálogo, sacola, despublicação e isolamento.
- Frontend ERP: `npm run build` (inclui TypeScript) aprovado; `npm run lint` sem erros, com dois avisos preexistentes em formulários financeiros; `node --test tests/minha-loja-virtual.test.mjs` aprovado, 29/29.
- Site-Loja: suíte oficial de provider/publicação/sacola/checkout executada em cópia temporária gravável, 38/38 aprovada. Os casos com estado explícito do ERP verificaram `ERP_AUTHORITATIVE` sem avaliar o fallback. O repositório original permaneceu intacto.
- OpenSpec strict: válido após a revisão.
- A validação integrada do contrato está comprovada por testes de API backend e pela suíte de contrato do Site-Loja, mas não foi executado um par de servidores backend/frontend conectado por HTTP nesta retomada.
- PostgreSQL 17.6: pendente. O daemon Docker local não está disponível (pipe `dockerDesktopLinuxEngine` ausente), WSL retorna `E_ACCESSDENIED`, e a instalação local encontrada é PostgreSQL 18. Os 52 testes H2 não substituem esse gate. Nenhuma migration foi criada ou alterada; V83 permanece intacta.

### Transição legada esperada

O snapshot já conhecido dos 28 vínculos ativos não contém sinais estruturados para separar os casos concretos sinalizados dos produtos comuns. A regra vigente não usa o vínculo como aprovação regulatória. Essa limitação exige tratamento operacional direcionado dos casos concretos antes de disponibilizá-los, conforme a seção Transição e dados legados; não há revisão generalizada nem consulta produtiva nova nesta implementação.

## Riscos e rollback

- Produtos sem autorização ativa e sem decisão explícita permanecem fora do catálogo até a ação normal de publicação.
- RESTRITO e NCM coberto sempre prevalecem e podem remover um vínculo do catálogo.
- Rollback de aplicação não requer downgrade de banco; Flyway permanece em V83.
