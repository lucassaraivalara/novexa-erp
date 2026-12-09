# Evolucao UX/UI do Novexa ERP

> **Estado vigente:** esta linha do tempo preserva o corte histórico da Etapa 03.0.2. A atualização corrente de etapas, aprovações, tarefas e integração está registrada em **Atualização COORD-02** abaixo.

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
- Na Etapa 02, os logins do Codex e do Argon foram validados diretamente contra `POST /auth/login`; isso nao equivale a homologacao atual pela interface.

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

### Sincronizacao futura das worktrees

As quatro pastas sao worktrees do mesmo repositorio local. Depois que as
correcoes forem aprovadas e commitadas em `integration/ux-evolution`, atualizar
cada branch agente individualmente, sem rebase:

```powershell
git -C "C:\Users\lucas\IdeaProjects\novexa-erp-ux-evolution\codex" merge --ff-only integration/ux-evolution
git -C "C:\Users\lucas\IdeaProjects\novexa-erp-ux-evolution\argon" merge --ff-only integration/ux-evolution
git -C "C:\Users\lucas\IdeaProjects\novexa-erp-ux-evolution\copilot" merge --ff-only integration/ux-evolution
```

Antes de cada merge, verificar `git status --short --branch` na worktree
correspondente. Se houver alteracoes locais ou o fast-forward nao for possivel,
parar e coordenar; nao descartar nem reescrever commits dos agentes. A
sincronizacao da Etapa 03.0 nao foi executada; a situacao atual esta registrada
em `etapa-03.0.1-homologacao.md`.

## Validacoes da Etapa 02

- Frontend: build Vite/TypeScript aprovado.
- Backend local: startup aprovado, health HTTP 200 e login sintetico aprovado.
- Flyway: V82 aplicada com sucesso nos quatro bancos isolados.
- Maven: 3235 testes executados, 1 falha, 0 erros; a falha foi
  `br.com.novexa.erp.controller.LojaVirtualRedeTest.fluxoAdministrativoPorRedeComTenantELoteParcial`,
  no assertion da linha 52. Nenhuma regra de negocio ou teste foi alterado nesta etapa.
- npm reportou 12 vulnerabilidades no conjunto de dependencias do frontend;
  nenhuma atualizacao de pacote foi realizada nesta preparacao.

## Etapa 03.0: saneamento e revalidacao

### Causas e correcoes

- O perfil local tinha CORS fixo para a porta 5173. Agora usa
  `LOCAL_CORS_ALLOWED_ORIGINS`, com padrao restrito a `127.0.0.1:5173`;
  o script central informa uma origem loopback exata e exclusiva por agente.
- Os CPFs anteriores nao passavam pelo validador real do formulario. Os
  usuarios sinteticos foram atualizados nos quatro bancos com CPFs validos,
  sem alterar a regra de validacao nem expor as credenciais.
- O perfil local ainda selecionava servicos OCI. O cliente e o servico OCI
  agora ficam fora do perfil `local`; `LocalFileStorageService` grava somente
  sob `%LOCALAPPDATA%\NovexaUX\storage\<agente>`. O runner define apenas
  placeholders OCI nao utilizados nesse perfil; o endpoint publico da API
  tambem e loopback.
- O runner agora define a origem CORS, API e diretorio de imagens por agente,
  usa `--strictPort` e recusa iniciar se as portas atribuidas estiverem ocupadas.

### Evidencias da validacao

- Ao encerrar a Etapa 03.0, a branch central ainda estava em `46e373fb`; nao
  houve sincronizacao, commit, push ou deployment naquela etapa.
- Backend de integracao recompilado com `mvnw clean -DskipTests compile`:
  BUILD SUCCESS. `mvnw -Dtest=LocalFileStorageServiceTest test`: 2 testes,
  0 falhas/erros, cobrindo round-trip local, remocao e rejeicao de chaves
  fora do tenant/padrao.
- Backend local na porta 8080: health HTTP 200; Flyway e banco de integracao
  permanecem na V82. O preflight aceitou somente `http://127.0.0.1:5173`
  entre as origens testadas; rejeitou 5174, 5175, 5176 e `evil.example`
  com HTTP 403.
