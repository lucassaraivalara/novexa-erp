## Atualização financeira 23C/23D/23D.1

V63 acrescenta pagamentos parciais ao agregado V62 e mantém principal separado de desembolso. Consultar [financeiro.md](financeiro.md) e [release](../audits/publicacao-sprint23cd-contas-pagar.md) para estado produtivo e pendências; notas anteriores de baixa exclusivamente integral são históricas.

# Novexa ERP — Contexto do sistema

- Produto: ERP web para pequenos comércios, com PDV rápido, operação simples e gestão clara.
- Público: conveniência, tabacaria, suplementos, padaria, cafeteria e pequenos comércios semelhantes.
- Princípio: "O operador precisa de velocidade. O gestor precisa de informação."

Fluxo principal do MVP:
Login → abrir caixa → PDV → venda → pagamento → estoque → sessão de caixa → central de vendas → fechamento → dashboard.

Prioridade atual:
consolidar o fluxo PDV ↔ Venda ↔ Pagamento ↔ Sessão de Caixa ↔ Fechamento ↔ Dashboard.

Conceitos oficiais:
- Venda = o que foi vendido.
- Pagamento = como foi recebido.
- Caixa = ponto operacional do PDV.
- Sessão de Caixa = operação entre abertura e fechamento.
- Dados Bancários = Banco, Agência e Conta Bancária.
- Estoque = controle físico dos produtos.

Já existem no projeto:
- autenticação/JWT
- multiempresa
- Empresa
- Produto
- Cliente
- Fornecedor (cadastro backend)
- Estoque
- Venda
- Pagamento
- Formas de Pagamento
- Caixa
- Sessão de Caixa
- suprimento
- sangria
- fechamento
- Central de Vendas
- Dashboard
- Banco
- Agência
- Conta Bancária

Pós-MVP / não antecipar agora:
- NFC-e/NF-e
- TEF
- offline/PWA
- mobile
- conciliação bancária
- CNAB
- contas a pagar completas
- contas a receber completas
- compras avançadas
- BI avançado
- integrações externas não essenciais

Regra:
antes de criar novos módulos, priorizar fechar fluxos completos já existentes.

Conta Financeira controla saldo gerencial; a baixa integral de Contas a Pagar usa SAIDA vinculada e estornável. O frontend seleciona a conta de origem e envia `contaFinanceiraId` pelo contrato existente. Não conectar automaticamente ao PDV/Caixa.
Não misturar Caixa do PDV com Dados Bancários nem com o tipo CAIXA da Conta Financeira.

## Como consultar a documentação

O [índice por domínio e roteiro para novos chats](CONTEXT_INDEX.md) aponta regras, código, testes e OpenSpec relacionados. Este arquivo mantém a visão geral; não substitui o índice nem o estado verificado. A lista “Pós-MVP” acima é histórica: confirme entregas posteriores em [CURRENT_STATE.md](CURRENT_STATE.md) e no manifesto da release da base autorizada antes de tratá-la como pendência.

Regras vinculantes do saldo e da identidade bancária: [FINANCEIRO_RULES.md](FINANCEIRO_RULES.md).

Comece pelas regras de [AGENTS.md](../../AGENTS.md).
Leia somente os documentos necessários ao escopo da tarefa.

