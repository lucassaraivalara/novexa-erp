# Etapa 04.2 — Saneamento técnico e preparação da qualidade

- **Data:** 2026-12-02
- **Worktree:** `codex`
- **Branch:** `feat/ux-development`
- **Baseline autorizado:** `b0c2d01a`
- **HEAD antes da etapa:** `d3168442`
- **Ambiente:** banco sintético `novexa_ux_codex_v82`, frontend `5174`, backend `8081`.

## Commits locais

- `fdc46a39` — `test(ux): isolate frontend test runner by worktree`
- `37b00d18` — `test(ux): align frontend regression fixtures`

## Resultado

O runner de testes agora usa um diretório temporário próprio por execução, cache Vite particionado por processo e concorrência limitada a dois arquivos. Os alvos E2E usam portas por worktree e um override explícito validado; o smoke usa os nomes acessíveis atuais. Corrigi fixtures e asserções que estavam fora dos contratos existentes e preparei diretórios de evidência antes de gravar.

Nenhum arquivo em `frontend/src`, regras de negócio, contrato REST, migration ou dependência foi alterado. O defeito financeiro TEC-013 permanece sem correção e mantém a suíte integral reprovada por uma falha confirmada da aplicação.

## Achados técnicos e classificação

As gravidades e prioridades abaixo conservam o contexto de risco da Etapa 03.3. “Confirmado” descreve a evidência observada; hipótese de impacto em escala não foi tratada como defeito reproduzido.

| ID | Estado nesta etapa | Domínio | Gravidade | Impacto | Esforço | Risco de regressão | Prioridade |
|---|---|---|---|---|---|---|---|
| TEC-001 | Permanece confirmado | Segurança de sessão | Média | Alto | Alto | Alto | P1 |
| TEC-006 | Medido novamente; sem mudança de código | Performance de bundle | Média | Médio/alto | Médio/alto | Médio | P2 |
| TEC-007 | Resolvido; smoke E2E passou | Automação E2E | Média | Médio | Baixo | Baixo | P1 |
| TEC-008 | Mitigado na infraestrutura; nenhuma colisão Vite observada na execução final | Runner/cache/evidências | Média | Alto | Médio | Médio | P1 |
| TEC-009 | Inconclusivo; registry indisponível | Cadeia de dependências | Indeterminada | Alto potencial | Baixo para reexecutar | Baixo | P1 |
| TEC-012 | Resolvido; fixtures e contratos dos testes alinhados | Testes frontend | Média | Médio/alto | Baixo | Baixo | P1 |
| TEC-013 | Confirmado; não corrigido por restrição de escopo | Financeiro/moeda | Média | Médio | Baixo | Médio | P1 |

TEC-002 a TEC-005 e TEC-010 não foram reabertos nesta etapa. Permanecem conforme o relatório técnico 03.3: tokens de layout vinculados ao tema padrão, superfície extensa de `AppTable`, `ProdutoForm` e PDV, e hipótese de composição de roteamento sem falha reproduzida.

### Evidências por achado

