# Estratégia Multiagente do Novexa ERP

Fonte oficial de coordenação dos agentes. Complementa os princípios de [AGENTS.md](../../AGENTS.md) e a skill [minimal-work](../../.agents/skills/minimal-work/SKILL.md), preservando as decisões dos documentos de domínio. Instruções explícitas do usuário prevalecem sobre estas regras padrão.

Distribua as responsabilidades ao desenvolvedor ou agente designado, independentemente de ferramenta/modelo. O [índice de contexto](CONTEXT_INDEX.md), o [template de entrega](../development/TASK_TEMPLATE.md) e o [handoff](../development/HANDOFF_TEMPLATE.md) compõem o procedimento de entrada e continuidade.

Papéis de Product Owner/Codex, especificações e modos de execução são definidos em [Política de execução e validação](PROJECT_RULES.md#política-de-execução-e-validação). Este documento detalha a coordenação técnica sem duplicar essa política; DEV_FAST é o padrão e não autoriza publicação.

## 1. Papéis dos agentes

### Responsável backend e integração de schema

Responsável por backend, Java, Spring Boot, JPA, PostgreSQL, arquitetura, regras de negócio, segurança, multiempresa, transações, concorrência, Flyway, integrações entre domínios e testes backend complexos.

Centraliza a reserva/integração de migrations e coordena alterações em schema, `pom.xml`, arquitetura e regras backend. Essa responsabilidade não autoriza trabalho fora da tarefa solicitada. Outro participante só assume esses arquivos após coordenação explícita.

### Responsável frontend funcional

Responsável pelo frontend funcional: React, TypeScript, MUI, páginas, formulários, services, types, rotas, integração HTTP, tratamento de erros, validações, testes frontend e Playwright/E2E.

Não deve decidir regras de negócio backend, criar migrations, alterar schema, `pom.xml` ou backend sem autorização explícita. Deve consumir o contrato acordado e reportar necessidades de mudança ao responsável backend.

### Responsável frontend visual

Responsável pelo refinamento visual solicitado: layout, alinhamento, espaçamento, responsividade, tipografia, ícones, densidade, componentes visuais e pequenos ajustes de UX, seguindo os princípios de produto do AGENTS.md.

Não deve alterar regras de negócio, contratos HTTP, backend, migrations ou autenticação, nem redesenhar a arquitetura frontend. Necessidades funcionais devem ser encaminhadas ao responsável pelo frontend funcional.

## 2. Ownership

| Responsável | Área de responsabilidade |
|---|---|
| Backend/schema | `backend/**`, incluindo `backend/**/db/migration/**` e `pom.xml`; arquitetura de domínio e regras de negócio |
| Frontend funcional | `frontend/src/pages/**`, `frontend/src/services/**`, `frontend/src/types/**`, `frontend/src/routes/**`, `frontend/tests/**` e `frontend/e2e/**` |
| Frontend visual | Refinamento visual em `frontend/src/components/**`, `frontend/src/layouts/**`, `frontend/src/theme/**` e páginas existentes |

Ownership não impede leitura de outra área para entender um contrato. Alterar fora da própria área exige necessidade real, coordenação com o responsável e registro na entrega; as restrições de autorização dos papéis continuam válidas.

Páginas e componentes podem envolver trabalho funcional e visual. Defina um responsável por arquivo durante cada tarefa: a alteração funcional termina antes do refinamento visual no mesmo arquivo. O caminho do arquivo não autoriza mudança de comportamento fora do escopo visual.

## 3. CONTRACT READY

Frontend dependente não começa enquanto o contrato backend estiver mudando. O responsável backend declara **CONTRACT READY** somente quando:

- endpoint e DTO estiverem definidos;
- regra principal estiver implementada;
- testes backend estiverem passando;
- nenhum outro agente estiver alterando simultaneamente esse contrato.

A entrega deve identificar o commit/baseline validado e o contrato disponível. O agente frontend deve trabalhar sobre essa base. Se o contrato precisar mudar, coordene a mudança e suspenda o trabalho dependente até uma nova declaração de CONTRACT READY; não ajuste os dois lados simultaneamente.

## 4. Git e worktrees

**1 tarefa = 1 objetivo = alterações identificáveis e isoláveis.** Branch/worktree separado e commits dependem da autorização aplicável, conforme AGENTS.md.

Antes de começar, execute:

```powershell
git status
git branch --show-current
git log --oneline -10
```

Confirme branch, baseline, staging e alterações pendentes. Identifique o que pertence à tarefa e preserve trabalhos paralelos. Alterações pendentes, por si só, não exigem interrupção: prossiga apenas se o incremento puder ser isolado com segurança e sem sobrescrever trabalho alheio. Se houver sobreposição de autoria incerta ou não for possível separar o escopo, pare e coordene.

Em trabalho individual, continue no worktree autorizado e confirme a base integrada indicada para a tarefa. `main` não representa automaticamente produção; consulte o manifesto da última release e os commits/branches efetivos. Crie ou troque branch/worktree quando uma segunda frente paralela precisar de isolamento e houver autorização; não sincronize descartando alterações locais. Use o baseline definido e transporte somente o incremento da tarefa.

Na segunda frente, use branch exclusiva por tarefa e worktree independente, criada a partir da base integrada autorizada. Reserve portas de API/Vite e banco local diferentes antes de iniciar processos; não compartilhe `target`, `node_modules`, `.env` mutável nem diretórios de build. Use credenciais locais de privilégio limitado. Desenvolvedores secundários não recebem acesso produtivo. Não altere worktrees de terceiros nem interfira em releases em andamento. O [padrão de ambiente](../development/AMBIENTES_PARALELOS.md) mostra como conferir portas e configurações existentes sem criar serviços ociosos.

## 5. Commits e conclusão

Desenvolvimento local pode ser concluído sem commit, após implementação, verificações proporcionais ao risco e documentação pertinente. Commit, push e deploy exigem autorização explícita; DEV_FAST e VALIDATION não os executam automaticamente. Antes de um commit autorizado:

1. Execute os testes necessários, build e lint quando aplicáveis.
2. Execute `git diff --check` e revise o diff da tarefa.
3. Adicione arquivos explicitamente com `git add <arquivo>` ou selecione trechos com `git add -p <arquivo>`.
4. Revise `git diff --cached`, execute `git diff --cached --check` e confirme que somente alterações da tarefa estão staged.

Evite `git add .` e `git add -A` quando houver alterações de outras tarefas. Não inclua arquivos gerados ou alterações alheias para obter um status limpo.

Depois do commit autorizado, execute `git status` e confirme que somente o escopo aprovado foi incluído. Não limpe alterações paralelas para obter worktree limpo; preserve e informe pendências. Não faça push sem autorização explícita.

## 6. Continuidade de tarefa

Ao assumir trabalho de outro agente, continue do estado atual; não comece do zero. Verifique `git status`, `git log`, `git diff`, o staged diff quando existir, commits relacionados e testes atuais.

Identifique quais alterações pendentes pertencem à mesma tarefa antes de prosseguir. Preserve o que estiver correto, continue no ambiente autorizado, complete somente o que falta e corrija apenas problemas comprovados. Trabalhos paralelos identificados e separáveis devem ser preservados; sobreposição incerta ou impossibilidade de isolamento exige coordenação, sem descarte.

## 7. Concorrência entre agentes

Dois agentes não devem alterar simultaneamente a mesma entidade, service, controller, migration, arquivo estrutural, contrato em evolução ou fluxo de domínio, mesmo em branches diferentes.

Cada tarefa deve declarar objetivo, domínio/arquivos, responsável, dependências e critério de conclusão. Trabalho paralelo deve ficar em áreas independentes. Quando houver dependência, o responsável pelo contrato termina primeiro; o agente dependente começa após CONTRACT READY. Combine a transferência de responsabilidade antes de editar arquivos compartilhados.

## 8. Migrations

O integrador designado é o responsável pela reserva de números e integração de migrations, independentemente da ferramenta ou modelo usado. Outros participantes propõem schema e dependências; só criam migrations após coordenação explícita.

Antes de criar uma migration, liste as existentes em `backend/novexa-api/src/main/resources/db/migration/` e confira o baseline de integração e as reservas de tarefas em andamento. Nunca presuma que um número está livre.

- Mantenha uma única reserva ativa de migration por vez, coordenada pelo responsável e conferida no [registro compartilhado de reservas](../development/MIGRATION_RESERVATIONS.md).
- Registre número, objetivo, responsável e branch na entrega/coordenação da tarefa antes de criar o arquivo.
- Nunca altere uma migration já aplicada nem crie duas com o mesmo número.
- Se houver disputa de numeração, pare antes de criar a migration e coordene a resolução.
- Integre a migration ou coordene a liberação da reserva antes de reservar a próxima.
- Produção 0.2.0 chegou a V78. A próxima migration produtiva deve ter versão superior a V78 e considerar o histórico aplicado, não apenas o maior arquivo do worktree. V64–V70 históricas de branches locais não foram aplicadas na produção da 0.2.0; não as execute retroativamente nem reutilize seus números. Propostas isoladas são renumeradas ou reconciliadas pelo integrador antes de entrar na base comum.
- Teste a evolução em PostgreSQL descartável com baseline compatível. Em banco local divergente, compare `flyway_schema_history` somente por leitura, preserve os dados e prepare cópia descartável; não use `repair`, `clean` ou `outOfOrder` automaticamente.

## 9. Arquivos compartilhados

`CURRENT_STATE.md`, `arquitetura.md`, `package.json`, `pom.xml` e configurações globais exigem coordenação especial. Não os altere em paralelo com outro agente. Defina quem será responsável pela integração dessas alterações antes de editar.

Quando a documentação compartilhada estiver sob responsabilidade da integração, os agentes entregam as atualizações necessárias no resumo, sem editar simultaneamente os documentos. O integrador incorpora essas atualizações depois de validar o resultado e antes de concluir a etapa.

## 10. Função dos documentos

| Documento | Responsabilidade |
|---|---|
| [AGENTS.md](../../AGENTS.md) | Princípios globais obrigatórios e sequência de trabalho |
| [agent-workflow.md](agent-workflow.md) | Coordenação entre agentes |
| [SYSTEM_CONTEXT.md](SYSTEM_CONTEXT.md) | Visão geral do sistema e guia de consulta |
| [CURRENT_STATE.md](CURRENT_STATE.md) | Estado real implementado e limitações verificadas |
| [arquitetura.md](arquitetura.md) | Arquitetura estrutural, relacionamentos e integrações |
| [estoque.md](estoque.md) | Regras oficiais de Estoque |
| [financeiro.md](financeiro.md) | Regras oficiais de Financeiro |
| Relatórios e auditorias | Evidências históricas; não são fonte oficial de arquitetura |

Consulte somente os documentos pertinentes e não duplique regras de domínio no workflow. A matriz de atualização documental permanece no AGENTS.md.

## 11. CURRENT_STATE

Registre funcionalidades realmente implementadas e limitações verificadas; não marque intenção, planejamento ou validação pendente como conclusão.

Atualize após marcos importantes, refletindo o estado integrado real da `main` ou do baseline explicitamente identificado. Uma alteração ainda restrita à branch deve indicar essa condição e não ser apresentada como já integrada. Tarefas puramente visuais sem impacto funcional não exigem atualização do CURRENT_STATE.

## 12. Auditorias e diagnósticos antigos

Antes de corrigir algo relatado anteriormente:

1. Confirme que o problema ainda existe.
2. Verifique os commits recentes.
3. Confira o estado atual do código e dos testes.
4. Reproduza o comportamento quando possível.

Nunca implemente automaticamente uma correção apenas porque apareceu em relatório antigo. Preserve auditorias datadas como histórico e registre a evolução no documento responsável pelo estado atual.

## 13. Validação por agente

Siga o modo definido em AGENTS.md. Em DEV_FAST, execute testes direcionados às regras/componentes alterados, incluindo integridade crítica; amplie somente por risco, mudança relevante, falha ou lacuna concreta. Em VALIDATION/RELEASE, valide integração e regressões pertinentes à composição final. A tabela orienta verificações por escopo, sem impor suíte global ou builds repetidos automaticamente; comandos são executados no diretório correspondente.

| Responsável/escopo | Verificações proporcionais ao modo e à alteração |
|---|---|
| Backend, em `backend/novexa-api` | Maven com testes selecionados; compilação/build conforme necessidade e `git diff --check`. Suíte completa somente se justificada. |
| Frontend funcional, em `frontend` | Testes dos componentes/contratos alterados; build/TypeScript e lint pertinentes ao modo/risco; `git diff --check`. |
| Frontend visual, em `frontend` | Conferência visual/responsiva do escopo e testes afetados; build/lint quando necessários ou em validação consolidada; `git diff --check`. |
| Documentação somente Markdown | `git diff --check`, revisão de `git diff`, `git diff --stat` e staged diff; Maven/npm não são necessários |

Quando houver migration, valide PostgreSQL/Flyway em ambiente seguro, preferencialmente descartável, quando disponível. Não apague bancos existentes para validar; reporte a verificação como pendente se não puder executá-la.

Execute E2E direcionado quando exigido pela tarefa ou necessário para cobrir risco/lacuna de integração. Confira os scripts disponíveis e selecione os cenários pertinentes. Execução necessária ausente/bloqueada deve ser reportada; E2E ignorado/skipped não comprova sucesso funcional. Não altere scripts ou dependências fora do escopo apenas para satisfazer esta lista.

## 14. Limites de escopo

Todos os agentes devem fazer somente a tarefa pedida, preservar código funcional, evitar refatoração não solicitada e não criar infraestrutura futura sem necessidade. Não atualize dependências sem necessidade e autorização; nunca altere Java, Spring Boot ou React automaticamente. Ao concluir o escopo, pare.

## 15. Entrega padrão

Entregue um resumo curto contendo:

- estado encontrado e o que já estava pronto;
- o que mudou e arquivos modificados;
- testes/verificações executados e resultados, incluindo falhas ou itens não executados;
- branch e commit;
- pendências reais, dependências e atualização documental necessária à integração.

Inclua CONTRACT READY quando os critérios forem atendidos. Evite relatórios extensos sem necessidade.

## 16. Fluxo recomendado e integração

```text
Responsável backend → regra de negócio → testes → CONTRACT READY
Responsável frontend funcional → integração com o contrato → testes
Responsável frontend visual → refinamento quando solicitado → validação
Integração autorizada → composição final → validação pertinente → publicação autorizada na main
```

Quando houver integração autorizada, o responsável reúne os incrementos/commits aprovados, resolve conflitos de forma coordenada, confere migrations e documentação e valida o resultado combinado. Branch/worktree de integração não é obrigatório por padrão. Testes isolados de cada agente não substituem a validação da integração.

Implementações concluídas seguem para commits e PRs/revisão quando autorizados; o revisor confere regras, testes, contratos e impactos. O integrador escolhe a base autorizada, registra o estado integrado e prepara manifesto de cada release com funcionalidades incluídas e excluídas. A publicação exige autorização própria e artefatos identificados; registre commit, JAR/imagem, migrations, deployment e verificação operacional. Aprovação dos testes ou do PR não significa publicação.

## 17. Main e baseline

O HEAD versionado de `main` identifica apenas aquela branch; o worktree principal pode conter desenvolvimento local ainda não integrado. A release 0.2.0 foi publicada a partir do commit funcional `d26a5c819c6ff61534f445bd9fcdbfdaf5b471b7` na branch `integration/pos-release-0.2.0`, com Flyway V78. Antes de iniciar, confirme o manifesto e o estado remoto atual, identifique a base integrada autorizada e compare com o worktree escolhido. Não apresente alterações locais como integradas ou publicadas. O integrador informa a base validada das próximas tarefas.

Antes de iniciar uma tarefa, confira a relação entre baseline indicado e estado local. Não execute sincronização, troca de ambiente ou descarte automaticamente para obter árvore limpa. Aplique as regras de isolamento da seção 4; divergência que impeça evolução segura exige coordenação. Concluir desenvolvimento local não autoriza integração ou publicação automática.

## 18. Prompts curtos

- Backend: "Siga AGENTS.md, CONTEXT_INDEX.md e agent-workflow.md. Base autorizada: ... Tarefa: ..."
- Frontend funcional: "Siga AGENTS.md, CONTEXT_INDEX.md e agent-workflow.md. Contrato backend está CONTRACT READY no commit ... Tarefa: ..."
- Frontend visual: "Siga AGENTS.md, CONTEXT_INDEX.md e agent-workflow.md. Tarefa visual: ..."