- Playwright Python 1.65.3 autenticou ADMIN e OPERADOR pelo formulario real,
  sem injetar tokens. Dashboard, Produtos, Estoque, Financeiro e PDV abriram;
  todas as chamadas de API observadas retornaram HTTP 200 e nao houve erros
  JavaScript. O teste bloqueou trafego externo; pedidos de fontes externas
  foram bloqueados intencionalmente.
- Agent Browser 0.45.0 passou `doctor` (9 aprovados, 0 avisos/falhas), abriu
  a pagina de login local e produziu snapshot acessivel. Nao foi observado
  daemon ativo nem repetida a falha anterior de sessao. O Chrome for Testing
  instalado e 158.0.8127.91; a ferramenta avisou que existe build mais nova
  e reportou correcoes de seguranca pendentes. Nao foi atualizado nesta etapa.

### Matriz dos ambientes

| Ambiente | Frontend | Backend | Resultado |
|---|---|---|---|
| Integracao | 5173 ativo | 8080 ativo | Login ADMIN/OPERADOR, CORS e rotas funcionais validados; dados operacionais insuficientes |
| Codex | 5174 ativo | 8081 indisponivel | Sem backend, portanto login/CORS navegador nao homologados; worktree preservada |
| Argon | 5175 ocupado por um processo Vite iniciado da worktree Codex | 8082 indisponivel | Nao ha evidencia de frontend Argon nem backend; sem homologacao |
| Copilot | 5176 indisponivel | 8083 indisponivel | Ambiente nao iniciado; sem homologacao |

As worktrees e processos dos agentes nao foram alterados ou encerrados. A
configuracao do runner para as quatro origens foi revisada, mas somente a
origem do ambiente de integracao foi exercitada contra um backend ativo.

### Dados e limitacoes

- Cada um dos quatro bancos isolados tem Flyway V82, uma empresa e dois
  usuarios sinteticos. As tabelas de produtos, estoque, clientes, fornecedores,
  vendas, caixas/sessoes e financeiro consultadas estao vazias. Portanto, os
  dados atuais **nao sao suficientes** para auditorias operacionais completas;
  nenhum dado comercial foi inserido nesta etapa.
- O Codex ainda nao teve seu terminal interno diagnosticado pela interface.
  PowerShell do host executou o Maven Wrapper e o runner; isso nao confirma
  nem corrige a limitacao especifica do terminal do Codex. Nenhuma protecao
  foi desativada ou permissao ampliada.
- A auditoria visual nao foi iniciada. Nao houve alteracao das worktrees
  Codex/Argon/Copilot, da `main`, do Site-Loja ou de ambientes produtivos.
- As 12 vulnerabilidades npm e a falha preexistente de
  `LojaVirtualRedeTest.fluxoAdministrativoPorRedeComTenantELoteParcial`
  permanecem pendencias separadas e inalteradas; a suite completa nao foi
  repetida.
- Para homologar os agentes, sincronizar as correcoes por fast-forward somente
  apos aprovacao explicita e iniciar cada ambiente com o runner central.

## Pendencias separadas

| ID | Tipo | Descricao | Acao nesta etapa |
|---|---|---|---|
| PEND-001 | Dependencias npm | 12 vulnerabilidades reportadas pelo npm; 10 moderadas, 1 alta e 1 critica | Registrada, sem atualizacao |
| PEND-002 | Teste Maven | `LojaVirtualRedeTest.fluxoAdministrativoPorRedeComTenantELoteParcial` falha no assertion da linha 52 | Registrada, sem alteracao do teste |
| PEND-003 | Terminal Codex | A limitacao do terminal interno do Codex segue sem diagnostico por sua interface; PowerShell do host funciona | Acompanhar na interface do Codex, sem ampliar permissoes |

## Relatorios e achados

- Achados de auditoria do Argon: `docs/ux-evolution/achados.md`
- Decisoes de UX/UI: `docs/ux-evolution/decisoes.md`
- Controle de tarefas e arquivos: `docs/ux-evolution/tarefas.md`
- Referencia das skills: `docs/ux-evolution/skills.md`

## Etapa 03.0.1: homologacao final

