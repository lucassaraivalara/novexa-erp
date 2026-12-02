# Etapa 03.3 — Auditoria técnica complementar

**Worktree:** `codex`  
**Branch/base:** `feat/ux-development` em `b0c2d01a6544fbae2f07dd99b922b2f26c7622e5`  
**Ambiente:** Codex sintético, V82, frontend `127.0.0.1:5174`, backend `127.0.0.1:8081`, banco `novexa_ux_codex_v82`  
**Escopo:** diagnóstico e documentação. Nenhum fonte, dependência, regra de negócio ou migration foi alterado.

## Síntese

A base frontend tem estrutura React/TypeScript por domínio, serviços separados, navegação declarativa e carregamento lazy de páginas. MUI é a base visual compartilhada; há tokens e temas claro/escuro, componentes de tabela/formulário e testes de regressão extensos. O sistema foi iniciado e autenticado com contas sintéticas. Dashboard, produtos, estoque, contas a pagar e PDV abriram; imagem de produto foi carregada do backend local. Nas rotas examinadas, 1440, 1024 e 390 px não produziram overflow horizontal após reinicialização limpa do runner. ADMIN e OPERADOR tiveram acessos distintos observados.

Os riscos mais relevantes são: JWT persistido em `localStorage`; valores visuais ainda amarrados ao tema claro em tokens de layout; componentes com grande superfície compartilhada e arquivos operacionais longos; chunks grandes; e confiabilidade irregular da suíte completa em execução paralela. O `npm audit` não pôde consultar o registry e, portanto, o estado de vulnerabilidades de produção e desenvolvimento segue inconclusivo.

## Contexto recuperado da Etapa 03.1

Não foi encontrada uma entrega técnica detalhada da Etapa 03.1 nem achados anteriores com evidências no `achados.md` desta base. O registro recuperável é a descrição da etapa e a documentação 03.0/03.0.1: CORS isolado por ambiente, autenticação sintética e dados operacionais eram limitações; a 03.0.1 documenta as correções, banco V82, seis produtos/imagens, estoque, vendas, dados financeiros e homologação de login/PDV Codex. Esta auditoria confirma login e dados sintéticos no Codex e revalida CORS indiretamente pelas chamadas locais bem-sucedidas. Não atribui achados específicos à 03.1 sem o relatório original.

A regularização documental aprovada da Etapa 03.0.2 está no commit local `1f1b3c93` da branch `integration/ux-evolution`. Ela registra a homologação final do Argon e a liberação dos ambientes. Esse commit não foi sincronizado para esta worktree porque o baseline desta auditoria é `b0c2d01a`; a worktree Argon não foi acessada ou alterada.

## Diagnóstico da arquitetura

- `frontend/src` separa `pages`, `components`, `services`, `types`, `utils`, `routes`, `theme` e hooks. Serviços Axios ficam separados das telas e os tipos de domínio são centralizados. Tema é fornecido por contexto; formulários usam React Hook Form/Yup em vários fluxos; estado de tela permanece majoritariamente em hooks locais.
- `routes/navigation.tsx` registra módulos por metadados e importa páginas com `React.lazy`; `RouteContent` fornece `Suspense` e boundary para falha de carregamento. Há duas camadas de roteamento: `main.tsx` cria `createBrowserRouter([{ path: "*", element: <App /> }])`, enquanto `AppRoutes` declara `Routes`. Funciona nos fluxos testados, mas aumenta a complexidade mental sem benefício evidente nesta composição (**hipótese de simplificação**, não defeito reproduzido).
- `services/api.ts` injeta bearer token a partir da sessão. A empresa/tenant não é enviada como escolha arbitrária do frontend; o isolamento por empresa deve continuar garantido pelos controles do backend. A homologação isolada anterior e as chamadas locais atuais não mostraram cruzamento de tenant; esta auditoria não fez prova de intrusão entre tenants.
- `RouteErrorBoundary` dá fallback e recarga para falha de import/renderização de rota. Erros de requisições assíncronas dependem do tratamento de cada módulo; existem estados locais de carregamento, erro, retry e vazio, mas a suíte demonstra que a manutenção desses contratos merece atenção.
- Não há store global de dados. Isso evita uma camada adicional, mas há sessão lida diretamente do armazenamento e múltiplos estados/hooks nas páginas operacionais. A auditoria não mediu contagens de renderização em produção.

## Mapa de componentes compartilhados

Os números abaixo são arquivos TSX que referenciam cada componente, incluindo a definição e, portanto, aproximam consumidores diretos; não representam instâncias em runtime.

