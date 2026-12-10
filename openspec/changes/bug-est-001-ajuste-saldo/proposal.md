# BUG-EST-001 — Diagnóstico de produção

10/12/2026. Diagnóstico concluído; correção não implementada.

## Base

Branch `fix/bug-est-001-ajuste-saldo`, worktree `.worktrees/bug-est-001`, HEAD `b6d046a23d2b977dc0d7dd81f0df187fd34ac046` (tag 0.4.0). Main remota confirmada por ls-remote: `f2c4c72de573753af09f2974af4ce456de21d4d6`; diferença até main somente documental. Manifesto da main registra publicado em 09/12: imagem `novexa-api:0.4.0-b6d046a`, frontend/backend 0.4.0, Flyway V85, PostgreSQL 17.6. Runtime produtivo não inspecionado nesta sessão. Checkout original com staging e numerosas alterações preservado; outras worktrees não modificadas.

Fontes consultadas: AGENTS, SYSTEM_CONTEXT, CONTEXT_INDEX, CURRENT_STATE, PROJECT_RULES, agent-workflow, estoque, frontend, tarefa EVO-002, OpenSpec estoque-saldo-operacao e cadastro de produtos; Vault Home, protocolo e notas de estado/regras/decisões/fontes.

## Causa comprovada e origem

`backend/novexa-api/src/main/java/br/com/novexa/erp/dto/MovimentacaoEstoqueRequestDTO.java:21` aplica `@DecimalMin("0")` a `saldoEsperado`, referência anterior de concorrência que pode ser negativa. `@Valid` no controller, linha 82, rejeita antes de chamar o serviço. Não confundir com `quantidade`, saldo final cuja não negatividade deve permanecer.

Introdução comprovada pelo histórico: `97c29a43c99c7cb3b6c2c973555c737ade45e467`, fix(stock): reject stale adjustments, EVO-002, 09/12. Está na tag publicada; não foi uma integração posterior.

Componente: `frontend/src/pages/Produtos/AjusteSaldoProdutoDialog.tsx:39–44`. Cliente: `frontend/src/services/estoqueService.ts`, registrarAjuste. Endpoint: POST `/estoque/movimentacoes/ajuste`.

Payload sintético equivalente:
```json
{"produtoId":1,"quantidade":0,"saldoEsperado":-3,"ultimaMovimentacaoIdEsperada":0}
```

HTTP 400, corpo texto simples `must be greater than or equal to 0` no locale local. O relato produtivo `deve ser maior que ou igual a 0` é a tradução da mesma validação padrão. Campo rejeitado comprovado: saldoEsperado. `GlobalExceptionHandler.java:160–174` seleciona primeiro erro e devolve somente defaultMessage, descartando nome do campo. `estoqueService.ts:83` repassa texto limitado a 500 caracteres.

## Reprodução HTTP isolada

MockMvc autenticado, H2 em memória em modo PostgreSQL, Flyway desligado, create-drop, dados sintéticos e rollback por caso. Maven: `-Dtest=MovimentacaoEstoqueHttpTest#diagnosticoBugEst001 test`. Sete casos, zero falhas/erros/skips. Evidências em `reproducao-http.txt`; método temporário em `harness.java.txt`. Arquivo de teste original restaurado byte a byte. Não comprova particularidades do PostgreSQL nem renderização no navegador.

| Atual | Final | Referência | HTTP | Campo rejeitado | Movimentos | Saldo após |
|---|---|---|---|---|---|---|
| -3 | 0 | sim | 400 | saldoEsperado | 0 | -3 |
| -3 | 1 | sim | 400 | saldoEsperado | 0 | -3 |
| 0 | 0 | sim | 201 | — | 1 | 0 |
| 5 | 0 | sim | 201 | — | 1 | 0 |
| 5 | 8 | sim | 201 | — | 1 | 8 |
| 5 | -1 | sim | 400 | quantidade | 0 | 5 |
| -3 | 0 | não | 201 | — | 1 | 0 |

Nenhuma rejeição persistiu alteração indevida. Tela principal (`Estoque.tsx:192`) não envia referência; último caso reproduz esse contrato e comprova ausência deste bloqueio. Ajuste em massa usa DTO próprio, sem a mesma anotação em saldoEsperado; não se estendeu a investigação ao lote. Ajuste sem diferença gera um movimento conforme comportamento atual; não mudar neste hotfix.

## Concorrência e precisão

`MovimentacaoEstoqueService.java:79–103`: referência completa obrigatória quando enviada, produto bloqueado por tenant, comparação BigDecimal.compareTo e ID da última movimentação; divergência gera 409 ESTOQUE_DESATUALIZADO antes da gravação. ID detecta A→B→A. Saldo e histórico na mesma transação; empresa/usuário autenticados. Não remover referência do frontend para contornar o erro.

