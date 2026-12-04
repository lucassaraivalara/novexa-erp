# Etapa 06.2 — Consolidação da Onda 2 com V83

**Data de execução:** 03–04/12/2026
**Worktree:** `integration`
**Branch candidata:** `feat/ux-wave2`
**Responsável:** Codex 02 — coordenação técnica

## 1. Resumo executivo

A release V83 foi incorporada localmente à candidata da Onda 2 em merge rastreável, sem conflitos. A migration V83 está aplicada no PostgreSQL sintético de integração, a conversão de um produto existente para Kit/Combo foi validada pelo navegador com salvamento e reabertura do cadastro, e o smoke autenticado passou.

A homologação final frontend passou com **839 testes: 835 aprovados, zero reprovados e 4 ignorados**. Build, TypeScript, lint, testes backend direcionados em H2 e PostgreSQL, isolamento de produto e preservação de TEC-013 passaram. Não houve alteração de regras de negócio, permissões, contratos REST ou migrations; a migration V83 incorporada é a publicada pelo hotfix.

**GO técnico para inspeção local da candidata integrada. NO-GO para promover a baseline da Onda 2** até a aprovação visual do proprietário e a decisão de produto da TASK-UX-09. Nenhuma mudança foi publicada; a branch está somente local. A Onda 3 não foi iniciada.

## 2. Preflight, ancestralidade e integração

`git fetch origin` confirmou `origin/main` e `origin/release/0.2.0-v83` em `fb9ea28481ed1a8a7c524dea58ab2ab3bee0541d`. O commit funcional `220583fe5115ea798915d5b29a774b948ce91d3d` é ancestral dessa release. A candidata estava em `91dec64102d8c6e659bf356cf2c5f6c9b47ff884`; o ancestral comum era `ce74133dacef2cc3b2614a586c2dd82d0264d891`, com 32 commits exclusivos da candidata e 4 da release.

Antes do merge foram criadas referências locais de recuperação:

- `refs/backups/coord-06.2/feat-ux-wave2-before-v83` → `91dec64102d8c6e659bf356cf2c5f6c9b47ff884`.
- `refs/backups/coord-06.2/ux-05.4` → `2905cfc1ccb8a6248e498e2b90bf6c801c5cc06a`.
- `refs/backups/coord-06.2/origin-main-before-fetch` e `refs/backups/coord-06.2/v83-release` → `fb9ea28481ed1a8a7c524dea58ab2ab3bee0541d`.
- `refs/backups/coord-06.2/v83-kit-hotfix` → `220583fe5115ea798915d5b29a774b948ce91d3d`.

O merge autorizado `git merge --no-ff origin/main` resultou no commit **`e814699606bde3b567e320ddfbec64246b901688`**, pais `91dec641...` e `fb9ea284...`. Não houve conflito textual ou de caminho; os conjuntos de arquivos modificados pela candidata e V83 não se sobrepunham. Não foi repetido commit já presente. O merge incluiu 39 arquivos; a referência estável `integration/ux-evolution` e `refs/baselines/ux-05.4` permanecem em `2905cfc1ccb8a6248e498e2b90bf6c801c5cc06a`.

**Resolução de conflitos:** nenhuma necessária. A implementação Kit/Combo e os testes V83 foram adicionados sem sobrescrever AppTable, correções anteriores, financeiro ou controles da Onda 2. Nenhuma worktree de agente foi alterada. `feat/ux-operator-auth` permaneceu fora da integração.

## 3. V83, ambiente e operação sintética

