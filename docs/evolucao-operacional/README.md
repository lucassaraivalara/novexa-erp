# Evolução Operacional

Área de planejamento para melhorias pequenas e contínuas nas rotinas do Novexa ERP. O foco é reduzir deslocamentos desnecessários e tornar ações do contexto atual mais claras, mantendo os serviços, regras, permissões e registros já existentes.

## Como usar esta área

- [Princípios operacionais](principios-operacionais.md): o que está estabelecido para esta frente e o que ainda é recomendação.
- [Padrões de UX/UI](padroes-ux-ui.md): proposta de hierarquia, ajuda, temas, responsividade e componentes.
- [Decisões de produto](decisoes-produto.md): decisões existentes, pendências de aprovação e registro para novas decisões.
- [Roadmap](roadmap.md): tarefas EVO e dependências.
- [Modelo de tarefa](templates-task.md): contexto suficiente para execução em sessões independentes.
- [EVO-001, Preços e estoque](tarefas/EVO-001-precos-estoque.md): diagnóstico e proposta visual para homologação.
- [EVO-002, ajuste de saldo integrado](tarefas/EVO-002-ajuste-saldo-integrado.md): diagnóstico técnico e opções, sem implementação.
- [Prévia visual EVO-001](tarefas/EVO-001-mockup.html): protótipo estático e responsivo, fora do produto.

## Limites de autoridade

Lucas Saraiva é o Product Owner desta frente. O pedido de uma proposta autoriza investigar e recomendar, mas uma recomendação visual ou técnica não vira decisão de negócio automaticamente.

Regras já implementadas e decisões de produto aprovadas são preservadas. Alterações de regra, permissões, obrigatoriedade, bloqueios, saldo inicial e comportamento de movimentação dependem de aprovação explícita. Tarefas futuras do roadmap permanecem propostas até serem definidas e autorizadas.

A OpenSpec [Estoque e Saldo: evolução operacional e visual](../../openspec/changes/estoque-saldo-evolucao-operacional-visual/) trata da página de saldo e dos ajustes individuais/em massa. Ela permanece a referência para aquela superfície; EVO-001 trata somente da aba Preços e estoque do cadastro de Produto.

## Baseline desta frente

- Branch: feat/evolucao-operacional.
- Worktree: .worktrees/evolucao-operacional.
- Base: commit fb9ea28481ed1a8a7c524dea58ab2ab3bee0541d, igual aos refs locais origin/main e origin/release/0.2.0-v83.
- O registro de release em docs/deploy/producao.md e o estado em docs/architecture/CURRENT_STATE.md documentam PostgreSQL V83 publicada em 03/12/2026.
- A versão 0.3.2 informada no início desta frente não foi confirmada nos refs e metadados desta baseline. O ref de release é 0.2.0-v83 e os arquivos de pacote do commit ainda declaram 0.1.0-rc.1. Esta divergência não foi alterada nem usada para compor a branch; release e versão do produto precisam ser reconciliadas pelo Product Owner/integrador antes de nova publicação.
- O checkout principal está na branch preserve/main-local-20261130, em 6d299eb, com alterações staged, unstaged e não rastreadas. Ele foi preservado. Nenhuma alteração local desse checkout foi copiada para esta worktree.
- Outras worktrees e frentes foram mantidas intactas. Não houve acesso a produção, banco, Site-Loja, push, merge ou deploy.

## Situação de entrega

EVO-000 consolida os princípios, o padrão UX/UI, o registro de decisões, o modelo reutilizável e o roadmap. EVO-001 tem proposta pronta para homologação. EVO-002 tem diagnóstico pronto para decisão de escopo. Nenhuma regra nova ou alteração de interface do produto foi implementada nesta etapa.
