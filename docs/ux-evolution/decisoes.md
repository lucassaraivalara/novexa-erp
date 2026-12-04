# Registro de decisoes de UX/UI

Nenhuma decisao de interface foi tomada nesta etapa.

| ID | Decisao | Justificativa | Responsavel | Referencia aprovada |
|---|---|---|---|---|
| - | Preparacao tecnica apenas | Etapa 02 nao autoriza auditoria ou reformulacao | Copilot | Base oficial V82 |

> A tabela acima preserva o registro histórico da Etapa 02. As decisões vigentes aprovadas pelo proprietário em COORD-02 estão abaixo.

## Decisões vigentes — COORD-02 (02/12/2026)

| ID | Decisão | Estado / limites | Responsável | Referência |
|---|---|---|---|---|
| UX-DEC-01 | Manter React, TypeScript e Material UI | Aprovada; sem migração de stack | Proprietário / coordenação | COORD-02 |
| UX-DEC-02 | Evoluir incrementalmente o Design System existente | Aprovada; preservar contratos e componentes já usados | Argon na evolução visual; Codex 02 na integração | COORD-02, Etapas 04.1 e 05.1.2 |
| UX-DEC-03 | Preservar identidade azul-marinho e verde-petróleo e o símbolo original da Novexa | Aprovada; o commit 9320ec1b recupera os tokens e símbolo SVG; ainda pendente de integração | Argon | COORD-02, relatório 05.1.2 |
| UX-DEC-04 | Sidebar com estados fixado, recolhido, expansão temporária por hover e submenus flutuantes | Aprovada; respeitar ausência de deslocamento do conteúdo e uso touch | Argon | COORD-02, relatório 05.1.2 |
| UX-DEC-05 | Persistir preferências de navegação | Aprovada para as preferências de fixação e hover | Argon | COORD-02, relatório 05.1.2 |
| UX-DEC-06 | Preservar navegação por teclado, Escape e retorno do foco ao gatilho | Aprovada; não remover sem alternativa fundamentada | Argon | COORD-02, relatório 05.1.2 |
| UX-DEC-07 | Refinar hierarquia visual dos submenus | Solicitada na Etapa 05.1.3; escopo restrito à hierarquia visual; implementação e aprovação ainda pendentes | Argon; proprietário aprova | COORD-02 |
| UX-DEC-08 | Registrar LOGIN-ID-01 como evolução futura da identidade visual do login | Aprovada como item futuro; fora do escopo da 05.1.3 | Argon propõe; proprietário aprova quando priorizada | COORD-02, revisão 05.1.1 |
| UX-DEC-09 | Preservar comportamentos operacionais existentes | Princípio aprovado; qualquer mudança exige fundamento, evidência e aprovação de produto | Todos os agentes; coordenação registra | COORD-02 |

As aprovações de produto não equivalem à aprovação técnica da composição nem à integração. A Etapa 05.1.2 recebeu aprovação visual do proprietário conforme COORD-02; testes legados incompatíveis e homologação conjunta permanecem pendentes.

## Atualização de decisões e aprovações — Etapa 05.2 (03/12/2026)

Ficam vigentes e aprovadas pelo proprietário as seguintes decisões de produto:

- Manter React, TypeScript e Material UI; evoluir incrementalmente o Design System existente.
- Preservar a identidade azul-marinho e verde-petróleo e o símbolo original da Novexa.
- Manter a Sidebar fixável, recolhível, expansível por hover no desktop e com submenus flutuantes; persistir as preferências de navegação.
- Preservar navegação por teclado, operação touch e restauração de foco.
- A hierarquia visual dos submenus da Sidebar, escopo da 05.1.3, está implementada, aprovada visualmente e integrada. Isso não autoriza reformulações adicionais sem decisão própria.
- Registrar LOGIN-ID-01 como reformulação futura da identidade do login, fora desta integração.
- Preservar comportamentos operacionais existentes; mudanças exigem fundamento e aprovação explícita.

### Distinção dos estados

| Entrega | Implementação | Aprovação | Integração |
|---|---|---|---|
| Codex 04.2 | Concluída | Técnica aprovada com ressalvas | Merge `a7f9b465` |
| Codex 04.3 / TEC-013 | Concluída | Técnica aprovada | Merge `a7f9b465`; regressão monetária passou |
| Argon 05.1, 05.1.2 e 05.1.3 | Concluídas | Aprovação visual do proprietário | Merge `40abf106` |
| Composição conjunta | Integrada e validada nos gates iniciais | Homologação visual conjunta ainda aguardada; suíte integral reservada à 05.3 | HEAD de código `40abf106`; baseline ainda não aprovada |