- Migration preservada: [`V83__flexibilizacao_conversao_kit_combo.sql`](../../backend/novexa-api/src/main/resources/db/migration/V83__flexibilizacao_conversao_kit_combo.sql). No banco candidato consta versão 83, checksum `1768329388`, sucesso `true`; a V82 permanece registrada com seu checksum anterior.
- Especificação permanente preservada: [`produto-kit-combo-conversao`](../../openspec/specs/produto-kit-combo-conversao/spec.md).
- Change arquivada preservada: [`2026-12-03-fix-kit-combo-existing-product`](../../openspec/changes/archive/2026-12-03-fix-kit-combo-existing-product/).
- Não foi reintroduzida imutabilidade da conversão simples → Kit/Combo. A conversão inversa continua conforme a especificação arquivada. Estoque físico residual permanece independente da disponibilidade virtual; histórico, auditoria e isolamento multiempresa são mantidos.
- O runner oficial continua chamando o banco local `novexa_ux_evolution_v82` por seu identificador físico histórico. Esse nome não significa que o schema esteja na V82: o Flyway local está na V83. Preservaram-se os dados sintéticos; contagem conferida após o smoke: 10 produtos, 6 vendas, 2 usuários. O smoke acrescentou um produto sintético; não houve criação de usuário.
- Conversão pelo navegador no produto sintético ID 10: edição → Kit/Combo → inclusão do componente sintético “Cafe torrado 500 g” → salvar → reabrir. PUT retornou HTTP 200; o registro reaberto mostrou Kit/Combo, componente e versão de composição, mantendo saldo físico residual de 5 unidades. Sem erros de página.
- Evidência nova: [cadastro Kit/Combo reaberto](./etapa-06.2-evidencias/kit-combo-conversao-reaberto-1366-20261203-232528.png).
- Smoke autenticado `npm run test:e2e`: **1 teste aprovado**, login, produto, estoque e caixa sintéticos. As variáveis não estavam no ambiente do processo porque o arquivo sintético oficial não é carregado automaticamente; as credenciais existentes foram lidas localmente, usadas apenas em memória e não registradas. Nenhum usuário produtivo foi usado.
- Frontend e backend candidatos responderam HTTP 200 em `127.0.0.1:5173` e `127.0.0.1:8080`. Ambos permanecem disponíveis para inspeção. O cluster descartável dos testes PostgreSQL já está parado; seu diretório temporário foi preservado.
- Nenhum acesso operacional à produção ocorreu. O estado real do deployment não foi verificado nesta etapa; os refs Git da release não são prova de runtime implantado.

## 4. Matriz da Onda 2 — TASK-UX-07 a TASK-UX-11

