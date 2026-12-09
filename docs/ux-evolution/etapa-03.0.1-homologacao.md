# Etapa 03.0.1 - Homologacao final e dados sinteticos

## Resultado

O seed foi executado e repetido nos quatro bancos locais; as contagens
esperadas foram confirmadas pela API. A homologacao completa pela interface
passou na integracao, Codex e Copilot. Argon passou nas verificacoes de API,
dados e armazenamento, mas nao na interface: a porta 5175 estava ocupada por
um Vite preexistente da worktree Codex. Nenhuma interface foi auditada ou
reformulada.

## Dados sinteticos por banco

Todos os bancos estao em Flyway V82. Os registros abaixo sao os registros
gerados pelo seed, identificados pelo prefixo `UX03`; nao incluem os dados de
bootstrap preexistentes nem as vendas criadas durante os testes manuais.

| Dominio | Integracao | Codex | Argon | Copilot |
|---|---:|---:|---:|---:|
| Categorias | 3 | 3 | 3 | 3 |
| Marcas | 4 | 4 | 4 | 4 |
| Unidades de medida distintas | 5 | 5 | 5 | 5 |
| Produtos ativos | 6 | 6 | 6 | 6 |
| Imagens sinteticas locais | 6 | 6 | 6 | 6 |
| Fornecedores | 3 | 3 | 3 | 3 |
| Clientes | 2 | 2 | 2 | 2 |
| Configuracoes de pagamento | 3 | 3 | 3 | 3 |
| Contas financeiras | 1 | 1 | 1 | 1 |
| Caixas / sessoes abertas | 1 / 1 | 1 / 1 | 1 / 1 | 1 / 1 |
| Movimentacoes de estoque do seed | 12 | 12 | 12 | 12 |
| Vendas do seed | 3 | 3 | 3 | 3 |
| Recebiveis / recebiveis pagos | 3 / 1 | 3 / 1 | 3 / 1 | 3 / 1 |
| Contas a pagar / pagas | 3 / 1 | 3 / 1 | 3 / 1 | 3 / 1 |

As tres vendas do seed cobrem dinheiro, PIX e venda a prazo parcelada. Ha
movimentos de entrada e saida de estoque; os titulos incluem situacoes paga,
em aberto, vencida e com vencimento futuro na data de geracao. A venda
parcelada possui tres recebiveis. A imagem sintetica foi enviada, consultada,
excluida, verificada como removida e enviada novamente.

Uma venda adicional em dinheiro foi feita pelo PDV em cada um dos ambientes
com interface homologada (integracao, Codex e Copilot). Essas vendas e seus
efeitos operacionais nao estao incluidos nas contagens de seed acima. O
ambiente Argon nao recebeu venda de homologacao pela interface.

## Matriz de homologacao

| Verificacao | Integracao | Codex | Argon | Copilot |
|---|---|---|---|---|
| Inicializacao e health local | Aprovado | Aprovado | Aprovado | Aprovado |
| Login ADMIN e OPERADOR pela interface | Aprovado | Aprovado | Nao executado | Aprovado |
| CORS: origem local atribuida aceita; origem externa rejeitada | Aprovado | Aprovado | Aprovado | Aprovado |
| Dashboard, produtos, estoque e financeiro pela interface | Aprovado | Aprovado | Nao executado | Aprovado |
| Abertura do PDV e venda pela interface | Aprovado | Aprovado | Nao executado | Aprovado |
| Upload, leitura, exclusao e reupload de imagem via API local | Aprovado | Aprovado | Aprovado | Aprovado |
| Seed repetivel sem duplicacao | Aprovado | Aprovado | Aprovado | Aprovado |
| Banco V82 exclusivo por agente | Aprovado | Aprovado | Aprovado | Aprovado |

Playwright Python 1.65.3 foi usado para login real pelos formularios e
exercicio dos fluxos de navegador. As chamadas API observadas nos tres
frontends homologados nao apresentaram erro, e nao foram observados erros
JavaScript. O ambiente da automacao bloqueou trafego externo. Agent Browser
0.45.0 havia passado `doctor` e navegacao local na Etapa 03.0; nao foi usado
como ferramenta principal nesta homologacao.

