# Design aprovado — BUG-EST-001

Autorização: pedido do PO nesta sessão, implementação e candidata 0.4.1; publicação depende de homologação final.

Retirar apenas DecimalMin de saldoEsperado. Preservar quantidade não negativa, @Digits, referência completa, lock, última movimentação, tenant e transação. Mensagens explícitas no DTO e validação local junto ao campo do diálogo, sem mudar handler global. Motivo opcional. Conflito preserva entrada e exige reconfirmação; sucesso contextual. Resumo local em linhas legíveis, sem mudar componentes compartilhados.

Backend e frontend 0.4.1, Flyway V85 sem migration. Testes direcionados, fluxo real sintético e capturas desktop/mobile claro/escuro. Nenhum dado produtivo. Homologação e publicação são etapas separadas; rollback por artefatos anteriores.