| Tarefa e objetivo original | Implementação efetiva / arquivos principais | Problema tratado e evidência | Testes | Estado e pendências |
|---|---|---|---|---|
| **07 — PDV e caixa:** feedback operacional, situação de caixa e atalhos; avaliar forma de pagamento sem inventar regra | Orientação quando todos os caixas ativos já têm sessão; atualização do resumo do AppHeader após abrir/fechar caixa. `frontend/src/pages/Financeiro/AberturaCaixaDialog.tsx`, `frontend/src/pages/Financeiro/Caixa.tsx`, `frontend/src/pages/Vendas/SessaoCaixaPDVDialog.tsx` | Estado de caixa mais claro; smoke autenticado e screenshots anteriores em [`onda-2-evidencias`](./onda-2-evidencias/) | Casos `caixa-abertura`, `pdv-buscas`; suíte integral aprovada | **PASS COM RESSALVAS.** Ordem e pré-seleção de pagamentos não mudaram; decisão de produto ainda necessária. Sem reformulação do PDV. |
| **08 — AppTable 2.0:** hierarquia, ações acessíveis, densidade, responsividade, teclado, ordenação/paginação/seleção e estados | Evolução aditiva e retrocompatível de `frontend/src/components/ui/AppTable.tsx`; adoção incremental em listas administrativas e financeiras | Ações sticky acessíveis, cards em painéis estreitos, estados de erro/loading/vazio e seleção; filtros, APIs remotas, sort e paginação preservados. Screenshots finais de pagar, receber, contas financeiras e usuários em [`onda-2-evidencias`](./onda-2-evidencias/) | `app-table.test.mjs`, testes de listagens e suíte integral final; cenários densos 1366, 1920 e 390 px em temas claro/escuro | **PASS COM RESSALVAS.** Sem biblioteca nova ou migração indiscriminada. `DetailDrawer`, `ConfirmDialog` e `CampoDataPtBr` não foram entregues nesta tarefa ampla e continuam fora do escopo efetivamente implementado. |
| **09 — OPERADOR e controle de acesso:** investigar autorização sem criar regra | Nenhuma mudança de aplicação, JWT ou política. Relatório de referência: `etapa-06.1A-controle-acesso-operador.md` na worktree Codex, consultado somente para leitura | Auditoria não comprovou violação de regra documentada que permita restrições novas | 315 testes da auditoria anterior; suíte final preservou os comportamentos atuais | **BLOCKED POR DECISÃO DE PRODUTO.** Decisões pendentes e estado atual constam exclusivamente na seção 5 abaixo. |
| **10 — Financeiro:** legibilidade, ações visíveis, alinhamento, status e telas adaptáveis sem alterar cálculos | `frontend/src/pages/Financeiro/ContasPagar.tsx`, `ContasReceber.tsx`, `ContasFinanceiras.tsx`, `DadosBancarios.tsx`, `FormasPagamento.tsx`, `Recebiveis.tsx`; usa AppTable compartilhada | Redução de cortes, valores/status legíveis e ações utilizáveis em telas estreitas. Evidências antes/depois disponíveis na pasta Onda 2 | Testes financeiros dirigidos; TEC-013; suíte final integral | **PASS COM RESSALVAS.** Nenhum cálculo, taxa, contrato REST, liquidação, baixa ou estorno alterado. Aprofundamento financeiro continua na Onda 3. |
| **11 — Configurações:** rótulos, consistência, legibilidade, cortes e responsividade | `frontend/src/pages/Empresa.tsx`, `Usuarios.tsx`, `Financeiro/FormasPagamento.tsx`, `Financeiro/DadosBancarios.tsx`; página raiz Configurações não precisou mudança | Textos em pt-BR, CPF formatado, filtros/ações organizados e aba bancária persistida na URL. Screenshots de empresas/usuários/formas/dados bancários existentes | Testes de usuários, formulários, tabs/URL e suíte final integral | **PASS COM RESSALVAS.** CPF usado no bloqueio visual de ação não foi removido, pois não há sinal server-side aprovado. Nenhum parâmetro, valor padrão ou permissão mudou. |

### Decisões de produto ainda necessárias para TASK-UX-09

As permissões atuais foram preservadas. ADMIN, GERENTE (alias legado GESTOR) e OPERADOR (alias legado USUARIO) continuam como implementados. O backend ainda permite que qualquer autenticado do mesmo tenant leia o resumo do Dashboard — incluindo indicadores de vendas/estoque/clientes e valores de todas as sessões abertas. Financeiro e operações comuns permanecem em geral disponíveis a usuários autenticados; liquidação, cancelamento e estorno seguem protegidos para ADMIN/GERENTE onde já havia essa regra. Análises de vendas e administração de usuários permanecem restritas conforme o código atual. OPERADOR abre/fecha a própria sessão; ações sobre sessões alheias têm restrições existentes. Nenhum desses fatos foi convertido em nova regra nesta etapa.

O proprietário precisa decidir:

