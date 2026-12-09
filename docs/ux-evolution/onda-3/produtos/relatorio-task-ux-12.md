# Relatório final — TASK-UX-12 | Cadastro de produtos

## Resumo executivo

A candidata local evolui o cadastro existente sem substituir contratos ou domínios da baseline V83. As abas reúnem dados gerais, preços e estoque, fornecedores, composição e fiscal com hierarquia mais clara, orientações operacionais e tratamento acessível de validação. Categoria, subcategoria, marca, fornecedor e componente simples podem ser criados no contexto sem descartar o formulário principal.

O cenário aprovado de venda avulsa do palheiro foi exercitado no clone sintético: origem com custo R$ 12,00, equivalência de 20 unidades e preço avulso próprio de R$ 5,50 resultaram em custo proporcional R$ 0,60 e consumo de 0,050 UN por venda. Cancelar a venda restaurou exatamente o saldo da origem. O preço do maço não define o preço do avulso.

**Resultado técnico: GO para homologação do proprietário desta candidata local, com as ressalvas de cobertura abaixo.** Não autoriza publicação ou promoção de baseline. Devolução segue bloqueada pelo gate global existente; a cópia não possui Loja Virtual, portanto esses fluxos não são declarados homologados.

## Matriz das etapas

| Etapa | Objetivo e implementação | Regras preservadas | Validação, evidência e pendência |
|---|---|---|---|
| 12.1 — Diagnóstico visual | Capturas autenticadas da tela anterior em desktop/mobile e temas claro/escuro. | Baseline 06.5/V83; dados sintéticos. | [Evidências antes](../../onda-3-produtos/evidencias/antes/). Concluída. |
| 12.2 — Dados gerais | Agrupamento de identificação, classificação e complemento; criação contextual de categoria, subcategoria e marca; abas/painéis acessíveis e foco no primeiro erro. | Criação, edição, duplicação, rápido, cancelamento, reabertura e obrigatoriedades existentes. | Testes frontend e browser autenticado; [evidências depois](../../onda-3-produtos/evidencias/depois/). Concluída. |
| 12.3 — Preços, custos, estoque e unidades | Separação visual de aquisição/custo, preço comercial e estoque; custo informado/calculado explicado; saldo físico informativo e preço livre. | Custo/snapshots atuais, precisão, controles por empresa/produto e fluxos oficiais de ajuste. | Frontend, backend e ciclo sintético. Equivalências inexatas são bloqueadas. Concluída. |
| 12.4 — Fornecedores | Pesquisa, principal/adicionais, referência e conversão organizados; cadastro rápido contextual e seleção após salvar. | Relacionamentos, duplicidade e snapshots de compra atuais. | Testes de sucesso, cancelamento/falha e browser real sintético. Concluída. |
| 12.5 — Composição | Kit/Combo reconhecível; venda avulsa reutiliza uma linha da composição V83 e equivalência exata. Elegibilidade e disponibilidade explicadas. | Versionamento, custo calculado, snapshots, consumo, aninhamento e isolamento existentes; sem novo tipo/modelo/migration/motor. | Clone PostgreSQL: equivalência, custo/preço, entrada, disponibilidade, venda/baixa e cancelamento. 10/20 suportados; 6/12 recusados. Devolução bloqueada globalmente; loja ausente no clone. |
| 12.6 — Imagens | Hierarquia, prévia e estados de inclusão/substituição/remoção/falha/retry. | Arquitetura WebP, URLs, referência por empresa e Object Storage existente. | Testes browser/serviço e mocks; sem escrita no storage produtivo. |
| 12.7 — Fiscal e completude | NCM/CEST organizados com orientação e validações existentes; revisados os domínios cadastrais solicitados. | NCM/CEST opcionais; sem regra tributária, emissão ou nova persistência. | Testes e revisão de contratos. Origem da mercadoria fica como recomendação futura condicionada à definição funcional/fiscal. |
| 12.8 — Homologação integrada | Build, TypeScript, lint, suítes, smoke autenticado, revisão visual e ciclo de estoque; corrigida regressão de unidade ausente. | V83/baseline e ambientes isolados. | 850 frontend (846 aprovados, 4 ignorados); 247 backend (245 aprovados, 2 ignorados); PG sintético 18.6. GO com ressalvas descritas. |

