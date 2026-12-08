# Decisões de produto

Lucas Saraiva é o Product Owner. Este registro distingue comportamento já documentado de decisão nova ainda pendente.

## Regras e decisões existentes a preservar

| Assunto | Estado registrado | Fonte |
|---|---|---|
| Cadastro completo de Produto em abas | Implementado: Dados gerais, Preços e estoque, Fornecedores, Kit/Combo e Fiscal. Cadastro rápido permanece sem abas. | docs/architecture/produtos.md |
| Saldo do Produto | Cadastro normal não altera estoqueAtual; a alteração usa movimentação de Estoque. ProdutoInput não envia estoqueAtual. | docs/architecture/CURRENT_STATE.md, docs/architecture/estoque.md |
| Ajuste individual | AJUSTE informa saldo final; o serviço mantém saldo e movimento na mesma transação. Motivo individual é opcional e limitado a 255 caracteres. | MovimentacaoEstoqueService, MovimentacaoEstoqueController, docs/architecture/estoque.md |
| Empresa e operador | Empresa e usuário vêm do token autenticado; o cliente não escolhe tenant no request. | MovimentacaoEstoqueController, docs/architecture/estoque.md |
| Produto composto | Disponibilidade do Kit/Combo deriva dos componentes. O DTO distingue disponibilidade e saldo físico residual; movimentos manuais têm restrições próprias. | docs/architecture/produtos.md, MovimentacaoEstoqueService |
| Permissão de ajuste individual | A rota atual não tem restrição de papel específica e cai em autenticação obrigatória global. Ajuste em lote tem regra ADMIN distinta. | SecurityConfig, MovimentacaoEstoqueController |
| Tema | Tema MUI oferece modos claro e escuro e tokens para superfície, texto, divisória e foco. | frontend/src/theme/theme.ts, frontend/src/theme/darkTokens.ts |

O estado registrado descreve o produto nesta baseline e não autoriza alteração das regras.

## Decisões ainda sem aprovação

| ID | Decisão pendente | Recomendação técnica | Estado |
|---|---|---|---|
| EVO-001 | Hierarquia da aba, distribuição das orientações, remoção dos controles +/- do Estoque mínimo e rótulo do saldo de Kit/Combo | Homologar a prévia e validar o fluxo real nos dois temas e larguras antes de alterar ProdutoForm | Aguardando Product Owner |
| EVO-002 | Escopo para produto novo, Kit/Combo, ação com formulário não salvo e risco de saldo final desatualizado em concorrência | Começar por produto simples já persistido; preservar a rota e o serviço; decidir explicitamente o conflito antes de implementar | Aguardando Product Owner |
| EVO-003 | Se haverá saldo inicial durante cadastro, momento, origem, motivo e comportamento de falha | Manter fora do cadastro atual até definição de regra | Proposta futura |
| EVO-004 | Papéis e operações de permissões granulares de Produto | Não alterar autorização existente até definir matriz por papel e operação | Proposta futura |
| EVO-005 | Campos, eventos, consulta e retenção de histórico de alterações de preço | Reutilizar trilha existente somente se cobrir o requisito; avaliar gap antes de desenhar | Proposta futura |

## Registro de nova decisão

- ID:
- Data:
- Pergunta de produto:
- Alternativas consideradas:
- Decisão do Product Owner:
- Regras e cenários aprovados:
- Tarefas afetadas:
- Evidência de validação/homologação:
- Estado: proposta | aprovada | rejeitada | substituída

Não registrar decisão aprovada sem manifestação explícita do Product Owner.
