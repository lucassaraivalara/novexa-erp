# Registro de achados de auditoria

Relatórios completos e evidências estão vinculados por etapa. Achados técnicos
da Etapa 03.3 e seu saneamento na Etapa 04.2 estão registrados nas
[auditorias complementares](./etapa-03.3-auditoria-tecnica.md) e
[saneamento técnico](./etapa-04.2-saneamento-tecnico.md). A correção pontual
do TEC-013 está registrada em [Etapa 04.3](./etapa-04.3-correcao-tec-013.md).

| ID | Agente | Área | Severidade | Evidência resumida | Responsável | Estado |
|---|---|---|---|---|---|---|
| - | - | - | - | - | - | Nenhum achado |

> A tabela acima preserva o snapshot histórico anterior às auditorias. O registro vigente de achados e gates está abaixo; estados “resolvido no branch” não significam integrado.

## Achados e gates vigentes — COORD-02 (03/12/2026)

| ID | Agente | Área | Severidade | Evidência / estado atual | Responsável | Estado |
|---|---|---|---|---|---|---|
| TEC-001 | Codex 01 | Segurança de sessão | Média | JWT permanece em localStorage; a decisão de mitigação não foi tomada | Proprietário + responsável técnico | Pendente |
| TEC-002 | Codex 01 / Argon | Tokens de tema | Média | Auditoria identificou tokens de layout presos ao tema default; Argon evoluiu tokens semânticos e reatividade | Argon / integração | Tratado no branch Argon; homologar após integração |
| TEC-003 | Codex 01 | API compartilhada de tabelas | Média | `AppTable` tem API extensa, propriedades legadas e cerca de 28 consumidores; risco de regressão transversal | Responsável técnico | Confirmado; dívida técnica sem alteração nesta integração |
| TEC-004 | Codex 01 | Manutenibilidade de cadastros | Média | `ProdutoForm` concentra formulário e integrações de cadastro/imagem em arquivo extenso | Responsável técnico | Confirmado; fora do escopo de saneamento 04.2 |
| TEC-005 | Codex 01 | Manutenibilidade do PDV | Média | Módulo central concentra interação e estado de venda; fluxo operacional sensível | Responsável técnico | Confirmado; preservar comportamento e cobertura |
| TEC-006 | Codex 01 | Performance de bundle | Média | Auditoria 03.3 mediu bundle inicial e chunk analítico grandes; evolução visual requer verificar o build sem alterar dependências | Codex 02 | Medido antes da integração; reavaliar evidência do build |
| TEC-007 | Codex 01 | Smoke E2E | Média | Seletor alinhado ao formulário atual; smoke 1/1 aprovado na 04.2 | Codex 01 | Resolvido na 04.2; integração pendente |
| TEC-008 | Codex 01 | Isolamento do runner e confiabilidade | Média | Cache, diretórios e alvo E2E isolados; suíte integral ainda precisa rodar após integração | Codex 01 / integração | Mitigado na 04.2; gate final pendente |
| TEC-009 | Codex 01 | Vulnerabilidades NPM | Indeterminada | Registry de advisories inacessível; presença, severidade e alcance não confirmados | Codex 02 / responsável por dependências | Inconclusivo; sem atualização de dependências |
| TEC-010 | Codex 01 | Roteamento | Baixa | Possível redundância entre `RouterProvider` wildcard e `Routes` internos; sem defeito reproduzido | Codex 01 | Hipótese não confirmada; sem mudança |
| TEC-011 | Codex 01 | Ambiente sintético | — | CORS, login e dados sintéticos deixaram de bloquear após etapas de preparação anteriores | Coordenação de ambientes | Resolvido no ambiente de homologação |
| TEC-012 | Codex 01 | Fixtures e contratos dos testes | Média | Fixtures atualizadas e testes direcionados aprovados na 04.2 | Codex 01 | Resolvido na 04.2; integração pendente |
| TEC-013 | Codex 01 | Entrada monetária financeira | Média | Parser brasileiro corrigido em ContaFinanceiraDrawer no commit 6a8e5f61; relatório registra 1 teste Playwright, 31 testes do parser, build, TypeScript e lint aprovados | Codex 01 / integração | Resolvido no branch Codex; preservar na integração |
| UX-ARG-001 | Argon | Contraste do login | P0 | Login usa tokens e o relatório 05.1.2 preserva contraste; build, lint e validação visual reportados | Argon | Tratado no branch Argon; integração pendente |
| UX-ARG-002 | Argon | Titularidade do caixa no Dashboard | P0 | Dashboard e cabeçalho apresentam titularidade/status conforme relatório 05.1.2 | Argon | Tratado no branch Argon; homologar integrado |
| UX-ARG-005 | Argon | Acesso do perfil OPERADOR | P0 | Auditoria relata visibilidade de navegação/ações administrativas e dados financeiros; matriz de visibilidade ficou fora de 05.1.2 | Proprietário + responsável técnico | Investigação obrigatória pendente; não presumir bypass de backend |
| UX-ARG-006/007/024 | Argon | Sidebar, hierarquia semântica e mobile | Alta | Piloto/refinamento alteraram shell, foco/teclado, submenus e navegação mobile; 05.1.3 ainda refina apenas a hierarquia visual dos submenus | Argon | Implementado parcialmente no branch; 05.1.3 e integração pendentes |
| TEST-UX-LEGACY | Argon / Codex | Testes de login, componentes e navegação | Alta | Relatório 05.1.2 registra incompatibilidades em login, ui-components, secondary-ui-components, sidebar-fixar e layout após a evolução visual | Codex 01 + integração | Reprovados/incompatíveis; reconciliar sem reduzir cobertura |
| TEST-UX-FULL | Integração | Suíte combinada | Alta | Ainda não há execução integral após composição de Codex, Argon 05.1.2 e 05.1.3 | Codex 02 | Pendente |
| PROD-FRONTEND | Integração | Rastreabilidade de produção | Média | Commit/deployment frontend efetivamente ativo não confirmado nesta frente | Coordenação | Pendente de confirmação autorizada |
| BRANCH-BACKUP | Integração | Recuperação Git | Média | Estratégia de backup das branches locais precisa ser aprovada antes de integrar/sincronizar | Codex 02 + proprietário | Pendente; nenhum backup executado |

