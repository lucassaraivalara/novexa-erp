# EVO-002: Ajuste de saldo no cadastro de Produto

**Estado:** implementação e proteção de concorrência qualificadas localmente; aguardando homologação do Product Owner.
**Objetivo:** permitir ajuste contextual do saldo no cadastro, reutilizando a rotina existente.

## Implementação atual relevante

- Serviço de negócio: MovimentacaoEstoqueService.movimentar, transacional. Busca produto pelo ID dentro da empresa autenticada e com lock pessimista de escrita; valida usuário, produto ativo e elegibilidade; atualiza saldo e registra a movimentação na mesma transação.
- Endpoints individuais: POST /estoque/movimentacoes/entrada soma uma quantidade positiva; POST /estoque/movimentacoes/saida subtrai uma quantidade positiva; POST /estoque/movimentacoes/ajuste define o saldo final. Todos usam o mesmo serviço transacional. O controller deriva empresa e usuário do principal autenticado; Entrada/Saída usam origem MANUAL e ajuste usa origem AJUSTE.
- Semântica: quantidade do request é o saldo final desejado, não a diferença. O DTO aceita até três casas decimais e motivo opcional de até 255 caracteres.
- Auditoria/histórico: a movimentação registra empresa, produto, usuário, tipo, origem, quantidade, saldo anterior, saldo posterior e motivo. A consulta existente lista histórico por produto e empresa, com filtros e paginação.
- Frontend: estoqueService.registrarAjuste e CampoQuantidade já existem. Estoque.tsx possui o fluxo individual; os serviços de entrada, saída e histórico também são reutilizáveis.
- A interface individual está ligada à página Estoque; não foi encontrada uma implementação de drawer/modal pronta e isolada para ser montada diretamente no ProdutoForm. Uma futura implementação deve reutilizar seus campos, service e mensagens, extraindo somente a menor unidade de UI necessária.

## Permissões e isolamento

- MovimentacaoEstoqueController não restringe a rota a um papel específico. SecurityConfig aplica autenticação obrigatória global às rotas não enumeradas; a rota de lote é distinta e exige ADMIN.
- O endpoint não recebe empresa ou usuário do frontend. Ambos vêm do JWT; produto e usuário são consultados dentro dessa empresa.
- A exibição da ação deve seguir a autorização atual da operação. Não criar nem alterar papéis, permissões ou bloqueios nesta etapa. Qualquer mudança requer aprovação do Product Owner.

## Regras existentes por produto

| Contexto | Regra observada no serviço | Consequência para o desenho |
|---|---|---|
| Produto simples ativo, com controle individual ligado | ENTRADA, SAÍDA e AJUSTE seguem a rotina existente. Movimentação manual usa elegibilidade individual do produto e isolamento por tenant, sem o mesmo bloqueio empresarial global aplicado às vendas. | A ação de ajuste pode usar o mesmo endpoint e pedir saldo final. Entrada e saída continuam nas ações próprias de Estoque. |
| Produto inativo | Nova movimentação manual é recusada. | Não contornar a validação no frontend. |
| Produto sem controle de estoque | Movimentação manual é recusada. | Preservar a elegibilidade e a mensagem existente. |
| Produto que compõe um Kit/Combo | Produto simples continua sujeito à própria configuração; compor um kit não substitui a validação individual. | Não criar bloqueio por relacionamento sem respaldo no serviço. |
| Kit/Combo | Disponibilidade normal é calculada pelos componentes. AJUSTE só permite zerar saldo físico residual não nulo e ainda respeita o controle individual do produto; Kit/Combo não recebe ENTRADA física normal. | Não oferecer ajuste genérico do saldo calculado. Decidir se o caso excepcional de zerar residual faz parte da primeira entrega. |
| Quantidade fracionada | O contrato aceita precisão de até três casas; não converte unidades automaticamente. | Reutilizar CampoQuantidade e limite atual. Não inferir regra só pela sigla da unidade. |
| Controle da empresa | A venda considera controle da empresa e do produto. Movimentação manual preserva a elegibilidade individual atual. | Não adicionar bloqueio geral por empresa ao endpoint manual. |

## Integridade, concorrência e retry (diagnóstico pré-implementação)

- A transação e o lock por produto serializam escritas concorrentes e garantem que o movimento seja gravado com a alteração do saldo.
- O contrato individual agora aceita referências opcionais (`saldoEsperado` e `ultimaMovimentacaoIdEsperada`). Chamadas antigas que omitem ambas mantêm a semântica anterior; o fluxo do cadastro envia as referências e rejeita estado desatualizado.
- O fluxo individual não tem chave idempotente para retry. O helper de erro existente orienta consultar saldo e histórico antes de repetir após perda de comunicação.
- O diálogo consulta saldo e última movimentação ao abrir. O backend compara ambas as referências sob o lock do produto e na transação do ajuste, detectando também movimentos que retornem ao saldo anterior.
- Divergência retorna HTTP 409 com saldo e referência atuais; a interface preserva os dados digitados e requer confirmação explícita após a revisão.

