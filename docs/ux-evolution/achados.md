# Registro de achados de auditoria

Relatórios completos e evidências estão vinculados por etapa. Achados técnicos
da Etapa 03.3 e seu saneamento na Etapa 04.2 estão registrados nas
[auditorias complementares](./etapa-03.3-auditoria-tecnica.md) e
[saneamento técnico](./etapa-04.2-saneamento-tecnico.md). A correção pontual
do TEC-013 está registrada em [Etapa 04.3](./etapa-04.3-correcao-tec-013.md).

| ID | Agente | Área | Severidade | Evidência resumida | Responsável | Estado |
|---|---|---|---|---|---|---|
| TEC-001 | Codex | Segurança de sessão | Média | JWT persistido em `localStorage`; risco condicional a script da mesma origem | A definir | Confirmado; decisão pendente |
| TEC-002 | Codex | Design system | Média | `layoutTokens` captura valores do tema claro no import | A definir | Confirmado |
| TEC-003 | Codex | Componentes compartilhados | Média | `AppTable` com API extensa, props legadas e cerca de 28 consumidores | A definir | Confirmado |
| TEC-004 | Codex | Formulários | Média | `ProdutoForm.tsx` tem 1.259 linhas e integra upload/cadastro | A definir | Confirmado |
| TEC-005 | Codex | PDV | Média | Módulo de venda concentra 686 linhas e fluxo operacional sensível | A definir | Confirmado |
| TEC-006 | Codex | Performance | Média | Entrada 471,73 kB e chunk de análise 410,32 kB antes de gzip | A definir | Confirmado |
| TEC-007 | Codex | Automação E2E | Média | Smoke desatualizado procurava “Entrar” enquanto login apresenta “Acessar” | Codex | Resolvido na 04.2; smoke passou 1/1 |
| TEC-008 | Codex | Confiabilidade de testes | Média | Cache Vite compartilhado, alvos E2E implícitos e diretórios de evidência ausentes | Codex | Mitigado na 04.2; suíte ainda contém um defeito real da aplicação |
| TEC-009 | Codex | Vulnerabilidades npm | Indeterminada | Registry de advisories inacessível; sem inventário de advisories | A definir | Inconclusivo; revalidação bloqueada na 04.2 |
| TEC-010 | Codex | Roteamento | Baixa | RouterProvider wildcard contém rotas internas; sem falha reproduzida | A definir | Hipótese |
| TEC-011 | Codex | Ambiente de auditoria | — | CORS, login sintético e dados, bloqueios descritos em 03.1, passaram após 03.0/03.0.1 | — | Resolvido |
| TEC-012 | Codex | Testes automatizados | Média | Fixtures/seletores não acompanhavam contratos atuais de navegação, moeda, unidade do PDV e saldo de crédito | Codex | Resolvido na 04.2; testes direcionados passaram |
| TEC-013 | Codex | Financeiro | Média | Saldo inicial `1.234,56` era rejeitado por conversão local incompatível com agrupamento brasileiro | Codex | Resolvido na 04.3; testes direcionados passaram |