O seed idempotente, a matriz de homologacao, os resultados por agente e as
limitacoes estao em [etapa-03.0.1-homologacao.md](./etapa-03.0.1-homologacao.md).
Os dados sinteticos foram inseridos somente nos quatro bancos UX locais.
Playwright autenticou pela interface e completou uma venda PDV na integracao,
Codex e Copilot. Argon permanece sem homologacao pela interface porque a porta
5175 estava ocupada por um processo Vite preexistente originado da worktree
Codex; esse processo nao foi encerrado.

## Etapa 03.3: auditoria tecnica complementar

O diagnóstico técnico consolidado, mapa de componentes, resultados de build,
lint, testes, performance, segurança, priorização e sequência sugerida estão
em [etapa-03.3-auditoria-tecnica.md](./etapa-03.3-auditoria-tecnica.md).
Os IDs TEC e seus estados resumidos estão em [achados.md](./achados.md).

Para iniciar um ambiente, abra a pasta de integracao em um PowerShell e informe
a senha local do PostgreSQL de forma oculta. O valor fica somente na variavel
de ambiente do processo; nao o salve em arquivo:

```powershell
$secure = Read-Host "Senha do PostgreSQL local" -AsSecureString
$pointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
try {
    $env:DB_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($pointer)
} finally {
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($pointer)
}
Set-Location "C:\Users\lucas\IdeaProjects\novexa-erp-ux-evolution\integration"
.\scripts\ux-evolution-env.ps1 -Action start -Agent integration
.\scripts\ux-evolution-env.ps1 -Action status -Agent integration
Invoke-RestMethod http://127.0.0.1:8080/actuator/health
python .\scripts\ux-evolution-seed.py --agent integration --credentials "C:\Users\lucas\.copilot\session-state\196d3d34-215a-447a-9035-3acbe1440835\files\novexa-ux-test.env"
```

Substitua `integration` por `codex`, `argon` ou `copilot` para selecionar
outro banco e portas. Abra a URL de frontend indicada na tabela de ambientes e
use as credenciais sinteticas guardadas no arquivo externo informado ao seed.
Encerre o ambiente iniciado com:

```powershell
.\scripts\ux-evolution-env.ps1 -Action stop -Agent integration
Remove-Item Env:DB_PASSWORD
```

O runner exige `DB_PASSWORD`; nao grave o valor em arquivos do repositorio.
O seed aceita somente o nome do agente, usa loopback e recusa credenciais
armazenadas dentro do repositorio. Todas as portas e bancos sao fixos por
ambiente; nao forneca endpoints externos.

## Atualização: Etapa 03.0.2

A interface do Argon foi homologada com Playwright e dados sintéticos, incluindo login ADMIN/OPERADOR, dashboard, produtos, estoque, financeiro, PDV e leitura local das seis imagens WebP. Foi registrada a venda sintética #4, de R$ 3,40, paga pela forma configurada de cartão; a seleção de dinheiro não foi comprovada. Os serviços Argon foram encerrados. As branches Codex, Argon e Copilot foram sincronizadas localmente por fast-forward até b0c2d01a.

Veja o relatório detalhado em [etapa-03.0.2-transicao-homologacao.md](./etapa-03.0.2-transicao-homologacao.md). Argon está liberado para iniciar sua primeira auditoria UX/UI após aprovação. Nenhuma auditoria ou melhoria visual foi iniciada nesta etapa.

## Atualização COORD-02 — 02/12/2026

### Estado das entregas

| Etapa | Entrega / responsável | Implementação | Aprovação | Integração |
|---|---|---|---|---|
| 03.2 e 04.1 | Auditoria UX/UI e direção visual — Argon | Concluídas no commit 1dc92a6d | Direção visual aprovada; conforme relatórios do Argon | Pendente |
| 03.3 | Auditoria técnica — Codex 01 | Concluída no commit d3168442 | Diagnóstico concluído | Pendente |
| 04.2 | Saneamento e infraestrutura de testes — Codex 01 | Concluída nos commits fdc46a39, 37b00d18 e 8517b5ff | Aprovada com ressalvas, conforme COORD-02 | Pendente |
| 04.3 | Correção monetária TEC-013 — Codex 01 | Concluída no commit 6a8e5f61 | Aprovada, conforme COORD-02; verificações direcionadas documentadas | Pendente |
| 05.1 e 05.1.1 | Piloto V0 e revisão crítica — Argon | Concluídas nos commits 22cec569, 1eebf456 e 12b69652 | Relatórios concluídos | Pendente |
| 05.1.2 | Refinamento e recuperação da identidade Novexa — Argon | Código em 9320ec1b; relatório/evidências em 24745f2a | Aprovação visual do proprietário; build, lint e verificações direcionadas relatadas como aprovadas | Pendente |
| 05.1.3 | Hierarquia visual dos submenus da Sidebar — Argon | Solicitada; alterações locais sem commit em Sidebar, navegação e tokens | Aguardando conclusão e aprovação | Pendente |
| Primeira baseline conjunta | Coordenação | Ainda não realizada | Exige autorização explícita | Não integrada |

