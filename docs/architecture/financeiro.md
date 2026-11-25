## Evolução 23C — pagamentos parciais (05/11/2026)

V63 reutiliza a baixa V62: principal amortizado reduz o residual; desembolso = principal + juros + multa − desconto. Uma ou várias origens geram saídas, sem tocar sessão do PDV. Status PARCIALMENTE_PAGA mantém vencimento; PAGA exige principal integral. Estorno escolhido reverte somente a baixa e restaura seu principal, preservando posteriores. Indicadores em aberto usam residual; pago no mês soma desembolsos confirmados e legados singulares sem duplicação. Interface padrão integral, parcial explícito; detalhes no [release](../audits/publicacao-sprint23cd-contas-pagar.md).

FINANCEIRO NOVEXA

## Devoluções e crédito do cliente — candidata posterior a V71

A composição de integração prepara devoluções parciais com movimento de estoque rastreável, reembolso em dinheiro limitado ao saldo da sessão, compensação de conta a receber sem registrar recebimento e crédito do cliente mantido em ledger de eventos. O crédito usado em venda entra no total de liquidação sem criar pagamento, receita ou movimento de caixa; cancelamento e devolução geram restauração rastreável. Contas com valor compensado não podem ser canceladas. A implementação depende das migrations futuras V73–V75 e segue desabilitada por padrão até os gates operacionais/fiscais serem aprovados. Esta descrição é estado de candidata, não autorização de uso em produção; testes ainda pendentes.

## Leitura paginada do extrato — Tarefa 14A

`GET /financeiro/movimentacoes-financeiras` utiliza projeção escalar no DTO existente, sem materializar movimentos/transferências/Empresa para exibir nomes e contrapartes. Preserva tenant do JWT, 404 de conta externa, filtros inclusivos, paginação, count e ordenação estável. Escritas, saldos, locks e estornos permanecem nos serviços existentes. Validado localmente em PostgreSQL descartável, com paridade HTTP e consultas constantes em páginas de 10/25/50 contrapartes; sem migration ou deploy. O custo residual de Empresa/logomarca na autenticação foi eliminado pela [Tarefa 14B](../audits/performance-autenticacao-2026-10-23.md), sem alterar os relacionamentos próprios das consultas de negócio. Medições e regressões em [validação do extrato](../audits/performance-extrato-2026-10-23.md).

## Referência temporal oficial

