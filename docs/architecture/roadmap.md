## Unidade comercial em vez de modalidade de venda (desenvolvimento isolado)

Refatoracao em andamento na branch `feat/unidade-medida-sem-modalidade`, baseada no codigo integrado da 0.2.0. A regra de quantidade passa a ser derivada da unidade; V79 remove a coluna obsoleta apos migracao segura em duas etapas. Ainda nao integrada, aplicada ou publicada.

## Fechamento 23C/23D/23D.1 — 05/11/2026

Implementação integrada, backend V63 e frontend publicados; fechamento produtivo limitado pelo smoke autenticado pendente. [Estado efetivo](../audits/publicacao-sprint23cd-contas-pagar.md). Não iniciada a Sprint 23E.

# Roadmap do Projeto - Novexa ERP

## Estoque — sprint 17A/17B (26/10/2026, local)

Correções de precisão/reversão, produto inativo/auditoria e controle empresarial integrado ao produto implementados e validados em PostgreSQL descartável. Próximo passo: revisão e isolamento dos hunks compartilhados, seguido de publicação autorizada do backend/V59 antes do frontend. Importação de estoque, ajustes em massa e inventário físico não foram iniciados. Evidências e limites no [relatório 17A/17B](../audits/evolucao-estoque-17a-17b-2026-10-26.md).

Auditoria de 2026-10-18 sobre `main/e940972`: descrições históricas abaixo (inclusive fases financeiras marcadas como futuras) não substituem o código atual. Pagamento misto, prazo, PIX e cartão já possuem implementação e testes; a liberação integral permanece pendente por lacunas de validação. Estado e próximos passos comprovados em [CURRENT_STATE.md](CURRENT_STATE.md) e na [auditoria contínua do MVP](../audits/MVP_AUDITORIA_CONTINUA_2026-10-18.md). Nenhuma nova funcionalidade foi priorizada ou implementada nesta revisão.

Balanço posterior das quatro etapas no [relatório final do MVP](../audits/MVP_RELATORIO_FINAL_2026-10-18.md): fixtures/expectativas corrigidas localmente, leitura autenticada concluída e backup V43 restaurável validado. Prioridade restante: homologação operacional integrada em ambiente seguro, comprovação do fechamento por forma em PostgreSQL e decisão fiscal conforme o piloto; sem antecipar módulos ou declarar CONTRACT READY global.

## 1. Objetivo

Atualização de 19/10: fluxo principal em dinheiro homologado localmente pelo usuário, com venda 58 e efeitos persistidos conferidos somente por leitura. Gate direcionado de publicação aprovado; publicar esse recorte não encerra as validações de outros meios financeiros, fechamento atual ou multiempresa. Evidências e limites no CURRENT_STATE e no complemento do relatório final; sem nova funcionalidade ou regra de Caixa.

Etapa integrada: Contas a Receber Bloco 3 conecta Venda/PDV a parcelas com vencimentos independentes e cancelamento atomico das baixas. Pagamentos imediatos e prazo coexistem sem criar configuracao financeira A_PRAZO. Validacoes e limites atuais em [CURRENT_STATE.md](CURRENT_STATE.md); boleto, juros, multa e cobranca automatica continuam futuros.

Este documento apresenta o planejamento de evolução do Novexa ERP.

O roadmap organiza as principais fases de desenvolvimento do produto, permitindo uma construção estruturada e incremental.

A numeração geral agrupa o escopo do produto; não exige concluir todos os recursos listados antes de iniciar a próxima fundação financeira. O estado implementado é registrado em [CURRENT_STATE.md](CURRENT_STATE.md). A sequência financeira atualizada está na Fase 7, com distinção entre IMPLEMENTADO, PRÓXIMO e FUTURO.

---

# Fase 1 - Fundação do Projeto

Objetivo:

Criar a base técnica e organizacional do sistema.

Status:

Consultar [CURRENT_STATE.md](CURRENT_STATE.md) para o estado implementado e as limitações verificadas.

Entregas:

* Criação do repositório Git;
* Estrutura inicial do projeto;
* Configuração do ambiente de desenvolvimento;
* Documentação inicial do produto;
* Definição da arquitetura.

---

# Fase 2 - Estrutura Backend

Objetivo:

Construir a base da aplicação utilizando Java e Spring Boot.

Entregas:

* Criação do projeto Spring Boot;
* Configuração do banco de dados;
* Organização das camadas da aplicação;
* Configuração das APIs REST;
* Preparação da estrutura modular.

---

# Fase 3 - Sistema de Usuários

Objetivo:

Criar o controle de acesso ao sistema.

Entregas:

* Cadastro de usuários;
* Login;
* Autenticação;
* Controle de permissões;
* Perfis de acesso.

---

# Fase 4 - Cadastros Principais

Objetivo:

Criar a base de informações do ERP.

Entregas:

* Cadastro de clientes;
* Cadastro de fornecedores;
* Cadastro de produtos;
* Cadastro de categorias.

---

# Fase 5 - Módulo Comercial

Objetivo:

Criar os processos relacionados às vendas.

Entregas:

* Orçamentos;
* Pedidos;
* Vendas;
* Histórico comercial.

---

# Fase 6 - Módulo Estoque

Objetivo:

Controlar movimentações de produtos.

Entregas:

* Entrada de produtos;
* Saída de produtos;
* Controle de saldo;
* Histórico de movimentações.

---

# Fase 7 - Módulo Financeiro

Objetivo:

Evoluir a gestão financeira incrementalmente, preservando a velocidade operacional e as separações definidas em [financeiro.md](financeiro.md).

## 7.1 Fase atual — IMPLEMENTADO

