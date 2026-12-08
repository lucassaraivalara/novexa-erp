# HOTFIX-0.3.3 — simplificação definitiva (08/12/2026)

Base `ee152c94b3ccd2903b0945a0bf2bd3a7228daf21`, branch `hotfix/0.3.3-elegibilidade-catalogo`. Este registro substitui a pendência de critério anterior e as políticas de aprovação contextual descritas no relatório histórico.

## Implementação

Alteração funcional restrita a `ElegibilidadePublicacaoService`: NCM e classificação interna `AUTOMATICA`/`PERMITIDO`/`RESTRITO` não bloqueiam publicação, catálogo ou sacola. A elegibilidade retorna `APPROVED`/`SEM_RESTRICAO_ESPECIFICA` quanto a esses atributos. Publicar/despublicar só controla exposição, sem comprovar conformidade regulatória. O overload interno com booleano delega à mesma avaliação, preservando consumidores sem duplicar decisão.

NCM permanece dado fiscal, sem gate de publicação. Permanecem as validações de preço/produto ativo/composição, disponibilidade/estoque, permissões, auditoria e isolamento existentes. A classificação persistida `RESTRITO` não bloqueia nem é removida ou reescrita; os enums de elegibilidade e motivos antigos permanecem compatíveis, mas não são emitidos por NCM. Não foram adicionados campos, migrations, heurísticas por nome/marca/categoria, IDs fixos, modais ou etapas de aprovação. Nenhum dado produtivo foi acessado ou alterado. Nenhum produto, estoque, classificação ou vínculo foi reescrito por esta implementação.

## Verificação direcionada

- H2: 53/53 nos quatro grupos diretamente afetados: `ElegibilidadePublicacaoServiceTest` (16), `CatalogoPublicoLojaServiceTest` (6), `PublicacaoProdutoLojaHttpTest` (21) e `ValidacaoSacolaLojaHttpTest` (10). Sem falhas/skips.
- PostgreSQL 17.6: 31/31 nos testes HTTP de publicação e sacola; sem falhas/skips. Container existente `novexa033-pg176`, banco sintético exclusivo `novexa033_simplificacao_20261208`. Flyway validou 75 migrations; versão 83 permaneceu atualizada, sem migrations aplicadas. Hibernate validate. Banco e processos anteriores preservados.
- Frontend ERP: 29/29 testes da Loja Virtual, mock atualizado para não converter elegibilidade pela publicação. Código funcional frontend não alterado. Servidor de teste com porta aleatória; log ignorado em `frontend/node_modules/.simplificacao-ui-tests.log`.
- Site-Loja: 3/3 testes selecionados do provider na cópia temporária existente: contrato explícito/falha fechada, correspondência dos identificadores recebidos/exibidos e decisão autoritativa sem reclassificação textual. Fallback avaliado zero. Provider e script da cópia têm blobs Git idênticos ao commit `1d3cdf3b440806a2ecb91752c18abe1d8fa0b964`. Repositório Site-Loja intacto.
- Evidências anteriores PG21/H2/frontend/Site38/Playwright40 e integração seis IDs permanecem históricas da base; não foram apresentadas como nova execução HTTP ponta a ponta desta candidata.
- OpenSpec strict e `git diff --check` aprovados. Sem nova qualificação ampla, build de release, empacotamento ou deploy.

## Contrato e limite operacional

O contrato mantém os campos e enum `APPROVED | RESTRICTED | INDETERMINATE`. Muda a razão auxiliar dos produtos comuns para `SEM_RESTRICAO_ESPECIFICA`; o Site-Loja decide pelo enum e permanece compatível em `ERP_AUTHORITATIVE`. Catálogo e sacola continuam consumindo a mesma regra, com vínculo ativo exigido separadamente para exposição/compra. `APPROVED` não certifica conformidade jurídica.

O ERP não usa NCM nem classificação interna como autorização ou impedimento regulatório para publicação. `APPROVED` é somente a decisão operacional do catálogo; não certifica conformidade legal. Nenhuma heurística ou reclassificação automática foi criada.

Parecer: **GO técnico para o ajuste**. A regra remove o bloqueio de publicação baseado em NCM, inclusive para os NCMs anteriormente bloqueados; publicação operacional não equivale a certificação regulatória. Os artefatos e a main permanecem intocados; este candidato requer novo empacotamento antes da publicação. Sem push, merge ou deploy.