As aprovações acima não significam integração. As branches dos agentes permanecem derivadas de b0c2d01a; a branch central estava em 1f1b3c93 no início da COORD-02. A aprovação visual 05.1.2 e os gates técnicos reportados pelo agente são estados distintos da homologação combinada.

### Roadmap atualizado

1. **Concluídas nos branches dos agentes:** 03.2, 03.3, 04.1, 04.2, 04.3, 05.1, 05.1.1 e 05.1.2.
2. **Em andamento no Argon:** 05.1.3, exclusivamente hierarquia visual dos submenus da Sidebar. Não iniciar outra frente visual em paralelo.
3. **Aguardando integração:** lotes Codex 01 e Argon, seguidos pela documentação compartilhada e homologação combinada.
4. **Próxima baseline:** somente após 05.1.3 concluída e aprovada, integração autorizada, resolução dos testes incompatíveis, execução integral da suíte e revisão do conjunto.
5. **Depois da baseline:** sincronização fast-forward individual das worktrees, após revisão de estado limpo e plano aprovado de backup. Release e publicação continuam fora deste roadmap sem autorização específica.

### Critérios para aprovar a próxima baseline

- Integração feita apenas em integration/ux-evolution e autorizada pelo proprietário.
- Commits Codex e Argon finais revisados, com a correção TEC-013 preservada.
- Etapa 05.1.3 concluída e aprovada; documentação e decisões atualizadas.
- Reconciliar manualmente README.md e achados.md, tocados tanto pela integração quanto pelo Codex, preservando o histórico e atualizando os estados sem descartar evidências.
- Testes legados reconciliados sem remover cobertura ou enfraquecer o isolamento do runner.
- Execução integral dos testes após a composição, mais build, lint e homologação funcional/visual conjunta.
- Pendências de segurança, NPM e versão frontend de produção explicitadas com estado, responsável e decisão; nenhuma delas será tratada como resolvida por esta atualização documental.
- Novo SHA registrado como baseline compartilhada somente após todos os gates e aprovações acima.

## Atualização Etapa 05.2 — primeira integração conjunta (03/12/2026)

As entregas autorizadas foram integradas localmente e em sequência nesta branch:

1. Codex 01: commit aprovado `6a8e5f61730620e3cf001667f4d4ef3ad354af02`, merge `a7f9b465bb9297c5293ad4a11a74bd305af95647`.
2. Argon: commit aprovado `5bdf97dd7f148c64dbc616f47353e44ad0ecb4ab`, merge `40abf106a7aaef51d59dc49ca409286e79fd63fd`.

As Etapas 04.2 e 04.3 têm aprovação técnica registrada; as Etapas 05.1, 05.1.2 e 05.1.3 têm aprovação visual do proprietário. Essas aprovações permanecem distintas da integração. A branch excluída `feat/ux-operator-auth` não foi integrada. A integração não foi publicada e ainda não constitui baseline aprovada.

Os testes legados foram alinhados às decisões visuais e aos contratos atuais sem remoção de casos. Build, TypeScript, lint, 87 testes direcionados e smoke autenticado passaram; um teste visual optativo foi ignorado. A suíte integral segue para a Etapa 05.3. O frontend e backend locais permaneceram ativos em 5173 e 8080, usando o banco sintético `novexa_ux_evolution_v82`.

Persistem como pendências: advisories NPM inconclusivos por indisponibilidade do registry; suíte integral; investigação das permissões do OPERADOR; risco de JWT em localStorage; confirmação da versão efetivamente implantada do frontend; e estratégia de backup das branches locais. Não houve acesso a produção, push, deploy, sincronização de worktrees ou alteração de migrations.