## Avaliação funcional

| Domínio | Avaliação | Observações |
|---|---|---|
| Identificação | Adequado | Nome, código interno e código de barras permanecem no fluxo existente. |
| Classificação | Adequado | Criação contextual; subcategoria continua ligada à categoria. |
| Custo | Adequado com ressalvas | Custo simples informado e composto calculado distintos; snapshots preservados. |
| Preço | Adequado | Independente do custo e da venda da origem; sem alegação de lucro líquido. |
| Unidades | Adequado com ressalvas | Regras atuais preservadas; precisão de três casas limita algumas divisões. |
| Estoque | Adequado | Controles por empresa/produto, mínimo e saldo informativo; ajustes oficiais preservados. |
| Compras | Adequado | Conversão atual distinta de composição; entradas históricas não recalculadas. |
| Fornecedores | Adequado | Relacionamentos existentes e cadastro contextual reutilizado. |
| Composição | Adequado com ressalvas | Um mecanismo para Kit/Combo e venda avulsa; exatidão e elegibilidade limitam uso. |
| Imagens | Adequado com ressalvas | Interface e falhas cobertas por testes; Object Storage produtivo não acessado. |
| Fiscal | Adequado com ressalvas | NCM/CEST opcionais; sem emissão fiscal ou motor tributário. |
| Loja Virtual | Adequado com ressalvas | Elegibilidade atual para composto mantida; clone sem loja para E2E. |

### Achados e decisões

- **Defeitos comprovados corrigidos:** submit de diálogo contextual podia propagar ao formulário pai pelo portal React; propagação interrompida. Unidade ausente em composição antiga de Kit agora falha com segurança sem quebrar o formulário.
- **Melhorias de UX/UI:** organização, mensagens operacionais, acessibilidade das abas/foco, cadastros contextuais e feedback de composição/estoque.
- **Lacuna funcional básica resolvida:** criação e seleção contextual de classificações, fornecedor e componente simples.
- **Evolução futura:** validar online com loja sintética e validar devoluções quando gates/políticas forem habilitados.
- **Decisão externa ao escopo:** avaliar origem da mercadoria antes de adicionar campo ou migration; não há definição comprovada de uso/persistência fiscal atual. Não torná-la obrigatória agora.
- Sem necessidade de novo modelo de composição, domínio fiscal, política de estoque ou alteração de preço/custo.

## Composição: resultado e limites

Para origem UN e derivado UN, a equivalência N grava consumo exato 1/N, unidade UN e fator 1, usando aritmética inteira em milésimos. A tela reabre como venda avulsa somente no padrão persistido inequívoco.

| Unidades por origem | Consumo por venda | Resultado |
|---:|---:|---|
| 6 | 0,166… | Recusado: não representável em três casas decimais |
| 10 | 0,100 UN | Exato e suportado |
| 12 | 0,0833… | Recusado: não representável em três casas decimais |
| 20 | 0,050 UN | Exato e suportado |

No ciclo exercitado, custo da origem R$ 12,00 / 20 = R$ 0,60; preço da origem R$ 20,00 e preço avulso R$ 5,50 independentes. Venda consumiu 0,050; cancelamento restaurou exatamente o saldo. A disponibilidade é equivalente em unidades derivadas; não afirma abertura física nem separa saldo de embalagens fechadas.

A rota de devolução respondeu HTTP 423 por gate global pré-existente de validação fiscal/ativação comercial. Devolução não foi homologada nem o gate contornado. Não havia Loja Virtual sintética; não foi simulada publicação e a inelegibilidade atual de produto composto permanece.

## Fiscal

