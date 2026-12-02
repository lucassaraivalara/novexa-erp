# Referencia das skills da evolucao UX/UI

## Inventario global confirmado para GitHub Copilot

| Skill | Origem | Commit/referencia |
|---|---|---|
| `agent-browser` | `vercel-labs/agent-browser` | `f25c7e6a70c77a511b09ab9339f` |
| `web-design-guidelines` | `vercel-labs/agent-skills` | `5a37a6329fbad3666c3207392a6a7c0110e92efb`; skill `1.1.0` |
| `vercel-react-best-practices` | `vercel-labs/agent-skills` | `5a37a6329fbad3666c3207392a6a7c0110e92efb`; skill `1.0.0` |
| `webapp-testing` | `anthropics/skills` | `6e83444ffacecd38b93d1be8381967de84a427f6` |
| `impeccable` | `pbakaus/impeccable` | commit `9aa25c2e400c39d5644d4d17d9323de450141de1`; script `0.1.15` |
| `frontend-design` | `anthropics/skills` | `6e83444ffacecd38b93d1be8381967de84a427f6` |
| `vercel-composition-patterns` | `vercel-labs/agent-skills` | `5a37a6329fbad3666c3207392a6a7c0110e92efb`; skill `1.0.0` |

Os lockfiles globais sao a referencia desta frente. Nenhuma instalacao foi alterada durante a Etapa 02.

## Ferramentas

- Agent Browser: CLI `0.45.0`, Chrome local instalado.
- Playwright Node: `1.63.0`.
- Python Playwright: `1.65.3`.
- Chromium Playwright instalado.
- O terminal do Codex CLI respondeu com `codex-cli 0.172.0`; nenhuma configuracao de permissao foi alterada.

## Matriz por agente

| Skill | Codex | Argon | Copilot |
|---|---:|---:|---:|
| `agent-browser` | Sim | Sim | Sim |
| `impeccable` | Sim | Sim | Nao previsto |
| `frontend-design` | Sim | Sim | Nao previsto |
| `web-design-guidelines` | Sim | Sim | Sim |
| `vercel-react-best-practices` | Sim | Nao previsto | Sim |
| `vercel-composition-patterns` | Sim | Nao previsto | Nao previsto |
| `webapp-testing` | Sim | Sim | Sim |

## Precedencia efetiva

- Todas as worktrees possuem a copia historica local
  `.agents/skills/web-design-guidelines` removida nesta etapa.
- Por precedencia, `web-design-guidelines` passa a carregar a instalacao global
  `1.1.0` em Codex, Argon e Copilot.
- `impeccable` nao possui copia local nas worktrees; carrega a global registrada
  no commit `9aa25c2e400c39d5644d4d17d9323de450141de1`.
- As demais skills listadas nao possuem copia local nas worktrees e usam os
  diretorios globais registrados neste documento.
