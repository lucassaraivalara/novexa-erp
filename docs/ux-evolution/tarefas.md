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
