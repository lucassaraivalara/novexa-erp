# Roadmap de Evolução Operacional

As propostas EVO-003, EVO-004 e EVO-005 aguardam definição e aprovação. Não iniciar sua implementação por constarem neste roadmap.

| ID | Objetivo | Estado | Próximo marco |
|---|---|---|---|
| EVO-000 | Consolidar princípios, padrões UX/UI, governança de decisões, modelo de tarefa e roadmap. | Documentação preparada nesta branch. | Revisar documentação e integrar conforme fluxo autorizado. |
| EVO-001 | Refinar visualmente Preços e estoque no cadastro de Produto, sem reformular outras abas. | Diagnóstico e protótipo prontos; nenhuma mudança no frontend. | Homologação do Product Owner; depois, autorização/execução restrita à aba. |
| EVO-002 | Acessar ajuste de saldo do cadastro reutilizando a movimentação existente. | Diagnóstico e alternativas preparados; nenhuma implementação. | Decidir criação, Kit/Combo e concorrência antes de abrir tarefa de implementação. |
| EVO-003 | Avaliar saldo inicial no cadastro. | Proposta futura, não aprovada. | Definir se haverá operação separada, origem, motivo, falha e auditoria. |
| EVO-004 | Avaliar permissões granulares de Produto. | Proposta futura, não aprovada. | Mapear papéis e operações sem alterar permissões atuais. |
| EVO-005 | Avaliar histórico de alterações de preço. | Proposta futura, não aprovada. | Definir eventos, campos, consulta e retenção; conferir trilha existente. |

## Dependências

1. A homologação EVO-001 deve preceder alterações visuais na aba.
2. A implementação EVO-002 depende de decisões sobre os três contextos descritos na tarefa e de autorização específica.
3. EVO-003 a EVO-005 só avançam após definição do Product Owner.
4. Cada implementação deve partir da base integrada autorizada e verificar o estado atual do código, sem transportar mudanças de outras worktrees.

## Próxima tarefa recomendada

Homologar [a proposta EVO-001](tarefas/EVO-001-precos-estoque.md) com o Product Owner. O protótipo mostra tema claro/escuro, layout responsivo e estado Kit/Combo. A implementação permanece pendente dessa revisão.