- **TEC-007 — smoke:** `frontend/e2e/smoke.spec.mjs` busca o botão `Acessar`, usa nomes acessíveis exatos para produto e preço, navega pela aba “Preços e estoque” e usa os rótulos atuais das operações de estoque. Execução oficial: **1 passou**, em 17,1 s.
- **TEC-008 — isolamento:** `frontend/scripts/run-tests.mjs` ordena os arquivos, cria cache efêmero com `mkdtemp`, executa Node Test com `--test-concurrency=2` e remove somente o diretório temporário criado pela própria execução. `frontend/vite.config.ts` particiona o cache configurado por `process.pid` e desliga HMR nos servidores Vite de teste. Fixtures que precisam de porta dinâmica continuam usando porta `0`.
- **TEC-008 — alvos:** `frontend/scripts/e2e-target.mjs` mapeia integração/Codex/Argon/Copilot para `5173/5174/5175/5176`. Worktrees desconhecidas falham sem `E2E_BASE_URL`; overrides aceitam somente HTTP(S). Três testes verificam o mapeamento e a validação. A configuração não inicializa o servidor: o runner oficial continua sendo responsável por isso.
- **TEC-008 — evidências:** `frontend/tests/rotas-lazy.test.mjs` cria `docs/audits/assets/sprint20h` antes de gravar JSON. O teste opcional de recuperação usa porta de fixture dinâmica em vez de um alvo compartilhado.
- **TEC-012 — fixtures/asserções:** foram atualizados seletores de login, cadastro de produto, tabs e ações do estoque; mocks da Central de Vendas, financeiro e PDV acompanham os endpoints/estados atualmente chamados; unidades usadas em testes fracionários são `KG`; o teste de redefinição usa senha que cumpre o mínimo real de 15 caracteres. A navegação “Contas e saldos” continua distinta do título interno “Contas Financeiras”; os testes agora validam cada contexto em separado.
- **TEC-013 — defeito comprovado:** `frontend/src/pages/Financeiro/ContaFinanceiraDrawer.tsx:44` normaliza apenas a vírgula decimal (`Number(saldoInicial.replace(",", "."))`). O placeholder do campo admite `1.234,56`, mas esse valor vira `NaN` e a tela apresenta a validação de saldo inválido; a requisição de criação não é enviada. A falha do teste em `frontend/tests/formularios-completos.test.mjs:86` reproduziu o caso. Não alterei a aplicação; a correção requer aprovação posterior.

## Comparativo dos testes

| Execução | Testes | Passaram | Falharam | Ignorados | Cancelados | Resultado |
|---|---:|---:|---:|---:|---:|---|
| Baseline da etapa, após isolamento inicial e antes de atualizar fixtures | 829 | 777 | 48 | 4 | 0 | Reprovado; falhas de fixture/expectativa ainda misturadas às de produto |
| Suíte completa após as correções, antes do último ajuste de fixture do PDV | 830 | 824 | 2 | 4 | 0 | Reprovado: TEC-013 e agregação do arquivo do PDV por mock sem resposta para saldo de crédito |
| Reexecução isolada de `pdv-buscas.test.mjs` após corrigir o mock | 80 | 80 | 0 | 0 | 0 | Aprovado |
| Resultado reconciliado, sem afirmar uma segunda suíte integral | 829 | 824 | 1 | 4 | 0 | Reprovado somente por TEC-013 |
| `npm run test:e2e` no runner oficial | 1 | 1 | 0 | 0 | 0 | Aprovado; smoke concluiu login, produto e percurso de estoque |

A contagem reconciliada remove a falha agregadora do arquivo PDV, confirmada como fixture incompleta e coberta pela reexecução isolada de 80/80. A suíte inteira **não foi executada novamente** depois desse ajuste. Quatro testes condicionais foram ignorados conforme seus guards existentes; não foram desabilitados nesta etapa. Não houve cancelamentos nem TODOs. O baseline 03.3 não fornecia contagem agregada confiável de cobertura; o projeto ainda não gera percentual de linhas/branches.

### Verificações de qualidade

- `npm test`: executou `pretest` e aprovou `tsc -b && vite build`; o build transformou **1.818 módulos**.
- `npm run lint`: exit 0, **0 erros e 2 avisos** preexistentes de `react-hooks/incompatible-library` para `watch()` do React Hook Form em `ConfiguracaoFormaPagamentoForm.tsx:104` e `ContaBancariaForm.tsx:53`. Nenhum timeout global foi aumentado.
- Smoke Playwright: seletor de login corrigido e fluxo passou. Os demais E2E ficam vinculados ao runner oficial e às portas da worktree.
- A suíte extensa durou **825,7 s** na execução integral; os casos de densidade/layout em viewport ocupam a maior parte do tempo. O limite de concorrência foi mantido em dois para reduzir competição de CPU e cache.

## Segurança e multiempresa