O estado detalhado, os conflitos, testes, worktrees e gates para a próxima baseline constam em [Etapa 05.2 — primeira integração](./etapa-05.2-primeira-integracao.md) e no [status consolidado](./coordenacao/status-consolidado.md).

## Atualização COORD-02 — Etapa 05.3 (03/12/2026)

A homologação conjunta autorizada foi executada na branch integration/ux-evolution, sobre o HEAD de código 9a97b23d15ef3656d8dd8e110a4d26d2406a7c32. O runner oficial manteve Frontend 5173 e Backend 8080 disponíveis, com readiness UP e banco sintético novexa_ux_evolution_v82.

A suíte frontend integral executou 829 testes: 809 aprovados, 16 reprovados e 4 ignorados, em 15m15s. A repetição direcionada das áreas reprovadas executou 276 testes: 261 aprovados e 15 reprovados, em 6m15.9s. A validação backend direcionada executou 408 testes: 406 aprovados e 2 ignorados, sem falhas, em 1m43s. Build e TypeScript passaram. As falhas frontend incluem contratos de mocks/seletores/cores que não acompanham o shell aprovado; como algumas assertions interrompem a verificação funcional, o gate integral permanece aberto.

A homologação operacional confirmou login/logout, navegação da Sidebar e teclado, Dashboard e titularidade do caixa, cadastro sintético de produto com imagem local, estoque, vendas em dinheiro/cartão e conciliação dos registros financeiros após cancelamentos sintéticos. As contas financeiras foram conferidas em centavos brasileiros; a regressão TEC-013 permaneceu preservada. Não foi observado uso de gateway ou recurso de produção. A consulta NPM não forneceu dados de advisories utilizáveis; TEC-009 continua inconclusivo.

Estado vigente: homologação executada, sem alteração de código da aplicação; NO-GO para estabelecer nova baseline enquanto as falhas da suíte e as verificações interrompidas não forem reconciliadas. As aprovações visual/técnica anteriores permanecem registradas e distintas da homologação, integração e baseline.

Relatório detalhado: [Etapa 05.3 — homologação conjunta](./etapa-05.3-homologacao-conjunta.md). Screenshots representativos: [evidências](./etapa-05.3-evidencias/).

## Atualização 05.3.1 e 05.4 — missão autônoma (03/12/2026)

O saneamento dos testes legados foi registrado no commit `51ebe2b0`; o runner local foi ajustado no commit `7bf2cff1`. A suíte integral frontend passou: 829 testes, 825 aprovados, zero falhas e quatro skips preexistentes (cenários opcionais de evidência visual extensa e integração real com PostgreSQL). Build e TypeScript passaram no `pretest`; lint passou sem erros e com dois avisos preexistentes. O smoke E2E autenticado passou após reinício restrito ao ambiente integration, resolvendo um HTTP 504 temporário do otimizador Vite. A correção TEC-013 permaneceu coberta pela suíte.

Os resultados anteriores da 05.3 permanecem como histórico da execução inicial. O gate atual é o novo run integral verde. A 16.ª falha original não pôde ser individualizada porque seu log detalhado não foi preservado; ela não se repetiu no recorte nem no novo run integral. Nenhuma assertion funcional foi removida e nenhum teste foi desabilitado.

A referência local `refs/baselines/ux-05.4` identifica a baseline de desenvolvimento após o commit documental desta etapa. Ela não autoriza publicação. O backup Git anterior está verificado e o checkpoint contínuo está em [missão autônoma](./coordenacao/missao-autonoma.md). A Onda 2 seguirá em branch local específica, preservando `integration/ux-evolution`; alterações visuais novas serão candidatas à aprovação do proprietário. Permanecem pendentes TEC-009 (advisories NPM), TEC-001 (JWT em localStorage), decisões de permissões do OPERADOR, versão frontend efetivamente implantada e homologação real dos cenários PostgreSQL não cobertos pelo H2.

## Estado vigente — execução da Onda 2 (03/12/2026)

