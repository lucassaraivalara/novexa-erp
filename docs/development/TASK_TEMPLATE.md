# Entrega de tarefa

Use este conteúdo na descrição da tarefa/PR ou no resumo de entrega. Não crie um arquivo por mensagem.

- **ID e objetivo:**
- **Estado:** Planejada | Em desenvolvimento | Implementada | Testada | Em revisão | Integrada | Pronta para publicação | Publicada.
- **Requisitos e regras aprovadas:**
- **Contexto consultado:** documentos de domínio, CURRENT_STATE e OpenSpec relacionado.
- **Base autorizada / branch / worktree:** commits e alterações locais relevantes.
- **Arquivos e contratos alterados:** inclua impactos em módulos compartilhados.
- **Migrations propostas:** versão, baseline produtivo, responsável pela reserva e validação descartável; ou “nenhuma”.
- **Testes e resultados:** comandos pertinentes, falhas e skips com impacto.
- **Riscos e pendências:**
- **Commit / PR:** identificadores, ou “pendente de autorização”.
- **Integração:** base, revisor e validação do conjunto, ou “pendente”.
- **Publicação:** release, manifesto, commit, imagem, Flyway e deployment verificados, ou “não publicada”.
- **Continuidade:** próxima ação objetiva e link para handoff, se houver.

## Critério de cada estado

| Estado | Evidência mínima |
|---|---|
| Planejada | Objetivo e critérios de aceite definidos. |
| Em desenvolvimento | Trabalho iniciado em base identificada. |
| Implementada | Código completo no escopo, ainda sem presumir testes aprovados. |
| Testada | Testes pertinentes aprovados; falhas/skips registrados. |
| Em revisão | Incremento entregue para revisão em commit/PR autorizado. |
| Integrada | Incremento incorporado e validado na base autorizada. |
| Pronta para publicação | Composição de release identificada e aprovada para executar a publicação. |
| Publicada | Artefatos publicados e serviços verificados no ambiente alvo. |

Registre funcionalidades incluídas e excluídas no manifesto de cada release. Testes aprovados não comprovam integração nem publicação.
