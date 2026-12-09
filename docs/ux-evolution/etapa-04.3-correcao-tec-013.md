# Etapa 04.3 — Correção do TEC-013

- **Data:** 2026-12-02
- **Worktree:** `codex`
- **Branch:** `feat/ux-development`
- **Baseline:** `8517b5ff` (`docs(ux): record technical sanitation stage 04.2`)
- **Escopo:** correção pontual do parser do saldo inicial de conta financeira.

## Causa raiz

`ContaFinanceiraDrawer` convertia apenas a vírgula decimal com
`Number(saldoInicial.replace(",", "."))`. Assim, o valor do próprio placeholder,
`1.234,56`, virava `1.234.56` e era rejeitado como não numérico antes do POST.
Esse caminho local também duplicava validação de casas decimais já disponível
no parser compartilhado.

## Correção e impacto

O formulário agora usa `numeroDecimal(saldoInicial, 2)`, que interpreta
agrupamento e decimal brasileiros, preserva a entrada decimal com ponto já
suportada, rejeita entrada vazia, malformada, ambígua, negativa ou não
representável com segurança em centavos. O limite financeiro existente
(não negativo e até duas casas) continua aplicado.

Somente `ContaFinanceiraDrawer` foi alterado na aplicação. O parser
`numeroDecimal`, `contaFinanceiraService`, o formato numérico do payload REST e
as regras de edição não foram modificados. O formulário continua enviando
`saldoInicial` como `number` somente na criação; na edição não envia
`saldoInicial` nem `saldoAtual`. Outros formulários financeiros que já usam o
parser compartilhado não foram alterados.

## Evidências e validação

Antes da correção, o teste focado do formulário reproduzia o TEC-013: esperava
uma chamada de criação, mas nenhuma era enviada para `1.234,56` por causa da
validação local.

Depois da correção, o teste Playwright do formulário real confirmou seis
entradas válidas e seus payloads: `1.234,56`, `1234,56`, `123,45`, `0,01`,
`1.000.000,99` e o formato decimal legado `1234.56`. Confirmou também que
entrada vazia, `abc`, `1,234`, `1.234`, `1.234.56`, `1,234.56`, `-0,01`,
`-1.234,56` e um valor acima da faixa segura não geram requisição nem alteram
silenciosamente o valor. O cenário de edição continuou sem reenviar saldos.

| Verificação | Resultado |
|---|---|
| Teste Playwright focado do formulário de conta financeira | 1 passou; 0 falhas |
| Testes unitários existentes do parser/campos decimais | 31 passaram; 0 falhas |
| TypeScript (`npx tsc -b --pretty false`) | Passou |
| Build (`npm run build`) | Passou; 1.818 módulos transformados |
| Lint (`npm run lint`) | 0 erros; 2 avisos preexistentes de `watch()` em `ConfiguracaoFormaPagamentoForm.tsx:104` e `ContaBancariaForm.tsx:53` |

Foram executados somente os testes direcionados e as verificações solicitadas;
a suíte automatizada completa não foi repetida. O formulário é exercitado por
fixture Vite com o componente React real e todas as requisições HTTP
interceptadas, sem acessar backend, banco, produção ou dados reais. O servidor
efêmero do teste foi encerrado ao fim da execução.

## Classificação do achado

**TEC-013 — resolvido.** Domínio: Financeiro/moeda. Gravidade e prioridade
originais preservadas (média/P1). Complexidade da correção: baixa. O risco de
regressão fica limitado ao parsing do saldo inicial; a cobertura focada verifica
formatos válidos e entradas recusadas.

## Skill

`minimal-work` foi aplicada para manter a alteração restrita ao formulário,
teste direcionado e documentação do achado.