- `frontend/src/utils/auth/sessao.ts:10,37` persiste e lê o objeto de sessão, incluindo JWT, em `localStorage` sob `novexa-auth`. O bearer é anexado em `frontend/src/services/api.ts:12-18`. JavaScript da mesma origem pode ler o token; isso aumenta o impacto potencial de XSS, mas esta etapa não encontrou nem testou uma vulnerabilidade XSS. A sessão não foi migrada.
- `api.ts` encerra a sessão apenas quando o 401 pertence ao token atual e traz desafio explícito `invalid_token`; 401/403 ordinários continuam sendo propagados à tela. `AppRoutes.tsx` protege rotas autenticadas e limita `/usuarios` a perfis gerenciais no cliente. Esses controles de interface não substituem autorização no backend.
- As chamadas e fixtures observadas enviam bearer e não permitem escolher `empresaId`; testes de services verificam a ausência desse parâmetro. Isto confirma o contrato frontend, mas não prova isolamento contra acesso cruzado entre empresas. Nenhum teste acessou produção.

## Performance

Build atual (sem alteração do bundle frente à 03.3):

| Chunk | Bruto | Gzip |
|---|---:|---:|
| Entrada `index` | 471,73 kB | 151,74 kB |
| `DashboardAnalise` | 410,31 kB | 117,01 kB |
| JavaScript emitido total, incluindo rotas lazy | 2.042.517 bytes | ~648.503 bytes |

Há code splitting por rota. `DashboardAnalise.tsx:13` importa Recharts; a associação entre a rota analítica e seu chunk grande é consistente com essa dependência, mas não foi medido o custo individual de cada pacote com sourcemap/bundle analyzer. O tamanho sozinho não demonstra lentidão percebida. Listagens consultam paginação/filtros no backend e o PDV não pré-carrega catálogos; testes cobrem debounce, cancelamento de consultas antigas e limites de carregamento. Não foi feito benchmark de listagens de alto volume, LCP/INP, rede lenta nem tamanho real de imagens.

O teste de carregamento lazy registrou, em uma única execução local com Playwright e backend sintético, primeiro estado pronto em: Dashboard **585 ms**, Produtos **534 ms**, Clientes **530 ms**, PDV **530 ms**, Caixas **574 ms**, Contas a Pagar **606 ms** e Estoque **597 ms**. Esses números incluem o ambiente de desenvolvimento/teste e não são percentis nem benchmark controlado de usuário.

Oportunidades sem efeito visual: coletar baseline por rota; usar análise de composição do bundle antes de remover bibliotecas; validar carregamento tardio dos gráficos; e medir requisições/imagens com volume representativo antes de otimizar. Nenhuma memoização especulativa foi proposta.

## Vulnerabilidades e dependências

Foi feita uma tentativa de `npm audit`; o acesso a `registry.npmjs.org` continuou indisponível. Não repeti a consulta após o bloqueio e não houve `npm audit fix`, atualização de dependência ou alteração de lockfile. Assim, não há evidência para classificar pacote, severidade, transitividade, presença em produção/desenvolvimento ou versão corrigida; “sem vulnerabilidades” não pode ser concluído.

Plano quando houver registry/mirror confiável: executar `npm audit --json` e `npm audit --omit=dev --json`; separar runtime de desenvolvimento; mapear cada advisory ao grafo/uso e exposição real; conferir peer dependencies e changelogs; propor versões mínimas corrigidas sem aplicação automática; depois validar build, lint, TypeScript, regressões e compatibilidade do lockfile. Nenhuma atualização foi feita.

## Recomendações e sequência

| Ordem | Proposta | Prioridade / impacto | Esforço / risco | Dependências |
|---:|---|---|---|---|
| 1 | Corrigir TEC-013 com parser monetário pt-BR testado (`1.234,56`, inteiros, centavos, vazio e entradas inválidas), preservando o contrato atual de criação | P1 / médio-alto | Baixo / médio | Aprovação de implementação; manter teste de formulário e contrato do service |
| 2 | Reexecutar inventário de advisories de produção e desenvolvimento e só então apresentar plano de versões | P1 / alto potencial | Baixo / baixo | Registry/mirror acessível; revisão antes de qualquer atualização |
| 3 | Manter runner e smoke como gates reproduzíveis por worktree; adicionar cobertura apenas onde o relatório visual alterar comportamento ou acessibilidade | P1 / alto | Baixo-médio / médio | Runner oficial, fixtures sintéticas e decisões 04.1/04.2 do Argon |
| 4 | Para mudanças de componentes compartilhados, fazer piloto pequeno com contratos de `AppTable`, `PageHeader`, filtros, formulários e imagens; executar testes direcionados antes da suíte | P1 / alto | Alto / alto | Direção visual aprovada e inventário dos consumidores da 03.3 |
| 5 | Após baseline de métricas, investigar chunk analítico/recharts e imagem; adotar otimização somente quando medida | P2 / médio | Médio / médio | Bundle analyzer e perfil por rota |
| 6 | Rever modelo de sessão JWT com threat model e compatibilidade backend antes de trocar armazenamento | P1 / alto | Alto / alto | Decisão de arquitetura/autenticação; análise de impacto operacional |