| Componente | Referências TSX | Dependências e função | Evidência/testes | Risco de evolução |
|---|---:|---|---|---|
| `AppTable` | 29 | MUI Table, paginação, ordenação local/remota, ações, loading/vazio e compatibilidade com busca/filtros legados | `frontend/tests/app-table.test.mjs`; testes cobrem colunas, ordenação, paginação remota, ações, loading e overflow | **Alto**: superfície genérica usada em cadastros, estoque e financeiro |
| `PageHeader` | 21 | MUI Typography/ações e layout responsivo | testes de componentes UI verificam conteúdo e quebra responsiva | Baixo/médio |
| `PageFilters` | 20 | busca, filtros do domínio e callbacks de teclado | testes verificam estado de busca, callbacks e loading | Médio: contratos variam por tela |
| `CadastroDialog` | 16 | MUI Dialog, form, submit/loading/fechamento e ações | testes cobrem títulos, ações, limite responsivo e salvamento | Médio/alto: utilizado por vários cadastros |
| `AppHeader` / `Sidebar` | 2 cada | shell, navegação, preferências de tema e menu; `Sidebar` trabalha com rotas declaradas | testes de sidebar para persistência, teclado, mobile e temas | Alto: afeta todas as páginas autenticadas |
| `ProdutoForm` | 3 | formulário de produto, validação, upload/preview de imagem e campos de catálogo | testes de produto/upload exercitam JPG/PNG/WebP, retry, limite e JWT | Alto: contrato de cadastro e imagem |
| PDV `Vendas.tsx` | 1 módulo central | busca remota, leitor, carrinho, cliente, rascunho e fluxo de pagamento | numerosos testes de teclado, busca, pagamento, persistência e sessão PDV | Muito alto: caixa, estoque e integridade da venda |
| Estoque e financeiro | vários módulos por domínio | serviços, tabelas compartilhadas, confirmações e paginação | testes de movimentação de estoque, contas e recebíveis | Alto: efeitos operacionais/financeiros |

`AppTable.tsx` tem 523 linhas e mantém propriedades `busca`/filtros marcadas como deprecated para compatibilidade durante migração. `ProdutoForm.tsx` tem 1.259 linhas; `Vendas.tsx`, 686; `Estoque.tsx`, 342; `ContasPagar.tsx`, 308; `ContasReceber.tsx`, 195. Tamanho é evidência de custo de leitura/manutenção, mas não prova sozinho defeito de runtime. O relatório não recomenda decompor esses arquivos sem preservar as APIs e executar testes de contrato.

## Design system e maturidade

`theme/theme.ts` cria o tema MUI para claro/escuro. `darkTokens.ts` contém a paleta escura; `visualTokens` centraliza raios, sombras e números; `ThemeModeProvider` persiste `auto`, `light` ou `dark` em `novexa-theme-choice`. A verificação de navegador confirmou fundo claro `rgb(247, 249, 251)` e escuro `rgb(14, 24, 40)`. Componentes MUI comuns já recebem overrides de cores, tipografia, campos, botões, tabelas, diálogo e foco.

O design system é **intermediário**: há fundação reutilizável e dois temas funcionais, mas valores semânticos coexistem com valores literais em tokens e estilos de página. `components/layout/layoutTokens.ts` importa o tema padrão e materializa `theme.palette.background.default`, `divider` e valores de tipografia no carregamento do módulo (linhas 1, 51 e 55). Isso deixa os tokens de layout presos à paleta clara, mesmo quando o provider entrega tema escuro. A extensão para uma identidade visual maior é possível pelo theme MUI, porém só será centralizada se os consumidores usarem tokens dependentes do tema em vez de cores locais.

Estratégia segura: inventariar usos e contratos, definir tokens semânticos claro/escuro, migrar por domínio começando por shell e componentes de alto reúso, e validar screenshots/testes em cada domínio. Preservar dimensões/estados operacionais do PDV e financeiro como contratos explícitos antes de modificar aparência.

## Performance e dados

`npm run build` transformou 1.818 módulos. O bundle de entrada listado pelo Vite foi 471,73 kB (151,74 kB gzip); o chunk de `DashboardAnalise` foi 410,32 kB (117,01 kB gzip). O total dos arquivos JS emitidos é 2.042.517 bytes brutos e aproximadamente 648.503 bytes comprimidos em gzip, incluindo chunks lazy que não são carregados na entrada. Há code splitting real por rota, porém a análise gerencial é um chunk grande e a entrada comum continua acima de 450 kB.

