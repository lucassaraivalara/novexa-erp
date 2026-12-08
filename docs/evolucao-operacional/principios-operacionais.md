# Princípios operacionais

Este documento separa princípios já estabelecidos para a frente, recomendações técnicas e decisões de produto que ainda precisam de aprovação. Uma recomendação não autoriza implementação.

## Princípios estabelecidos

1. **Agilidade operacional.** Manter o caminho frequente curto, claro e previsível. A robustez deve permanecer nos serviços e validações do sistema.
2. **Menos navegação desnecessária.** Quando uma ação fizer sentido no contexto atual, avaliar oferecê-la ali sem remover o acesso às rotinas próprias.
3. **Ações contextuais.** Disponibilizar a operação junto à informação que a explica, respeitando o contexto e a elegibilidade existentes.
4. **Serviços de negócio reutilizados.** Diferentes pontos de acesso chamam a mesma rotina, validação e transação; a interface não replica regras.
5. **Permissões por operação preservadas.** Cada ponto de acesso respeita a autorização já aplicada à operação. Não acrescentar, retirar ou ampliar permissões sem aprovação.
6. **Auditoria e rastreabilidade.** Preservar os registros já gerados pelo serviço, com usuário, empresa, tipo, origem, motivo e saldos quando aplicável.
7. **Consistência visual.** Reutilizar tokens, campos e padrões Novexa; não criar um sistema visual paralelo.
8. **Ajuda contextual preservada.** Orientações úteis permanecem acessíveis. Sua forma pode ser proposta para melhor hierarquia, sem eliminar conteúdo relevante.
9. **Simplicidade operacional.** Exibir somente as informações necessárias para a decisão atual; detalhes adicionais podem ser acessados sob demanda.
10. **Evolução incremental.** Limitar cada tarefa a um fluxo e registrar evidência do comportamento antes/depois.
11. **Temas claro e escuro.** Usar os tokens de tema para cores, superfícies, texto, divisórias e foco.
12. **Acessibilidade e responsividade.** Preservar teclado, foco visível, rótulos, contraste, alvos adequados ao toque e layout utilizável em telas estreitas.
13. **Decisões aprovadas preservadas.** Revalidar o código e os documentos antes de propor mudança; não reverter uma decisão aprovada por preferência visual.

Os princípios acima combinam regras documentadas em PROJECT_RULES.md, estoque.md, produtos.md e frontend.md com o escopo autorizado pelo Product Owner para esta frente.

## Recomendações técnicas

- Manter a responsabilidade no serviço já dono da operação.
- Preferir uma ação contextual que encaminhe para o mesmo contrato e serviço, depois de validar autorização e consistência no servidor.
- Carregar o dado necessário perto do uso; não presumir que uma leitura prévia elimina concorrência.
- Restringir o feedback ao campo ou operação que falhou e preservar dados digitados após erro.
- Manter no formulário a orientação curta e mover explicações longas para ajuda acionável por teclado e toque, se a homologação confirmar que a leitura continua simples.
- Verificar os temas, largura intermediária, desktop e mobile para a superfície realmente alterada.

Essas recomendações não alteram endpoint, regra, papel de usuário, obrigatoriedade, cálculo ou saldo.
## Decisões pendentes

- Homologar ou revisar as propostas de hierarquia e textos da EVO-001.
- Decidir como apresentar os controles de incremento/decremento de Estoque mínimo.
- Aprovar o tratamento visual de Kits/Combos no cadastro.
- Definir se EVO-002 começa por produtos simples existentes, como tratar Kit/Combo e como iniciar a ação durante a criação de um produto novo.
- Decidir se o risco de ajuste concorrente com saldo final desatualizado é aceitável para EVO-002 ou se deve ser tratado em mudança de contrato.
- Definir saldo inicial, permissões granulares de Produto e histórico de alterações de preço nas tarefas futuras EVO-003 a EVO-005.