Governança, especificações e modos DEV_FAST/VALIDATION/RELEASE ficam em [Política de execução e validação](PROJECT_RULES.md#política-de-execução-e-validação). Coordenação técnica segue [agent-workflow.md](agent-workflow.md).

| Documento | Responsabilidade | Quando consultar |
|---|---|---|
| [visao-produto.md](visao-produto.md) | Visão, objetivos e princípios de experiência | Decisões de produto, telas e fluxos |
| [arquitetura.md](arquitetura.md) | Backend, frontend, módulos, relacionamentos e integrações | Mudanças estruturais ou entre domínios |
| [requisitos.md](requisitos.md) | Requisitos e regras funcionais | Implementação ou alteração de comportamento |
| [financeiro.md](financeiro.md) | Arquitetura financeira e regras de destino dos pagamentos | Pagamentos, Caixa, bancos, recebíveis e liquidação |
| [CURRENT_STATE.md](CURRENT_STATE.md) | Estado implementado, limitações e pendências verificadas | Planejamento e retomada de tarefas |
| [CONTEXT_INDEX.md](CONTEXT_INDEX.md) | Entrada modular por domínio, código e OpenSpec | Todo novo chat ou tarefa |
| [TASK_TEMPLATE.md](../development/TASK_TEMPLATE.md) | Estados e entrega de tarefas | Revisão, integração e continuidade |
| [HANDOFF_TEMPLATE.md](../development/HANDOFF_TEMPLATE.md) | Retomada de tarefa incompleta | Troca de desenvolvedor ou agente |
| [frontend.md](frontend.md) | Padrões de cadastros, ações por ícones, busca/debounce e formulários/feedback | Implementação ou revisão do frontend |
| [paginacao.md](paginacao.md) | Contratos paginados, filtros, ordenação e índices | Listagens de Vendas, Clientes, Produtos, financeiro e Estoque |
| [analise-vendas.md](analise-vendas.md) | Indicadores comerciais, comparação, rateio, rankings e CSV | Aba gerencial da Central de Vendas; sem efeitos financeiros |
| [produtos.md](produtos.md) | Cadastro de Produtos e carga operacional única | Metadados, vínculos cadastrais e limites da carga inicial |
| [fornecedores.md](fornecedores.md) | Cadastro rapido/completo, manutencao, lookup e tenant | Fornecedor e futuras integracoes embutidas |
| [entradas-mercadoria.md](entradas-mercadoria.md) | Entrada manual, confirmacao, reversao, custos e contrato | Recebimento manual de mercadoria e futura importacao XML |
| [roadmap.md](roadmap.md) | Sequência de evolução e dependências | Escolha das próximas tarefas |
| [Producao / Oracle Cloud](../deploy/producao.md) | Perfil prod, Docker/Compose, Vercel, Supabase, Nginx/HTTPS e checklist | Preparacao de deploy e publicacao; Render abandonado |
| [Auditorias](../audits/) | Evidências históricas e diagnósticos | Investigação de um achado específico |

Os documentos devem distinguir comportamento implementado de arquitetura alvo. Um item descrito no roadmap ou na arquitetura alvo não comprova implementação.

## Regras transversais

- Toda funcionalidade deve seguir o princípio permanente de [segurança operacional e clareza dos processos](PROJECT_RULES.md#segurança-operacional-e-clareza-dos-processos).
- Data/hora operacional, regras de hoje/vencido e exibição usam `America/Sao_Paulo` como referência oficial. Fontes centralizadas e semântica dos contratos em [arquitetura.md](arquitetura.md#data-e-hora-oficial--brasília).
- O frontend não determina a empresa da operação.
- Movimentações de estoque devem preservar saldo e histórico.
- Faturamento deve integrar Venda, Estoque e Financeiro com consistência e proteção contra duplicidade.
- Forma de pagamento não é destino financeiro:
  - dinheiro → Caixa físico;
  - PIX/transferência → Conta Bancária;
  - débito/crédito → Recebível → liquidação bancária;
  - boleto → Conta a Receber → baixa bancária.
- A complexidade financeira deve ser processada nos bastidores, mantendo o PDV simples.

Consulte os documentos de domínio para os detalhes e o CURRENT_STATE.md para saber quais desses fluxos já estão implementados.

## Uso de evidências e atualização

Antes de corrigir um problema citado em auditoria ou tarefa anterior, confirme sua existência no código atual.

Se código e documentação divergirem, registre a diferença. O código comprova o comportamento implementado; as decisões oficiais definem o comportamento desejado.

Ao concluir uma mudança relevante:
- atualize CURRENT_STATE.md com o resultado verificado;
- atualize o documento do domínio se houver mudança arquitetural;
- atualize o roadmap se uma etapa ou dependência tiver mudado.

Evite duplicar o mesmo conteúdo em vários documentos. Este arquivo deve permanecer como resumo e guia de leitura.