Não foi feita medição de LCP/INP em build servido sob condições controladas. A execução do bundle dev foi interferida temporariamente pela suíte concorrente; após reiniciar o runner, as rotas ficaram estáveis. Os testes existentes verificam consultas remotas/paginação, debounce e ausência de pré-carga excessiva no PDV. A listagem sintética de produtos mostrou seis itens; contas a pagar mostrou três registros; a tela de estoque exibiu saldos sintéticos. Imagem de produto foi carregada no formulário de edição, com `alt="Imagem do produto"`, da origem local `127.0.0.1:8081`. A observação do navegador não permite concluir latência de armazenamento em escala.

## Segurança e controle de acesso

- **Confirmado — sessão:** `utils/auth/sessao.ts` salva o `LoginResponse` completo, incluindo JWT, sob `novexa-auth` em `localStorage`. Isso permite persistência após fechar o navegador, mas torna o token legível para JavaScript da mesma origem e amplia o impacto de eventual XSS. Não foi identificada nem testada uma vulnerabilidade XSS neste trabalho; a recomendação é avaliar a estratégia de sessão junto aos requisitos do produto e às defesas existentes.
- **Confirmado — UI por perfil:** ADMIN abriu `/usuarios`; OPERADOR foi redirecionado para `/dashboard` ao acessar `/usuarios` diretamente e conseguiu abrir `/pdv` com sua sessão sintética. Há testes de recebíveis para ações por perfil e respeito a respostas 403 do backend. A autorização efetiva de cada operação continua sendo responsabilidade do backend; ocultar/mostrar ações no frontend não é controle de segurança suficiente.
- **Confirmado — isolamento local:** o runner reportou frontend/backend Codex ativos e o backend respondeu health 200. Login, imagens e chamadas observadas usaram `127.0.0.1` e banco `novexa_ux_codex_v82`; nenhum acesso produtivo foi realizado. A sessão PDV observada pertencia ao OPERADOR; ADMIN, sem caixa próprio aberto, recebeu o fluxo de abertura.
- **Inconclusivo — advisories npm:** `npm audit --json` e `npm audit --omit=dev --json` falharam ao conectar a `registry.npmjs.org`. Nenhuma correção automática foi executada. Não é possível classificar agora vulnerabilidades de produção versus desenvolvimento, nem declarar ausência de vulnerabilidades; repetir os dois comandos em ambiente com acesso ao registry ou com fonte de advisories confiável.

## Resultados de qualidade

| Verificação | Resultado | Evidência/limite |
|---|---|---|
| `npm run build` | **Aprovado** | `tsc -b && vite build`; 1.818 módulos e chunks emitidos |
| `npm run lint` | **Aprovado com avisos** | 0 erros, 2 avisos `react-hooks/incompatible-library` em `ConfiguracaoFormaPagamentoForm.tsx` e `ContaBancariaForm.tsx`, ambos em chamadas `watch()` do React Hook Form que fazem o React Compiler pular memoização |
| `npm test` | **Reprovado como execução completa** | exit 1; várias provas passaram, mas houve timeouts/asserções em dashboard, financeiro/recebíveis, PDV e usuários; dois testes de rotas falharam por `ENOENT` ao gravar sob `docs/audits/assets/sprint20h` inexistente. Foram observadas colisões do WebSocket Vite na porta 24678 e falhas 504 `Outdated Optimize Dep` enquanto vários testes iniciavam Vite no mesmo workspace/cache. Esses sinais tornam parte das falhas inconclusiva quanto ao produto; nenhum teste foi corrigido aqui. |
| `npm run test:e2e` | **Falhou antes dos fluxos** | smoke encerrou em timeout procurando botão `/Entrar/i`; a tela real usa “Acessar” (`Login.tsx:175`). Screenshot mostrou campos sintéticos preenchidos e formulário de login, mas o teste não avançou para produto/estoque/caixa. Login foi validado separadamente pelo formulário atual. |
| Playwright operacional após reiniciar runner | **Aprovado nos fluxos observados** | ADMIN e OPERADOR autenticaram; dashboard, produtos, estoque e contas a pagar renderizaram nas larguras 1440, 1024 e 390, sem overflow horizontal ou erro HTTP/JS observado. Tema claro/escuro funcionou. A imagem local carregou. OPERADOR acessou PDV; ADMIN abriu `/usuarios`. Não foi criada nova venda porque a homologação 03.0.1 já registrou uma venda manual no Codex e a sessão sintética atual tem vendas. |
| Cobertura | **Sem percentual disponível** | não foi encontrado script/configuração de cobertura no frontend; a suíte tem testes direcionados extensos, mas não gera métrica agregada de linhas/branches |