Base de referência: `integracao/pagamento-frontend-baseline`, reunindo Pagamento (`aeaec2e`), arquitetura (`4efddaa`) e frontend até `6be4a18`. Validações em [CURRENT_STATE.md](CURRENT_STATE.md); incorporação na `main` ainda pendente.

* Venda consolidada: ABERTA → FATURADA, com itens históricos e proteção contra duplicidade;
* Estoque consolidado: saldo/histórico, movimentações e integração com faturamento;
* Caixa cadastral e sessões backend integradas à Venda, com totais por forma, movimentos físicos VENDA/SUPRIMENTO/SANGRIA e fechamento com esperado/diferença; frontend operacional ainda pendente;
* Fundação de Pagamento: registro no faturamento e consulta, com modelo 1:N e contrato atual de um pagamento por venda.
* Fundação backend de Formas de Pagamento global: catálogo com seis tipos e integração por ID ao Pagamento, entregue em `feat/formas-pagamento` sobre `5a7a067`; integração na main e frontend próprios ainda pendentes.
* Frontend Financeiro > Cadastros: Caixa funcional e Dados Bancários apenas como shell de navegação, sem implementar os cadastros bancários da próxima fase.

O lançamento financeiro temporário continua por compatibilidade. Não representa a implantação dos destinos financeiros oficiais. Limitações e validações existentes permanecem em CURRENT_STATE.md.

## 7.2 Próxima fundação — PRÓXIMO

Fase 1 de conferencia operacional por forma entregue na branch `feat/conferencia-fechamento-backend`, sobre o baseline `1b313df`, pendente de integracao. Inclui snapshots e preserva o fechamento legado; frontend, recebiveis e conciliacao permanecem etapas separadas. Contrato e validacoes em [financeiro.md](financeiro.md) e [CURRENT_STATE.md](CURRENT_STATE.md).

1. Frontend de Formas de Pagamento: consumir o catálogo global após integração do backend; migrar a seleção do PDV para ID em tarefa coordenada, respeitando os tipos suportados pelo faturamento.
2. Condição de Pagamento: cadastro de prazos/parcelamento, separado da forma e sem regras de crédito ou cobrança avançada.
3. Banco: cadastro da instituição.
4. Agência: cadastro vinculado ao Banco.
5. Conta Bancária: cadastro apoiado em Banco/Agência e no escopo autorizado da empresa.

Reutilizar o cadastro de Caixa existente. Entregar cada fundação em tarefa pequena; cadastrar não deve gerar movimentações. Contratos backend devem estar CONTRACT READY antes do frontend dependente. A integração dos commits concluídos no baseline precede o início das tarefas dependentes.

## 7.3 Depois — FUTURO

* Integrar o frontend ao Caixa operacional backend já implementado (sessão, resumo, SUPRIMENTO/SANGRIA e fechamento);
* Integração PIX/TRANSFERÊNCIA → Conta Bancária, com Movimentação Bancária;
* Recebíveis de DÉBITO/CRÉDITO e posterior liquidação bancária;
* Contas a Receber, incluindo o fluxo de BOLETO e sua baixa;
* Adaptar o frontend da baixa de Contas a Pagar ao contrato backend da Fase 3A, que já gera SAIDA em Conta Financeira e a estorna com a baixa.
* Integrar futuramente os demais fluxos automáticos à base de Contas Financeiras, sem confundi-la com o Caixa operacional.

As integrações dependem das configurações cadastrais e dos domínios correspondentes. Substituir os efeitos temporários gradualmente, preservando rastreabilidade, atomicidade e idempotência, sem duplicar lançamentos.

## 7.4 Mais tarde — FUTURO

* Cobrança, carteira, boleto avançado e CNAB;
* Conciliação bancária;
* Fluxo financeiro gerencial e relatórios financeiros avançados.

Política de crédito, bloqueios automáticos, cobrança avançada, portal B2B e força de vendas permanecem fora da próxima fundação, conforme os limites de financeiro.md. Não implementar infraestrutura futura apenas para antecipar esses recursos.

---

# Fase 8 - Evolução do Produto

Objetivo:

Preparar o Novexa ERP para crescimento.

Possíveis evoluções:

* Dashboards;
* Indicadores de negócio;
* Integrações externas;
* Implantação em nuvem;
* Módulos específicos por segmento.

---

# Estratégia de implantação

O Novexa ERP será desenvolvido utilizando uma arquitetura preparada para ambiente cloud.

A primeira implantação será realizada em ambiente local, permitindo validação do produto com clientes reais sem dependência de internet.

A arquitetura deverá permitir futura migração para infraestrutura em nuvem mantendo a organização dos módulos e da aplicação.
## Próxima composição após a release 0.1.0 (25/11/2026)

A branch isolada `integration/pos-release-0.2.0`, baseada em `f761bae`, reúne Minha Loja/Loja Virtual, catálogo/publicação/validação de sacola, modalidade de venda, devoluções e recuperação de senha. Nenhum desses itens foi declarado publicado. Instalação nova até V78 e upgrade V71→V78 foram executados em PostgreSQL 18.6 descartável, com Hibernate `validate` e readiness aprovados; V64–V70 não foram executadas. Os testes direcionados combinados passaram: 134 backend e 86 frontend; três cenários frontend opcionais ficaram pulados. Build frontend passou e lint não encontrou erros, com dois avisos existentes em `ContaBancariaForm.tsx`.

A candidata ainda não está pronta para publicação. Próximos gates: validar migrations na versão PostgreSQL produtiva 17.6; definir entrega de e-mail segura para ativar recuperação fora do profile `local`; validar e autorizar as flags fiscal/comercial das devoluções; fornecer fixture ou decisão documentada para os cenários frontend pulados. A publicação continua pendente de autorização e checklist da versão.