### Compatibilidade legada registrada no relatório 05.1.2

O relatório do Argon registra, entre outros resultados, login 1/4, ui-components 2/3, secondary-ui-components 4/6, sidebar-fixar 0/8 e layout 6/20. O relatório atribui as diferenças a contratos antigos de texto, tema, acessibilidade e estrutura da Sidebar. Este é um snapshot anterior à Etapa 05.2; os resultados pós-integração estão registrados abaixo e no relatório da etapa.

## Atualização pós-integração — Etapa 05.2 (03/12/2026)

| Achado / gate | Estado após integração e validação inicial |
|---|---|
| TEC-007 / TEC-008 / TEC-012 | Runner isolado, fixtures e smoke E2E integrados pelo merge `a7f9b465`. Smoke autenticado passou contra o ambiente sintético integration; suíte integral continua pendente. |
| TEC-013 | Correção financeira do commit `6a8e5f61`, integrada em `a7f9b465`; parser e regressão de formulário passaram nos testes direcionados. Nenhuma alteração de regra financeira adicional foi feita. |
| UX-ARG-001 / UX-ARG-002 / UX-ARG-006/007/024 | Melhorias do login, Dashboard e navegação integradas em `40abf106`; testes direcionados e smoke passaram. A aprovação visual do proprietário é registrada separadamente. |
| TEST-UX-LEGACY | Atualizados somente os contratos/assertions visuais e seletores obsoletos nos cinco arquivos listados no relatório 05.2. 87 passaram, zero falharam e um teste visual optativo foi ignorado. Nenhum teste foi removido; cobertura de fluxos e teclado foi mantida. |
| TEST-UX-FULL | Pendente para a Etapa 05.3; a execução focada não equivale à suíte integral. |
| TEC-009 | Inconclusivo: registry de advisories NPM indisponível; nenhum pacote ou lockfile foi alterado. |
| TEC-001 | Pendente: JWT permanece em localStorage; decisão de mitigação não tomada. |
| UX-ARG-005 | Pendente: investigação de permissões e exposição de navegação/dados para OPERADOR; os testes desta etapa não substituem auditoria de autorização. |
| PROD-FRONTEND | Pendente: a referência documental `06582d0d` não comprova o artefato efetivamente servido hoje; nenhuma verificação de produção foi feita. |
| BRANCH-BACKUP | Pendente: planejar backup/restauração antes de sincronizar worktrees. Nenhuma sincronização ocorreu. |

Nenhuma regressão funcional foi observada nos testes direcionados e no smoke. Esse resultado não fecha a suíte integral, os achados de segurança ou a aprovação da nova baseline.

## Estado vigente após homologação — Etapa 05.3 (03/12/2026)

