# Controle de tarefas e responsabilidades

> A tabela a seguir preserva o snapshot da transição 03.0.2. O quadro vigente de COORD-02 está ao final deste documento.

| Responsavel | Branch | Escopo atual | Arquivos | Estado |
|---|---|---|---|---|
| Integracao UX | integration/ux-evolution | Transicao 03.0.2, sincronizacao local e homologacao final do Argon | docs/ux-evolution/** | Fast-forward das tres branches concluido; Argon homologado e liberado para iniciar primeira auditoria apos aprovacao |
| Copilot | `chore/ux-quality` | Qualidade, testes de regressao e documentacao compartilhada | `docs/ux-evolution/**` | Sem alteracoes nesta etapa |
| Codex | `feat/ux-development` | Nenhuma implementacao iniciada | Nenhum | Aguardando Etapa posterior |
| Argon | audit/ux-review | Auditoria visual, UX/UI e experiencia operacional (Etapa 03.2) | docs/ux-evolution/** | Em andamento; worktree preservada, sem sincronizacao durante a auditoria |

Nenhum agente possui permissao implicita para editar arquivos cuja responsabilidade nao esteja registrada nesta tabela.

## Quadro vigente COORD-02 — 02/12/2026

| Responsável | Branch / commit | Escopo | Estado e dependências |
|---|---|---|---|
| Codex 01 | feat/ux-development / 6a8e5f61 | Auditoria técnica, saneamento do runner/testes e correção TEC-013 | 04.2 aprovada com ressalvas e 04.3 aprovada segundo COORD-02; alterações rastreadas commitadas, worktree mantém assets não rastreados; aguardando integração |
| Argon | audit/ux-review / 24745f2a | Auditoria UX, direção visual, Piloto V0 e refinamento 05.1.2 | 05.1.2 concluída e aprovada visualmente pelo proprietário; relatório documenta build/lint e testes direcionados aprovados, mas registra testes legados reprovados; 05.1.3 solicitada e em andamento local |
| Argon — 05.1.3 | audit/ux-review | Refinar exclusivamente a hierarquia visual dos submenus da Sidebar | Alterações locais em Sidebar.tsx, navigation.tsx e tokens.ts, mais evidência visual não rastreada; concluir, documentar e obter aprovação antes de integrar |
| Codex 02 — coordenação | integration/ux-evolution / base 1f1b3c93 (pré-COORD-02) | Documentação compartilhada, revisão Git, preparação e homologação da integração | Atualizar documentação agora; integração conjunta não autorizada |
| Copilot | chore/ux-quality / b0c2d01a | Qualidade e regressão | Suspenso, worktree limpa, sem commits exclusivos |
| Proprietário do produto | — | Aprovações visuais e autorização final | 05.1.2 aprovada visualmente; aprovar 05.1.3 e autorizar separadamente a integração |

### Dependências e sequência

1. Argon termina 05.1.3, entrega relatório/diff e obtém aprovação visual; preservar a worktree e seus arquivos não rastreados.
2. Codex 02 revisa os lotes sem alterar código de aplicação: Codex 01 primeiro (infra de testes e TEC-013), Argon em seguida (05.1 a 05.1.3), sempre em integration/ux-evolution e após autorização.
3. Resolver os contratos dos testes legados afetados pelo novo shell, tema, login e acessibilidade sem desfazer a infraestrutura de testes do Codex.
4. Executar homologação conjunta e a suíte integral após a composição; registrar resultados e pendências antes de propor baseline.
5. Registrar o novo SHA integrado, obter aprovação da baseline e só então planejar sincronização fast-forward. Definir backup local das branches antes da sincronização; nenhum backup ou sync foi executado nesta etapa.

### Pendências que permanecem no backlog

- Revisar advisories NPM quando registry/mirror confiável estiver disponível.
- Executar suíte integral após a integração; não inferir sucesso global dos testes direcionados dos agentes.
- Corrigir/alinha os testes legados reprovados após a evolução visual.
- Investigar autorização por perfil e exposição de dados do OPERADOR (UX-ARG-005).
- Decidir tratamento do risco de JWT em localStorage (TEC-001).
- Confirmar a versão efetivamente implantada do frontend por evidência autorizada.
- Definir estratégia de backup/restauração das branches locais antes de sincronizá-las.

## Quadro vigente após Etapa 05.2 — 03/12/2026

| Responsável | Branch / referência | Atividade | Estado e dependências |
|---|---|---|---|
| Codex 01 | `feat/ux-development` / `6a8e5f61` | Saneamento técnico, isolamento do runner e correção TEC-013 | 04.2 aprovada com ressalvas e 04.3 aprovada; integradas no merge `a7f9b465`; branch do agente preservada |
| Argon | `audit/ux-review` / `5bdf97dd` | Piloto visual, identidade Novexa, login, Dashboard e Sidebar até 05.1.3 | 05.1, 05.1.2 e 05.1.3 aprovadas visualmente; integradas no merge `40abf106`; branch do agente preservada |
| Codex 02 | `integration/ux-evolution` | Coordenação, documentação, integração e homologação inicial | Integração local sequencial concluída; testes focados e smoke aprovados; suíte integral aguarda 05.3 e autorização |
| Copilot | `chore/ux-quality` / `b0c2d01a` | Qualidade e regressão | Suspenso; worktree limpa e preservada |
| Proprietário do produto | — | Aprovações visuais e aceite da baseline | Aprovações das etapas visuais registradas; deve inspecionar 5173 e autorizar início da Etapa 05.3 |

O caminho `codex` permanece na branch excluída `feat/ux-operator-auth` (`c39f6b13`), com seis diretórios de assets não rastreados. Ela não foi mesclada nem alterada. O commit aprovado 04.3 está referenciado na branch local `feat/ux-development`; essa branch não tem worktree própria nesta estrutura.

### Roadmap e dependências

1. **Concluídas e integradas:** Codex 04.2/04.3; Argon 05.1/05.1.2/05.1.3. Implementação, aprovação visual/técnica e integração são estados separados, registrados por etapa e merge.
2. **Concluída nesta etapa:** alinhamento dos cinco arquivos legados e validação direcionada da composição; smoke autenticado no banco sintético passou.
3. **Aguardando autorização:** Etapa 05.3, execução integral dos testes e homologação conjunta mais ampla. Não foi iniciada.
4. **Aguardando baseline:** resolver achados críticos, documentar qualquer aceitação explícita de risco, confirmar artefato frontend implantado e fechar os gates da 05.3.
5. **Posterior à aprovação:** estratégia de backup e sincronização individual das branches com fast-forward. Nenhuma sincronização foi realizada.

### Próximas ações e responsáveis

- Proprietário: inspecionar a interface em `http://127.0.0.1:5173` e autorizar a Etapa 05.3.
- Codex 02: após autorização, executar suíte integral na branch `integration/ux-evolution`, documentar falhas e propor baseline somente após os gates.
- Responsável técnico/proprietário: investigar UX-ARG-005 (OPERADOR) e decidir sobre TEC-001 (JWT em localStorage).
- Codex 02 / responsável por dependências: reavaliar TEC-009 quando o registry estiver acessível.
- Codex 02: obter evidência autorizada da versão frontend em produção e propor estratégia de backup local antes de sincronizações.

## Quadro vigente após Etapa 05.3 — 03/12/2026

| Responsável | Referência | Estado | Próxima dependência |
|---|---|---|---|
| Codex 01 | feat/ux-development, commit aprovado 6a8e5f61730620e3cf001667f4d4ef3ad354af02; merge a7f9b465 | 04.2 aprovada com ressalvas e 04.3/TEC-013 aprovadas; código integrado. Não sincronizar a worktree nesta etapa. | Aguardar nova baseline aprovada e plano de backup |
| Argon | audit/ux-review, commit integrado 5bdf97dd7f148c64dbc616f47353e44ad0ecb4ab; merge 40abf106 | 05.1, 05.1.2 e 05.1.3 concluídas e aprovadas visualmente; código integrado. | Aguardar nova baseline aprovada e plano de backup |
| Codex 02 | integration/ux-evolution, composição de código 9a97b23d | 05.2 integrada; 05.3 executada. Suite frontend reprovou 16/829 (15 repetiram no recorte), backend direcionado passou 406/408 com 2 skips. Sem correção de código/teste nesta homologação. | Classificar e reconciliar falhas/asserções sem reduzir cobertura; completar verificações interrompidas |
| Copilot | chore/ux-quality, b0c2d01a | Suspenso e preservado; nenhuma sincronização. | Aguardar autorização posterior |
| Worktree codex | feat/ux-operator-auth, c39f6b13 | Excluída da integração; ativos não rastreados preservados. | Auditoria de permissões continua separada |
| Proprietário do produto | — | Aprovações visuais 05.1/05.1.2/05.1.3 e técnicas 04.2/04.3 registradas. A baseline não foi estabelecida. | Inspecionar ambiente e decidir os gates pendentes |

### Entregas e gates da homologação

- Concluídas e integradas: Codex 04.2/04.3 e Argon 05.1–05.1.3, nos merges registrados na Etapa 05.2.
- Homologação operacional: fluxos prioritários sintéticos de autenticação, navegação, Dashboard, produto/imagem/estoque, venda em dinheiro e cartão, recebíveis e reversão financeira executados. Ver matriz e limites no relatório 05.3.
- Automação frontend: 829 total; 809 pass, 16 fail, 4 skip. Recorte de diagnóstico: 276 total; 261 pass, 15 fail. Um caso adicional do primeiro run não se reproduziu no recorte.
- Backend direcionado: 408 total; 406 pass, 0 fail/error, 2 skip; somente H2 em memória.
- Baseline compartilhada: não estabelecida. A aprovação visual e a aprovação técnica das entregas não substituem os gates da composição.

### Backlog vigente e dependências

1. Codex 02/QA classifica as falhas repetidas de mocks, seletores e tokens visuais; revisar a 16.ª falha do primeiro run que não reproduziu. Corrigir somente contratos de teste comprovadamente obsoletos, preservar expectativas funcionais e rodar novamente a suíte integral.
2. Confirmar as verificações funcionais que foram interrompidas por assertions anteriores, em especial seleção/limpeza de cliente, layout da Central de Vendas e recuperação de Minha Loja Virtual.
3. TEC-009: repetir a consulta de advisories NPM quando o registry responder com metadados utilizáveis; sem atualização de dependências.
4. UX-ARG-005: investigar autorização por perfil e exposição de dados do OPERADOR; não implementar política nova sem aprovação.
5. TEC-001: registrar decisão de produto/segurança sobre JWT em localStorage.
6. PROD-FRONTEND: obter evidência autorizada do frontend efetivamente implantado; não inferir pelo HEAD da main.
7. BRANCH-BACKUP: decidir backup/restauração antes de sincronizar qualquer worktree.
8. Após resolver os gates e obter autorização explícita do proprietário: registrar um novo SHA como baseline somente na integration/ux-evolution; depois planejar sincronização individual e fast-forward dos agentes, com worktrees limpas e backup aprovado.
9. Onda 2, release, push e deploy continuam fora do escopo e exigem autorização própria.

Os snapshots anteriores deste arquivo descrevem o estado de suas respectivas datas. Este quadro é o estado vigente após a Etapa 05.3.

## Quadro vigente — 05.3.1, baseline local e Onda 2 autorizada (03/12/2026)

| Atividade | Responsável | Estado | Dependência / próximo passo |
|---|---|---|---|
| 05.3.1 saneamento | Codex 02 | PASS: 825/829 frontend, zero falhas, quatro skips; build, TypeScript, lint e smoke PASS | Registrar baseline local; manter limites H2/PostgreSQL |
| 05.4 baseline | Codex 02 | Gate técnico PASS; referência `refs/baselines/ux-05.4` e documentação local | Uso exclusivo para desenvolvimento, sem push/deploy |
| 05.5 sincronização | Codex 02 | Pendente de prova de ociosidade e limpeza por worktree | Somente fast-forward seguro; preservar auditoria `feat/ux-operator-auth` |
| TASK-UX-07 PDV/caixa | Codex 02 | Autorizada na Onda 2 | Corrigir apenas defeitos comprovados; padrão/ordem de pagamento dependem de decisão de produto |
| TASK-UX-08 AppTable 2.0 | Codex 02 | Autorizada na Onda 2 | Mapear consumidores e preservar API; validar módulos representativos |
| TASK-UX-09 OPERADOR | Produto / Codex 02 | BLOCKED POR DECISÃO DE PRODUTO para novas restrições | Relatório 06.1A não comprovou violação de regra documentada; preservar direitos atuais |
| TASK-UX-10 Financeiro | Codex 02 | Autorizada após AppTable 2.0 | Ajustes visuais/operacionais, sem alterar cálculo, contrato ou TEC-013 |
| TASK-UX-11 Configurações | Codex 02 | Autorizada na Onda 2 | Rótulos, legibilidade e responsividade, sem mudar parâmetros ou permissões |

Pendências transversais: TEC-009 (NPM inconclusivo), TEC-001 (JWT), confirmação do frontend implantado, cenários PostgreSQL reais não homologados e aprovação visual das novas interfaces da Onda 2. O backup Git anterior à sincronização foi criado e verificado; o checkpoint da missão contém a localização e o hash.

## Quadro vigente — resultado da execução da Onda 2 (03/12/2026)

| Atividade | Responsável | Estado confirmado | Dependências e próximo passo |
|---|---|---|---|
| 05.4 baseline estável | Codex 02 | PASS; `2905cfc1ccb8a6248e498e2b90bf6c801c5cc06a`, ref local `refs/baselines/ux-05.4` | Preservar como base; não mover nesta execução |
| 05.5 sincronização | Codex 02 | PASS COM RESSALVAS; Copilot sincronizado por fast-forward; Codex e Argon preservados | Só retomar sincronização com ociosidade comprovada e autorização aplicável |
| TASK-UX-07 PDV/caixa | Codex 02 | PASS COM RESSALVAS; aviso de todos os caixas ocupados e atualização do resumo de caixa após abrir/fechar | Ordem/pré-seleção de pagamento não alteradas sem regra de produto aprovada |
| TASK-UX-08 AppTable 2.0 | Codex 02 | PASS COM RESSALVAS; cards em painéis estreitos, ações acessíveis, prioridades e estados preservados; testes integralmente aprovados | `DetailDrawer`, `ConfirmDialog` e `CampoDataPtBr` previstos no backlog amplo não foram implementados nesta execução, cujo escopo detalhado se limitou ao AppTable |
| TASK-UX-09 OPERADOR | Produto / Codex 02 | BLOCKED POR DECISÃO DE PRODUTO; nenhuma permissão alterada | Definir matriz de leitura/ação antes de qualquer recorte visual ou de acesso |
| TASK-UX-10 Financeiro | Codex 02 | PASS COM RESSALVAS; tabelas adaptáveis, status e valores legíveis; TEC-013 preservado | Aprovação visual da candidata; cenários PostgreSQL permanecem fora da validação H2 |
| TASK-UX-11 Configurações e cadastros administrativos | Codex 02 | PASS COM RESSALVAS; rótulos pt-BR, filtros, CPF formatado e URL de Dados Bancários | CPF codificado em regra visual de bloqueio não removido por risco de alterar permissões; validar solução com autorização server-side antes de mudar |
| Nova baseline Onda 2 | Proprietário / Codex 02 | NO-GO; não estabelecida | Aguarda decisão de produto para UX-09 e aprovação visual das mudanças candidatas |
| Onda 3 | Proprietário / Codex 02 | NÃO INICIADA; parada obrigatória respeitada | Aguardar novas instruções; não iniciar nesta missão |

Gate automatizado final: 837 frontend (833 PASS, 0 FAIL, 4 SKIP); build/TypeScript PASS; lint PASS, 0 erros e 2 avisos preexistentes; E2E autenticado skip por falta de credenciais locais. Pendências transversais mantidas: TEC-009 (registry indisponível), TEC-001 (JWT em `localStorage`), matriz OPERADOR, frontend efetivamente implantado não confirmado, cenários PostgreSQL reais e estratégia futura de backup das branches.

## Quadro vigente — Etapa 06.2 / V83 (04/12/2026)

| Tarefa/gate | Responsável | Estado | Próximo passo / dependência |
|---|---|---|---|
| Merge V83 na candidata | Codex 02 | PASS; `e814699606bde3b567e320ddfbec64246b901688`, sem conflitos | Avaliação do proprietário; não promover baseline ainda |
| Migration V83 | Codex 02 | PASS; checksum `1768329388`, aplicada no PostgreSQL sintético | Manter nome de banco `_v82` somente como identificador físico histórico |
| TASK-UX-07 | Codex 02 | PASS COM RESSALVAS | Não definir pagamento padrão/ordem sem decisão de produto |
| TASK-UX-08 | Codex 02 | PASS COM RESSALVAS | AppTable 2.0 integrada; componentes auxiliares do backlog amplo seguem fora do escopo |
| TASK-UX-09 | Produto / Codex 02 | BLOCKED POR DECISÃO DE PRODUTO | Ver decisões pendentes no relatório 06.2; nenhuma permissão foi modificada |
| TASK-UX-10 | Codex 02 | PASS COM RESSALVAS; TEC-013 preservado | Aguardar aprovação visual; sem mudança financeira de regra/contrato |
| TASK-UX-11 | Codex 02 | PASS COM RESSALVAS | Aguardar aprovação visual; nenhum parâmetro ou direito alterado |
| Homologação frontend final | Codex 02 | PASS; 839 (835 PASS, 0 FAIL, 4 SKIP), 886.092 ms | Quatro skips explicitados no relatório; não repetir a suíte sem mudança relevante |
| Smoke autenticado / Kit-Combo navegador | Codex 02 | PASS; 1 smoke e fluxo de conversão com salvamento/reabertura | Dados sintéticos preservados |
| Baseline Onda 2 | Proprietário / Codex 02 | NO-GO; não promovida | Aguardar aprovação visual e decisão de produto UX-09 |
| Onda 3 | Proprietário / Codex 02 | NÃO INICIADA | Parada obrigatória mantida |

Pendências: advisories NPM inconclusivos por registry indisponível; risco JWT em `localStorage`; decisões de permissões OPERADOR; versão de frontend efetivamente implantada não confirmada; limitação de teste PostgreSQL 18.6 versus suporte validado do Flyway até 17; demais cenários PostgreSQL conforme relatório. Worktrees de outros agentes não foram sincronizadas.

## Roadmap vigente após decisão do proprietário — Etapa 06.3 (04/12/2026)

| Tarefa/gate | Responsável | Estado atual | Próximo passo |
|---|---|---|---|
| TASK-UX-09 — gerenciamento de acesso | Produto / Codex 02 | **DEFERRED / FROZEN**; fora do gate de encerramento da Onda 2 | Preservar permissões atuais e manter riscos/relatórios. Reabrir somente quando o proprietário voltar a priorizar a evolução; sem data ou onda definida. |
| Aprovação visual da Onda 2 | Proprietário | PENDENTE | Avaliar o roteiro de `etapa-06.2-consolidacao-onda2-v83.md`; aprovar ou registrar ajustes. |
| Encerramento definitivo / baseline Onda 2 | Proprietário / Codex 02 | AGUARDANDO APROVAÇÃO VISUAL; não promovida | Só considerar promoção após decisão visual expressa. UX-09 não é bloqueador. |
| Onda 3 | Proprietário / Codex 02 | NÃO INICIADA | Aguardar novas instruções; não iniciar nesta etapa. |

Backlog futuro — quando o proprietário priorizar: revisar exposição do resumo do Dashboard a OPERADOR, permissões de leitura/ação financeira, escopo de consulta e operação de caixas/sessões, manutenção de produtos/estoque e permissões de configurações. A análise 06.1A e as propostas existentes permanecem preservadas. Esta pendência não autoriza mudança de código nem de regras atuais.

## Etapa 06.4 — homologação manual (04/12/2026)

- PDV: no navegador local, `/pdv` falhava antes de montar a tela porque o Vite respondia `504 Outdated Optimize Dep` para módulos MUI durante o import dinâmico de `Vendas.tsx`. Reiniciar o Vite da integração com reotimização forçada corrigiu o cache; a tela carregou. Não foi regressão de API nem da regra de sessão. A orientação já existente para todos os Caixas ocupados foi confirmada pelo teste direcionado `PDV explica quando todos os Caixas ativos já têm sessão aberta`.
- Fechamento: `GET /financeiro/cofre/resumo` respondeu `200` com `contas: []`; o ambiente sintético não tinha conta COFRE ativa. Foi criada pela tela **Contas e saldos** a conta local ativa `UX06.4 Cofre Sintético`, com saldo inicial zero. Nenhum movimento ou fechamento foi confirmado.
- Condições de fechamento: dinheiro contado e conferência dos meios continuam obrigatórios. Quando há recolhimento, o botão agora também aguarda conta COFRE e responsável; os campos orientam o próximo passo. Soma da destinação, divergências, conferência PIX e validações do backend permanecem intactas.
- Reprodução local sem gravação: esperado R$ 48,50; contado R$ 48,50; PIX conferido R$ 25,00; cofre R$ 48,50; troco R$ 0,00. O botão habilitou somente após selecionar a conta e preencher o responsável; a janela foi cancelada e a sessão permaneceu aberta.

### Backlog futuro do Caixa — Onda 3, não iniciado

- Simplificar o fechamento e reduzir burocracia operacional.
- Exibir campos conforme o contexto da conferência.
- Organizar melhor a conferência dos meios de pagamento.
- Adequar o fluxo à rotina do pequeno empreendedor que trabalha sozinho.

Esses itens são apenas backlog; não houve reformulação do módulo Caixa nesta etapa.

## Quadro vigente — encerramento da Onda 2 (Etapa 06.5, 04/12/2026)

| Tarefa/gate | Responsável | Estado | Observação |
|---|---|---|---|
| TASK-UX-07 — PDV e Caixa | Codex 02 | **PASS; aprovada visual e operacionalmente** | Correções pontuais 06.4 integradas; pagamento padrão/ordem não alterados. |
| TASK-UX-08 — AppTable 2.0 | Codex 02 | **PASS; aprovada visual e operacionalmente** | Comportamentos existentes e consumidores preservados. |
| TASK-UX-09 — acesso | Proprietário / Codex 02 | **DEFERRED / FROZEN** | Fora do gate; permissões atuais e riscos permanecem documentados. |
| TASK-UX-10 — Financeiro | Codex 02 | **PASS; aprovada visual e operacionalmente** | TEC-013 preservado. |
| TASK-UX-11 — Configurações | Codex 02 | **PASS; aprovada visual e operacionalmente** | Sem mudança de parâmetros ou regras. |
| Baseline Onda 2 | Codex 02 | **PASS — local, desenvolvimento** | `refs/baselines/ux-06.5` → `12cd9b7a`; anterior 05.4 preservada. |
| Onda 3 | Proprietário / Codex 02 | **NÃO INICIADA** | Aguardar nova instrução do proprietário. |

### Gate e pendências técnicas

- Suíte integral frontend: 841 testes, 837 aprovados, 0 falhas, 4 ignorados; 809.256 ms. Build/TypeScript PASS. Lint sem erros, dois avisos preexistentes (`ConfiguracaoFormaPagamentoForm.tsx:104`, `ContaBancariaForm.tsx:53`).
- Quatro testes ignorados continuam documentados como pendência, não resolvidos. Advisories NPM permanecem inconclusivos por indisponibilidade do registry.
- PostgreSQL local 18.6 com Flyway V83/checksum `1768329388`; compatibilidade do PostgreSQL 18.6 e cenários não cobertos pelo H2 ainda pendentes.
- Risco JWT em `localStorage`, exposições registradas sob UX-09 e SHA do frontend efetivamente implantado permanecem pendentes.

### Roadmap futuro — Onda 3 (nenhuma implementação iniciada)

- **Produtos:** reorganizar o cadastro e suas abas de preço, estoque, fornecedores, Kit/Combo e fiscal; simplificar vínculos e cadastros contextuais; tornar a composição mais intuitiva; avaliar distinção entre Kit/Combo, insumos e fracionamento; reaproveitar as regras e a arquitetura existentes.
- **Caixa:** simplificar abertura e fechamento, reduzir burocracia, contextualizar campos, organizar conferência dos pagamentos e adequar o fluxo ao pequeno empreendedor que trabalha sozinho.
- **PDV:** refinar alinhamento das miniaturas aprovadas e avaliar cache. Preservar o pagamento padrão atual até decisão do proprietário.
