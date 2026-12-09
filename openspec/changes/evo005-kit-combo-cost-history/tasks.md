# Tasks

## 1. Persistência e contrato do histórico calculado

- [x] 1.1 Criar V85 com snapshot de componentes responsáveis e índice de consulta; validar Flyway em PostgreSQL sintético sem alterar V84.
- [x] 1.2 Estender entidade, consulta paginada e DTO para eventos de custo calculado e atribuição; executar os testes direcionados do repositório e do serviço de histórico.

## 2. Captura transacional das alterações de custo

- [x] 2.1 Serializar atualizações de custo/composição por empresa e registrar custo calculado anterior/final nas edições de produto; cobrir preço direto, custo igual, conversão e rollback nos testes backend.
- [x] 2.2 Integrar confirmação de entradas manuais e XML com consolidação por Kit/Combo; validar componente usado em múltiplos Kits e alteração de vários componentes no mesmo evento.
- [x] 2.3 Registrar mudanças efetivas de composição e componentes responsáveis; cobrir adição, remoção, quantidade/fator fracionados, ausência de variação e concorrência em PostgreSQL.

## 3. Consulta contextual

- [x] 3.1 Exibir custo calculado e componentes responsáveis no drawer existente, mantendo filtros/paginação e produtos simples; executar testes frontend do cadastro e do histórico.

## 4. Homologação e documentação

- [x] 4.1 Atualizar a tarefa EVO-005/OpenSpec com V85 e os fluxos cobertos; executar testes direcionados, diff-check e fluxo local com tenant/permissões.
- [x] 4.2 Atualizar o ambiente sintético local e validar consulta, filtros, paginação, persistência e rollback em PostgreSQL; registrar evidências e commit candidato sem push/deploy.

## Qualificação integrada RELEASE-CONSOLIDATION-001

As tarefas de implementação acima permanecem concluídas. A candidata consolidada com EVO-002/003/SEC-001 foi qualificada em PostgreSQL 17.6, incluindo atualização V83→V85 e criação de Kit com HTTP 201. Alteração de componente pelo frontend gerou evento persistido R$12→R$15 confirmado pela API; as novas evidências substituem a fixture como comprovação desse fluxo. Homologação final do PO e publicação ainda pendentes. Manifesto e continuidade: `docs/deploy/RELEASE_CONSOLIDATION_001.md`.

## Publicação 0.4.0

Homologação funcional de `24fa6d0a` formalmente aprovada pelo PO, incluindo EVO-005. Publicada em 09/12/2026 no commit funcional/tag `b6d046a`/`0.4.0`, após imagem ARM64, restore integral e rollback sobre V85 aprovados. V84/V85 produtivas, 77 migrations bem-sucedidas, frontend READY e backend healthy/readiness 200. Referência final: `docs/deploy/RELEASE_MANIFEST_0.4.0.json`. A pendência registrada na qualificação anterior está atendida; nenhuma regra ou spec foi alterada.