| Achado / gate | Estado atual | Responsável / próxima ação |
|---|---|---|
| TEC-013 | Correção 6a8e5f61 integrada pelo merge a7f9b465; parser/formatação monetária passaram e os fluxos sintéticos de cartão, caixa e reversão financeira reconciliaram em centavos. | Resolvido nesta composição; preservar |
| TEC-007/008/012 | Runner isolado e smoke técnico integrados; runner oficial integration ativo. Restart restrito ao ambiente integration recuperou erro Vite 504 Outdated Optimize Dep. | Infra recuperada; observar em homologações futuras |
| TEST-UX-FULL | 829 testes: 809 PASS, 16 FAIL, 4 SKIP (15m15s). Recorte diagnóstico: 276 testes, 261 PASS, 15 FAIL (6m15.9s). Uma falha adicional do primeiro run não se repetiu. | Codex 02/QA deve reconciliar fixtures/seletores/tokens obsoletos sem remover casos; rever o caso não reproduzido e completar assertions interrompidas |
| TEST-UX-CAUSE | Falhas repetidas apontam chamadas globais do AppHeader (consulta de caixa), landmarks de navegação sem escopo, rótulo pt-BR do Autocomplete, token de cor antigo e seletores antigos da Sidebar. Há verificações que não alcançam suas assertions funcionais após falhar a primeira asserção. Nenhuma delas foi mascarada ou corrigida nesta etapa. | Manter gate aberto até atualização fundamentada e novo run integral |
| BACKEND-FOCUSED | 408 executados; 406 PASS, 0 FAIL/ERROR, 2 SKIP; H2 em memória. | Gate direcionado aprovado; não equivale à suíte backend integral |
| TEC-009 | Consulta NPM controlada não retornou metadados de advisories utilizáveis; resultado inconclusivo, sem alteração de dependências. | Repetir apenas quando registry/mirror confiável responder |
| UX-ARG-005 | Pendência de autorização/permissões do OPERADOR. Testes confirmaram ausência da ação Liquidar para OPERADOR no fluxo observado; isso não substitui investigação de todas as rotas/recursos. | Investigar separadamente; sem política nova nesta etapa |
| TEC-001 | JWT continua em localStorage; risco sem decisão de mitigação. | Responsável de segurança/produto |
| PROD-FRONTEND | Versão efetivamente servida em produção não confirmada; nenhum acesso a produção foi realizado. | Obter evidência autorizada |
| BRANCH-BACKUP | Estratégia de backup/restauração local ainda pendente; worktrees não foram sincronizadas. | Definir antes de qualquer sincronização |
| BASELINE-05.3 | Homologação operacional apresentou resultados positivos nos fluxos prioritários, mas o gate frontend permanece vermelho. | NO-GO para nova baseline até reconciliação, novo run e aprovação do proprietário |

Dados sintéticos de homologação permanecem no banco local novexa_ux_evolution_v82; as vendas #5 e #6 foram canceladas e o recebível liquidado foi cancelado preservando seu histórico. A sessão de caixa preexistente #1 permaneceu aberta. Nenhum dado de produção, gateway externo, migration ou outra worktree foi utilizado/modificado.

## Estado vigente — 05.3.1 e baseline local (03/12/2026)

| Achado / gate | Estado atualizado | Limite remanescente |
|---|---|---|
| TEST-UX-FULL | Resolvido para a baseline local: 829 total, 825 PASS, 0 FAIL, 4 SKIP; commit de testes `51ebe2b0`. | Skips opcionais preexistentes; cenários PostgreSQL reais não homologados por esta suíte |
| TEST-UX-CAUSE | Quinze falhas reproduzidas explicadas por fixture AppHeader/caixa, seletores Sidebar e MUI pt-BR, token visual e JSX estático antigos. Assertions funcionais foram preservadas e passaram. | Identidade da 16.ª falha histórica sem log; não reproduziu no recorte nem no run integral |
| TEC-007/008/012 | Runner e smoke preservados; o HTTP 504 `Outdated Optimize Dep` desapareceu após reinício somente da integration; smoke autenticado 1/1 PASS. | Monitorar eventual recorrência do cache Vite |
| TEC-013 | Preservado no run integral frontend e nos fluxos sintéticos anteriores. | Manter teste de regressão em Onda 2 |
| BRANCH-BACKUP | Backup bundle de seis branches criado fora das worktrees e verificado; SHA-256 no checkpoint. | Sincronizar apenas worktrees ociosas, limpas e com fast-forward comprovado |
| TEC-009 / TEC-001 / UX-ARG-005 / PROD-FRONTEND | Pendências de advisories NPM, JWT em localStorage, matriz de permissões do OPERADOR e versão efetivamente implantada do frontend. | Sem alteração de política, dependências ou acesso à produção nesta missão |

