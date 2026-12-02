# Evolucao UX/UI do Novexa ERP

## Base e alcance

- Base oficial: `ce74133dacef2cc3b2614a586c2dd82d0264d891`
- Branch central: `integration/ux-evolution`
- Release: `release/0.2.0-v82`
- Worktree oficial existente: `C:\Users\lucas\IdeaProjects\novexa-erp\.worktrees\regularize-main-0.2.0-v81`
- Esta estrutura nao utiliza `preserve/main-local-20261130`

## Roadmap das oito etapas

1. Skills e ferramentas
2. Estrutura Git e ambientes isolados
3. Auditoria visual e usabilidade
4. Propostas e especificacoes UX/UI
5. Desenvolvimento principal pelo Codex
6. Desenvolvimento secundario e propostas pelo Argon
7. Validacao funcional, regressao e qualidade pelo Copilot
8. Integracao aprovada e preparacao de publicacao

As etapas 3 a 8 dependem de aprovacao e nao fazem parte desta Etapa 02.

## Responsabilidades

| Agente | Branch | Worktree | Responsabilidade |
|---|---|---|---|
| Codex | `feat/ux-development` | `C:\Users\lucas\IdeaProjects\novexa-erp-ux-evolution\codex` | Desenvolvimento principal, implementacao e resolucao tecnica |
| Argon | `audit/ux-review` | `C:\Users\lucas\IdeaProjects\novexa-erp-ux-evolution\argon` | Auditoria visual, usabilidade, propostas e desenvolvimento secundario |
| Copilot | `chore/ux-quality` | `C:\Users\lucas\IdeaProjects\novexa-erp-ux-evolution\copilot` | Documentacao, qualidade, testes de regressao e integracao |

Os agentes nao devem editar simultaneamente os mesmos arquivos sem registrar a responsabilidade em uma tarefa ou handoff.

## Ambientes locais

| Ambiente | Backend | Frontend | PostgreSQL |
|---|---|---:|---|
| Integracao | `http://127.0.0.1:8080` | `http://127.0.0.1:5173` | `novexa_ux_evolution_v82` |
| Codex | `http://127.0.0.1:8081` | `http://127.0.0.1:5174` | `novexa_ux_codex_v82` |
| Argon | `http://127.0.0.1:8082` | `http://127.0.0.1:5175` | `novexa_ux_argon_v82` |
| Copilot | `http://127.0.0.1:8083` | `http://127.0.0.1:5176` | `novexa_ux_copilot_v82` |

Todos os bancos foram criados localmente no PostgreSQL 18 e iniciados com Flyway ate V82. O Hibernate permanece em `validate`.

Usuarios sinteticos:

- CPF, senha e perfis ficam fora do Git em `C:\Users\lucas\.copilot\session-state\196d3d34-215a-447a-9035-3acbe1440835\files\novexa-ux-test.env`.
- Cada banco possui uma empresa sintetica e um usuario `ADMIN` e um usuario `OPERADOR`, sem dados reais.
- Os logins dos quatro bancos foram provisionados sem credenciais no Git.
- O login do Codex e do Argon foi validado para ambos os perfis contra `POST /auth/login`.

## Como abrir os agentes

### Codex

Abra exatamente a worktree:

```powershell
code "C:\Users\lucas\IdeaProjects\novexa-erp-ux-evolution\codex"
```

No terminal integrado:

```powershell
cd "C:\Users\lucas\IdeaProjects\novexa-erp-ux-evolution\codex"
codex
```

### Argon / Antigravity

Na interface do Antigravity, use Abrir Pasta/Folder e selecione:
`C:\Users\lucas\IdeaProjects\novexa-erp-ux-evolution\argon`.
Confirme que o terminal integrado esta nessa pasta antes de executar comandos.

### Copilot

Abra exatamente a worktree:

```powershell
code "C:\Users\lucas\IdeaProjects\novexa-erp-ux-evolution\copilot"
```

## Como iniciar ou encerrar os ambientes

```powershell
Set-Location "C:\Users\lucas\IdeaProjects\novexa-erp-ux-evolution\integration"
.\scripts\ux-evolution-env.ps1 -Action start -Agent codex
.\scripts\ux-evolution-env.ps1 -Action status -Agent codex
.\scripts\ux-evolution-env.ps1 -Action stop -Agent codex
```

Troque `codex` por `argon`, `copilot` ou `integration`.

## Inicializacao

Use o script central da branch integration:

```powershell
Set-Location "C:\Users\lucas\IdeaProjects\novexa-erp-ux-evolution\integration"
.\scripts\ux-evolution-env.ps1 -Action start -Agent codex
.\scripts\ux-evolution-env.ps1 -Action status -Agent codex
.\scripts\ux-evolution-env.ps1 -Action stop -Agent codex
```

Substitua `codex` por `argon`, `copilot` ou `integration` conforme o ambiente.
O script exige `DB_PASSWORD` no ambiente do processo, cria JWT temporario,
usa somente o perfil `local`, define banco e porta exclusivos e aponta OCI para
um namespace/bucket local inexistente. O encerramento usa os PID locais guardados
fora do Git em `%LOCALAPPDATA%\NovexaUX`.

Nao use `application-prod`, `DB_URL` de producao, credenciais OCI, buckets reais ou endpoints de escrita produtivos.

## Procedimento de integracao

1. Codex e Argon trabalham somente em suas worktrees e branches.
2. Alteracoes terminadas devem ser documentadas no handoff da respectiva branch.
3. Copilot executa testes e registra evidencias sem alterar regras de negocio.
4. Copilot abre o handoff para revisao conjunta.
5. Apos aprovacao, integra-se um lote por vez em `integration/ux-evolution`.
6. O branch central so avanca apos build, testes e Flyway validate.
7. Nao mesclar direto na `main` nesta frente.
8. Nao executar deploy, push ou merge na main nesta Etapa 02.

## Validacoes da Etapa 02

- Frontend: build Vite/TypeScript aprovado.
- Backend local: startup aprovado, health HTTP 200 e login sintetico aprovado.
- Flyway: V82 aplicada com sucesso nos quatro bancos isolados.
- Maven: 3235 testes executados, 1 falha, 0 erros; a falha foi
  `br.com.novexa.erp.controller.LojaVirtualRedeTest.fluxoAdministrativoPorRedeComTenantELoteParcial`,
  no assertion da linha 52. Nenhuma regra de negocio ou teste foi alterado nesta etapa.
- npm reportou 12 vulnerabilidades no conjunto de dependencias do frontend;
  nenhuma atualizacao de pacote foi realizada nesta preparacao.

## Pendencias separadas

| ID | Tipo | Descricao | Acao nesta etapa |
|---|---|---|---|
| PEND-001 | Dependencias npm | 12 vulnerabilidades reportadas pelo npm; 10 moderadas, 1 alta e 1 critica | Registrada, sem atualizacao |
| PEND-002 | Teste Maven | `LojaVirtualRedeTest.fluxoAdministrativoPorRedeComTenantELoteParcial` falha no assertion da linha 52 | Registrada, sem alteracao do teste |
| PEND-003 | Terminal Codex | Investigacao anterior nao encontrou falha no CLI; `codex-cli 0.172.0` foi confirmado | Registrada como limitacao operacional a acompanhar |

## Relatorios e achados

- Achados de auditoria do Argon: `docs/ux-evolution/achados.md`
- Decisoes de UX/UI: `docs/ux-evolution/decisoes.md`
- Controle de tarefas e arquivos: `docs/ux-evolution/tarefas.md`
- Referencia das skills: `docs/ux-evolution/skills.md`
