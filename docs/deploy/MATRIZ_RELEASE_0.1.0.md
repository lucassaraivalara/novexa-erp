# Matriz definitiva da composição 0.1.0-rc.1

| Funcionalidade | Status | Dependências | Release | Justificativa |
|---|---|---|---|---|
| Taxa de Entrega | C, candidata técnica | V71, vendas/pagamento/cancelamento, homologação operacional e baseline destino | 0.1.0-rc.1 | Escopo 20 arquivos isolados da candidata de taxa; liberação comercial não inventada |
| Loja Virtual administrativa | B para integração; aprovação visual existente | V68/V69/V70 e cadeia intermediária, CORS | Próxima | Candidata Loja sem V71; cadeia produtiva não comprovada |
| Site-Loja ERP | C ativação | Loja backend, autorização/publicações comerciais | Posterior | Público STATIC preservado |
| Modalidade | B para integração | V69 e DTOs/cadastro | Junto de Loja | Não transportar entidades parciais |
| Recuperação senha | C | V64, entrega email real | Posterior | Testes locais não comprovam operação de entrega |
| Devoluções/crédito | D | V65–V67, regressão/fiscal | Excluída | Integração não concluída |
| Estoque saldo | E frontend | API existente | Já publicado 33ef688 | Não duplicar |
| Caixas anteriores | E frontend | API existente | Já publicado 96515367 | Deployment histórico confirmado |
| Contas financeiras UX | E frontend | API existente | Já publicado 3de3f33 | Não reaplicar |
| Contas pagar parciais/UX | E frontend histórico; BE não confirmado | V63 | Fora do delta | Reconferir digest Oracle |
| Navegação/configurações | C | Aprovação da composição, contratos | Posterior | Branch não significa homologação |
| Scheduler interruptor candidata Loja | B | Revisão operacional | Excluído | Não necessário ao pacote taxa |

Nenhuma nova funcionalidade recebeu status A para deploy nesta execução. A composição técnica da taxa avança sem fingir homologação. Baseline compartilhada 33ef688; origem funcional .release-pdv-taxa-candidata, exatamente seu staged de 20 arquivos. Nenhuma cópia integral de worktree.