As decisões acima não aprovam TEC-001, TEC-009 ou UX-ARG-005, não confirmam a versão implantada do frontend e não autorizam a suíte integral da Etapa 05.3 antes da autorização do proprietário.

## Registro de homologação — Etapa 05.3 (03/12/2026)

Esta etapa não altera decisões de produto. Permanecem vigentes UX-DEC-01 a UX-DEC-09, incluindo a stack React/TypeScript/MUI, evolução incremental do Design System, identidade aprovada, comportamento da Sidebar, preferências persistidas, navegação por teclado, LOGIN-ID-01 futuro e preservação das operações existentes.

| Estado | Registro |
|---|---|
| Implementação | Codex 04.2/04.3 e Argon 05.1–05.1.3 integrados nos merges a7f9b465 e 40abf106 |
| Aprovação técnica | 04.2 aprovada com ressalvas; 04.3/TEC-013 aprovada |
| Aprovação visual | 05.1, 05.1.2 e 05.1.3 aprovadas pelo proprietário |
| Homologação combinada | Executada em ambiente sintético; backend direcionado aprovado, suíte frontend integral com falhas a reconciliar |
| Baseline | Não aprovada nem estabelecida; recomendação NO-GO até reconciliação dos gates e decisão do proprietário |

As falhas de testes classificadas como seletores, chamadas de shell ou tokens antigos não constituem aprovação automática para alterar comportamento de produto nem para enfraquecer assertions. Qualquer correção na aplicação que venha a ser necessária depende de diagnóstico e autorização próprios. TEC-001, TEC-009 e UX-ARG-005 permanecem pendentes, assim como a confirmação da versão implantada do frontend e o plano de backup das branches.

## Decisões de execução — missão autônoma até a Onda 2 (03/12/2026)

- O proprietário autorizou 05.3.1, baseline local 05.4, sincronização segura 05.5 e implementação/homologação da Onda 2 sem aprovação intermediária, com parada obrigatória antes da Onda 3. Isso substitui o bloqueio processual anterior, sem autorizar push, deploy ou alteração da main.
- A baseline 05.4 é referência Git local para desenvolvimento. Sua existência não equivale à publicação nem à aprovação visual das alterações futuras da Onda 2.
- As 16 falhas históricas da 05.3 não autorizam mudança de regra de produto. Dez arquivos de teste foram reconciliados com o shell/locale/identidade já aprovados; nova suíte integral passou sem falhas. A causa individual da 16.ª falha original segue indeterminada por falta do log, sem impedir o gate verde atual.
- TASK-UX-07 preserva formas de pagamento, cálculo, estoque e idempotência. Ordem ou pré-seleção de pagamento requer regra aprovada. TASK-UX-09 não cria matriz de permissões; as decisões sobre visibilidade de Dashboard, saldos, financeiro, vendas, caixas alheios, configurações e permissões personalizáveis pertencem ao proprietário.
- TASK-UX-08/10/11 podem evoluir componentes e apresentação de forma incremental e retrocompatível. Identidade Novexa, Sidebar aprovada, TEC-013, contratos REST e regras de negócio permanecem invariantes. As novas interfaces são candidatas à aprovação visual do proprietário.

## Decisões e limites confirmados — encerramento da execução Onda 2 (03/12/2026)