A recomendação NO-GO da execução 05.3 refere-se ao run anterior e foi superada pelo novo gate verde 05.3.1 para desenvolvimento local. A baseline não equivale à aprovação visual das entregas futuras da Onda 2.

## Estado vigente — validação e execução da Onda 2 (03/12/2026)

| Achado / risco | Estado confirmado | Ação / limite |
|---|---|---|
| 16 falhas reportadas na 05.3 | 15 falhas reproduzidas foram causadas por fixtures e expectativas obsoletas do shell/locale/tokens; correções preservaram assertions funcionais. A 16.ª falha antiga não teve log individual e não foi reproduzida | Nova suíte Onda 2: 837 testes, 833 PASS, 0 FAIL, 4 SKIP. Causa histórica da 16.ª permanece indeterminada |
| Duas falhas no primeiro run final Onda 2 | Teste de tema exigia linha `tbody` quando AppTable escolheu cartões; teste da topbar aguardava breadcrumb antes de sincronizar a rota | Expectativa de apresentação tornou-se compatível com lista/cartões e tabela; teste da topbar aguarda URL e valida breadcrumb. Ambos passaram isolados e no run integral |
| AppTable ações cortadas em painel estreito | Resolvido nos consumidores autorizados por apresentação em cartões quando a largura útil não comporta o `minWidth` | Ver capturas em `onda-2-evidencias/onda2-final-*`; nenhuma rolagem horizontal do documento em 1366 ou 390 |
| TEC-013 / entrada monetária brasileira | Resolvido e preservado | Teste focado de saldo de conta e parser: 12/12 PASS; suíte integral PASS |
| Smoke autenticado da Onda 2 | Não executado: `E2E_USER_CPF` e `E2E_USER_PASSWORD` ausentes | `npm run test:e2e` reportou 1 skip; nenhum contorno de login |
| TEC-009 / advisories NPM | INCONCLUSIVO; tentativa controlada ao endpoint bulk do registry falhou | Nenhum pacote atualizado; sem `npm audit fix` |
| TASK-UX-09 / permissões OPERADOR | BLOCKED POR DECISÃO DE PRODUTO | Nenhuma alteração de direitos; JWT em `localStorage` permanece risco separado |
| PostgreSQL e produção | Cenários PostgreSQL reais fora da suíte H2; versão efetiva do frontend produtivo não confirmada | Nenhum acesso à produção ou banco produtivo nesta missão |
| Baseline Onda 2 | NO-GO | Baseline estável 05.4 preservada; aprovação visual candidata e decisões pendentes necessárias antes de promoção |

## Atualização de achados — Etapa 06.2 / V83 (04/12/2026)

| Achado | Situação após consolidação | Evidência / ação |
|---|---|---|
| Conversão Kit/Combo de produto existente | RESOLVIDO NA CANDIDATA V83 | Migration `1768329388`; produto sintético existente convertido, salvo e reaberto no navegador, mantendo residual físico de 5 unidades; screenshot em `etapa-06.2-evidencias/` |
| Compatibilidade de paginação em categorias | RESOLVIDO NO TESTE | Espera explícita pela requisição page=1; teste direcionado e suíte integral final aprovados; sem alteração de código da aplicação |
| TEC-013 | PRESERVADO | Parser monetário direcionado e suíte final aprovados |
| Isolamento multiempresa produto | APROVADO NO RECORTE | `ProdutoIsolamentoTest` 41/41; não substitui homologação de todos os cenários PostgreSQL |
| Registry NPM / advisories | INCONCLUSIVO | Consulta controlada continuou indisponível; nenhuma dependência atualizada |
| JWT em `localStorage` | PENDENTE / RISCO CONHECIDO | Nenhuma migração arquitetural autorizada/executada |
| Permissões OPERADOR | BLOCKED POR DECISÃO DE PRODUTO | Ver alternativas e estado atual no relatório Etapa 06.2; nenhuma permissão alterada |
| Testes PostgreSQL | PASS COM LIMITAÇÃO | 184 direcionados, 0 falhas, 2 skips; execução local usou PG 18.6 (Flyway avisou máximo validado 17) |
| Frontend produtivo efetivamente implantado | NÃO CONFIRMADO | Sem acesso ou evidência de runtime produtivo nesta etapa |
| Candidata / baseline Onda 2 | CANDIDATA INTEGRADA / BASELINE NO-GO | Merge V83 local `e8146996…`; aprovação visual e decisão UX-09 pendentes |