## Isolamento e processos

- O runner seleciona perfil Spring `local`, um banco e portas loopback
  exclusivas por agente, origem CORS exata e diretorio de imagem proprio.
- O perfil local seleciona `LocalFileStorageService`; os servicos e a
  configuracao OCI permanecem nos perfis nao locais. Nenhum bucket OCI ou
  endpoint produtivo foi usado.
- A leitura dos quatro bancos confirmou Flyway V82. O seed e as verificacoes
  foram realizados atraves das APIs locais, nao de uma conexao produtiva.
- Os servicos iniciados para a homologacao foram encerrados. Nenhum listener
  permaneceu nas portas de integracao 8080/5173, Codex 8081, Argon 8082 ou
  Copilot 8083/5176 ao final.
- Os processos preexistentes nas portas 5174 e 5175 foram preservados.
  O listener em 5174 pertence a Vite executado de `codex\frontend`. O listener
  em 5175 tambem pertence a `codex\frontend`, mas sua linha de comando pediu
  `--port 5174`; provavelmente iniciou sem `--strictPort` e avancou para 5175
  quando 5174 ja estava ocupado. Assim, nao foi possivel atribuir a interface
  ao ambiente Argon com seguranca. Nenhum dos dois processos foi encerrado ou
  substituido.

## Build e testes direcionados

Executado na branch `integration/ux-evolution`:

```text
backend\novexa-api\mvnw.cmd clean -Dtest=LocalFileStorageServiceTest test
BUILD SUCCESS
413 fontes principais e 178 fontes de teste compiladas
2 testes executados; 0 falhas, 0 erros, 0 ignorados
```

O Maven emitiu apenas um aviso preexistente de configuracao depreciada do
Hibernate enhancement e um aviso sobre operacoes unchecked em outro teste.
A suite Maven completa nao foi repetida; permanece registrada a falha
preexistente `LojaVirtualRedeTest.fluxoAdministrativoPorRedeComTenantELoteParcial`.
As 12 vulnerabilidades npm tambem permanecem sem alteracao.

## Sincronizacao das branches

As worktrees dos agentes nao foram modificadas. A sincronizacao por
`--ff-only` nao foi executada: os processos Vite preexistentes continuam nas
portas 5174/5175, e nao foi possivel confirmar que Codex e Argon nao estao
utilizando suas worktrees. Para cada branch, confirme primeiro ausencia de
atividade, depois verifique worktree limpa e execute individualmente:

```powershell
git -C "C:\Users\lucas\IdeaProjects\novexa-erp-ux-evolution\codex" status --short --branch
git -C "C:\Users\lucas\IdeaProjects\novexa-erp-ux-evolution\codex" merge --ff-only integration/ux-evolution
git -C "C:\Users\lucas\IdeaProjects\novexa-erp-ux-evolution\argon" status --short --branch
git -C "C:\Users\lucas\IdeaProjects\novexa-erp-ux-evolution\argon" merge --ff-only integration/ux-evolution
git -C "C:\Users\lucas\IdeaProjects\novexa-erp-ux-evolution\copilot" status --short --branch
git -C "C:\Users\lucas\IdeaProjects\novexa-erp-ux-evolution\copilot" merge --ff-only integration/ux-evolution
```

Se uma worktree nao estiver limpa, se houver atividade ou se o fast-forward
falhar, pare somente aquela sincronizacao e preserve suas alteracoes.

## Pendencias e limites

- Interface Argon e venda PDV: nao homologadas por conflito de porta com
  processo preexistente de origem Codex.
- Sincronizacao das tres branches: bloqueada ate confirmar que os agentes nao
  estao trabalhando nas respectivas worktrees.
- 12 vulnerabilidades npm, falha preexistente `LojaVirtualRedeTest...` e
  limitacao do terminal interno do Codex permanecem pendencias distintas.
- Nao houve alteracao de `main`, producao, Site-Loja, dependencias ou
  migrations; nao houve push, deploy, auditoria visual ou implementacao UX/UI.
