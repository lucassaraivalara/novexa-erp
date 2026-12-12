# Release candidate 0.5.0

## Estado

Release proposta `0.5.0`; candidata `0.5.0-rc.1`, branch isolada `release/0.5.0`, baseada no `main` remoto confirmado em `eff40463`. A release publicada mais recente continua 0.4.1. Esta candidata não foi enviada, integrada à `main`, promovida na Vercel ou aplicada em produção.

O ERP e o Site-Loja têm repositórios e commits separados. O contrato público da galeria é aditivo: listas legadas continuam usando a imagem principal, e o Site-Loja consulta complementares ao abrir o detalhe do produto.

## Escopo

| Demanda | Conteúdo da candidata |
|---|---|
| PROD-IMG-001 | Galeria de até três imagens no produto mestre, migration V86 e consulta pública sob demanda |
| PROD-IMG-002 | Isolamento, consistência concorrente, expiração/cache e retirada emergencial conforme PO-IMG-01 a PO-IMG-07 |
| INT-IMG-001 | Composição ERP, reserva formal candidata V86 e qualificação local; OCI real permanece pendente |
| UX-LOJA-001 | Edição contextual pelo cadastro mestre com restauração de loja, filtros, página e foco; falha da unidade ausente corrigida |
| SITE-IMG-001 | Galeria consultada no detalhe do Site-Loja pelo contrato público ERP |

Funcionalidades e regras fora desses cinco itens ficam excluídas. Esta composição não altera publicação automática, elegibilidade comercial, estoque, pedidos, pagamento ou vendas.

## Proveniência e validação da candidata

- ERP: branch `release/0.5.0`, baseada na `main` remota `eff40463bd1c847010504de8b92959b228b4d77a`; integração de galeria `e9f3ac05` e UX `6ccfcdb7` já compõem o merge local `5453e0ae`.
- Site-Loja: repositório separado, branch local `release/0.5.0`, base `1d3cdf3`, consumidor `773fe4b9f079da3f972b0f324e30f9b100e478f5`. O Vercel atual é CLI/manual e não expõe SHA do deployment.
- Backend: `mvn -DskipTests package` gerou `novexa-api-0.5.0-rc.1.jar`; 55 testes focados passaram sem falhas, com dois testes de PostgreSQL condicionados ao serviço isolado não disponível nesta execução.
- ERP: build Vite/TypeScript passou; `npm test` concluiu 864 casos (857 passaram, 2 falharam e 5 foram pulados). As duas falhas conhecidas de `produto-fornecedor.test.mjs` (rótulo de saldo desatualizado e timeout responsivo) são as falhas de baseline já documentadas em `eff40463`, fora das demandas desta release. O teste de Minha Loja afetado pela mudança do `aria-label` foi atualizado e passou isoladamente. Playwright da galeria passou 9/9; UX-LOJA-001 passou 3/3.
- Site-Loja: os dois TypeScript checks e build Vite passaram; provider 3/3 e Playwright 4/4 passaram com mocks, incluindo viewport móvel 390 px, teclado, ETag, fallback e renovação de URL expirada.
- OpenSpec estrito válido nas cinco changes ERP (`prod-img-001`, `prod-img-002-galeria-seguranca`, `int-img-001-integration-qualification`, `ux-loja-001`, `site-img-001`) e em `site-img-001` no repositório Site-Loja.
- Foram reutilizadas as evidências aprovadas de concorrência V86 em PostgreSQL 17.6 (5/5 em duas execuções) e do JAR exato 0.4.1 sobre schema V86 sintético. Elas não substituem a homologação OCI/rollback com bytes reais.

## Ordem de publicação

1. Confirmar acesso/metadados atuais do backend e banco, autorização final do PO, janela, backup recente e restauração integral em clone isolado.
2. Publicar o backend compatível com o schema V86; confirmar Flyway V86, readiness e contratos legados. A migration é aditiva e permanece reservada à candidata.
3. Promover o frontend ERP depois da prontidão do backend.
4. Publicar o Site-Loja por último, depois de confirmar o endpoint aditivo e o detalhe do produto. A Vercel atual recebe o Site via CLI, sem SHA de Git nos metadados; registrar o commit e o artefato local desta candidata no manifesto.

## Backup e rollback

- Tirar backup novo imediatamente antes da publicação, registrar tamanho/SHA e confirmar sua restauração integral em clone isolado PostgreSQL 17.6. Não reutilizar como preflight o backup da release 0.4.1.
- Na VM Oracle autorizada, conferir que o gerenciador homologado está presente e executar `sudo -n /usr/local/sbin/novexa-postgres-backup --no-prune`. Exigir no log `retencao=disabled removidos=0`; identificar o novo `.dump` pela saída, verificar SHA-256/sidecar e `pg_restore --list`. Se o comando, host ou log divergirem, parar sem criar procedimento alternativo sobre produção.
- Restaurar esse arquivo somente no clone isolado PostgreSQL 17.6 com `pg_restore --exit-on-error --single-transaction`; conferir zero erros, FKs/índices válidos, os 77 checksums aplicados até V85 e readiness do backend 0.4.1 antes de ensaiar V86. Registrar o caminho, tamanho e SHA apenas no manifesto de release; não copiar dump ou metadados de clientes.
- Em rollback, reverter Site-Loja, depois o frontend ERP e por último o backend. Congelar escritas da galeria; confirmar fila de limpeza vazia e impedir exclusão de objetos/versões antes de iniciar o artefato exato 0.4.1.
- Manter V86 e todos os objetos. Não executar downgrade, `repair`, `clean` ou restore automático do banco. Reconciliar `imagem_path`, referências complementares, bytes e fila antes de reativar a candidata e liberar exclusões.
- O artefato JAR 0.4.1 com SHA-256 conferido e o procedimento OCI estão descritos em [homologação isolada e rollback](HOMOLOGACAO_OCI_0.5.0.md). Compatibilidade sintética de schema/referências não substitui o ensaio operacional com bytes OCI.

## Smoke tests pós-publicação

Após a publicação autorizada, limitar o smoke em produção a health/readiness, alias Vercel e GETs públicos não mutáveis usando referência pública já existente e aprovada pelo PO. Não criar fixtures nem gravar dados. Validar upload, substituição, exclusão, expiração e isolamento com dados sintéticos somente no OCI isolado; não criar venda, receber pagamento ou movimentar estoque em produção.

## GO / NO-GO

GO exige: commits e hashes finais no manifesto; build backend/ERP/Site e testes focados/regressões verdes; Playwright e OpenSpec estrito válidos; V86 sem conflito e validada em PostgreSQL 17.6; consulta live de produção e baseline Flyway; homologação OCI isolada de upload/leitura/substituição/exclusão e tenant/loja; rollback operacional com byte preservation e controle da limpeza; backup restaurado; compatibilidade ERP/Site; aprovação final específica do PO.

NO-GO enquanto qualquer requisito acima faltar. Na preparação desta candidata, OCI isolado e rollback com bytes reais não estão disponíveis, a produção Oracle/PostgreSQL não foi reconfirmada ao vivo e a autorização final do PO ainda não foi dada. Nenhum teste foi executado em recurso produtivo e nenhum recurso faturável foi provisionado.