## Atualização de status — decisão TASK-UX-09 (04/12/2026)

| Achado | Status atual | Tratamento |
|---|---|---|
| A01 — Dashboard de OPERADOR mostra indicadores e valores de sessões abertas da empresa | **DEFERRED / FROZEN; risco conhecido** | Nenhuma regra alterada. Auditoria 06.1A e alternativas preservadas para backlog futuro. |
| A02 — Rotas financeiras autenticadas sem matriz completa por papel | **DEFERRED / FROZEN; risco conhecido** | Nenhum acesso financeiro foi restringido ou ampliado. Revisitar só quando o proprietário priorizar. |
| A03 — Criação/manutenção de caixa e escopos de sessões alheias | **DEFERRED / FROZEN; decisão futura** | Comportamentos atuais e respectivos testes preservados. |
| TASK-UX-09 | **Não bloqueia Onda 2** | Motivo comercial registrado: cliente usa um único usuário proprietário. Não é uma violação comprovada de regra existente. |
| Baseline Onda 2 | **Aguardando somente aprovação visual** | Não promovida nesta atualização. |

As evidências e propostas da auditoria permanecem intactas. O congelamento é de prioridade/implementação; não significa que os riscos foram resolvidos ou aceitos como permanentes.

## Etapa 06.4 — achados da homologação manual (04/12/2026)

| Achado | Situação | Evidência e tratamento |
|---|---|---|
| Erro genérico ao carregar `/pdv` | RESOLVIDO NO AMBIENTE LOCAL | O import dinâmico de `Vendas.tsx` recebeu `504 Outdated Optimize Dep` de dependências MUI do Vite. Reotimização forçada do frontend `5173` removeu a falha; a rota carregou sem erro HTTP de API. O fluxo sem caixa próprio e o aviso quando todos os Caixas estão ocupados foram preservados e o teste direcionado passou. |
| Campo Conta COFRE sem opções | RESOLVIDO NA CONFIGURAÇÃO SINTÉTICA | A consulta retornava `200` e lista vazia; não havia conta ativa, sem falha de serviço. Criada pela interface uma conta COFRE sintética ativa, com saldo inicial zero; nenhuma operação de fechamento foi executada. |
| Botão de fechamento habilitado antes de completar destino do dinheiro | RESOLVIDO NA CANDIDATA | O estado do botão agora inclui conta COFRE e responsável quando há recolhimento. Ajuda contextual orienta cadastro ausente, seleção e responsável. Soma, reconciliação por forma, confirmação de entrega opcional e validações do backend não foram removidas. Testes dirigidos de ausência de conta, campos obrigatórios e fechamento integral em troco passaram. |

## Etapa 06.5 — verificação final e estado dos achados (04/12/2026)

| Achado | Situação atual | Evidência |
|---|---|---|
| `/pdv` falha ao abrir | RESOLVIDO NO AMBIENTE LOCAL | Vite 504 `Outdated Optimize Dep` recuperado ao reotimizar o cache; tela carregada e teste de todos os Caixas ocupados aprovado. |
| Conta COFRE ausente no ambiente | RESOLVIDO NO AMBIENTE SINTÉTICO | Conta local ativa criada; consulta original havia retornado HTTP 200 com lista vazia. |
| Fechamento sem destino completo | RESOLVIDO NA CANDIDATA | Conta e responsável agora condicionam o botão quando há recolhimento; orientação contextual e regressões cobertas. |
| Fechamento da sessão sintética #1 | HOMOLOGADO | UI autenticada, R$ 48,50 contado, PIX R$ 25,00, diferença zero, POST HTTP 200; sessão fechada e saldo COFRE confirmado em R$ 48,50. |
| TEC-013 | PRESERVADO | Parser monetário e regressão cobertos pela suíte integral verde. |
| Quatro testes ignorados | PENDENTE | Mantidos como skips; nenhuma cobertura foi removida. |
| Lint | PENDENTE SEM ERROS | Dois avisos existentes de React Hook Form `watch()` permanecem. |
| Registry NPM / advisories | INCONCLUSIVO | Registry indisponível em tentativa anterior; sem atualização de dependências. |
| PostgreSQL 18.6 | COMPATIBILIDADE PENDENTE | V83 aplicada; Flyway validado até PG 17. Cenários específicos permanecem sem homologação. |
| TASK-UX-09 | DEFERRED / FROZEN; risco documentado | Nenhuma regra de acesso mudou; evidências anteriores preservadas. |
| Baseline Onda 2 | PASS LOCAL | `refs/baselines/ux-06.5`; baseline 05.4 preservada. Não é release publicada. |