O smoke Playwright padrão ainda deve ser corrigido em etapa posterior junto aos demais seletores/expectativas. O runner oficial foi reiniciado uma vez para recuperar o cache do Vite depois das colisões; health voltou a 200 e a verificação operacional posterior passou. O estado final de serviços será registrado no handoff desta etapa.

## Achados técnicos classificados

Legenda: prioridade P1 (antes de uma grande evolução), P2 (planejar), P3 (oportunidade); impacto, esforço e risco de regressão qualitativos. “Confirmado” refere-se à evidência coletada, não a julgamento de severidade.

| ID | Estado | Domínio / achado | Gravidade | Impacto | Esforço | Risco de regressão | Prioridade |
|---|---|---|---|---|---|---|---|
| TEC-001 | Confirmado | Segurança: JWT completo persistido em `localStorage`; risco de exposição por script da mesma origem em caso de XSS | Média | Alto | Alto | Alto | P1 |
| TEC-002 | Confirmado | Theming: `layoutTokens` captura cores/tipografia do tema default e não é reativo ao tema ativo | Média | Médio/alto | Médio | Médio | P1 |
| TEC-003 | Confirmado | Reúso: `AppTable` é uma API extensa, com propriedades legadas deprecated e cerca de 28 arquivos consumidores além da definição | Média | Alto | Alto | Alto | P1 |
| TEC-004 | Confirmado | Manutenibilidade: `ProdutoForm` (1.259 linhas) concentra formulário e integrações de cadastro/imagem | Média | Alto | Alto | Alto | P2 |
| TEC-005 | Confirmado | Manutenibilidade operacional: módulo central do PDV tem 686 linhas e acopla interação/estado do fluxo de venda | Média | Alto | Alto | Muito alto | P2 |
| TEC-006 | Confirmado | Performance: entrada JS 471,73 kB e chunk de análise 410,32 kB; lazy loading existe, mas a rota analítica é grande | Média | Médio/alto | Médio/alto | Médio | P2 |
| TEC-007 | Confirmado | Testes: smoke automatizado usa rótulo “Entrar” em vez de “Acessar”; falha antes de testar cadastro/estoque/caixa | Média | Médio | Baixo | Baixo | P1 |
| TEC-008 | Confirmado / parcialmente inconclusivo | Infra de testes: Vite concorrente compartilha cache/porta e alguns testes escrevem em diretórios de evidência ausentes; parte das falhas não isolou produto | Média | Alto | Médio | Médio | P1 |
| TEC-009 | Inconclusivo | Segurança da cadeia: advisory npm não consultável, tanto para dependências de produção quanto dev | Indeterminada | Alto | Baixo (reexecução) | Baixo | P1 |
| TEC-010 | Hipótese | Composição de roteamento tem `RouterProvider` wildcard e `Routes` internos; possível redundância estrutural, sem defeito reproduzido | Baixa | Baixo/médio | Médio | Médio | P3 |
| TEC-011 | Resolvido / confirmado | Limites preliminares relatados na 03.1 — CORS, login e dados sintéticos — deixaram de bloquear Codex; chamadas locais, autenticação e dados passaram após 03.0/03.0.1 | — | Alto | — | Baixo | Encerrado |

O aviso de lint `watch()` é registrado como nota técnica, não como regressão comprovada: o React Compiler está pulando memoização nesses componentes. O detector Impeccable sinalizou gradiente de texto em `pages/Login/Login.css:36` como warning estilístico; fica fora do escopo técnico e para alinhamento com a auditoria visual do Argon.

## Acessibilidade, responsividade e limites

O recorte validado ficou sem overflow horizontal em 15 combinações de cinco rotas e três larguras. Os botões observados tinham nome acessível e a imagem de produto tinha texto alternativo. Os testes da suíte também cobrem foco, teclado, menu móvel, tema e tabelas. Isso não substitui auditoria WCAG completa: não foi executado axe-core, inspeção com leitor de tela, medição sistemática de contraste nem revisão de todos os diálogos e formulários.

Limitações encontradas:

1. O relatório detalhado da 03.1 não está disponível na documentação recuperada; só foi possível consolidar as limitações descritas e evidências das correções posteriores.
2. Npm registry/advisories estava inacessível; vulnerabilidades não foram classificadas.
3. A suíte completa não passou isolada: houve concorrência entre Vite de testes e ambiente de desenvolvimento, timeouts e diretório de snapshots ausente. Playwright smoke está desatualizado.
4. O browser de Agent Browser passou por navegação local e autenticação, mas `doctor` registrou restrições de CDN/sandbox e aviso de `ffmpeg` ausente; Playwright foi usado para o restante.
5. Auditoria operacional foi sintética e restrita ao Codex; não foi feita medição de produção ou de alto volume.