## Produto novo e formulário com alterações não salvas

ProdutoInput não envia estoqueAtual; a criação do Produto não gera uma movimentação. Antes de o Produto existir e fornecer seu ID persistido, o endpoint de ajuste não pode ser chamado com segurança.

Alternativas:

1. **Ação só para produto persistido.** Em modo de edição, abrir o ajuste contextual. Para cadastro novo, salvar o produto e só então oferecer continuar para o ajuste como operação separada. Nenhum saldo inicial é gravado junto do cadastro.
2. **Ajuste automático após salvar cadastro novo.** Criar o Produto e iniciar a segunda operação automaticamente. Se o ajuste falhar, o cadastro permanece. Essa mudança de fluxo pode surpreender e precisa de decisão de produto.
3. **Saldo inicial dentro do cadastro.** Exigiria definir origem, histórico, motivo, transação e falha. Pertence à proposta EVO-003 e não está autorizado nesta tarefa.

Para produto existente, valores cadastrais não salvos e saldo formam operações independentes. Uma ação pode movimentar estoque mesmo se o usuário depois cancelar o restante do formulário. A tela teria de deixar essa separação clara e atualizar somente o resumo do saldo após a resposta, sem salvar automaticamente os outros campos.

## Alternativas de interface

| Alternativa | Benefícios | Impactos e riscos |
|---|---|---|
| Dialog no cadastro, reutilizando fluxo individual de Estoque | Mantém contexto e é proporcional a uma única entrada de saldo final e motivo opcional. | Componente do fluxo atual está dentro da página Estoque; exige extrair/reutilizar uma unidade pequena. Dialog sobre formulário tem de preservar foco, rolagem e edição não salva. |
| Drawer no cadastro | Mais espaço para saldo, unidade, motivo e eventual resumo. | Maior superfície e novo padrão a manter; não há ganho claro para o contrato atual, que tem poucos campos. |
| Usar endpoint de ajuste em lote com um item | Já tem prévia, conflito e idempotência. | É outra operação: exige ADMIN e motivo, aplica regra de saldo final/lote e tem limites próprios. Reutilizá-la alteraria as permissões e o contrato de ajuste individual. Não recomendado sem decisão explícita. |
| Link para a página Estoque | Reaproveita toda a experiência atual sem extrair componente. | Não atende ao objetivo de concluir a rotina no contexto do cadastro. |

## Recomendação técnica

Para um MVP, preferir um Dialog acionado durante a edição de produto simples persistido. Reutilizar MovimentacaoEstoqueService pela rota e pelo frontend existentes, CampoQuantidade, motivo opcional, mensagens de estoque e histórico. A ação deve ler contexto atualizado ao abrir, não salvar alterações cadastrais junto com o movimento e atualizar o saldo exibido somente após resposta confirmada.

Deixar produto novo para a etapa pós-salvamento do cadastro, sem saldo inicial embutido. Para Kit/Combo, manter a disponibilidade calculada e não apresentar um ajuste genérico; decidir separadamente se a correção de saldo físico residual para zero será oferecida no primeiro incremento.

A autorização do Product Owner foi recebida e a proteção contra confirmação desatualizada está implementada; detalhes e evidências constam no registro de implementação abaixo.

## Critérios para uma tarefa futura

- [ ] Elegibilidade do produto é revalidada pela API; interface não substitui validação do serviço.
- [ ] Empresa e usuário continuam derivados da autenticação.
- [ ] Saldo e movimento permanecem na mesma transação e com lock existente.
- [ ] Histórico recebe exatamente um AJUSTE quando a operação é confirmada.
- [ ] Formulário cadastral não envia nem altera saldo diretamente.
- [ ] Reenvio automático não ocorre quando a resposta é desconhecida.
- [ ] Regra de concorrência, comportamento para Kit/Combo e fluxo de produto novo aprovados antes de implementar.
- [ ] Modal/drawer acessível, com tema claro/escuro, teclado, foco e layout mobile validados.

## Plano de validação futura