1. **Dashboard OPERADOR:** mostrar os mesmos indicadores e totais de todas as sessões; ocultar indicadores gerenciais/financeiros; ou limitar o resumo à sessão própria. Recomendação: definir dados operacionais mínimos e aplicar escopo no servidor.
2. **Financeiro:** quais perfis podem listar, consultar detalhes, criar/editar, baixar/liquidar, cancelar e estornar títulos, contas, movimentações e recebíveis. Recomendação: aprovar matriz por ação e manter liquidação/cancelamento/estorno como ações separadas de leitura.
3. **Consulta de vendas:** OPERADOR consulta vendas próprias/da sessão ou todas as vendas da empresa? A análise gerencial continua ADMIN/GERENTE conforme a regra existente.
4. **Caixas e sessões alheias:** criação/manutenção de caixa, leitura de sessões de outros operadores e encerramento por terceiro. Recomendação: confirmar explicitamente o escopo “própria sessão” e exceções de gestão.
5. **Produtos e estoque:** perfis autorizados a criar/editar catálogo, imagens, entradas e ajustes individuais; ajuste em lote permanece atualmente protegido para ADMIN.
6. **Configurações:** quem pode ler/alterar dados da empresa e bancários; separar da configuração de meios de pagamento, que já possui proteção ADMIN/GERENTE.
7. **Modelo de concessão:** matriz fixa por perfil ou permissões personalizáveis por usuário.

Nenhuma alternativa foi implementada. Ocultar menu não substitui autorização no backend.

## 5. Validação e evidências

| Validação | Resultado |
|---|---|
| Suíte integral frontend final `npm test` | **839 total; 835 PASS; 0 FAIL; 4 SKIP; exit 0.** Reporter: 886.092 ms (14m46s); tempo de parede: 905 s (15m05s). `pretest` executou build e TypeScript. |
| Build / TypeScript | **PASS.** `tsc -b`; Vite transformou 1.892 módulos e concluiu build em 677 ms. |
| Lint | **PASS COM RESSALVAS:** 0 erros e 2 avisos React Hook Form preexistentes (`ConfiguracaoFormaPagamentoForm.tsx:104`, `ContaBancariaForm.tsx:53`). |
| Frontend direcionado após merge | **220/220 PASS**, 0 falhas/skip, incluindo produto/Kit, estoque, AppTable, caixa/PDV, financeiro e TEC-013. |
| Backend H2 direcionado | **198 testes; 0 falhas; 2 ignorados** (`KitProdutoHttpTest` + `DevolucaoVendaServiceTest`). |
| Backend PostgreSQL descartável | **184 testes; 0 falhas; 2 ignorados.** Migration V1–V83 aplicada no schema de teste e V83 validada. |
| Isolamento multiempresa produto | **41/41 PASS** (`ProdutoIsolamentoTest`). |
| Smoke autenticado real | **1/1 PASS** em ambiente local; nenhum gateway externo usado. |
| Conversão Kit/Combo pelo navegador | **PASS:** gravação HTTP 200 e reabertura com composição e saldo físico residual; 0 erros de página. |
| TEC-013 | **PASS**, parser e regressão monetária incluídos no recorte 220/220 e na suíte integral. |

### Metodologias, skills e ferramentas aplicadas

| Recurso | Aplicação nesta etapa |
|---|---|
| `minimal-work` | Leitura e uso do escopo mínimo; merge, um ajuste de sincronização no teste e documentação da coordenação, sem refatoração da aplicação. |
| OpenSpec | Especificação permanente Kit/Combo e change arquivada consultadas antes/depois da incorporação; migration e arquivos foram conferidos na candidata. |
| `webapp-testing` / Playwright | Smoke autenticado, fluxo real de conversão no navegador, salvamento, reabertura e captura da evidência local. |
| Testes backend / PostgreSQL | Maven direcionado em H2, cluster PostgreSQL isolado para Kit/Combo e isolamento multiempresa de produto. |
| Git | Fetch somente para atualizar refs locais, inspeção de merge-base/log/diffs, refs de recuperação e merge `--no-ff`; sem push. |
| `agent-browser` / `computer-use` | Não utilizados: o fluxo local foi coberto com Playwright, sem necessidade de automação adicional. |
| Skills de redesign frontend | Não aplicadas: nenhuma interface ou regra da candidata foi redesenhada nesta consolidação. |

Os quatro skips integrais são evidências visuais extensas (formulários), integração HTTP real de produto em PostgreSQL descartável, evidência ampla de layout e fluxo autenticado navegador→HTTP→PostgreSQL→caixa→redefinição→login. Os fluxos críticos correspondentes tiveram cobertura suplementar apropriada nesta etapa: smoke autenticado 1/1, conversão Kit/Combo no navegador e testes PostgreSQL direcionados; os skips não foram removidos nem tratados como aprovados.