A implementação e validação técnica executadas nesta missão estão registradas em [`relatório até a Onda 2`](./coordenacao/relatorio-missao-ate-onda-2.md). O trabalho está na branch local `feat/ux-wave2`, sobre a baseline estável `2905cfc1ccb8a6248e498e2b90bf6c801c5cc06a`; o commit de implementação é `773999652eb41cbcbb7c43cf057b8879635bdb1c`. A branch `integration/ux-evolution` e `refs/baselines/ux-05.4` continuam na baseline. Nenhuma publicação ocorreu.

O AppTable adaptativo, ajustes de PDV/caixa e melhorias de Financeiro, Empresas, Usuários e Dados Bancários passaram a suíte integral local: 837 testes, 833 aprovados, zero falhas e quatro skips. As interfaces candidatas ainda aguardam aprovação visual do proprietário. TASK-UX-09 permanece bloqueada por decisão de produto; itens complementares do backlog que excedem o escopo explícito desta execução permanecem pendentes. A nova baseline da Onda 2 está em NO-GO.

## Estado vigente — Etapa 06.2 / V83 (04/12/2026)

A release local V83 (`fb9ea28481ed1a8a7c524dea58ab2ab3bee0541d`) foi integrada à candidata `feat/ux-wave2` pelo merge `e814699606bde3b567e320ddfbec64246b901688`, sem conflitos. V83 está aplicada ao banco sintético de integração, cujo nome físico `_v82` foi mantido para preservar os dados. A baseline estável 05.4 segue em `2905cfc1ccb8a6248e498e2b90bf6c801c5cc06a` e não foi promovida.

Gate final: 839 testes frontend (835 aprovados, zero falhas, 4 ignorados), build/TypeScript e lint aprovados; smoke autenticado e conversão Kit/Combo pelo navegador aprovados; testes direcionados H2/PostgreSQL e isolamento aprovados. O relatório da integração V83, a matriz TASK-UX-07…11 e o roteiro de avaliação estão em [Etapa 06.2](./etapa-06.2-consolidacao-onda2-v83.md). A candidata local está disponível em 5173/8080 para avaliação. GO técnico para inspeção local; NO-GO para estabelecer baseline até a aprovação visual do proprietário e as decisões de TASK-UX-09. Onda 3 não iniciada.

## Atualização Etapa 06.3 — decisão do proprietário (04/12/2026)

TASK-UX-09 foi **DEFERRED / FROZEN** por prioridade comercial: o cliente atual utiliza o sistema com um único usuário, o proprietário do estabelecimento. A tarefa deixa de bloquear o encerramento da Onda 2; permissões e restrições existentes permanecem intactas. Achados e riscos sobre Dashboard, dados financeiros, caixas e operações autenticadas continuam registrados para o backlog futuro, sem prazo ou onda atribuída. A Onda 2 agora aguarda somente aprovação visual do proprietário para seu encerramento definitivo. A baseline ainda não foi promovida e a Onda 3 não foi iniciada.

## Estado vigente — Etapa 06.5, Onda 2 encerrada (04/12/2026)

O proprietário aprovou visual e operacionalmente as entregas da Onda 2, inclusive as miniaturas da busca avançada do PDV. Build/TypeScript, lint sem erros, quatro testes direcionados e uma suíte frontend integral (841: 837 aprovados, zero falhas, quatro ignorados; 809.256 ms) passaram. O fechamento foi concluído pela interface com dados sintéticos: sessão 1 encerrada, diferença zero e recolhimento de R$ 48,50 confirmado na conta COFRE local.

A baseline estável local `refs/baselines/ux-06.5` aponta para o commit validado `12cd9b7a`; `refs/baselines/ux-05.4` permanece preservada em `2905cfc1ccb8a6248e498e2b90bf6c801c5cc06a`. A branch `integration/ux-evolution` foi avançada somente localmente e a documentação da Etapa 06.5 registra o commit final. Não houve push, deploy ou alteração na `main`. A Onda 3 permanece não iniciada.

Pendências mantidas: quatro skips, dois avisos de lint, advisories NPM inconclusivos, compatibilidade PostgreSQL 18.6, risco JWT em `localStorage`, exposições de acesso mantidas sob TASK-UX-09 congelada e frontend produtivo não confirmado. Consulte [Etapa 06.5](./etapa-06.5-encerramento-onda2.md) e o [relatório da missão](./coordenacao/relatorio-missao-ate-onda-2.md).