- Testes de serviço/controlador para empresa autenticada, produto de outro tenant, produto inativo/sem controle, Kit/Combo, precisão fracionada, histórico e rollback transacional.
- Testes de concorrência para confirmar o comportamento escolhido diante de movimento entre consulta e ajuste.
- Teste frontend do formulário para abrir/fechar, atualizar só o resumo do saldo, preservar alterações cadastrais não salvas e não reenviar após resultado de rede desconhecido.
- Capturas e conferência de tema claro/escuro e desktop/mobile depois da integração com a aplicação.

Nenhum teste foi executado nesta etapa de diagnóstico.

## Registro de execução

- Base autorizada: origin/main e origin/release/0.2.0-v83 em fb9ea284.
- Branch/worktree: feat/evolucao-operacional / .worktrees/evolucao-operacional.
- Código e migrations alterados: nenhum.
- Testes: não executados; diagnóstico/plano apenas.
- Estado: planejamento concluído, decisões de produto pendentes.
- Parecer técnico: endpoint e serviço existentes viabilizam o caminho contextual para produtos simples persistidos. O ponto crítico é distinguir a proteção de concorrência do lock transacional e tratar o retry não idempotente sem prometer proteção inexistente.

## Implementação EVO-002 (2026-12-09)

- Base publicada: `ab6107d421890fa10ccabb330de75c1174bea61`; branch `feat/evolucao-operacional`, alinhada pelo merge `8d7997afd35ef5c15040fe5ca608d481a5770327`.
- O cadastro de produto existente agora oferece **Ajustar saldo** junto ao saldo atual. O diálogo relê o produto antes de abrir, apresenta saldo atual, saldo final pretendido e saldo resultante previsto, aceita motivo opcional e informa que o ajuste não salva os demais campos cadastrais.
- O formulário não envia saldo. A confirmação reutiliza `estoqueService.registrarAjuste` e `POST /estoque/movimentacoes/ajuste`; o backend existente deriva empresa/usuário da autenticação e registra saldo anterior/posterior e histórico na transação com lock por produto. O resumo só muda após resposta confirmada. Não há retry automático.
- Alterações pendentes em ativo, controle de estoque, tipo composto ou unidade bloqueiam o ajuste sem descartar os demais campos. Produto novo não oferece ajuste antes de ser salvo. Kit/Combo mantém disponibilidade calculada; somente se oferece zerar saldo físico residual existente e com controle habilitado.
- A proteção concorrente usa referência opcional no contrato existente (`saldoEsperado` e `ultimaMovimentacaoIdEsperada`) e uma consulta autenticada do estado do estoque. O serviço compara saldo e última movimentação após obter o lock pessimista do produto, dentro da transação; o identificador detecta alterações mesmo quando o saldo retorna ao valor anterior. Chamadas antigas sem referência mantêm o comportamento anterior.
- Em conflito, a API retorna HTTP 409 com código `ESTOQUE_DESATUALIZADO`, saldo atualizado e última movimentação. O diálogo preserva os campos digitados, mostra o novo saldo e só repete a operação após confirmação explícita. Empresa e usuário continuam derivados da autenticação; nenhuma permissão, regra de operação ou migration foi alterada.
- Testes backend direcionados: 61/61 aprovados em H2, incluindo conflito após alteração e retorno ao saldo original, rejeição sem efeitos colaterais, retry explícito com nova referência e isolamento por empresa. Frontend: 29 aprovados e 1 integração PostgreSQL descartável ignorada por não haver configuração (`FORM_REAL_API`); inclui preservação de quantidade/motivo e reconfirmação após 409. Build do frontend aprovado (1.893 módulos transformados).
- Capturas Playwright: desktop claro e mobile escuro, armazenadas em `C:\Users\lucas\AppData\Local\Temp\novexa-evo002-captures`.

### Proteção de concorrência implementada

O estado consultado ao abrir o diálogo inclui saldo e ID da última movimentação do produto. Na confirmação, ambos são conferidos sob o lock existente. Qualquer divergência rejeita o ajuste antes da gravação; o operador recebe o saldo atual e precisa revisar e confirmar novamente. O ID da última movimentação detecta a sequência A→B→A, que não seria detectada comparando apenas saldos.

### Homologação local

- Ambiente anterior mantido: Frontend Vite `http://127.0.0.1:5178/produtos`; backend `http://127.0.0.1:18082`.
- Backend candidato para homologação isolada: `http://127.0.0.1:18083`, conectado a `novexa_evo001` em PostgreSQL 18.6 com Flyway desabilitado e schema em validação. O frontend candidato será servido em `http://127.0.0.1:5179`.
- Ajuste ponta a ponta concluído no produto sintético `EVO001-SIMPLES-KG` (ID 2): saldo `12.500 → 13.500`, uma movimentação `AJUSTE` (ID 1), com motivo e histórico confirmados. Nenhum dado produtivo foi acessado ou alterado.
