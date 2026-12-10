# Índice de contexto por tarefa

Este índice orienta a leitura; não substitui as regras dos documentos vinculados. Comece em [AGENTS.md](../../AGENTS.md), confirme Git/worktree e consulte [CURRENT_STATE.md](CURRENT_STATE.md) e [registro de produção](../deploy/producao.md) para distinguir código local, integrado e publicado. A release produtiva muda ao longo do tempo; confira os refs disponíveis e o manifesto correspondente antes de escolher uma base. `main` não representa automaticamente produção. Não foi localizado `context.md` na raiz; `SYSTEM_CONTEXT.md` preserva essa função.

| Domínio | Fonte de regras e responsabilidades | Código/contratos e testes a localizar | OpenSpec relacionado |
|---|---|---|---|
| PDV e vendas | [requisitos](requisitos.md), [arquitetura](arquitetura.md), [análise de vendas](analise-vendas.md), [estado](CURRENT_STATE.md) | `VendaService`, `VendaController`, DTOs de venda; `frontend/src/pages/Vendas/`, `frontend/tests/pdv.test.mjs` | [taxa de entrega](../../openspec/changes/pdv-taxa-entrega/) |
| Estoque e inventário | [estoque](estoque.md), [entradas](entradas-mercadoria.md), [estado](CURRENT_STATE.md) | `MovimentacaoEstoqueService`, `EntradaMercadoriaService`; `frontend/src/pages/Estoque/`, testes de estoque | [evolução de saldo](../../openspec/changes/estoque-saldo-evolucao-operacional-visual/) |
| Financeiro | [financeiro](financeiro.md), [invariantes bancárias](FINANCEIRO_RULES.md), [estado](CURRENT_STATE.md) | `ContaPagarService`, `ContaFinanceiraService`, DTOs de pagamento; `frontend/src/pages/Financeiro/`, testes de contas | [contas financeiras](../../openspec/changes/contas-financeiras-ux-simplificada/), [contas a pagar](../../openspec/changes/sprint23d-contas-pagar-ux-compacta/) |
| Caixa | [financeiro](financeiro.md), [requisitos](requisitos.md), [estado](CURRENT_STATE.md) | `CaixaOperacionalService`, `SessaoCaixaRepository`; `frontend/src/pages/Financeiro/Caixa.tsx`, testes de Caixa | [histórico de caixas](../../openspec/changes/caixas-anteriores-ux/) |
| Cadastros | [produtos](produtos.md), [fornecedores](fornecedores.md), [frontend](frontend.md) | `ProdutoService`, entidades/DTOs de Produto; `frontend/src/pages/Produtos/`, testes de produto | Modalidade de venda: consultar [estado atual](CURRENT_STATE.md); a change específica não existe nesta base. |
| Evolução operacional | [princípios](../evolucao-operacional/principios-operacionais.md), [padrões UX/UI](../evolucao-operacional/padroes-ux-ui.md), [roadmap](../evolucao-operacional/roadmap.md) | Cadastro de Produto, Estoque e serviços existentes dos domínios; ver tarefas EVO na área documental | [proposta de evolução de saldo](../../openspec/changes/estoque-saldo-evolucao-operacional-visual/), além das tarefas EVO em planejamento |
| Loja Virtual | [arquitetura](arquitetura.md), [estado](CURRENT_STATE.md), [requisitos](requisitos.md), [contrato público da galeria](contrato-publico-galeria-imagens.md) | `LojaVirtualService`, `PublicacaoProdutoLojaService`, catálogo/sacola; localizar testes HTTP/loja na base da tarefa | [publicação da loja](../../openspec/changes/definicao-publicacao-loja-virtual/) · [SITE-IMG-001](../../openspec/changes/site-img-001/) |
| Segurança e autenticação | [arquitetura](arquitetura.md), [estado](CURRENT_STATE.md) | `SecurityConfig`, `RecuperacaoSenhaController`, DTOs de autenticação; testes de segurança/recuperação | [recuperação por e-mail](../../openspec/changes/recuperacao-senha-email/) |
| Infraestrutura e deploy | [produção](../deploy/producao.md), [política de release](../deploy/RELEASE_POLICY.md), [workflow](agent-workflow.md) | Compose, Dockerfile, `application-*.properties`, migrations e checks de readiness | [governança de releases](../../openspec/changes/governanca-releases-erp/) |

Para cada domínio, use o documento de regras para invariantes e dependências, [arquitetura.md](arquitetura.md) para integração entre módulos, o código/SQL executado para comprovar implementação e os testes pertinentes para validação. OpenSpec descreve mudanças propostas ou aprovadas; sua existência não comprova integração ou publicação. Se código, migration aplicada e documentação divergirem, registre a divergência antes de mudar uma regra de negócio.

## Roteiro de leitura em novo chat

1. Ler [AGENTS.md](../../AGENTS.md), [SYSTEM_CONTEXT.md](SYSTEM_CONTEXT.md) e [agent-workflow.md](agent-workflow.md).
2. Identificar natureza/domínio; ler o trecho pertinente de [CURRENT_STATE.md](CURRENT_STATE.md), a linha deste índice e apenas as fontes ligadas à tarefa.
3. Consultar a mudança OpenSpec correspondente, quando existir, e inspecionar os arquivos de código/SQL envolvidos.
4. Conferir `git status`, branch, commit, worktrees e manifesto da release para definir a base autorizada; distinguir staged, unstaged e não rastreados.
5. Declarar impactos em entidades, serviços centrais, DTOs/contratos públicos, Spring/segurança, dependências, Flyway ou componentes frontend compartilhados antes de integrar.

Use o [template de tarefa](../development/TASK_TEMPLATE.md) para entrega e o [handoff](../development/HANDOFF_TEMPLATE.md) somente quando uma sessão terminar com trabalho incompleto.