O teste da suíte integral inicial que falhou foi `consulta paginada, busca, situação e ordenação são remotas e levam autenticação`: sob concorrência, a expectativa da linha não sincronizava a requisição. O teste direcionado isolado passou. A correção acrescentou uma espera explícita pelo parâmetro remoto `page=1` antes de verificar “Grupo 26”, sem relaxar a expectativa nem alterar a aplicação. O caso passou na suíte integral final. Nenhuma assertion funcional foi removida ou cobertura reduzida.

O cluster PostgreSQL local de testes era PostgreSQL 18.6, enquanto o Flyway 11.7.2 avisa suporte validado até PostgreSQL 17; a evidência da release V83 anterior usou PostgreSQL 17.6. O resultado de teste é positivo, com essa ressalva de versão. Dois cenários de lock concorrente permanecem ignorados na classe PostgreSQL, conforme a justificativa já presente nos testes.

## 6. Roteiro curto de aprovação visual do proprietário

Reutilizar as capturas em [`onda-2-evidencias`](./onda-2-evidencias/) e a captura de conversão V83 nesta pasta. Usar somente dados sintéticos e não salvar operações durante a inspeção.

| Tela | Menu de acesso | O que mudou | Observar | Resultado esperado |
|---|---|---|---|---|
| Frente de caixa | **Vendas → PDV** | Estado do caixa no cabeçalho e orientação quando todos os caixas estão ocupados | Admin/Operador, desktop e 390×844; confirmar que atalhos e fluxo continuam acessíveis | Estado acompanha abertura/fechamento e a orientação explica o próximo passo; nenhuma forma de pagamento vem pré-selecionada por nova regra. |
| Produtos / AppTable | **Cadastros → Produtos** | Ações fixas nomeadas e lista adaptável a cartões quando o painel é estreito | Desktop 1366×768 e mobile 390×844; filtros, ordenação e paginação | Ações são encontráveis e acessíveis; mobile mostra campos prioritários sem cortar dados; controles de consulta continuam funcionando. |
| Contas a Pagar | **Financeiro → Contas a Pagar** | Hierarquia, status/valores e ações sem cortes | Claro/escuro e 1366×768/390×844, comparando screenshots `onda2-final-pagar-*` | Valores e ações permanecem legíveis; lista vira cartões quando necessário. |
| Contas a Receber | **Financeiro → Contas a Receber** | Hierarquia financeira e apresentação responsiva | Claro/escuro, desktop/mobile; conferir status e valores | Sem corte de conteúdo, ações visíveis e dados/status coerentes. |
| Contas Financeiras / TEC-013 | **Financeiro → Contas Financeiras** | Alinhamento e leitura monetária | Inspecionar formulário/valores sintéticos usando formato `1.234,56`; não gravar durante a revisão | Valor brasileiro é interpretado como 1234,56, sem deslocar casas decimais. |
| Usuários / Empresas | **Configurações → Usuários** e **Configurações → Empresas** | Filtros, CPF formatado, ações e adaptação mobile | Claro/escuro, 1366×768/390×844; reutilizar screenshots existentes | Conteúdo e ações não cortam; formatação mantém dados legíveis; direitos atuais não mudam. |
| Formas de pagamento / Dados bancários | **Financeiro → Formas de Pagamento** e **Financeiro → Dados Bancários** | Consistência de filtros/tabs; aba bancária refletida na URL | Alternar abas e redimensionar para mobile sem salvar alterações | Aba e consulta são preservadas na URL; conteúdo e ações permanecem utilizáveis. |
| Kit/Combo V83 | **Cadastros → Produtos** → pesquisar produto sintético ID 10 → **Editar** | Conversão de item existente para Kit/Combo, mantendo histórico e saldo físico residual | Cadastro já convertido: observar 5 unidades físicas, componente “Cafe torrado 500 g” e versão de composição ao reabrir. Não converter novamente. | Tipo Kit/Combo e composição permanecem gravados após reabertura; estoque residual continua visível. |