- A candidata permanece em `feat/ux-wave2`; a baseline 05.4 em `integration/ux-evolution` e `refs/baselines/ux-05.4` não foi movida. O commit local de implementação é `773999652eb41cbcbb7c43cf057b8879635bdb1c`.
- A AppTable pode apresentar cartões quando a tabela exceder a largura útil do painel, desde que o consumidor habilite `mobileCards`/`renderMobileCard`; filtros, ordenação, paginação, seleção e ações existentes permanecem disponíveis. Consumidores migrados de forma pontual e retrocompatível, sem nova biblioteca.
- A situação de caixa é atualizada no header após abertura/fechamento e o PDV explica quando todos os caixas ativos já estão ocupados. A ordem e o meio de pagamento pré-selecionado permanecem inalterados até existir regra explícita do produto.
- TASK-UX-09 continua bloqueada: não foi criada matriz de permissões e nenhum direito foi alterado. A remoção do CPF literal que influencia ação de usuário requer substituição comprovada por autorização do backend; esta execução não alterou o controle.
- Os componentes auxiliares `DetailDrawer`, `ConfirmDialog` e `CampoDataPtBr` listados no backlog abrangente não foram adicionados; a implementação concentrou-se nos critérios explícitos de AppTable desta missão.
- A Onda 2 não estabelece nova baseline: além de UX-09 e itens pendentes de escopo/decisão, as telas candidatas ainda não têm aprovação visual final. A execução parou antes da Onda 3 conforme instruído.

## Decisões registradas — Etapa 06.2 / V83 (04/12/2026)

- Incorporar `origin/main` confirmado em V83 na branch local candidata `feat/ux-wave2`, por merge rastreável. O merge `e814699606bde3b567e320ddfbec64246b901688` não teve conflitos; a baseline 05.4 permanece preservada em `integration/ux-evolution`/`refs/baselines/ux-05.4` (`2905cfc1…`).
- Preservar a migration V83, a especificação permanente Kit/Combo e a change arquivada. A conversão simples → Kit/Combo pode reclassificar produto existente, mantendo estoque residual físico, histórico e auditoria conforme OpenSpec.
- Manter o banco local com nome físico `novexa_ux_evolution_v82` para preservar dados; Flyway schema é V83. Nenhum outro ambiente/banco foi atualizado.
- Na falha integral do teste de paginação, acrescentar espera pela requisição remota `page=1` antes da assertion de “Grupo 26”. A expectativa funcional permaneceu idêntica; a suíte integral seguinte passou. Nenhuma alteração de aplicação foi necessária.
- Recomendação: GO apenas para inspeção local da candidata. Promoção da baseline permanece NO-GO até aprovação visual e decisões pendentes de UX-09.
- NPM, JWT/localStorage, permissões e publicação de produção permanecem sem alteração; nenhum deploy, push, acesso de produção ou início de Onda 3.

## Decisão do proprietário — TASK-UX-09 congelada (04/12/2026)

- O proprietário determinou congelar temporariamente a evolução do gerenciamento de acesso. O cliente atual usa o Novexa ERP com um único usuário, o próprio proprietário do estabelecimento; por isso, a evolução não é prioridade comercial agora.
- TASK-UX-09 passa a **DEFERRED / FROZEN** e deixa de ser bloqueador de produto para o encerramento da Onda 2.
- Nenhuma regra, permissão, restrição, dado ou código foi alterado. A leitura e propostas da auditoria 06.1A, os achados e riscos ficam preservados no backlog futuro, sem prazo/onda definidos.
- O único gate de aprovação de produto ainda pendente para encerrar a Onda 2 é a aprovação visual do proprietário. A baseline continua sem promoção até essa aprovação.
- A decisão não inicia a Onda 3 nem autoriza implementar a política de acesso futuramente congelada.

## Decisões do proprietário — encerramento da Onda 2 (Etapa 06.5, 04/12/2026)

- A aprovação visual e operacional das entregas da Onda 2 está concedida, incluindo as miniaturas de produtos na busca avançada do PDV.
- A baseline local de desenvolvimento foi autorizada após o gate final; a anterior 05.4 permanece preservada. A referência 06.5 não significa publicação.
- Preservar o comportamento atual de pagamento padrão/ordem no PDV; discutir eventual mudança durante a evolução futura, sem inventar regra agora.
- Miniaturas do PDV estão aprovadas. Ajuste de alinhamento e avaliação de cache são backlog da evolução do PDV.
- TASK-UX-09 permanece **DEFERRED / FROZEN**; direitos e restrições existentes não foram alterados. Exposições e riscos continuam documentados.
- Para a Onda 3, o proprietário priorizou evolução incremental do cadastro/composição de produtos, preservando arquitetura e regras existentes, e simplificação futura da rotina de Caixa para pequeno empreendedor. Nenhum desses itens foi implementado nesta etapa.
- Quatro testes ignorados, dois avisos de lint, advisories NPM inconclusivos e compatibilidade PostgreSQL continuam pendentes, sem serem classificados como resolvidos.