Novo saldo deve ser não negativo, até três casas (@Digits 16/3). Motivo opcional, até 255. `numeroFormulario.ts:2–26` normaliza pt-BR, rejeita sinal negativo/precisão inválida, verifica segurança usando inteiro escalado e converte para number; backend recebe BigDecimal. -3, 0 e 1 são exatos; não há evidência de arredondamento na causa. Preservar parser, precisão, unidades e regras de Kit/Combo.

## UI e mensagens — achados por inspeção estática

- `AjusteSaldoProdutoDialog.tsx:82`: Alert no fim do diálogo, distante do campo; mensagem de backend não identifica campo. Quantidade não deve ser marcada como inválida por falha da referência interna.
- `CampoDecimal.tsx:34–41` já fornece erro inline genérico. Enter pode também produzir Alert genérico, duplicando feedback para entrada inválida. Priorizar uma mensagem junto ao campo editável.
- Resumo usa três colunas a partir de sm, apesar de maxWidth xs do diálogo (~444px); labels longas podem quebrar excessivamente no desktop. Mobile usa uma coluna; espaçamento Stack 2 e Alert sem line-clamp. Truncamento visual, sobreposição, espaçamento inadequado e quebras reais não foram comprovados em navegador; qualificar 1440/390px claro/escuro.
- Cliente corta mensagens em 500 caracteres: risco comprovado para mensagens longas, sem efeito nesta mensagem curta. Evitar alterar serviço compartilhado sem caso necessário.
- Conflito concatena instrução de revisar já existente em detail com outra instrução equivalente; consolidar sem perder saldo atualizado/reconfirmação.
- Campo de novo saldo inicia preenchido com -3 e inválido até operador digitar a contagem; isso não explica a rejeição após informar 0/1.

Mensagens propostas, cada uma ligada à causa: “Informe o novo saldo.”; “O novo saldo não pode ser negativo.”; “Informe uma quantidade válida, com até três casas decimais.”; “O motivo deve ter até 255 caracteres.”; “O saldo foi atualizado por outra operação. Confira o saldo atual antes de confirmar.”; “Saldo de estoque ajustado com sucesso.” Motivo continua opcional: não usar “Informe o motivo do ajuste”. Não mascarar falha da referência como erro de novo saldo.

## Correção mínima proposta, ainda não implementada

1. Retirar apenas DecimalMin de saldoEsperado; manter @Digits, referência completa, última movimentação e comparação sob lock. Manter DecimalMin de quantidade.
2. Mensagens explícitas nas validações do DTO para quantidade, precisão e motivo; referência malformada deve identificar referência de conferência. Não alterar handler global neste hotfix, para limitar impacto em contratos do ERP.
3. No diálogo, associar erros editáveis ao campo, eliminar duplicação e manter Alert para operação/conflito. Ajuste local de resumo somente após confirmação visual. Não mudar componentes globais.

Arquivos previstos: MovimentacaoEstoqueRequestDTO.java; AjusteSaldoProdutoDialog.tsx; MovimentacaoEstoqueHttpTest.java; testes frontend existentes do diálogo. GlobalExceptionHandler.java e estoqueService.ts não precisam mudar para corrigir o bloqueio. Nenhuma migration, entidade, repository ou serviço novo.

Qualificação futura: repetir matriz corrigida (-3→0/1 devem resultar 201, histórico único); 0,001 e 0,0001, vazio/nulo/negativo, motivo omitido/255/256, referência incompleta e inválida, conflito por saldo e A→B→A, reconfirmação explícita, tenant/permissões, inativo/sem controle, Kit residual e rollback. Executar HTTP/concorrência em PostgreSQL descartável V85, frontend direcionado, navegador 1440/390 claro/escuro (foco, Enter, scroll, mensagens duplicadas/truncadas), builds e lint direcionado. Sem suíte extensa desnecessária.

## Hotfix e continuidade

0.4.1 é candidata coerente após 0.4.0; reconfirmar ausência de release concorrente. Backend corrigido resolve bloqueio funcional; publicar também frontend se incluído o feedback qualificado, com commit/imagem/deployment no manifesto. Sem migration. Integrar patch dedicado na main reconfirmada, excluindo UX-LOJA-001/PROD-IMG-001. Validar diff final e versões.

Risco principal: relaxar quantidade ou remover concorrência por engano; testes devem impedir ambos. Rollback para artefatos 0.4.0 reintroduz o bug; não desfaz movimentos válidos e nunca deve apagar histórico. Runtime produtivo e visual em navegador permanecem pendentes.

Nota sucinta registrada no Obsidian: `Novexa ERP/BUG-EST-001 - Diagnostico ajuste de saldo.md`. Commit/PR, integração e publicação não realizados. Próxima ação: PO autorizar implementação e qualificação da candidata.


## Implementação autorizada em 10/12/2026

Diagnóstico acima preservado como histórico. O PO aprovou a correção mínima nesta sessão. Implementação e evidências atuais em [qualification.md](qualification.md); publicação depende de autorização final.