NCM e CEST existem, são opcionais, persistidos pelo contrato vigente e mantêm tamanhos/validações existentes. Não adicionamos origem da mercadoria, obrigatoriedade, alíquotas, cálculo tributário, NF-e/NFC-e ou integração fiscal. Origem é recomendação futura sujeita à definição funcional.

## Qualidade, evidências e riscos

- Build e TypeScript aprovados.
- Lint: zero erros e dois avisos preexistentes em formulários do Financeiro.
- Frontend: **850 testes, 846 aprovados, 4 ignorados, 0 falhas**.
- Backend direcionado (Kit, entrada e devolução): **247 testes, 245 aprovados, 2 ignorados, 0 falhas**.
- Clone V83, checksum 1768329388: PostgreSQL 18.6; PG 17.6 não estava disponível.
- Smoke autenticado: fornecedor contextual, criação/reabertura de origem e derivado, custos/preços, venda, baixa e cancelamento; apenas dados sintéticos.
- Imagens validadas por testes browser/serviço com mocks; sem acesso ao bucket produtivo.
- Capturas antes/depois: [antes](../../onda-3-produtos/evidencias/antes/) e [depois](../../onda-3-produtos/evidencias/depois/), com abas desktop, desktop 1366/1920, mobile 390 e claro/escuro.
- Preview isolado: frontend 5174 e API 8081 no clone sintético. Serviços de referência 5173/8080 preservados.
- Risco de cobertura residual: devolução, Loja Virtual e upload real não foram transacionados; limites estão descritos na UI/OpenSpec. Nenhum é apresentado como validado.

## Git e OpenSpec

- Worktree candidata: C:\Users\lucas\IdeaProjects\novexa-erp-ux-evolution\integration; branch feat/task-ux-12-produtos.
- HEAD inicial: 45648e9e7b11c54759cfd1b4aaf25ec917870d17.
- Baseline preservada: refs/baselines/ux-06.5, commit 12cd9b7a8d9cbb3f012becdbf567db27da85f7ac.
- Recuperação: backup/task-ux-12-before-20261204.
- Commit local de implementação (código/testes): 0c64665716ab50ad269ff907baad963c04720558.
- O commit documental que contém este relatório também é local; seu SHA final será informado na entrega. O working tree conserva arquivos externos preexistentes e o marcador frontend/test-results/.last-run.json gerado pelos testes; esses itens foram mantidos fora dos commits e não foram limpos.
- OpenSpec: openspec/changes/task-ux-12-evolucao-cadastro-produtos, validação strict aprovada. Permanece aberta; specs permanentes V83 não foram sobrescritas.
- Sem push, deploy, publicação, main, infraestrutura, migrations ou outros módulos.

## Roteiro curto de homologação do proprietário

1. Acesse http://127.0.0.1:5174 (API isolada: http://127.0.0.1:8081) e autentique com a conta sintética registrada em %USERPROFILE%\.copilot\session-state\196d3d34-215a-447a-9035-3acbe1440835\files\novexa-ux-test.env. Segredos não estão neste relatório.
2. Revise as cinco abas; crie categoria/marca ou fornecedor pelo contexto, confirme que os dados digitados permanecem, salve e reabra. Confira separação de custo/preço/saldo.
3. Na Composição, use “Maço de palheiro sintético” e “Palheiro avulso sintético”: confira 20 → 0,050, custo proporcional e preço independente; tente 6 ou 12 e confirme o bloqueio sem arredondamento.
4. Confira a disponibilidade equivalente e o cenário de entrada/venda/cancelamento. A devolução continuará bloqueada enquanto o gate global persistir; composto continua inelegível para publicação online.
5. Confira NCM/CEST opcionais, duplicação, cancelamento e reabertura. Upload real ao Object Storage fica fora deste roteiro; os estados e falhas foram validados com testes isolados.

A próxima ação é a homologação prática do proprietário. Promoção de baseline, archive da change ou publicação depende da homologação e das autorizações aplicáveis.