## Recomendações e sequência de implementação

| Ordem | Proposta | Prioridade / impacto | Esforço / risco | Dependências |
|---:|---|---|---|---|
| 1 | Restaurar `npm audit` com fonte de advisories, gerar classificação de runtime/dev e registrar baseline lockfile sem atualizar dependências nesta auditoria | P1 / alto | Baixo / baixo | Acesso de rede ou mirror confiável |
| 2 | Corrigir o runner de testes para diretórios temporários próprios e Vite isolado por worker/porta/cache; corrigir smoke para o contrato atual de login e gerar relatório de cobertura | P1 / alto | Médio / médio | Ambiente CI e baseline de testes |
| 3 | Definir contrato semântico de tokens light/dark e remover dependência dos tokens de layout do tema default, com screenshots de regressão | P1 / alto | Médio / médio | Inventário dos estilos e entrega visual 03.2 |
| 4 | Pilotar evolução do shell e componentes compartilhados; primeiro mapear consumidores/props de `AppTable`, depois migrar pequenos grupos preservando compatibilidade e seus testes | P1 / alto | Alto / alto | Passos 2–3 e APIs aprovadas |
| 5 | Decompor `ProdutoForm` por seções/fluxos e contratos de upload, sem mover regra de negócio; testar imagem, validação e estados de erro | P2 / alto | Alto / alto | Passos 2–4 |
| 6 | Decompor a tela do PDV em componentes/hook de apresentação apenas após congelar os contratos de busca, rascunho, sessão e finalização; medir bundle da análise e do PDV | P2 / alto | Alto / muito alto | Testes E2E confiáveis, aprovação do domínio financeiro/caixa |
| 7 | Rever persistência/expiração de sessão e modelo de ameaça antes de qualquer troca de storage; validar compatibilidade com backend e operação multiempresa | P1 / alto | Alto / alto | Decisão arquitetural de autenticação; não tratar como mudança isolada de UI |

### Estratégia de integração do trabalho do Argon

1. Não sincronizar nem editar a worktree Argon durante a Etapa 03.2.
2. Ao receber o relatório visual, mapear cada proposta visual contra TEC-IDs, consumidores compartilhados e páginas prioritárias, mantendo evidência confirmada separada de hipótese.
3. Selecionar um domínio piloto de baixo risco; alterações em tokens precedem mudanças em componentes comuns. A tabela e fluxos PDV/financeiro entram só com testes de contrato e snapshots baseline.
4. Integrar futuras alterações do Argon por commits revisáveis na branch compartilhada, sem cherry-pick que reescreva histórico. Revisar um conjunto pequeno por vez, executar build/lint/testes direcionados e comparar as larguras/temas homologados. Manter as alterações técnicas do Codex e visuais em commits rastreáveis e reconciliados antes de avançar.
5. Não aprovar expansão global do design system enquanto npm audit, testes de componente compartilhado e smoke operacional não forem reproduzíveis.

## Skills e ferramentas utilizadas

- `minimal-work`: limitações de leitura/edição, sem alterações de produto.
- `vercel-react-best-practices` e `vercel-composition-patterns`: avaliação de splitting, tamanho de componentes, composição e renderização.
- `web-design-guidelines` e `impeccable`: verificação técnica de nomes/foco/semântica/responsividade e inspeção de tokens; detector apontou somente warning estilístico no gradiente da tela de login.
- `webapp-testing` e `agent-browser`: navegação autenticada e registro de falhas; Agent Browser 0.45.0 foi usado na sessão local.
- Playwright (Node/Playwright Test instalado no projeto): login de ADMIN/OPERADOR, rotas, imagens locais, temas e viewports; smoke oficial também foi executado e expôs seletor desatualizado.
- Ferramentas de validação: `npm run build`, `npm run lint`, `npm test`, `npm run test:e2e`, `npm audit` e `npm audit --omit=dev` (sem conexão com registry).

**Conclusão:** o ambiente sintético Codex está operacional. Recomendações acima são diagnóstico, não autorização para implementar; nenhum código de aplicação foi alterado. A implementação aguarda aprovação explícita depois da conclusão da auditoria visual do Argon e da revisão conjunta dos achados.