## 7. Vulnerabilidades, segurança e limitações

- Consulta controlada ao registry NPM não obteve advisories devido à indisponibilidade/conectividade do registry; diagnóstico permanece **inconclusivo**. Nenhuma dependência foi atualizada e `npm audit fix` não foi executado.
- Risco arquitetural de JWT em `localStorage` permanece registrado; nenhuma migração foi iniciada.
- Permissões OPERADOR aguardam decisões listadas acima; não foram ampliadas nem reduzidas.
- Frontend efetivamente implantado e runtime de produção não foram confirmados nesta etapa. Não houve acesso à produção.
- Runner local mantém nome histórico de banco `_v82`, embora o Flyway desse banco esteja em V83.
- Os quatro skips permanecem declarados; validação local não substitui homologação de release nem decisão do proprietário.

## 8. Estado final e recomendação

- Branch candidata local: `feat/ux-wave2`; merge V83 em `e814699606bde3b567e320ddfbec64246b901688`.
- Referência estável `integration/ux-evolution` e `refs/baselines/ux-05.4`: `2905cfc1ccb8a6248e498e2b90bf6c801c5cc06a`, inalterada.
- Código V83, especificação OpenSpec e change arquivada preservados; correção TEC-013 preservada.
- Sem conflitos de merge, sem alterações em outros worktrees, sem push/deploy, sem mudança na `main` e sem produção acessada.
- Serviços candidatos 5173/8080 ativos para inspeção. Banco sintético local preservado em V83. Cluster temporário PG de teste encerrado sem apagar seu diretório.
- Smoke, browser Kit/Combo e gates automatizados aprovados, com quatro skips explicitados.

**Recomendação: GO técnico para inspeção da versão candidata local; NO-GO para promoção definitiva de baseline** até aprovação visual expressa do proprietário e decisão de produto para TASK-UX-09. Não iniciar Onda 3.

## Adendo — decisão do proprietário na Etapa 06.3 (04/12/2026)

O proprietário determinou **DEFERRED / FROZEN** para TASK-UX-09 porque o cliente atual utiliza o ERP com um único usuário, o próprio proprietário. A evolução de permissões deixa de ser bloqueador de produto para encerrar a Onda 2 e permanece no backlog futuro sem prazo ou onda definidos. As permissões atuais, exposições e riscos documentados na auditoria 06.1A não foram alterados; relatórios, propostas e evidências originais permanecem preservados.

Esta decisão supersede somente a pendência de decisão de produto mencionada no relatório original. A Onda 2 continua aguardando a aprovação visual do proprietário; a baseline não foi promovida. Nenhum código, banco ou teste foi alterado/executado. A Onda 3 não foi iniciada.

## Adendo final — aprovação visual e encerramento (Etapa 06.5, 04/12/2026)

O proprietário aprovou visual e operacionalmente a candidata, incluindo as miniaturas da busca avançada do PDV. As correções locais da Etapa 06.4 foram registradas no commit `12cd9b7a`; fechamento sintético autenticado pela interface passou com dinheiro R$ 48,50, PIX R$ 25,00, diferença zero e R$ 48,50 confirmados na conta COFRE. A sessão alvo aparece encerrada.

A suíte final foi 841 testes (837 aprovados, 0 falhas, 4 ignorados); build/TypeScript passaram; lint terminou sem erros e com dois avisos preexistentes. A baseline local 06.5 foi estabelecida no commit de código validado; 05.4 permanece preservada. Consulte o [relatório Etapa 06.5](./etapa-06.5-encerramento-onda2.md) para os detalhes, pendências técnicas e roadmap. Nenhuma publicação ocorreu e a Onda 3 não foi iniciada.
