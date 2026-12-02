# Registro de achados de auditoria

Relatórios completos e evidências estão vinculados por etapa. Achados técnicos
da Etapa 03.3 foram registrados na [auditoria complementar](./etapa-03.3-auditoria-tecnica.md).

| ID | Agente | Área | Severidade | Evidência resumida | Responsável | Estado |
|---|---|---|---|---|---|---|
| TEC-001 | Codex | Segurança de sessão | Média | JWT persistido em `localStorage`; risco condicional a script da mesma origem | A definir | Confirmado; decisão pendente |
| TEC-002 | Codex | Design system | Média | `layoutTokens` captura valores do tema claro no import | A definir | Confirmado |
| TEC-003 | Codex | Componentes compartilhados | Média | `AppTable` com API extensa, props legadas e cerca de 28 consumidores | A definir | Confirmado |
| TEC-004 | Codex | Formulários | Média | `ProdutoForm.tsx` tem 1.259 linhas e integra upload/cadastro | A definir | Confirmado |
| TEC-005 | Codex | PDV | Média | Módulo de venda concentra 686 linhas e fluxo operacional sensível | A definir | Confirmado |
| TEC-006 | Codex | Performance | Média | Entrada 471,73 kB e chunk de análise 410,32 kB antes de gzip | A definir | Confirmado |
| TEC-007 | Codex | Automação E2E | Média | Smoke procura “Entrar”; tela atual apresenta “Acessar” | A definir | Confirmado |
| TEC-008 | Codex | Confiabilidade de testes | Média | Colisão Vite/cache, timeouts e diretório de evidência ausente | A definir | Confirmado; parte das falhas inconclusiva |
| TEC-009 | Codex | Vulnerabilidades npm | Indeterminada | Registry de advisories inacessível nas duas consultas | A definir | Inconclusivo |
| TEC-010 | Codex | Roteamento | Baixa | RouterProvider wildcard contém rotas internas; sem falha reproduzida | A definir | Hipótese |
| TEC-011 | Codex | Ambiente de auditoria | — | CORS, login sintético e dados, bloqueios descritos em 03.1, passaram após 03.0/03.0.1 | — | Resolvido |
