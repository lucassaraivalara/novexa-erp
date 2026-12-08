# HOTFIX-0.3.3 — simplificação definitiva (08/12/2026)

Base `4916498a9ec32309fdcef35cdb94000303867de1`, branch `hotfix/0.3.3-elegibilidade-catalogo`. Este registro substitui a pendência de critério anterior e as políticas de aprovação contextual descritas no relatório histórico.

## Implementação

Alteração funcional restrita a `ElegibilidadePublicacaoService`: produtos sem NCM restrito ou classificação `RESTRITO` retornam `APPROVED`/`SEM_RESTRICAO_ESPECIFICA`, independentemente de vínculo ativo, aprovação `PERMITIDO` ou classificação `AUTOMATICA`. Publicar/despublicar só controla exposição, sem comprovar conformidade regulatória. NCM ausente não bloqueia. O overload interno com booleano delega à mesma avaliação, preservando consumidores sem duplicar decisão.

Restrições por NCM e histórico `RESTRITO`, validações de preço/produto ativo/composição, disponibilidade/estoque, permissões, auditoria e isolamento existentes permanecem. Não foram adicionados campos, migrations, heurísticas por nome/marca/categoria, IDs fixos, modais ou etapas de aprovação. Nenhum dado produtivo foi acessado ou alterado. Nenhum produto, estoque, classificação ou vínculo foi reescrito por esta implementação.

## Verificação direcionada

- H2: 60/60, em `ElegibilidadePublicacaoServiceTest` (16), `DisponibilidadeLojaVirtualServiceTest` (7), `CatalogoPublicoLojaServiceTest` (6), `PublicacaoProdutoLojaHttpTest` (21), `ValidacaoSacolaLojaHttpTest` (10). Inclui regressão antes vermelha da independência entre elegibilidade e publicação.
- PostgreSQL 17.6: 31/31 HTTP de publicação/sacola, incluindo o teste final ampliado de despublicação em lote de produto comum sem NCM; zero falhas/skips. Container existente `novexa033-pg176`, banco sintético exclusivo `novexa033_simplificacao_20261208`, schema/histórico V83 reaproveitados de `novexa_033_synthetic`, sem dados comerciais copiados. Flyway validou 75 migrations, versão 83/checksum `1768329388`; Hibernate validate. Bancos/processos anteriores preservados. Log local ignorado: `backend/novexa-api/target/simplificacao-pg176.log`.
- Frontend ERP: 29/29 testes da Loja Virtual, mock atualizado para não converter elegibilidade pela publicação. Código funcional frontend não alterado. Servidor de teste com porta aleatória; log ignorado em `frontend/node_modules/.simplificacao-ui-tests.log`.
- Site-Loja: 3/3 testes selecionados do provider na cópia temporária existente: contrato explícito/falha fechada, correspondência dos identificadores recebidos/exibidos e decisão autoritativa sem reclassificação textual. Fallback avaliado zero. Provider e script da cópia têm blobs Git idênticos ao commit `1d3cdf3b440806a2ecb91752c18abe1d8fa0b964`. Repositório Site-Loja intacto.
- Evidências anteriores PG21/H2/frontend/Site38/Playwright40 e integração seis IDs permanecem históricas da base; não foram apresentadas como nova execução HTTP ponta a ponta desta candidata.
- OpenSpec strict e `git diff --check` aprovados. Sem nova qualificação ampla, build de release, empacotamento ou deploy.

## Contrato e limite operacional

O contrato mantém os campos e enum `APPROVED | RESTRICTED | INDETERMINATE`. Muda a razão auxiliar dos produtos comuns para `SEM_RESTRICAO_ESPECIFICA`; o Site-Loja decide pelo enum e permanece compatível em `ERP_AUTHORITATIVE`. Catálogo e sacola continuam consumindo a mesma regra, com vínculo ativo exigido separadamente para exposição/compra. `APPROVED` não certifica conformidade jurídica.

O código não possui informação confiável para distinguir casos concretos sinalizados externamente que continuam sem NCM e `AUTOMATICA`. Não é seguro ignorar essa evidência nem criar regra por nome/código. A menor solução operacional é o responsável tratar somente os itens afetados usando NCM real ou `RESTRITO` quando a restrição estiver comprovada; enquanto a finalidade/composição estiver pendente, pode retirar pontualmente a exposição pelo controle Despublicar. Nada disso foi executado automaticamente ou exige revisar os 625 produtos.

Parecer: **GO técnico para novo empacotamento**. **NO-GO para publicação coordenada enquanto os casos concretos já sinalizados não estiverem tratados pelos controles existentes**. Essa condição não é resolvida pela simplificação. Os artefatos da RELEASE-033 do SHA anterior permanecem intocados e não correspondem ao novo commit; este precisa de novo empacotamento autorizado. Sem push, merge na main ou deploy. Commit candidato: HEAD desta branch após o registro desta implementação.
