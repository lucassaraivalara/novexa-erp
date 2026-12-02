# Registro de achados de auditoria

Nenhuma auditoria visual foi iniciada nesta etapa.

| ID | Agente | Area | Severidade | Evidencia | Responsavel | Estado |
|---|---|---|---|---|---|---|
| - | - | - | - | - | - | Nenhum achado |

> A tabela acima preserva o snapshot histórico anterior às auditorias. O registro vigente de achados e gates está abaixo; estados “resolvido no branch” não significam integrado.

## Achados e gates vigentes — COORD-02 (02/12/2026)

| ID | Agente | Área | Severidade | Evidência / estado atual | Responsável | Estado |
|---|---|---|---|---|---|---|
| TEC-001 | Codex 01 | Segurança de sessão | Média | JWT permanece em localStorage; a decisão de mitigação não foi tomada | Proprietário + responsável técnico | Pendente |
| TEC-002 | Codex / Argon | Tokens e temas | Média | Tokens reativos e semânticos evoluídos nos commits Argon; código ainda não integrado | Argon / integração | Resolvido no branch Argon; homologar integrado |
| TEC-007 | Codex 01 | Smoke E2E | Média | Seletor alinhado ao formulário atual; smoke 1/1 aprovado na 04.2 | Codex 01 | Resolvido na 04.2; integração pendente |
| TEC-008 | Codex 01 | Isolamento do runner e confiabilidade | Média | Cache, diretórios e alvo E2E isolados; suíte integral ainda precisa rodar após integração | Codex 01 / integração | Mitigado na 04.2; gate final pendente |
| TEC-009 | Codex 01 | Vulnerabilidades NPM | Indeterminada | Registry de advisories inacessível; presença, severidade e alcance não confirmados | Codex 02 / responsável por dependências | Inconclusivo; sem atualização de dependências |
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

O relatório do Argon registra, entre outros resultados, login 1/4, ui-components 2/3, secondary-ui-components 4/6, sidebar-fixar 0/8 e layout 6/20. O relatório atribui as diferenças a contratos antigos de texto, tema, acessibilidade e estrutura da Sidebar. Estes resultados não foram reexecutados nesta atualização e não devem ser tratados como testes aprovados; o conjunto final precisa ser reconciliado e executado após integração.