### Riscos de regressão

- Componentes compartilhados têm muitos consumidores; mudanças de API podem propagar falhas de navegação, tabelas, formulários e acessibilidade.
- O PDV cruza sessão de caixa, estoque, busca, rascunho e pagamento; manter fluxos com teclado, fracionamento por unidade e finalização protegidos por contratos.
- Financeiro deve preservar centavos, baixa/estorno e idempotência; TEC-013 afeta entrada, não integridade dos valores já gravados.
- Trocar armazenamento do JWT pode alterar persistência de login, logout, múltiplas abas e respostas atrasadas. Exige decisão separada.
- Stubs HTTP incompletos podem produzir rejeições tardias; ao adicionar chamada no frontend, atualizar o contrato do mock e cobrir o formato tipado da resposta.

## Worktree, serviços e limites

O runner oficial usou o frontend/backend sintéticos do Codex, banco `novexa_ux_codex_v82` e a porta E2E `5174`. O Argon manteve sua worktree própria e não foi sincronizado nem modificado. Frontend e backend iniciados para homologação foram encerrados; os Vite de fixture são fechados pelos hooks dos testes. Nenhum serviço Codex permaneceu ativo ao encerrar a etapa.

Limitações: npm registry inacessível; sem percentual de cobertura, bundle analyzer, axe-core ou leitor de tela; sem benchmark de alto volume, LCP/INP sob rede controlada ou prova de isolamento multiempresa entre bancos; uma falha real de moeda permanece no código da aplicação e impede aprovação integral da suíte. Agent Browser foi verificado, mas as validações operacionais foram concluídas com Playwright.

## Skills utilizadas

- `minimal-work`: limitar alterações à infraestrutura e testes autorizados.
- `webapp-testing`: executar testes locais e separar falhas do runner, mock e aplicação.
- `agent-browser`: verificar disponibilidade/ambiente; Playwright foi o executor efetivo da automação.
- `vercel-react-best-practices`: revisar os sinais de bundle/renderização sem introduzir otimização especulativa.
- `vercel-composition-patterns`: interpretar a cobertura e os limites de composição dos componentes sem refatorá-los.

## Arquivos alterados nesta etapa

- Runner/configuração: `frontend/package.json`, `frontend/vite.config.ts`, `frontend/playwright.config.ts`, novos `frontend/scripts/run-tests.mjs`, `frontend/scripts/e2e-target.mjs` e `frontend/tests/test-infrastructure.test.mjs`.
- Smoke e fixtures: `frontend/e2e/smoke.spec.mjs`, `frontend/tests/central-vendas-cliente.test.mjs`, `contas-pagar-encargos.test.mjs`, `contas-pagar-parciais.test.mjs`, `contas-receber.test.mjs`, `correcoes-criticas.test.mjs`, `fornecedor-contas-pagar.test.mjs`, `layout.test.mjs`, `listagens-administrativas.test.mjs`, `marcas.test.mjs`, `paginacao.test.mjs`, `pdv-buscas.test.mjs`, `politicas-recebimento.test.mjs`, `recebimentos-contas.test.mjs`, `recuperacao-senha.test.mjs`, `rotas-lazy.test.mjs` e `usuarios.test.mjs`.
- Documentação: `docs/ux-evolution/achados.md` e este relatório.