Datas e horas operacionais seguem `America/Sao_Paulo`, via `TempoNovexa`: sessão de Caixa, pagamentos PIX, criação/liquidação/cancelamento de recebíveis, movimentos financeiros, cofre e vencimentos. O scheduler de cartão e a validação da liquidação automática consultam o mesmo dia civil de Brasília, inclusive após indisponibilidade do servidor (`dataPrevista <= hoje`). Prazo de recebimento continua derivado da data histórica do pagamento em Brasília. Valores, locks, idempotência, regras de saldo e confirmações permanecem os mesmos. Não há liquidação ou correção retroativa introduzida por esta padronização. Semântica de armazenamento e exibição em [arquitetura.md](arquitetura.md#data-e-hora-oficial--brasília).

## Parcelamento do consumidor no crédito — V58

Configuração CREDITO possui `maximoParcelasConsumidor` (1–12, padrão 1 no MVP). O limite é específico de cada configuração da empresa e sua edição continua restrita a ADMIN/GERENTE. O PDV oferece de 1x até esse limite, preserva a escolha ao reabrir o pagamento ou recuperar o rascunho e envia `parcelasConsumidor` no pagamento. O backend rejeita frações/valores fora de 1–12 ou parcelas em outro meio (400), e quantidades acima do limite configurado (409). A escolha é imutável no Pagamento. O teto de 12x atende ao parcelamento de cartão do MVP; não foi adotado o limite de 120 parcelas usado pela venda a prazo.

V58 é aditiva e mantém ambas as colunas nullable, sem backfill. Configuração antiga sem limite permite somente 1x; pagamento antigo sem quantidade permanece com histórico desconhecido, sem inferir 1x. Omitir o limite em uma edição preserva a configuração. Omitir parcelas em um novo pagamento de crédito assume 1x. O formato anterior do hash é mantido, inclusive na equivalência entre omissão e 1x; mudar a quantidade numa repetição da mesma intenção gera conflito.

Parcelamento do consumidor não divide os recebíveis da empresa. Crédito de R$ 300 em 3x com taxa de 3% gera um único recebível de R$ 300, taxa de R$ 9 e líquido de R$ 291. SIMPLIFICADO D+0 credita R$ 291 na transação da venda; D+1 mantém o recebível integral pendente com a previsão correspondente; CONTROLADO mantém sua confirmação existente. Taxas, prazo, destino e modo continuam nos snapshots financeiros anteriores. Retry e concorrência não repetem o crédito; cancelamento reverte o movimento original e preserva o histórico. Não há configuração de taxa por quantidade de parcelas nem liquidação parcelada pela operadora nesta etapa.

Estabilização local sobre `7abb43a`: validada em PostgreSQL descartável com HTTP real, Flyway V57→V58 e Hibernate validate. O registro anterior de publicação não foi auditado nesta validação; nenhum commit, push ou deploy foi executado nesta etapa.

## Autorização das configurações de pagamento — Tarefa 10A

Auditoria publicada de 2026-10-22: frontend `2189ec4`, backend equivalente validado em `7abb43a` e banco V58. Cenário 3x/D+0 reexecutado com sucesso em PostgreSQL descartável; configuração real preservada em 1x. Encerramento de produção depende de comprovar backup/restauração e smoke por perfil com contas autorizadas; detalhes em [producao.md](../deploy/producao.md#tarefa-10--registro-de-publicação-e-validação-2026-10-22). Não houve reprocessamento histórico nem alteração de política financeira.

`GET /financeiro/configuracoes-formas-pagamento` e `GET /financeiro/configuracoes-formas-pagamento/{id}` permanecem disponíveis a ADMIN, GERENTE, OPERADOR e USUARIO autenticados, inclusive para seleção no PDV. POST/PUT exigem ADMIN/GERENTE no backend: criar, editar nome/taxa/prazo/destino e ativar/desativar usam a mesma proteção. OPERADOR/USUARIO recebem 403 antes da escrita; sem autenticação retorna 401. Não há endpoint de exclusão. IDs e destinos de outro tenant continuam retornando 404 para usuários autorizados, sem autoridade de empresa no payload. A interface permite consulta operacional e reserva os botões de criação/edição e o formulário aos perfis gerenciais existentes. Não altera valores, snapshots, faturamento, liquidação ou dados históricos. Implementação publicada na main e aplicada em produção.

## Políticas de recebimento e conferência de Caixa — V49

**Registro operacional ≠ conciliação bancária. Fechamento de Caixa ≠ liquidação financeira. Data prevista ≠ dinheiro recebido.**

A empresa possui políticas independentes: `modoRecebimentoFinanceiro=CONTROLADO|SIMPLIFICADO`, `modoConferenciaFechamento=POR_FORMA_PAGAMENTO|TOTAL` e `exigirValoresInformadosNoFechamento`. V49 aditiva mantém empresas existentes em CONTROLADO, conferência por forma e valores exigidos. Não há confirmação, liquidação ou recálculo retroativo. O modo é capturado em `Pagamento.modoRecebimentoSnapshot`; legado permanece nulo.

`GET /financeiro/configuracoes/recebimentos` consulta a própria empresa do JWT. `PUT` é ADMIN/GERENTE: `{modo, conferencia?, exigirValoresInformadosNoFechamento?}`; omitir os dois últimos preserva a configuração. Nenhum `empresaId` é autoridade no payload. A tela fica em Configurações → Financeiro → Recebimentos e Caixa.

- CONTROLADO: PIX mantém o movimento pendente até o POST gerencial existente `/financeiro/pagamentos/{id}/confirmar-recebimento`. Cartão mantém Recebível PENDENTE até liquidação.
- SIMPLIFICADO: somente concluir a venda registra cada PIX na conta do snapshot, na mesma transação de Venda/Estoque/Pagamentos. Não existe segunda confirmação, segundo POST financeiro ou novo modal no PDV. OPERADOR pode provocar esse efeito apenas pelo faturamento válido; não ganha acesso ao endpoint gerencial. A apresentação histórica é “Registrado no PDV”, sem alegar confirmação bancária.
- Cartão continua Recebível nos dois modos. Bruto, taxas percentual/fixa, líquido, prazo e destino vêm do snapshot da Venda, nunca do cadastro atual. No SIMPLIFICADO, prazo zero liquida na mesma transação do faturamento; prazo positivo é liquidado por rotina horária quando `dataPrevistaRecebimento <= hoje`, inclusive vencidos após indisponibilidade. Cada liquidação credita apenas o líquido histórico na conta de destino e preserva um movimento por recebível. O responsável histórico pelo registro automático é o operador da Venda, mesmo se inativado depois; a descrição do movimento o identifica como automático. No CONTROLADO permanece manual. Dinheiro, prazo, rascunho, kits/combos e atalhos do PDV mantêm seus contratos.

A rotina automática seleciona apenas recebíveis PENDENTE cujo Pagamento capturou `SIMPLIFICADO`. Cada item é processado em transação própria pelo mesmo núcleo da liquidação manual, com locks operador → Venda → Pagamento → Recebível → Conta Financeira. Repetição ou concorrência não gera segunda entrada. Falhas deixam o item pendente para a próxima execução; consultar logs e regularizar vínculos históricos inconsistentes. Mudança posterior da política não altera a elegibilidade histórica. Não há consulta ao extrato real do gateway nem conciliação bancária.

### Agenda e liquidação em lote

`GET /financeiro/recebiveis/agenda?page=0&size=25` pagina grupos pendentes por data prevista, configuração, tipo e conta de destino históricos. Nomes são representativos dos snapshots do grupo, nunca do cadastro atual. Inclui quantidade/bruto/taxas/líquido conhecido e quantidade sem previsão líquida. `GET /financeiro/recebiveis/agenda/itens` recebe `data`, `configuracaoId`, `tipo`, `contaDestinoId`, `page`, `size` (máximo 200), e retorna IDs, venda de origem e valores históricos de cada item. Filtros nulos selecionam o grupo legado sem esse snapshot; não o reinterpretam. Consultas agrupadas/paginadas no banco, sem N+1 na agenda.

`POST /financeiro/recebiveis/liquidar-lote` recebe somente `{recebivelIds:[...]}`, entre 1 e 200 IDs distintos. Restrito a ADMIN/GERENTE da empresa SIMPLIFICADO; conta/valores/taxas são determinados pelos snapshots. O núcleo é o mesmo da liquidação individual: N recebíveis continuam com N movimentos `RECEBIVEL_LIQUIDACAO`, sem lançamento agregado. Todos ou nenhum, inclusive em falha posterior a um crédito. Retry devolve liquidações existentes e não credita novamente. Cancelamento individual da Venda continua revertendo exatamente seus movimentos originais, independentemente do lote.

A agenda acompanha pendências e oferece liquidação manual para exceções, sem ser etapa obrigatória do SIMPLIFICADO. Grupos maiores são apresentados em parcelas de até 200 itens por confirmação, com quantidade e valor dessa seleção; o restante continua pendente. Pendências sem destino/líquido não são inferidas. O modo Controlado preserva a liquidação individual.

### Conferência operacional por configuração ou por total

O fechamento aceita adicionalmente `conferenciaMeios: {modo, meios:[{configuracaoId, formaPagamentoId, valorInformado}], totalInformado?, observacao?}`. Enviar uma configuração **ou** uma forma legada por linha, nunca ambas; o backend deriva quais linhas/esperados pertencem à sessão. Não aceitar listas arbitrárias. Contratos antigos `conferencia`/LEGADA/POR_FORMA permanecem compatíveis; não misturar os dois contratos no mesmo pedido. O frontend novo usa exclusivamente `conferenciaMeios`.

POR_FORMA_PAGAMENTO mantém PIX Nubank, PIX Sicredi e cartões/configurações separados, a partir de pagamentos não cancelados e snapshots. TOTAL confere **somente a soma dos meios não dinheiro**: não soma saldo inicial/troco/suprimento ao total operacional. Dinheiro físico continua no único `saldoFinal`; não há outro campo de dinheiro informado. Valores não dinheiro podem ficar nulos quando não exigidos; nulo não vira zero nem valor conferido. Divergência informada exige observação. Retry compara o fechamento salvo e não a política atual da empresa.

A tabela existente `conferencias_fechamento_caixa` recebe escopos CONFIGURACAO/TOTAL_MEIOS, FK tenant-safe, nome/tipo/esperado/informado e diferença derivada. Operador/data vêm do fechamento da sessão. Histórico exibe os snapshots persistidos; legado continua legível. **Nenhuma linha de conferência cria movimento, ajusta saldo, confirma PIX ou liquida recebível.** Troco, COFRE e custódia V48 não mudam.

### Transações e locks

Venda mantém lock do operador e agregados existentes; a leitura compartilhada da política empresarial estabiliza a decisão sem serializar todas as vendas. Configurações e contas múltiplas são bloqueadas em ordem crescente de ID; no faturamento com cartão prazo zero, a união dos destinos de PIX/cartão é bloqueada antes dos créditos. PIX e cartão imediato participam da mesma transação de Venda/Estoque. Cancelamento bloqueia Caixa/sessão antes de contas financeiras e antecipa a união ordenada de destinos de PIX/cartão/prazo, sem mudar as regras de reversão. Lotes bloqueiam operador → todas as Vendas ordenadas → Pagamentos ordenados → Recebíveis ordenados → contas ordenadas. Nenhum lote adquire outra Venda depois de bloquear uma conta.

Vínculos/UNIQUE existentes de pagamento e recebível continuam protegendo idempotência. Falha desfaz Venda, estoque, pagamentos, saldo e movimentos. Estorno marca o movimento original; não apaga nem cria compensação extra. Restrições existentes de saldo e sessão continuam aplicáveis. V49 não altera migrations anteriores nem movimentos históricos.


## PIX e cartões por conta de destino (2026-10-20)

Contas e saldos distingue **saldo disponível**, **A LIQUIDAR** e **LIQUIDADO**. A venda já registra a previsão: Pagamento para PIX e Recebível para cartão. A consulta reúne esses registros pelo destino histórico, sem criar saldo paralelo. No CONTROLADO não credita a conta no faturamento; no SIMPLIFICADO o PIX é registrado na mesma transação. Fechamento não credita pagamentos. O saldo disponível continua exclusivamente em ContaFinanceira; o total liquidado é histórico de entradas e não desconta saídas/transferências posteriores.

Contratos adicionais, autenticados e somente de leitura:

- `GET /financeiro/recebimentos-contas/resumo`: agregado de toda a empresa por `contaDestinoId`, com líquido conhecido `aLiquidar`, `liquidado`, `quantidadeALiquidar` e `quantidadeSemValor`. Destino nulo é um grupo de pendências históricas separado das contas.
- `GET /financeiro/recebimentos-contas`: `contaId` opcional, `semDestino=false`, `status=A_LIQUIDAR|LIQUIDADO` opcional (vazio significa ambos), `page=0`, `size=25` (máximo 100) e `sort=dataHora,desc` (campos `id`, `dataHora`, `valor`). Resposta paginada inclui pagamento/venda/recebível, forma, configuração, destino original, bruto, taxas, líquido previsto, previsão, situação, valor/data/movimento efetivamente confirmado. Empresa vem exclusivamente do JWT; conta externa retorna 404.

Projeções e agregação executam no banco, sem consulta por linha e sem carregar todas as vendas no navegador. `A_LIQUIDAR` significa ausência de entrada financeira ativa; `LIQUIDADO` exige movimento vinculado não estornado. Cancelados não compõem essa consulta nem os totais; seu histórico permanece nos módulos originais. O estado persistido PENDENTE dos recebíveis e os contratos de confirmação/cancelamento existentes não mudam.

Destino, nome da configuração e condições vêm dos snapshots da venda, nunca do cadastro atual. Cartão usa líquido/taxas/data persistidos; PIX usa o valor do pagamento, sem inventar taxa ou previsão. Histórico sem valor líquido aparece como incompleto, fora da soma conhecida e sem ação de confirmação na nova tela. Histórico sem destino fica visível, sem associação automática por nome. Atualizar a configuração não reinterpreta vendas anteriores.

A consulta permite confirmar PIX ou liquidar cartão pelos endpoints atuais, com confirmação explícita, proteção contra repetição e restrição ADMIN/GERENTE existente. Valor e destino continuam determinados pelo backend. Fechamento não confirma recebimento; dinheiro/Cofre, Contas a Receber, transferências, reversões e locks não foram alterados. InfinityPay/PagSeguro continuam identificações do cadastro/configuração: esta entrega não integra APIs, webhooks ou conciliação desses provedores. Nenhuma migration nova.

## PDV — momento da confirmação

O carrinho é revisado antes da escolha do pagamento. Finalizar venda/F2 abre o diálogo, sem gravar. Somente Confirmar pagamento envia o pedido existente e inicia a transação de Venda/Estoque/Financeiro. Voltar/fechar preserva o rascunho local. Troco, misto, parcelas a prazo, confirmação de estoque insuficiente, idempotência e destinos financeiros permanecem sob as regras já implementadas; selecionar uma forma não comprova recebimento. Transferência e boleto não foram adicionados ao faturamento: continuam pendentes no contrato operacional atual. Detalhes de teclado e apresentação em [frontend.md](frontend.md#pdv---comandos-operacionais).

## Venda de Kit/Combo

Kit/Combo é um item comercial com consumo de componentes físicos (V46). Venda, pagamentos, Caixa, PIX, recebíveis e prazo seguem o fluxo financeiro existente uma única vez; componentes não geram receita ou pagamentos próprios. Cancelamento integral reverte os consumos históricos na mesma transação das reversões financeiras já existentes, com seus bloqueios preservados. Não existe baixa financeira ou estorno independente da composição.

## PIX - validacao operacional no faturamento

PIX exige configuracaoFormaPagamentoId de configuracao ativa do tenant, com destino BANCO/CARTEIRA_DIGITAL ativo. Isso vale para pagamentos[] e para o payload singular legado; ausencia de configuracao/destino ou destino indisponivel retorna 409 antes de faturar. Historicos nao sao recalculados; confirmacao posterior continua usando o snapshot original, inclusive se o destino foi inativado depois da venda. O cadastro de configuracoes ja exige destino e permanece sem mudancas.

No PDV, PIX invalido nao e oferecido e configuracao indisponivel no rascunho nao permite uma nova finalizacao. Totais distinguem Pago agora de A receber; Falta distribuir aparece apenas se nao zero. Adicionar forma preserva valores anteriores e inicializa a nova linha com o valor nao alocado (ou zero), sem redistribuicao.

## Venda a prazo - contrato integrado (Bloco 3)

POST /vendas e POST /vendas/{id}/faturar aceitam pagamentos[] e parcelasPrazo[] separadamente. Exemplo de alocacao de R$200: pagamentos=[{configuracaoFormaPagamentoId:1,valor:50,valorRecebido:60}], parcelasPrazo=[{valor:75,vencimento:"2026-11-15"},{valor:75,vencimento:"2026-12-15"}]. Soma = totalEsperado; valores positivos com centavos exatos, vencimento obrigatorio e cliente ativo do tenant obrigatorio quando houver prazo. Pagamentos pode ser [] ou omitido na venda 100% a prazo; contrato singular legado continua aceito sem parcelasPrazo. Nao misturar campos singulares com listas.

Cada parcela cria ContaReceber VENDA_A_PRAZO/PENDENTE com vendaId, numeroParcela 1..N e totalParcelas N, sem PagamentoEntity ou movimento financeiro. Venda permanece FATURADA. Resposta de Venda adiciona valorPrazo (snapshot do total a prazo) e contasReceber[] resumidas, sem carregar historico de baixas; detalhe financeiro continua no endpoint de ContaReceber. valorRecebido nao inclui a divida; troco considera somente dinheiro entregue acima da parte imediata. V36 aditiva preserva historicos com valorPrazo=0 e ajusta CHECKs de recebido/troco para esta semantica.

PDV mantem pagamento simples/misto e oferece A prazo como opcao sistemica, com 1..120 parcelas editaveis, sem juros ou calendario automatico. Central distingue valores imediatos e a prazo e abre /financeiro/contas-receber?contaId={id}. Editar/cancelar conta da venda individualmente retorna 409; cancelamento da Venda estorna todas as baixas ativas e cancela as parcelas junto aos demais dominios, sem DELETE, com rollback integral. Regras de locks/idempotencia em [FINANCEIRO_RULES.md](FINANCEIRO_RULES.md).

Navegação frontend na branch `feat/central-configuracoes`, sobre `b9e96bb`: os vínculos de parcela/venda abrem nova aba para preservar a consulta de origem. Cartão usa `/financeiro/recebiveis?vendaId={id}`, aplicando o filtro do contrato paginado existente; cada recebível vinculado oferece `/vendas?vendaId={id}`. A ação consulta os recebíveis da venda, pois não há detalhe individual ou filtro por pagamento/recebível nesse contrato. Conta a Receber, recebível de cartão e PIX pendente permanecem distintos; navegação não confirma recebimento nem liquida valores. Detalhes em [frontend.md](frontend.md). Testes, build, lint e homologação desta navegação pendentes por orientação explícita.

## Conta a Receber - backend independente (Bloco 1)

Dominio do Cliente, distinto de Recebivel de cartao. V35 cria contas_receber e vinculo 1:N nos movimentos financeiros existentes; criacao nao credita saldo. Somente baixa gera ENTRADA/CONTA_RECEBER, com destino escolhido por recebimento. Bloco 2 integra o frontend em Financeiro -> Contas a Receber, com CRUD permitido, baixa parcial/total, historico, estorno individual, cancelamento e resumo. Bloco 3 integra Venda/PDV conforme contrato acima.

Base: `/financeiro/contas-receber` (usuario autenticado, tenant do JWT):

| Metodo | Rota relativa | Contrato |
|---|---|---|
| POST | / | ContaReceberRequestDTO, retorna 201 com conta criada |
| GET | /pagina | PaginaResponseDTO; termo, status, clienteId, origem, vencimentoDe/Ate, page, size, sort |
| GET | /{id} | Detalhe com historico completo de recebimentos |
| PUT | /{id} | Mesmo DTO de criacao; somente antes de qualquer baixa |
| POST | /{id}/receber | Baixa parcial/total, UUID idempotente |
| POST | /{id}/recebimentos/{movimentacaoId}/estornar | `{ "motivoEstorno": "Correcao" }` |
| POST | /{id}/cancelar | Sem body; exige valorRecebido zero |
| GET | /resumo | vencidas, seteDias, trintaDias, emAberto, recebidasMes (total/quantidade) |

Criacao/edicao: `clienteId`, `descricao`, `valorOriginal`, `dataVencimento` obrigatorios; `dataEmissao`, `observacao`, `numeroParcela`, `totalParcelas` opcionais (parcelas default 1/1). Origem/venda/empresa nao sao campos de input. Valores positivos com no maximo duas casas, sem arredondamento silencioso.

Baixa: `{ "contaFinanceiraId": 1, "valor": 40.00, "dataRecebimento": "2026-10-06", "observacao": "Opcional", "chaveRequisicao": "uuid" }`. Soma acumulada nao pode ultrapassar o saldo; reutilizar chave com dados diferentes retorna 409. Retry apos estorno nao recria dinheiro. Estorno identifica recebimento especifico, preserva original/auditoria e exige saldo suficiente no destino historico.

Resposta: id, cliente {id/nome/cpfCnpj/ativo}, vendaId nullable, descricao, valorOriginal, valorRecebido, saldo, dataEmissao/Vencimento, status, origem, parcelas, observacao, dataCriacao/Atualizacao e recebimentos. Historico usa MovimentacaoFinanceiraResponseDTO, agora com contaReceberId/chaveRequisicao aditivos. Detalhe/mutacoes incluem todas as baixas; pagina retorna recebimentos=[] intencionalmente. Filtros/sort server-side: id, descricao, valorOriginal, valorRecebido, dataEmissao, dataVencimento, status, dataCriacao; desempate id,asc, default dataVencimento,asc. Page>=0, size 1..100.

Resumo em aberto considera saldo restante PENDENTE/PARCIAL, vencidas ate ontem, proximos 7/30 dias desde hoje. Recebidas no mes soma movimentos nao estornados pela data do recebimento; quantidade corresponde ao numero de baixas. Regras/locks e politica de acesso em [FINANCEIRO_RULES.md](FINANCEIRO_RULES.md).

## LancamentoFinanceiro: LEGADO / READ-ONLY HISTORICO

Novas vendas NAO geram LancamentoFinanceiroEntity. VendaService nao injeta o repository legado; PagamentoService.cancelarFaturamento valida os Pagamentos e reverte Caixa/PIX, sem buscar ou alterar lancamentos_financeiros. CancelamentoVendaService/LiquidacaoRecebivelService continuam responsaveis pelos Recebiveis, inclusive pela reversao de LIQUIDADO no 5B.

Fonte de verdade atual: Venda/Pagamento + MovimentacaoCaixa + MovimentacaoFinanceira + Recebivel, conforme a forma de pagamento. Entidade, repository, tabela e historico legado permanecem intactos e legiveis; sua situacao nao acompanha novos cancelamentos e nao deve ser interpretada como estado operacional. Nenhuma migration, exclusao ou backfill.

## Bloco 5C: taxas e prazo de cartao (backend)

Configuracao empresarial DEBITO/CREDITO recebe taxa percentual, taxa fixa opcional e prazo em dias corridos. As condicoes sao independentes por configuracao (sem hardcode por bandeira/adquirente). Faturamento captura snapshot no Pagamento e copia para Recebivel, onde o calculo monetario e centralizado: percentual monetario arredondado HALF_UP em duas casas + fixa = taxas previstas; bruto - taxas = liquido previsto. Liquido zero/negativo causa 409 e rollback da Venda/Pagamento/estoque. Data prevista deriva de dataVenda.toLocalDate() + prazo; nao usa dias uteis.

V31 adiciona colunas nullable com CHECKs; sem alterar migrations anteriores, valores/datas historicos ou FKs. Historico sem snapshot continua liquidando pelo valor previsto ja armazenado, nunca pelo cadastro atual. Novas vendas sem taxas configuradas usam 0% / R$0 / 0 dias para compatibilidade com payloads existentes. Edicao com campo omitido preserva o valor vigente; NULL historico nao representa uma taxa inferida retroativamente.

POST /financeiro/recebiveis/{id}/liquidar permanece sem body, ADMIN/GERENTE, com locks operador -> Venda -> Pagamento -> Recebivel -> ContaFinanceira e UNIQUE do movimento. Credita somente valorLiquidoPrevisto; cancelamento reverte o valor original creditado e preserva auditoria, idempotencia e rollback por saldo insuficiente. Configuracao atual nunca muda destino, taxa, prazo, liquido ou data de venda anterior. Exemplo: R$100, 3%, 30 dias -> R$3 taxas, R$97 liquido; com R$0,50 fixa -> R$3,50 taxas e R$96,50 liquido.

### Contrato para frontend (implementado)

- POST/PUT /financeiro/configuracoes-formas-pagamento: taxaPercentual decimal 0..100, ate quatro casas; taxaFixa decimal >=0, ate duas casas; prazoRecebimentoDias inteiro >=0. Exclusivos de DEBITO/CREDITO. Na criacao, omissao/NULL usa zero para compatibilidade; na edicao preserva vigente. Enviar explicitamente 0 para zerar. Destino financeiro continua obrigatorio conforme regras do 5B.
- Resposta da configuracao adiciona os mesmos tres campos (NULL quando desconhecidos no legado ou nao aplicaveis).
- Pagamento adiciona taxaPercentualSnapshot, taxaFixaSnapshot, prazoRecebimentoDiasSnapshot.
- GET /financeiro/recebiveis e POST /financeiro/recebiveis/{id}/liquidar adicionam taxaPercentualSnapshot, taxaFixaSnapshot, valorTaxasPrevisto, prazoRecebimentoDiasSnapshot; preservam valorBruto, valorLiquidoPrevisto, dataPrevistaRecebimento e toda paginacao existente. Snapshots historicos desconhecidos retornam NULL.
- O formulario frontend exibe e envia os tres campos somente para DEBITO/CREDITO. Novas configuracoes iniciam com zero; valores nulos de configuracoes antigas permanecem em branco e campos nao informados sao omitidos. Recebiveis exibe bruto, taxas, liquido e data diretamente dos snapshots/valores retornados; confirmacao usa valorLiquidoPrevisto sem recalculo.
- Fora do 5C: parcelamento real, antecipacao, conciliacao, prazo por dias uteis, PSP, taxas por bandeira, liquidacao parcial ou em lote.

## Bloco 5B: liquidacao backend de cartao

MVP 03B: liquidacao autorizada apenas para ADMIN/GERENTE no matcher POST /financeiro/recebiveis/{id}/liquidar, seguindo a protecao existente do PIX. OPERADOR/USUARIO recebem 403 antes da execucao financeira; nao autenticado recebe 401. Consulta GET permanece inalterada. Snapshot, saldo, locks, idempotencia, tenant, cancelamento e reversao abaixo nao mudam.

Backend consolidado sobre `ae4df35` (Bloco 5A). Fluxo: Venda -> Pagamento -> Recebivel PENDENTE -> liquidacao explicita -> entrada RECEBIVEL_LIQUIDACAO -> ContaFinanceira -> LIQUIDADO. Venda de cartao continua sem efeito no saldo. POST /financeiro/recebiveis/{id}/liquidar sem body deriva valor do previsto (igual ao bruto, sem taxas) e destino somente do snapshot do Pagamento. Cadastro atual nao reinterpreta historico; conta historica inativa e permitida; destino ausente/invalido retorna 409, recebivel externo ao tenant retorna 404.

V30 adiciona auditoria de liquidacao e cancelamento no Recebivel (data, valor recebido, usuarios tenant-safe), FK MovimentacaoFinanceira -> Recebivel e UNIQUE(recebivel_id), CHECK de origem/tipo ENTRADA. Nao existe relacao circular: movimentacaoFinanceiraId exposto pelo DTO e derivado do movimento vinculado, com busca em lote dos IDs da pagina no GET. DTO conserva todos os campos 5A e adiciona valorLiquidoRecebido, dataLiquidacao, usuarioLiquidacaoId, dataCancelamento, usuarioCancelamentoId e movimentacaoFinanceiraId. Extrato financeiro adiciona recebivelId, sem alterar filtros/paginacao.

V30 tambem substitui somente chk_config_forma_destino da V24 para permitir destino em DEBITO/CREDITO, preservando registros sem destino e todas as outras regras. Novas configuracoes exigem BANCO/CARTEIRA_DIGITAL ativo do tenant. Historicas sem destino podem ser lidas/inativadas, mas nao usadas em novas vendas sem regularizacao. PagamentoService valida essa condicao antes do faturamento e captura o destino pelo mecanismo de snapshot existente. Contrato legado de venda sem configuracao continua compativel, com destino NULL e liquidacao 409. Nao ha backfill nem fallback, mesmo depois de regularizar a configuracao.

Locks em liquidacao: operador -> Venda -> Pagamento -> Recebivel -> ContaFinanceira; cancelamento mantem locks intermediarios de estoque entre Venda e Pagamento. Recebiveis e pagamentos por ID crescente; contas de reversao por ID crescente e debitos agregados/validados antes dos efeitos. Refresh apos lock evita saldo/status obsoleto. Dupla liquidacao utiliza o lock da Venda/Recebivel e unicidade estrutural. Se cancelar vencer, liquidacao retorna 409; se liquidacao vencer, cancelamento debita a conta historica, estorna o movimento original e muda recebivel/venda para CANCELADO/CANCELADA na mesma transacao. Auditoria anterior permanece. Retry nao duplica efeitos; saldo insuficiente ou falha em qualquer etapa reverte toda a operacao. Estorno individual e recusado pelo endpoint generico.

No fechamento do 5B, taxas/prazos e frontend eram pendentes. O MVP 01 integrou destino/regularizacao e o 5C adiciona taxas/prazo backend conforme contrato acima. Permanecem fora do escopo: adquirentes, parcelamento real, antecipacao, liquidacao parcial/lote, conciliacao e webhook. Nao existe API de troca manual de destino da liquidacao.

## Bloco 5A: nucleo backend de Recebiveis

Consolidado na branch sobre `9815b40`, sem push ou integracao a main: CARTAO -> Pagamento -> Recebivel -> futura Liquidacao -> ContaFinanceira. Venda com cartao NAO movimenta ContaFinanceira diretamente. O LancamentoFinanceiro legado A_RECEBER continua preservado e nao representa saldo disponivel.

Somente DEBITO/CREDITO geram uma parcela PENDENTE na mesma transacao do faturamento, apos o Pagamento, inclusive no contrato legado sem configuracao. Nenhum backfill de vendas anteriores. O modelo guarda empresa, pagamento/venda, tipo, numero/total de parcelas, valores bruto/liquido previsto, momento do faturamento (dataVenda = dataHora do Pagamento), data prevista nullable, status, criacao e snapshot ID/nome/tipo da configuracao copiado do Pagamento. Sem taxas reais, liquido previsto = bruto; sem prazo real, data prevista = NULL. Parcelamento, taxas e adquirentes pertencem a blocos posteriores.

V29 cria recebiveis com FKs tenant-safe e vinculo composto pagamento/venda/empresa, UNIQUE(empresa_id,pagamento_id,numero_parcela) e CHECKs de tipo/status/parcelas/valores. Retry usa a idempotencia e locks existentes de Venda; falha na geracao reverte toda a operacao. Cancelamento sob lock da Venda preserva os registros e altera PENDENTE para CANCELADO; retry nao repete efeitos. No 5A, LIQUIDADO nao era produzido pela API e bloqueava cancelamento com 409. Essa limitacao foi substituida no 5B pela liquidacao/reversao transacional descrita acima.

GET /financeiro/recebiveis retorna PaginaResponseDTO<RecebivelResponseDTO>, empresa exclusivamente do JWT. Filtros: status, tipo (DEBITO/CREDITO), dataInicial/dataFinal (datas ISO, inclusivas sobre dataVenda) e vendaId. Defaults page=0, size=25, sort=dataVenda,desc com id,desc; size 1..100. Allowlist sort: id, dataVenda, tipo, status, valorBruto, dataPrevistaRecebimento; parametros invalidos retornam 400. Consulta, filtros, ordenacao, count e pagina executados no banco. DTO: id, vendaId, pagamentoId, tipo, numeroParcela, totalParcelas, valorBruto, valorLiquidoPrevisto, dataVenda, dataPrevistaRecebimento, status, configuracaoNomeExibicao. Nenhum endpoint de criacao manual, liquidacao ou frontend.

## Consultas paginadas

Contas a Pagar, Movimentações Financeiras e Transferências usam filtros, ordenação e paginação no banco. Totais de Contas a Pagar são agregados por empresa, independentes da página. Contratos em [paginacao.md](paginacao.md). Esta alteração de consultas não modifica criação, confirmação PIX, cancelamento, estorno, locks ou saldo.

## Estágios da arquitetura

**IMPLEMENTADO** descreve Pagamento e a fundação backend de Formas de Pagamento global; os commits/baselines e sua integração na main devem ser conferidos em [CURRENT_STATE.md](CURRENT_STATE.md). **PRÓXIMO** identifica as fundações cadastrais planejadas. **FUTURO** depende dessas bases e não faz parte do estágio atual. A ordem de execução está no [roadmap.md](roadmap.md).

## Conceitos distintos

`TipoFormaPagamento ≠ FormaPagamento ≠ Pagamento ≠ DestinoFinanceiro`.

| Conceito | Responsabilidade | Estágio |
|---|---|---|
| TipoFormaPagamento | Classificar o comportamento: DINHEIRO, PIX, TRANSFERENCIA, DEBITO, CREDITO ou BOLETO | IMPLEMENTADO: enum técnico, não é cadastro administrado pelo usuário |
| FormaPagamento | Cadastro global compartilhado, associado a um tipo comportamental | IMPLEMENTADO no backend: descrição, tipo e ativo; sem empresaId |
| ConfiguracaoFormaPagamentoEmpresa | Nome e destino cadastral próprios da empresa, com N configurações por forma/tipo | IMPLEMENTADO no backend; vínculo opcional de identificação em Venda/Pagamento, sem roteamento financeiro |
| Pagamento | Registro ligado à Venda, indicando forma e valor aplicado, com status e rastreabilidade | IMPLEMENTADO: fundação descrita abaixo |
| DestinoFinanceiro | Determinar onde o efeito financeiro deverá ocorrer, conforme o tipo e a configuração válida | FUTURO: Caixa, Conta Bancária ou títulos intermediários, conforme o fluxo |
| CondiçãoPagamento | Definir prazo e distribuição dos vencimentos/parcelas | PRÓXIMO: conceito planejado, sem domínio cadastral próprio implementado |

Exemplos de formas configuráveis: **PIX Sicredi → tipo PIX**, **Cartão Stone → tipo CREDITO**, **Dinheiro → tipo DINHEIRO**. O nome comercial não muda o comportamento do tipo, não identifica sozinho uma conta de destino e não comprova recebimento.

Exemplos de condições: **À vista**, **30 dias**, **30/60**, **30/60/90**. Forma responde como pagar; condição responde quando pagar. Configurar prazos não significa criar recebíveis, conceder crédito ou executar cobrança nesta etapa.

### Transição a partir do código atual

O catálogo oficial é `FormaPagamentoEntity`, global e sem vínculo com Empresa. O enum `TipoFormaPagamento` define os seis tipos. O antigo enum `FormaPagamento` permanece apenas como adaptador dos quatro códigos de Venda/PDV e como representação dos snapshots históricos; não é um segundo catálogo.

`POST /vendas` e `POST /vendas/{id}/faturar` aceitam exatamente uma opção: `formaPagamentoId` ou o campo legado `formaPagamento`. Os códigos antigos resolvem as formas básicas de IDs estáveis 1–4 da V8, independentemente da descrição. A nova forma precisa estar ativa. Boleto e transferência podem ser cadastrados, mas seu faturamento retorna 409 até a definição dos respectivos fluxos; não são tratados como PIX ou cartão.

O tipo é imutável após o cadastro: para outro comportamento, criar outra forma. Descrição e ativo podem ser atualizados; pagamentos antigos continuam consultáveis. Descrições são únicas globalmente ignorando caixa e espaços nas extremidades. A descrição exibida na consulta é a atual do catálogo; o código legado do fechamento permanece preservado no Pagamento.

O catálogo não fornece endpoints de exclusão física. A leitura autenticada por `GET /financeiro/formas-pagamento` e `GET /financeiro/formas-pagamento/{id}` continua disponível por compatibilidade. Desde o Bloco 3A, POST/PUT desse catálogo retornam 403 para os perfis empresariais, inclusive ADMIN; não existe papel de administrador de plataforma. Serviços internos e registros históricos foram preservados, sem migração automática do catálogo para configurações.

Quando todos os clientes migrarem para ID, retirar a entrada legada em uma tarefa de contrato coordenada. Os snapshots persistidos não são fonte cadastral e devem continuar preservados. Os formatos anteriores usados no hash de idempotência foram mantidos para não invalidar retries históricos.

DestinoFinanceiro é um conceito de integração, sem roteamento automático nesta fase. ContaFinanceira já representa saldo gerencial e pode ser destino cadastral da configuração empresarial, mas ainda não é destino vinculado ao Pagamento nem substitui o cadastro bancário. Efeitos automáticos serão definidos nas tarefas correspondentes, respeitando o contexto da empresa autenticada.

### Bloco 3A: configuração empresarial (somente backend)

`ConfiguracaoFormaPagamentoEmpresaEntity` liga empresa autenticada, forma global imutável, nomeExibicao, nomeNormalizado, ativo, destino opcional e timestamps. Permite múltiplos PIX, débitos, créditos e boletos na mesma empresa, inclusive com a mesma formaPagamentoId. nomeNormalizado é persistido como coluna gerada pelo banco com `lower(trim(nome_exibicao))`, sem autoridade do payload, e único por empresa; tipo é derivado exclusivamente do catálogo.

API: `GET/POST /financeiro/configuracoes-formas-pagamento` e `GET/PUT /financeiro/configuracoes-formas-pagamento/{id}`. Listagem aceita `situacao=ativas|inativas|todas` (padrão todas). Payload: formaPagamentoId, nomeExibicao (até 150 caracteres), ativo opcional e contaFinanceiraDestinoId opcional; sem empresaId/tipo como autoridade externa. Criação assume ativo; PUT preserva ativo quando omitido, exige a mesma forma e o destino atual ou novo. Resposta inclui tipo, resumo do destino (id/nome/tipo/ativo) e timestamps. IDs de outro tenant retornam 404.

PIX/TRANSFERENCIA exigem destino BANCO ou CARTEIRA_DIGITAL; DINHEIRO/DEBITO/CREDITO/BOLETO exigem destino nulo. DINHEIRO representa Caixa operacional, cartão aguarda Recebíveis e boleto aguarda Conta a Receber. Criar/trocar destino exige conta ativa; inativação posterior não apaga vínculo nem bloqueia edição de nome/situação, inclusive reativação da configuração mantendo o mesmo destino. Uso financeiro futuro deverá revalidar conta e configuração. Forma global inativa não aceita novas configurações.

A V24 cria tabela, UNIQUE(id, empresa_id), FK composta de destino/empresa, índice único de nome normalizado e índices de consulta. O tipo derivado possui FK (forma_pagamento_id, tipo) para o catálogo, permitindo CHECK de presença/ausência de destino. Tipo permitido/atividade da conta são validados no serviço, com lock na conta ao vincular. Dados anteriores permanecem intactos.

A V25 adiciona nome_normalizado gerado e armazenado, preenchendo automaticamente configurações existentes, e substitui o índice por expressão da V24 por UNIQUE(empresa_id, nome_normalizado). V24 e migrations anteriores permanecem inalteradas.

Nenhum destino cadastrado gera lançamento financeiro neste bloco. Venda, Pagamento, Caixa, transferências entre contas e snapshots não mudam. Frontend e uso das configurações no PDV ficam pendentes; a tela antiga não poderá gravar no catálogo global até sua adaptação.

### Pagamento misto no PDV (2026-10-06)

`POST /vendas` e `POST /vendas/{id}/faturar` aceitam `pagamentos` com 1 a 20 itens: `configuracaoFormaPagamentoId`, `valor` e `valorRecebido` opcional para DINHEIRO. O backend deriva a forma da configuracao ativa do tenant autenticado, exige parcelas positivas com ate duas casas decimais e soma exatamente igual ao total da venda. A mesma configuracao nao pode ser repetida; configuracoes distintas do mesmo tipo sao permitidas. Nao ha pagamento parcial ou Conta a Receber.

O contrato anterior (formaPagamento/formaPagamentoId, configuracaoFormaPagamentoId opcional, valorRecebido) permanece aceito, convertido em uma unica parcela pelo mesmo processamento. Nao misturar campos singulares com pagamentos[]. Os formatos legados do hash permanecem intactos. Reenvio identico nao repete efeitos; alteracao do payload na mesma chave retorna conflito.

Venda -> N Pagamentos em sequencias 1..N conforme payload, dentro de uma unica transacao: baixa de estoque uma vez, DINHEIRO no Caixa pelo valor aplicado, PIX conforme política empresarial (CONTROLADO pendente; SIMPLIFICADO registrado no faturamento), DEBITO/CREDITO com Recebivel individual e snapshots existentes de destino/taxas/prazo. Dinheiro aplicado 40 e recebido 50 gera movimento 40 e troco 10; recebido omitido assume o aplicado. Troco nunca integra a soma das parcelas. A ordem de locks do Caixa continua Operador -> Caixa -> Sessao; configuracoes usam os locks existentes por ID crescente.

Na venda mista, forma/configuracao singulares de Venda ficam nulas; a fonte de detalhe e `GET /vendas/{id}/pagamentos`. Venda conserva total recebido operacional e troco agregado. Cada Pagamento preserva seu proprio valor/configuracao/snapshot. Cancelamento percorre todos os pagamentos/recebiveis pela infraestrutura existente, incluindo PIX confirmado e cartao liquidado pelo liquido, com estorno de dinheiro e estoque uma vez. Qualquer falha desfaz toda a operacao; historico permanece.

O PDV inicia com uma forma e valor automatico do total, permite adicionar/remover formas, mostra total informado/restante/troco e impede finalizar com diferenca. HTTP continua no service; tenant vem do JWT. Sem migration, arquitetura financeira paralela ou mudanca nas permissoes de confirmacao/liquidacao. As secoes abaixo registram as etapas anteriores de evolucao.

### Vínculo operacional em Venda/Pagamento (contrato singular V26)

`POST /vendas` e `POST /vendas/{id}/faturar` aceitam `configuracaoFormaPagamentoId` opcional, além de exatamente uma forma global (`formaPagamentoId` ou código legado `formaPagamento`). Não substitui a forma global: a configuração deve estar ativa, ser da empresa autenticada e ter o mesmo tipo técnico, embora possa referenciar outro registro global do mesmo tipo. Inexistente/outro tenant retorna 404; inativa/tipo divergente retorna 409, sem efeitos parciais. O lock da configuração é mantido até o commit para serializar alterações cadastrais concorrentes.

Venda e Pagamento persistem o mesmo vínculo opcional, protegido por FKs compostas de empresa na V26. Respostas de Venda e `GET /vendas/{id}/pagamentos` incluem `configuracaoFormaPagamentoId`, nulo no legado. Não há preenchimento retroativo nem alteração de registros anteriores. Cancelamento preserva o vínculo mesmo após inativação cadastral. O novo ID participa do hash somente quando informado; retries legados permanecem compatíveis e outra configuração na mesma chave não substitui o vínculo original.

A configuração é identificação operacional. ContaFinanceira não é movimentada nem validada para liquidação por este vínculo. Não há Recebível, liquidação, taxa ou TEF; os efeitos legados de estoque/Caixa/LancamentoFinanceiro permanecem. Frontend e os fluxos ainda não suportados de boleto/transferência não mudam.

### Bloco 4C-A1: confirmação financeira explícita do PIX

No MVP 02, o endpoint existente permite apenas ADMIN/GERENTE (OPERADOR/USUARIO: 403; sem autenticacao: 401), usando a autorizacao atual do Spring Security. A Central de Vendas, no detalhe da venda/seccao Pagamentos, apresenta o estado real e permite confirmacao explicita com dialog, sem conta/valor/empresa no payload. Atualiza detalhe e auditoria apos sucesso; 403 e conflitos funcionais sao apresentados, com bloqueio de clique durante a request. Nao ha acao no PDV. Snapshot, idempotencia, locks e reversao por cancelamento abaixo permanecem inalterados; PIX antigo sem destino retorna conflito, sem fallback.

`POST /financeiro/pagamentos/{id}/confirmar-recebimento`, sem payload, usa empresa e usuário do JWT. Exige pagamento não cancelado, configuracaoTipo PIX, destino histórico e valor positivo; pagamentos legados sem snapshot válido não são reinterpretados. O destino vem exclusivamente do snapshot, mesmo após alteração da configuração ou inativação da conta histórica. Conta deve existir no tenant; não há redirecionamento.

Uma transação segue a ordem de locks operador, Venda, Pagamento e ContaFinanceira com PESSIMISTIC_WRITE, verifica confirmação existente, credita o saldo e cria ENTRADA/PAGAMENTO_PIX. A V28 acrescenta pagamento_id em movimentacoes_financeiras, FK composta por empresa, UNIQUE por pagamento e CHECK de origem/vínculo/tipo. A confirmação deriva do movimento único: PagamentoResponseDTO expõe confirmadoFinanceiramente, dataConfirmacaoFinanceira, usuarioConfirmacaoFinanceiraId e movimentacaoFinanceiraId. Retry preserva saldo, movimento e auditoria originais.

Não há confirmação automática no faturamento ou fechamento do Caixa. Efeitos legados permanecem; não há Recebível ou liquidação de cartão.

### Bloco 4C-A2: cancelamento e concorrência PIX

Cancelamento da Venda integra o estorno do PIX à mesma transação de estoque/Pagamento/lançamento legado. Debita o valor na conta histórica (inclusive inativa) e preserva o movimento original com estornada, dataEstorno, usuarioEstorno e motivoEstorno. Sem confirmação não inventa movimento. Retry de cancelamento não repete débito nem altera auditoria; saldo insuficiente retorna 409 e desfaz toda a tentativa. A confirmação ocorrida e sua auditoria continuam históricas; status CANCELADO e movimento estornado registram sua reversão.

Confirmação e cancelamento usam a mesma ordem operador → Venda → Pagamento → ContaFinanceira. Cancelamento mantém os locks existentes de produtos antes dos pagamentos, adquiridos por ID; pagamentos também são bloqueados em ordem de ID. A confirmação nunca tenta bloquear Venda depois de Pagamento. O saldo da conta é relido sob lock para evitar entidades previamente carregadas com saldo desatualizado. Pagamento misto percorre cada pagamento pela mesma infraestrutura, sem confirmar PIX automaticamente.

Dupla confirmação serializa e mantém uma única entrada, também protegida pelo UNIQUE da V28. Se confirmar primeiro, cancelamento estorna; se cancelar primeiro, confirmação retorna conflito. Falha em qualquer etapa provoca rollback integral. Estorno individual de PAGAMENTO_PIX permanece bloqueado no endpoint genérico, devendo ocorrer pelo cancelamento da venda. V27/V28 preservadas; nenhuma V29 necessária.

### Bloco 4B-A: snapshot histórico no Pagamento

Pagamento é a fonte histórica imutável da configuração utilizada. Seu construtor captura, na mesma transação do faturamento, configuracaoNomeExibicao, configuracaoTipo, configuracaoContaFinanceiraDestinoId e configuracaoContaFinanceiraDestinoNome, com destino nulo quando não existe. Todos são updatable=false e sem setters; cancelamento altera somente status. Consulta de Pagamento devolve esses valores persistidos, sem reler nome/tipo/destino da configuração atual. Os campos anteriores do contrato permanecem disponíveis.

A V27 adiciona as quatro colunas nullable e FK tenant-safe (destino histórico, empresa_id) para contas_financeiras(id, empresa_id), sem backfill. Pagamentos anteriores, mesmo com configuração vinculada, e novos pagamentos sem configuração mantêm snapshot NULL. Nome da configuração e nome do destino suportam 150 caracteres, alinhados às entidades de origem, e tipo suporta 20. Nenhum nome válido é truncado.

Retries usam o mecanismo/hash existente e devolvem o Pagamento original, sem recriar ou atualizar snapshot. Alterações futuras de nome/destino na configuração ou renomeação da conta não reinterpretam pagamentos já registrados. Integração financeira futura deverá usar o ID original gravado no Pagamento. PIX financeiro, Recebíveis e liquidação automática permanecem fora deste bloco.

## Destinos financeiros — FUTURO

O caminho arquitetural é `Venda → Pagamento → destino financeiro futuro`. Selecionar uma forma ou registrar um Pagamento não comprova recebimento nem liquidação.

DINHEIRO
→ Caixa físico

PIX
→ Conta bancária

TRANSFERÊNCIA
→ Conta bancária

DÉBITO
→ Recebível
→ liquidação
→ Conta bancária

CRÉDITO
→ Recebível
→ parcelas
→ liquidação
→ Conta bancária

BOLETO
→ Conta a Receber
→ liquidação
→ Conta bancária

## Fundação de Pagamento — IMPLEMENTADO

Forma de pagamento, Pagamento e destino financeiro são conceitos distintos. Os destinos descritos acima permanecem como arquitetura alvo; a fundação de Pagamento não implementa suas movimentações.

- Venda mantém cliente, itens, desconto, total, status comercial, data e operador da venda.
- Pagamento registra empresa, venda, operador do faturamento, forma, valor aplicado à venda, status, data/hora, chave da requisição e sequência dentro da venda.
- A relação é `Venda 1 → N Pagamento`. O contrato atual gera somente a sequência 1; a unicidade de venda/sequência protege esse fechamento. Pagamento misto exigirá regras explícitas de composição, valores e idempotência antes de utilizar sequências adicionais.
- O único status inicial é `REGISTRADO`: informa que a declaração de pagamento foi registrada no faturamento. Não comprova recebimento externo, conciliação ou liquidação, inclusive para PIX e cartões. Estados futuros dependerão desses fluxos reais.
- Referencia o catálogo por `forma_pagamento_id`. O faturamento atual suporta tipos DINHEIRO, PIX, DEBITO e CREDITO; transferência e boleto permanecem futuros no fechamento.
- `valor` é o valor líquido aplicado à venda, sem incluir troco. No Pagamento, `valorRecebido` e `troco` são dados operacionais exclusivos de dinheiro; ficam nulos nas demais formas.

### Integração e compatibilidade

Venda ABERTA não possui Pagamento definitivo. Ao faturar, o serviço de Venda registra o Pagamento na mesma transação de estoque, lançamento financeiro temporário e mudança para FATURADA. Locks e chave de requisição existentes são preservados; retry não cria novos efeitos. Não existe API independente para criar, editar ou excluir Pagamento nesta etapa.

Os payloads antigos de Venda continuam válidos, com a alternativa por ID descrita acima. `formaPagamento`, `valorRecebido` e `troco` continuam em Venda por compatibilidade; o Pagamento conserva seu registro do fechamento. A consulta `GET /vendas/{vendaId}/pagamentos` mantém os campos anteriores e acrescenta `formaPagamentoId`, `descricaoFormaPagamento` e `tipoFormaPagamento`. Pagamento e Venda continuam isolados pela empresa autenticada; venda de outro tenant retorna 404, embora o catálogo seja global.

A forma é validada sob lock compartilhado até o commit do faturamento. Atualização/inativação usa lock exclusivo da mesma forma. O lock de Venda, os efeitos transacionais e o replay de uma venda já faturada permanecem preservados, inclusive se a forma for inativada depois do fechamento.

`LancamentoFinanceiroEntity` continua temporariamente 1:1 com Venda. Sua convenção atual (DINHEIRO/PIX = RECEBIDO; cartões = A_RECEBER) é preservada, mas não determina o status de Pagamento nem comprova liquidação. Substituir essa fundação pelos destinos oficiais exige tarefa própria.

Caixa possui cadastro e sessões operacionais. A venda faturada vincula-se à sessão e o Pagamento em DINHEIRO gera uma MovimentacaoCaixa. PIX e cartões compõem apenas totais operacionais da sessão; não são dinheiro físico nem comprovação de liquidação. Banco, Agência, Conta Bancária, Movimentação Bancária, Recebíveis e Contas a Receber/Pagar permanecem futuros.

## Sessões operacionais de Caixa — IMPLEMENTADO no backend

Na Fase 2 de Usuários e Acessos, qualquer perfil operacional autenticado pode abrir uma sessão. `OPERADOR` e `USUARIO` legado fecham apenas a sessão que abriram; `GERENTE` e `ADMIN` podem fechar outras sessões e registrar sangria/suprimento. O saldo inicial segue o fluxo de abertura e não é um suprimento manual sujeito a autorização gerencial.

- Reutiliza CaixaEntity: um Caixa possui várias SessaoCaixaEntity históricas, no máximo uma ABERTO. FECHADO é definitivo; reabrir cria outra sessão.
- Abertura informa saldoInicial; fechamento informa saldoFinal. Ambos são valores declarados de dinheiro físico, não negativos e com até duas casas decimais. O fechamento retorna o resumo calculado descrito abaixo; não há conciliação bancária.
- Empresa e operadores vêm da autenticação, horários do backend. São registrados usuários e datas da abertura e do fechamento; o fechamento respeita a propriedade da sessão e o perfil conforme descrito acima.
- Caixa inativo não abre nova sessão. A consulta e o fechamento de sessão existente continuam permitidos mesmo após inativação cadastral.
- POST `/financeiro/caixas/{caixaId}/sessoes` abre (201, corpo `{saldoInicial}`); GET `/financeiro/caixas/{caixaId}/sessoes/aberta` consulta; POST `/financeiro/caixas/{caixaId}/sessoes/{sessaoId}/fechar` fecha (200, corpo `{saldoFinal}`). Respostas incluem ID da sessão, Caixa, status, saldos, operadores e horários.
- Sem sessão aberta ou recurso de outra empresa: 404. Segunda abertura: 409. Repetir fechamento com o mesmo saldo retorna o resultado anterior; outro saldo retorna 409. O ID da sessão evita que um fechamento antigo atinja uma nova abertura; não há replay idempotente de abertura nesta etapa.
- Transação e PESSIMISTIC_WRITE no Caixa serializam abertura/fechamento por Caixa. Venda, movimentações e fechamento também adquirem o lock da SessaoCaixa até o commit, impedindo efeitos após o fechamento. A otimização local da Tarefa 19 reserva esse lock às escritas; resumo/painel usam snapshot de leitura sem lock. V9 adiciona índice único parcial para sessões abertas e chaves compostas de Caixa/operadores/empresa. Não modifica migrations anteriores nem cria sessões fictícias para cadastros existentes.
- Frontend operacional e relatórios avançados permanecem futuros.

### Caixa operacional integrado à Venda — backend MVP

- Toda nova venda FATURADA possui sessão ABERTO da empresa autenticada, inclusive PIX/débito/crédito. `POST /vendas` e `POST /vendas/{id}/faturar` aceitam `sessaoCaixaId` opcional: a única sessão aberta é inferida; várias exigem seleção explícita e nenhuma retorna 409. IDs externos ao tenant retornam 404. Não há vínculo fixo Caixa–Usuário.
- Venda ABERTA não produz efeitos. Faturamento associa sessão, baixa estoque, registra Pagamento e lançamento temporário na mesma transação. Apenas DINHEIRO cria movimento VENDA, vinculado ao Pagamento (e à Venda), pelo valor líquido aplicado: recebido menos troco. Retry do fechamento não repete nenhum desses efeitos, inclusive após fechar a sessão.
- `GET /financeiro/caixas/sessoes/abertas`: lista somente sessões ABERTO da empresa, de todos os operadores. Campos: sessaoId, caixaId, descricaoCaixa, saldoInicial, dataHoraAbertura, operadorAbertura {id, nome}.
- `GET /financeiro/caixas/sessoes/{sessaoId}/resumo`: saldoInicial, totalVendas, totaisPorFormaPagamento [{formaPagamentoId, descricao, tipo, total}], suprimentos, sangrias, saldoEsperadoDinheiro, saldoFinalInformado e diferenca, além dos IDs/status. Totais usam os pagamentos registrados; tipos não monetários não entram no saldo físico. Ausência de venda de uma forma não cria linha com valor zero.
- `GET/POST /financeiro/caixas/sessoes/{sessaoId}/movimentacoes`: histórico de dinheiro e registro manual. POST recebe {chaveRequisicao: UUID, tipo: SUPRIMENTO|SANGRIA, valor, observacao?}, retorna 200 com movimento, operador/data automáticos. Chave única por sessão, payload/operador diferentes com mesma chave retornam 409. Retry idêntico retorna o movimento original, mesmo após fechamento. Não aceita VENDA manual nem retirada superior ao dinheiro disponível.
- Saldo esperado = saldo inicial + movimentos VENDA em dinheiro + SUPRIMENTO − SANGRIA. Diferença = saldo final informado − saldo esperado. Fechamento mantém os campos anteriores e acrescenta `resumo`; os totais permanecem consultáveis após fechar. Valores são derivados do histórico imutável de pagamentos/movimentos, sem manter um segundo saldo mutável.
- A abertura positiva também registra um evento SUPRIMENTO com observação `Saldo inicial / Abertura de caixa`, destinada à leitura humana. Desde 2026-10-22 (commit `fdd8e9f`) o evento é identificado exclusivamente pela chave determinística `nameUUIDFromBytes("saldo-inicial:"+sessaoId)` gravada em `chave_requisicao` — não mais pela observação — em `calcular()`, no detalhe da sessão e na agregação de `GET /dashboard/resumo`, que usa a mesma exclusão do resumo operacional, preservando suprimentos manuais (inclusive sem observação), sangrias e estornos de venda. Sessões antigas sem esse evento continuam calculadas pelo saldo inicial e seus movimentos existentes. Correção na `main`, baseada em `a9164aa`, sem alteração de endpoint/DTO, gravação, saldo persistido ou migration; validações e situação de publicação em [CURRENT_STATE.md](CURRENT_STATE.md).
- V10 adiciona o vínculo Venda–Sessão e movimentacoes_caixa com chaves de empresa e unicidade por pagamento/requisição. Vendas antigas não recebem sessão fictícia nem geram movimentos retroativos.
- Continua um pagamento por venda no contrato atual. Misto, confirmação de PIX/cartões e destinos bancários não fazem parte deste bloco. A implementação parcial anterior de venda em dinheiro em outro worktree foi superada por este bloco: não integrar sua V10 concorrente.

### Painel operacional e performance — Tarefa 13

`GET /financeiro/caixas/sessoes/{sessaoId}/painel` retorna `{resumo, movimentacoes, vendas}`. Na implementação local da Tarefa 19, painel/resumo usam projeção escalar do cabeçalho e transação read-only REPEATABLE_READ: consultas compartilham snapshot sem o lock/refresh reservado às escritas. Empresa vem do JWT; sessão de outro tenant retorna 404, fechada exige responsável ou ADMIN/GERENTE. `vendas` contém apenas `{id, dataHora, total, formaPagamento, usuarioNome}`, FATURADA, ordenadas por data/id; detalhes permanecem no contrato de Venda existente. Resumo e movimentos preservam seus DTOs anteriores e cálculos/snapshots, usando projeções sem materializar Empresa/Venda por registro. Todos os endpoints anteriores continuam disponíveis. Essa otimização ainda não foi publicada; evidências em [Tarefa 19](../audits/otimizacao-egress-supabase-tarefa19.md).

Caixas usa uma chamada por atualização, aguardando concluir antes de programar a próxima. Na Tarefa 19 local, intervalo de 10 segundos, pausa em aba oculta e retomada imediata ao ficar visível; ações concluídas e retry preservam a atualização imediata. Histórico fechado é carregado na aba, com loading/erro/retry próprios; sair da aba atual cancela seu polling. Sem cache de saldo ou migration, sem mudança de saldos, regras financeiras, permissões ou idempotência. Referência histórica da Tarefa 13 publicada em 23/10/2026 (`3d9cf78`, intervalo então de dois segundos): mediana real de 894 ms para a tela e 107 ms para `/painel` em 67 respostas 200; janela isolada confirmou 11 SELECTs por painel. Esses números não medem a Tarefa 19. Evidências históricas em [performance-caixas-2026-10-23.md](../audits/performance-caixas-2026-10-23.md).

### Conferencia por forma no fechamento — Fase 1 backend

Implementada na branch `feat/conferencia-fechamento-backend`, atualizada com o baseline `1b313df`; pendente de integracao.

- O mesmo POST de fechamento aceita `{saldoFinal, conferencia?: {formas: [{formaPagamentoId, valorInformado}], observacao?}}`. Ausencia/null de conferencia seleciona LEGADA; objeto presente seleciona POR_FORMA. Dinheiro fisico continua exclusivamente em saldoFinal.
- LEGADA preserva o contrato anterior, inclusive divergencia sem observacao; grava modalidade LEGADA e nao inventa conferencias dos demais meios. A V16 classifica sessoes antigas fechadas como LEGADA, sem criar linhas retroativas.
- POR_FORMA reutiliza os esperados do CaixaOperacionalService sob lock da sessao. Exige exatamente as formas nao dinheiro com pagamentos nao cancelados na sessao, inclusive formas posteriormente inativadas. Lista vazia e valida se nao houver meios nao dinheiro. Duplicidade, omissao, forma extra/desconhecida/DINHEIRO, valor negativo ou com mais de duas casas retornam 400.
- Uma unica linha DINHEIRO_FISICO representa toda a gaveta; as demais linhas sao por ID cadastral, mesmo quando compartilham tipo. Diferenca = informado - esperado, sem compensar divergencias entre linhas. Qualquer divergencia exige observacao nao vazia (ate 500 caracteres); ausencia retorna 409 sem fechar.
- A V16 cria conferencias_fechamento_caixa com FK composta sessao/empresa, unicidade por escopo/forma e snapshots de descricao, tipo, esperado e informado. Sessao grava modalidade e observacao; operador/horario existentes sao preservados. Fechamento e linhas sao atomicos.
- Resposta do POST preserva campos anteriores e acrescenta modalidadeConferencia, observacaoFechamento e conferencias [{escopo, formaPagamentoId, descricao, tipo, valorEsperado, valorInformado, diferenca}]. As linhas retornam os snapshots salvos; o resumo anterior continua derivado do historico operacional.
- Retry compara modalidade, saldoFinal, mapa de IDs/valores e observacao normalizada. Ordem da lista, escala decimal equivalente e espacos externos da observacao nao mudam a identidade. Alteracao retorna 409; replay nao altera operador, horario ou snapshots, mesmo apos renomear/inativar a forma.
- Empresa vem do JWT. Conferencia nao liquida PIX/cartao, nao movimenta bancos e nao ajusta caixa/estoque. Boleto/transferencia continuam bloqueados no faturamento.
- Fora desta fase: frontend, consulta detalhada das conferencias no historico, relatorios e revisao do resumo para detectar alteracoes desde a abertura do modal. O servidor sempre recalcula sob lock e exige observacao conforme os valores atuais.

### Detalhe de sessão fechada

`GET /financeiro/caixas/sessoes/{sessaoId}/detalhe` agrega sessão, resumo calculado, modalidade/observação de fechamento, snapshots de conferência e eventos de abertura, vendas, suprimentos, sangrias, estornos de venda em dinheiro e fechamento. A lista `/fechadas` e as leituras de resumo/movimentações de sessões fechadas aplicam o mesmo acesso: operador (inclusive `USUARIO` legado) apenas às sessões que abriu; gerente/admin a todas as sessões da empresa. Outro tenant retorna 404. O drawer em `Caixas anteriores` usa esse contrato sem criar relatório ou alterar o fechamento. Em sessões LEGADA, formas não dinheiro não têm informado/diferença; não são preenchidas artificialmente. Vendas canceladas preservam a data original da venda, pois o contrato atual não guarda horário próprio de cancelamento para meios sem estorno físico.

### Cancelamento integral de Venda

- `POST /vendas/{id}/cancelar` aceita somente Venda FATURADA da empresa autenticada. O retry de uma Venda já CANCELADA devolve o estado preservado sem repetir efeitos.
- A mesma transação marca a Venda como CANCELADA, cria movimentos compensatórios ENTRADA/CANCELAMENTO para as baixas originais de estoque, cancela Pagamento e lançamento financeiro e, em DINHEIRO, registra `ESTORNO_VENDA` na sessão de Caixa.
- Venda, itens, valores, movimentos originais, Pagamento e lançamento não são excluídos nem reescritos; os registros de cancelamento preservam a trilha histórica.
- O cancelamento de qualquer venda vinculada ao Caixa exige que a sessão ainda esteja ABERTA, inclusive PIX/cartões. Sessão fechada ou histórico original ausente/incompatível retorna conflito e desfaz toda a tentativa.
- A V15 alinha as constraints de Pagamento, lançamento financeiro e movimentos de Caixa aos estados de cancelamento, permitindo preservar a entrada original e registrar um único `ESTORNO_VENDA` por pagamento.
- PIX e cartões têm apenas os registros atuais de Pagamento/lançamento marcados como cancelados. Não existem ainda movimentação bancária, recebível ou liquidação externa para reverter.

## Persistência e histórico de Pagamento

A V7 cria `pagamentos`, protege os vínculos de empresa/venda/operador por chaves estrangeiras e migra as vendas FATURADA existentes sem repetir estoque ou financeiro. Dados necessários ausentes ou incompatíveis com as constraints interrompem a migration, em vez de gerar informação inventada.

A V8 cria `formas_pagamento`, insere as seis formas básicas e vincula todos os pagamentos existentes por FK obrigatória, sem repetir efeitos. Os IDs 1–6 são estáveis; novos registros começam em 7. A coluna antiga `pagamentos.forma_pagamento` permanece como snapshot do fechamento, não como autoridade cadastral. V1–V7 não foram alteradas.

Nos dados legados, o operador é o criador da Venda, pois o operador efetivo do faturamento não era armazenado separadamente. A data vem do lançamento financeiro, quando existente, ou da Venda; não permite reconstruir com precisão um horário de faturamento desconhecido. Novos pagamentos registram operador e momento efetivos.

## Fundações cadastrais

| Cadastro | Papel | Estágio |
|---|---|---|
| Forma de Pagamento | Catálogo global associado a TipoFormaPagamento, compartilhado entre empresas | IMPLEMENTADO no backend; frontend futuro |
| Condição de Pagamento | Prazo e parcelamento, sem política de crédito ou cobrança automática | PRÓXIMO |
| Caixa | Cadastro do local de dinheiro físico | IMPLEMENTADO; reutilizar o existente |
| Banco | Identificação da instituição bancária | PRÓXIMO |
| Agência | Identificação da agência vinculada ao Banco | PRÓXIMO, após Banco |
| Conta Bancária | Conta vinculada à Agência/Banco, respeitando o escopo da empresa | PRÓXIMO, após as bases bancárias |

Dados Bancários seguem `Banco → Agência → Conta Bancária`. Cadastrar esses dados não cria saldo nem movimentação. `Cadastro Caixa ≠ Movimentação Caixa ≠ Pagamento`: Caixa é exclusivamente dinheiro físico e não deve concentrar PIX, transferências ou liquidações de cartões.

As configurações ficam na área gerencial. A operação comum continua rápida: o operador escolhe a forma; quando a integração existir, o backend determinará o destino pela configuração válida. Não pedir novamente empresa/usuário nem exigir lançamentos manuais no PDV. Condições especiais aparecem somente quando necessárias.

## Contas a Pagar — MVP operacional

### Pagamento integral multiorigem — Sprint 23B/23B.1

`POST /financeiro/contas-pagar/{id}/pagamentos` recebe UUID `chaveRequisicao`, data, `valorPago`, juros/multa/desconto e 1–10 origens distintas `{contaFinanceiraId,valor}`. `PagamentoContaPagarEntity` separa principal integral, encargos e desembolso; cada origem é uma SAIDA da infraestrutura existente. Soma das origens = principal + juros + multa − desconto, positiva, em centavos BigDecimal. O original não muda; não há pagamentos parciais.

V62 é aditiva: agregado, vínculo nullable dos movimentos e pagamento atual do título, com FKs compostas por empresa, unicidade de chave e de origem por baixa. Sem backfill ou alterações em migrations antigas. `valorPago` continua sendo desembolso, não amortização de principal. Históricos legados não são reconstruídos por inferência.

Transação única, título antes de todas as contas bloqueadas por ID crescente, saldos relidos sob lock. Conta ativa/do tenant/com saldo é obrigatória; CAIXA existente é explicitamente permitida nesta Sprint e não representa sessão do PDV. ADQUIRENTE é inelegível no novo contrato; o endpoint singular mantém compatibilidade anterior. Nenhuma sangria/retirada de sessão é criada.

UUID persistente por empresa e assinatura canônica impedem duplicação; mesma chave com payload incompatível já confirmado retorna 409. Retry depois do estorno devolve o estado ESTORNADO, sem reativar débito. `GET /{id}/pagamentos` lista histórico paginado e origens em lote; `GET /{id}/pagamentos/por-chave/{chave}` consulta o resultado de uma tentativa, com filtro de empresa/título. Nenhuma dessas consultas comprova que uma requisição ainda em trânsito nunca chegará.

23B.1 permite editar dados após resposta incerta mantendo a chave original. Antes de tentar a correção, consulta a tentativa; se já confirmada/estornada, atualiza o estado da tela e informa o resultado efetivo. Se ainda ausente, a correção usa a mesma chave: a restrição persistente permite somente uma das tentativas concorrentes. Conflito é reconciliado novamente por chave. Não limpar a chave nem presumir cancelamento da tentativa antiga somente por um 404/409.

`POST /{id}/pagamentos/{pagamentoId}/estornar`, ADMIN/GERENTE e motivo obrigatório, reverte todas as origens, audita e reabre o título atomicamente. Repetição do mesmo estorno não credita novamente. Endpoints `/pagar` e `/estornar` antigos seguem compatíveis; o estorno do título reconhece o agregado atual. Pagamento preserva a política autenticada existente, inclusive OPERADOR. O histórico novo não promete completar lacunas dos vínculos legados.

Qualificação da composição: 146 casos backend e 37 frontend, PostgreSQL descartável, rejeição real por constraint diferida na fase COMMIT, resposta HTTP503 injetada após commit comprovado e estorno simultâneo. O banco produtivo exige backup/restauração e recuperação compatível antes da V62. Após existir baixa agrupada, backend anterior à 23B não é rollback seguro: preservar schema, manter binário compatível e recuperar/corrigir progressivamente. A 23C deverá evoluir residual/status/índice de baixa ativa/indicadores sem reinterpretar desembolso como principal.


V61: `POST /financeiro/contas-pagar/{id}/pagar` mantém `valorPago` obrigatório e aceita `juros`, `multa`, `desconto` opcionais (BigDecimal, até 2 casas; omissão = zero). A única saída guarda `conta_pagar_valor_original/juros/multa/desconto`, imutáveis, e observação para consulta no extrato. Legado permanece NULL, sem backfill. O estorno mantém o snapshot e reverte o valor do movimento, inclusive quando difere do original; novo pagamento cria outro movimento. Locks, atomicidade, usuário/empresa do JWT e autorização existentes preservados: pagamento autenticado e estorno ADMIN/GERENTE. Mais de duas casas é rejeitado, sem arredondamento implícito. [Evidências e publicação](../audits/correcao-contas-pagar-juros-multas-descontos.md).

Etapa 5, branch `feat/central-configuracoes`, sobre `daf77eb`: Entrada confirmada pode gerar explicitamente uma obrigação ABERTA com valor/vencimento informados, ou vincular uma conta preexistente ABERTA/PAGA, sem baixa ou saída adicional. V37 protege a associação única por origem/empresa; detalhes do contrato em [entradas-mercadoria.md](entradas-mercadoria.md). `GET /financeiro/contas-pagar/{id}` abre o título exato; respostas existentes acrescentam `entradaMercadoriaId` e `origemVinculoEntrada` nulos quando não vinculadas. A listagem busca origem junto das contas, sem requisições por linha.

Conta GERADA mantém a origem e só é cancelada pelo cancelamento da Entrada, atomicamente com a reversão do estoque e apenas sem pagamento efetivo. PREEXISTENTE mantém regras de pagamento/cancelamento manuais, mas seu vínculo bloqueia cancelamento da Entrada até desvinculação; pagamento efetivo impede também desvincular. Fornecedor da conta vinculada não é alterado enquanto houver associação, inclusive quando originalmente ausente; demais campos de uma conta aberta seguem a edição atual. Baixa integral e estorno permanecem exclusivamente nos endpoints existentes, sem novos cálculos ou efeito em Caixa físico. Nenhuma restrição nova de perfil. V37, contratos e cenários financeiros específicos validados em PostgreSQL descartável e navegador com HTTP real sobre `25b703c`; criação/vinculação não duplicam pagamento nem movimentam saldo. Build/lint e testes relacionados passaram. Sem CONTRACT READY devido às falhas das suítes gerais, registradas em [CURRENT_STATE.md](CURRENT_STATE.md); evidências em [entradas-mercadoria.md](entradas-mercadoria.md).

Contas a Pagar usa a empresa do JWT e aceita fornecedor da mesma empresa, número do documento, categoria textual e emissão opcionais. Vencimento, descrição e valor positivo são obrigatórios. Uma conta ABERTA pode ser editada, paga ou cancelada, respeitando a origem vinculada descrita acima; uma conta PAGA pode ter o pagamento estornado, voltando a ABERTA. Vencida é uma condição calculada pela data de vencimento, não um status persistido. Sem pagamentos parciais: a baixa exige data e total integral calculado como valor original + juros + multa − desconto. Encargos opcionais não negativos (zero por omissão), centavos exatos e total positivo; o total enviado deve coincidir com o cálculo backend. O original não muda e uma conta PAGA possui saldo em aberto zero, inclusive quando quitada com desconto. A baixa exige `contaFinanceiraId` ativo da mesma empresa, saldo suficiente e gera SAIDA de origem CONTAS_A_PAGAR na Conta Financeira; estorno reverte essa saída. Baixas legadas sem vínculo continuam estornáveis. A baixa não movimenta Caixa/PDV nem Conta Bancária cadastral. O frontend seleciona e envia a conta financeira no formulário existente. Não há recorrência, parcelas, conciliação ou DRE nesta etapa.

## Contas Financeiras — base gerencial manual

Listagem administrativa usa GET /financeiro/contas-financeiras/pagina (page/size/sort, termo, ativo, tipo), com PaginaResponseDTO e tenant do JWT. GET simples permanece para seletores existentes. Cards usam GET /financeiro/contas-financeiras/resumo, agregado por tipo para todas as contas do tenant, incluindo inativas/legados e independente dos filtros/pagina. Nenhuma regra de saldo/movimentacao mudou; contrato em [paginacao.md](paginacao.md).

Busca omitida, vazia ou apenas com espaços significa ausência de filtro. Busca preenchida é aparada e compara nome/tipo sem diferenciar maiúsculas. A query JPA converte explicitamente o termo para texto nas concatenações antes de `lower`, evitando `lower(bytea)` no PostgreSQL quando o parâmetro é nulo. Empresa do JWT, filtros de tipo/situação, paginação, ordenação e formato da resposta permanecem iguais; nenhuma migration ou regra financeira foi alterada.

ContaFinanceira pertence à empresa do JWT e mantém saldo inicial e atual não negativos. O saldo inicial é definido somente no cadastro; nome, tipo e situação podem ser alterados sem reescrever o histórico. Tipos funcionais: BANCO, COFRE, CARTEIRA_DIGITAL e OUTROS. BANCO exige vínculo 1:1 com ContaBancaria da mesma empresa; novos vínculos exigem conta bancária ativa. ContaBancaria guarda identidade, nunca saldo. Saldo e extrato continuam exclusivamente na ContaFinanceira. A V21 adiciona vínculo nullable, FK composta por empresa, unicidade e CHECK que restringe vínculos ao tipo BANCO. BANCO legado sem vínculo continua legível/inativável, mas deve ser regularizado ao salvar edição. CAIXA/ADQUIRENTE permanecem legíveis, renomeáveis e inativáveis, sem novos usos nem conversões automáticas; seus saldos permanecem no total geral. Consulte [FINANCEIRO_RULES.md](FINANCEIRO_RULES.md) para as regras oficiais. Não há alteração no Caixa operacional nem liquidação bancária automática neste bloco.

MovimentacaoFinanceira registra origens MANUAL, CONTAS_A_PAGAR, SALDO_INICIAL e TRANSFERENCIA, operador autenticado, data do movimento, valor positivo, descrição e observação opcional. ENTRADA aumenta e SAIDA diminui saldo na mesma transação, sob lock da conta; saldo negativo é recusado. Conta inativa não recebe novos movimentos, mas seu histórico e estornos continuam disponíveis. Estorno exige motivo, marca o registro sem excluí-lo e reverte o saldo; estorno de entrada é recusado se causaria saldo negativo. Movimentos de Contas a Pagar só são estornados pela baixa, nunca pelo endpoint manual. SALDO_INICIAL não admite estorno individual; TRANSFERENCIA usa o estorno do agregado descrito abaixo. PDV e Caixa não geram lançamentos automáticos neste saldo gerencial. A idempotência explícita deste bloco aplica-se às transferências; outras integrações permanecem futuras.

Bloco 2A: a V22 identifica contas anteriores com `saldo_inicial_auditado=false`, sem alterar saldos nem criar movimentos retroativos. Novas contas são marcadas como auditadas; se o saldo inicial for positivo, a criação registra uma única ENTRADA/SALDO_INICIAL com usuário do JWT e data da criação. O construtor já inicializa saldoAtual, portanto esse registro de auditoria não reaplica o valor. Com saldo zero, nenhum movimento é criado. Conta e movimento são persistidos na mesma transação; saldo inicial continua imutável. O índice único parcial protege a unicidade e o CHECK exige ENTRADA não estornada. O extrato identifica a origem e sinaliza discretamente saldo inicial legado. Regularização de contas antigas permanece pendente, sem reconstrução histórica presumida.

### Bloco 2B: transferências entre Contas Financeiras

TransferenciaFinanceira é o agregado de uma operação única, com empresa, origem/destino, valor, data do movimento, observação, usuário, UUID da requisição, criação, status CONCLUIDA/ESTORNADA e auditoria de estorno. Criação debita a origem e credita o destino, produzindo exatamente dois movimentos TRANSFERENCIA vinculados ao mesmo agregado. ContaBancaria continua sendo apenas identidade; este fluxo não integra Pagamento, PIX, Recebíveis ou Caixa operacional.

V23 cria transferencias_financeiras com unicidade (id, empresa_id) e (empresa_id, chave_requisicao), FKs compostas para ambas as contas e usuários, CHECK de contas distintas/valor positivo/status e auditoria coerentes. Movimentações recebem transferencia_id com FK composta por empresa, CHECK de coerência com origem e índice único por transferência/tipo, impedindo duas entradas ou duas saídas para o mesmo agregado. Dados anteriores permanecem intactos.

Criação e estorno adquirem os locks PESSIMISTIC_WRITE das contas por ID crescente, reduzindo deadlocks entre direções opostas. As validações de situação, tipo e saldo ocorrem sob lock. A criação verifica a chave antes e depois dos locks; colisão concorrente na unicidade causa rollback e releitura em outra transação para replay ou conflito. Um retry não reaplica efeitos, mesmo após estorno ou inativação. Observação é normalizada e valores equivalentes são comparados numericamente.

API autenticada:
- POST /financeiro/transferencias: chaveRequisicao, contaOrigemId, contaDestinoId, valor, dataMovimento e observacao opcional; retorna 200 com o agregado criado ou recuperado.
- GET /financeiro/transferencias: histórico da empresa, ordenado por data/ID decrescente.
- POST /financeiro/transferencias/{id}/estornar: motivoEstorno obrigatório, até 500 caracteres. Devolve agregado ESTORNADA, restaura os saldos e marca os dois movimentos originais com auditoria, sem movimentos compensatórios novos.

As respostas incluem nomes/IDs das contas, valor, data, observação, status, chave, operador/criação e dados de estorno. IDs externos ao tenant retornam 404. Saldo insuficiente, conta inativa/legada para nova transferência, chave divergente e estorno duplicado retornam 409. Estorno permite contas inativadas, mas exige saldo no destino original e mantém ambos os saldos não negativos. O endpoint genérico recusa estorno individual e indica o endpoint próprio.

Na tela Contas Financeiras, a ação Transferir pré-seleciona a origem da linha; o drawer lista somente contas ativas funcionais, exclui a origem dos destinos e mostra seu saldo. Mantém o UUID durante a tentativa e retries, bloqueia controles durante processamento e recarrega contas após sucesso. O extrato mostra transferência enviada/recebida com contraparte; sua ação de estorno confirma a transferência inteira e recarrega o histórico e os saldos do backend.

## Dinheiro em cofre — V45

Contas e saldos mantém a Conta Financeira `COFRE` como fonte única de saldo e movimentos. O painel separa saldo/entradas/saídas, destinações pendentes, recolhimentos e devoluções para troco; depósitos usam a transferência existente COFRE → BANCO. Não há receita ou venda nova nesses deslocamentos.

O fechamento aceita opcionalmente `cofre: {contaCofreId, valor, valorTroco, responsavel, observacao, confirmarEntrega}` por compatibilidade. Valores são não negativos e recolhimento mais troco devem somar o dinheiro contado (`saldoFinal`). Sem esse objeto, a API preserva o fechamento legado; sessão fechada com dinheiro e sem destinação aparece pendente. O frontend atual sempre classifica a destinação. Troco retido fica sob custódia do Caixa e é sugerido na próxima abertura, exigindo confirmação conforme V48 abaixo. Recolhimento planejado só credita o cofre após confirmação explícita. Sangria comum não credita cofre; sangria com destino COFRE aceita o mesmo objeto, com valor igual ao da retirada e troco zero.

V45 cria `recolhimentos_cofre`, vinculando empresa/sessão, conta, movimentos físico/financeiro, operador, responsável e confirmação auditada, com FKs compostas por empresa. Um fechamento tem uma destinação; UUID e locks serializam repetição. A origem financeira é `MOVIMENTO_COFRE`. Confirmação repetida reutiliza o registro. Não há estorno genérico dessa origem; correção de entrega confirmada exige tratamento próprio futuro, sem apagar histórico.

Contratos autenticados: `GET /financeiro/cofre/resumo`, `/pendencias`, `/recolhimentos` e `/contas/{id}/movimentos`; listas paginadas de 20 registros. `POST /financeiro/cofre/sessoes/{id}/recolhimento` registra destinação de sessão fechada; `/recolhimentos/{id}/confirmar` exige `{confirmarEntrega:true}`; `/devolucoes` recebe UUID, sessão aberta e entrega confirmada, debitando cofre e registrando suprimento atomicamente. Operador destina/confirma somente sua sessão; ADMIN/GERENTE gerenciam sangria/devolução e sessões da empresa, mantendo os perfis atuais.

Nenhum histórico é recalculado. Sessões antigas sem vínculo podem aparecer pendentes mesmo se o dinheiro já foi registrado manualmente: conferir antes de confirmar para evitar duplicidade. Homologação funcional do cliente permanece pendente; a validação desta entrega é técnica.

## Custódia do fundo de abertura e troco entre sessões — V48

Dinheiro físico ≠ Conta Financeira. O saldo físico continua na sessão/movimentos de Caixa; o saldo financeiro continua na ContaFinanceira/movimentos financeiros. A tabela aditiva `aberturas_caixa_origem` documenta a composição, sem criar outro saldo. Cada sessão possui no máximo uma composição, com vínculo único à sessão que deixou troco, UUID único por empresa, operador, data, valores, motivo de aporte e IDs do COFRE/movimento de débito. FKs compostas garantem empresa e mesmo Caixa físico entre as sessões. Nenhuma migration anterior foi alterada e nenhum histórico é reconstruído.

`GET /financeiro/caixas/{id}/abertura-contexto` informa Caixa/atividade, sessão aberta, troco da última sessão fechada elegível (ID, valor, data/operador do fechamento), cofres ativos com saldo, capacidade gerencial e fundo sugerido. Essa consulta não reserva dinheiro. A confirmação recalcula e valida tudo sob lock. Somente troco explicitamente registrado em FECHAMENTO, ainda não consumido, é elegível; pode ser recebido por outro operador do mesmo Caixa. Histórico sem destinação não é interpretado como troco. Destinação tardia não pode inventar troco depois de outra abertura.

`POST /financeiro/caixas/{id}/sessoes` mantém a resposta existente e aceita `saldoInicial`, `chaveRequisicao` UUID, `confirmarTroco`, `valorRetiradoCofre`, `contaCofreId`, `valorAporteExterno`, `observacaoAporte`. O cliente confirma a herança; não envia sua origem ou valor. A soma exata em centavos é calculada pelo backend. Valores devem ser não negativos com até duas casas decimais. Campos da composição exigem UUID; retirada/aporte exigem ADMIN/GERENTE e aporte positivo exige motivo. Cofre deve ser ativo, do tipo COFRE, da empresa do JWT e possuir saldo suficiente. Múltiplos cofres exigem seleção; um único pode vir sugerido, sempre com confirmação humana.

Exemplos: troco 100 → nova sessão com saldo inicial 100, sem movimento financeiro; troco 70 + COFRE 30 → saldo inicial 100 e débito de apenas 30 no COFRE; primeira abertura 100 do COFRE 500 → COFRE 400; aporte externo 100 com motivo → saldo inicial 100 sem ContaFinanceira. Nenhuma parcela gera suprimento adicional ao saldo inicial. Devolução posterior a sessão aberta continua usando o suprimento real já existente.

Abertura, débito, movimento financeiro e auditoria são atômicos. Locks seguem usuário → Caixa → sessão quando aplicável → conta. Caixa serializa consumo do troco; conta serializa retiradas por caixas diferentes. Unicidade por origem e por empresa/UUID protege retries concorrentes. Após colisão de chave fora de transação externa, a tentativa perdedora é integralmente revertida antes da releitura; mesma intenção/operador retorna o resultado original e intenção diferente gera 409. Se houver transação externa, a abertura participa dela e falhas propagam rollback integral.

O detalhe existente de sessão acrescenta `composicaoAbertura` (nulo no legado): troco/ID e fechamento de origem, valor/ID/nome do cofre, movimento financeiro, aporte/motivo e operador/data. O drawer apresenta esses dados fora da tabela principal. Caixa e o diálogo de abertura usado pelo PDV reutilizam `AberturaCaixaDialog`; seleção de sessão existente e regras de venda/pagamento permanecem preservadas.

Novos fechamentos apresentam contado, esperado, troco e recolhimento. A destinação sempre soma o contado. Parcela de cofre positiva exige destino/responsável e pode ficar pendente; só a confirmação explícita credita o cofre. Tudo para troco permite fechamento sem cofre/responsável e gera disponibilidade integral na próxima abertura. Troco zero não gera sugestão de herança.

Limites: a API legada sem composição permanece compatível quando não abandona troco explicitamente retido. Fundo inferior ao troco disponível é bloqueado, inclusive por clientes legados. Diferença física na abertura e destinação prévia de excedente ficam como FOLLOW-UP: não se perde, recalcula nem estorna dinheiro silenciosamente. Não há estorno parcial/genérico da origem de abertura; correções exigem fluxo financeiro explícito futuro.

## Limites da evolução — FUTURO

- Depois das fundações: demais destinos, MovimentacaoBancaria, Recebíveis e Contas a Receber. A integração backend da baixa de Contas a Pagar com Conta Financeira já existe; falta adaptar o frontend. A baixa não gera efeito na Conta Bancária cadastral. MovimentacaoCaixa mínima de dinheiro já está implementada no bloco operacional. Cada fluxo exige tarefa própria; pagamento misto operacional também depende de regras explícitas, embora o modelo 1:N já o permita.
- Mais tarde: Carteira de Cobrança, CNAB, boleto avançado, conciliação bancária, política de crédito, bloqueios automáticos, cobrança avançada e relatórios financeiros avançados.
- Extensões comerciais futuras: portal B2B e força de vendas; não são dependências da próxima fundação financeira.

Esses itens não estão implementados pela fundação de Pagamento. Evoluir por necessidade real, sem antecipar infraestrutura ou levar a complexidade gerencial para a operação.
