## Referência vigente de produção — Hotfix 0.3.2 (07/12/2026)

Produção ERP em 0.3.2; commit de código `98784e1192f59d111b9669d4cb9eb5ffbeff45d9`, tag anotada `0.3.2`. Backend `novexa-api:hotfix-0.3.2-98784e1`, `linux/arm64`, config/Image ID `sha256:d5ed0a5296cde6e332bb5240d32d30d6865db7046a07dfe4702d147bd0b128e1`, JAR SHA-256 `7bcf4d605c954bf155d65236f57974a38a45a3dae4a3fcdc6138215da613a2a8`. Frontend Vercel `dpl_DyMY6af8KH6HHBwbwsd5pvTYXK5U` READY no alias oficial `https://novexa-erp.vercel.app`.

PostgreSQL 17.6 e Flyway V83/checksum `1768329388`, sem nova migration. Readiness/liveness backend 200; smoke público ERP e CORS aprovados. Backup pré-publicação `novexa-postgres-20261207T165254Z-97d73e17.dump`, SHA-256 `f7a4c4e7463b7158bd6345f5670988f136f3adecde7d63bf6b111dec4dd8cee7`, restore em PostgreSQL 17.6 isolado aprovado. Rollback de aplicação: backend `novexa-api:hotfix-0.3.1-02f3cf5` (`sha256:3ad7041575de3b8b8ee6d6c0b96320aa36c781f9ec40133b61c0a145debe274a`) e frontend `dpl_9qQstfLVwFmjsgoySRqhz2G3KZbn`; manter V83. Não houve acesso autenticado a dados comerciais, alteração do Site-Loja, escrita no Object Storage ou operações de publicar/despublicar.

## Snapshot histórico de produção — PostgreSQL V82 (01/12/2026)

Backend em produção: `novexa-api:postgres-audit-v82-4e21908`, imagem ARM64 `sha256:0d66d3cbb0706cdfbf8c221ebd86150b917d50281424ee7c7c15d32a5940e284`, commit `4e21908bd39d87b7fe894651d89359d941d63973`. Flyway V82 aplicada no PostgreSQL 17.6; 74 migrations bem-sucedidas, 11 FKs compostas validadas, índice de histórico válido. Readiness/liveness 200, Nginx válido e sem alteração; sem deploy Vercel ou mudanças em dados/produtos.

Rollback somente da aplicação: `novexa-api:hybrid-upload-f94584df`; manter V82 e não fazer downgrade/restore automático. A base oficial compartilhada é `main`/`origin/main`, incluindo o backend publicado `4e21908`; `release/0.2.0-v82` é a referência da versão, preservando `release/0.2.0-v81`. A leitura pública final retornou um produto publicado e elegível, ETag e imagem assinada servida pelo backend; o resultado vazio anterior era anterior à publicação do item. O item atual está sem estoque, sem ação de compra. Consulte [CURRENT_STATE.md](CURRENT_STATE.md) e o [histórico de publicação](../deploy/producao.md).

## Auditoria PostgreSQL — revisão independente (01/12/2026)

Registro da revisão anterior à publicação: `main`/`origin/main` estava em `06582d0d7b6a87d39d7722e1b96a2df66532996b`; `release/0.2.0-v81` e a worktree Codex `feat/postgres-audit` (`97f65b32`) foram preservadas. À época, V82 ainda era candidata; os gates de produção foram concluídos posteriormente e a implantação atual está registrada acima. Foram reproduzidos 511/514 testes PostgreSQL direcionados, o baseline global (136 erros de fixtures H2) e a candidata global (zero erros e a mesma falha preexistente em `LojaVirtualRedeTest:52`). [Evidências](../audits/postgres-audit-2026-12-01.md).

## Publicação anterior — upload híbrido de imagens (30/11/2026)

A release-base 0.2.0 está em produção com Flyway V81 e upload híbrido de imagens. Backend integrado `de9d6e87ecb0ccfeb0facacd7fd293d3bb5a437f`, imagem ARM64 `novexa-api:hybrid-upload-f94584df` (Image ID qualificado `sha256:0103e90d6b54f5b9c6ef350e31aa1d3fe81612f4b85455d27cc75c94a3cc941b`); frontend `dbaf015092252a9d5606a962bba129fc79a0e645`, deployment Vercel `dpl_DwfYXw6Huzryy6beM9dKEw7pjA1u` READY no alias `https://novexa-erp.vercel.app`.

O navegador envia WebP quando a codificação é válida e o resultado cabe em 2 MiB; caso contrário, JPG/JPEG/PNG original segue para conversão no backend. O backend aceita arquivos de até 10 MiB, requisições multipart de até 11 MiB e armazena WebP final de até 2 MiB. Nginx limita a rota de imagem a `client_max_body_size 11m`. Flyway validou 73 migrations com V81 atualizada; 52 testes backend de integração, 16 frontend e build de produção passaram. O usuário realizou teste prático após a publicação e confirmou o upload.

Rollback preservado: imagem anterior `novexa-api:v81-c6a4409`, deployment Vercel anterior `dpl_6ZCNGe7gmcN57xcTnAGSMDozQkid` e configuração anterior do Nginx arquivada; sem downgrade do banco. Continua pendente investigar o catálogo que retornou zero produtos elegíveis, embora o JSON `{"produtos":[...]}` tenha sido interpretado corretamente. Não alterar dados ou regras de publicação. Evidências em [CURRENT_STATE.md](CURRENT_STATE.md) e [producao.md](../deploy/producao.md).

Nota histórica do snapshot de 30/11: a consolidação ainda aparecia pendente, com `main` local em `6d299eb` e candidata `dbaf015` em repositório auxiliar. A regularização V81 foi concluída em 01/12; posteriormente, a V82 publicada foi integrada à `main` por fast-forward e registrada em `release/0.2.0-v82`, sem substituir a `release/0.2.0-v81`. Use a `main` sincronizada com `origin/main` como base dos agentes; a branch/worktree original do Codex e os trabalhos paralelos permanecem preservados.

## Atualização financeira 23C/23D/23D.1

V63 acrescenta pagamentos parciais ao agregado V62 e mantém principal separado de desembolso. Consultar [financeiro.md](financeiro.md) e [release](../audits/publicacao-sprint23cd-contas-pagar.md) para estado produtivo e pendências; notas anteriores de baixa exclusivamente integral são históricas.

# Novexa ERP — Contexto do sistema

- Produto: ERP web para pequenos comércios, com PDV rápido, operação simples e gestão clara.
- Público: conveniência, tabacaria, suplementos, padaria, cafeteria e pequenos comércios semelhantes.
- Princípio: "O operador precisa de velocidade. O gestor precisa de informação."

Fluxo principal do MVP:
Login → abrir caixa → PDV → venda → pagamento → estoque → sessão de caixa → central de vendas → fechamento → dashboard.

Prioridade atual:
consolidar o fluxo PDV ↔ Venda ↔ Pagamento ↔ Sessão de Caixa ↔ Fechamento ↔ Dashboard.

Conceitos oficiais:
- Venda = o que foi vendido.
- Pagamento = como foi recebido.
- Caixa = ponto operacional do PDV.
- Sessão de Caixa = operação entre abertura e fechamento.
- Dados Bancários = Banco, Agência e Conta Bancária.
- Estoque = controle físico dos produtos.

Já existem no projeto:
- autenticação/JWT
- multiempresa
- Empresa
- Produto
- Cliente
- Fornecedor (cadastro backend)
- Estoque
- Venda
- Pagamento
- Formas de Pagamento
- Caixa
- Sessão de Caixa
- suprimento
- sangria
- fechamento
- Central de Vendas
- Dashboard
- Banco
- Agência
- Conta Bancária

Pós-MVP / não antecipar agora:
- NFC-e/NF-e
- TEF
- offline/PWA
- mobile
- conciliação bancária
- CNAB
- contas a pagar completas
- contas a receber completas
- compras avançadas
- BI avançado
- integrações externas não essenciais

Regra:
antes de criar novos módulos, priorizar fechar fluxos completos já existentes.

Conta Financeira controla saldo gerencial; a baixa integral de Contas a Pagar usa SAIDA vinculada e estornável. O frontend seleciona a conta de origem e envia `contaFinanceiraId` pelo contrato existente. Não conectar automaticamente ao PDV/Caixa.
Não misturar Caixa do PDV com Dados Bancários nem com o tipo CAIXA da Conta Financeira.

## Como consultar a documentação

O [índice por domínio e roteiro para novos chats](CONTEXT_INDEX.md) aponta regras, código, testes e OpenSpec relacionados. Este arquivo mantém a visão geral; não substitui o índice nem o estado verificado. A lista “Pós-MVP” acima é histórica: confirme entregas posteriores em [CURRENT_STATE.md](CURRENT_STATE.md) e no manifesto da release da base autorizada antes de tratá-la como pendência.

Regras vinculantes do saldo e da identidade bancária: [FINANCEIRO_RULES.md](FINANCEIRO_RULES.md).

Comece pelas regras de [AGENTS.md](../../AGENTS.md).
Leia somente os documentos necessários ao escopo da tarefa.

Governança, especificações e modos DEV_FAST/VALIDATION/RELEASE ficam em [Política de execução e validação](PROJECT_RULES.md#política-de-execução-e-validação). Coordenação técnica segue [agent-workflow.md](agent-workflow.md).

| Documento | Responsabilidade | Quando consultar |
|---|---|---|
| [visao-produto.md](visao-produto.md) | Visão, objetivos e princípios de experiência | Decisões de produto, telas e fluxos |
| [arquitetura.md](arquitetura.md) | Backend, frontend, módulos, relacionamentos e integrações | Mudanças estruturais ou entre domínios |
| [requisitos.md](requisitos.md) | Requisitos e regras funcionais | Implementação ou alteração de comportamento |
| [financeiro.md](financeiro.md) | Arquitetura financeira e regras de destino dos pagamentos | Pagamentos, Caixa, bancos, recebíveis e liquidação |
| [CURRENT_STATE.md](CURRENT_STATE.md) | Estado implementado, limitações e pendências verificadas | Planejamento e retomada de tarefas |
| [CONTEXT_INDEX.md](CONTEXT_INDEX.md) | Entrada modular por domínio, código e OpenSpec | Todo novo chat ou tarefa |
| [TASK_TEMPLATE.md](../development/TASK_TEMPLATE.md) | Estados e entrega de tarefas | Revisão, integração e continuidade |
| [HANDOFF_TEMPLATE.md](../development/HANDOFF_TEMPLATE.md) | Retomada de tarefa incompleta | Troca de desenvolvedor ou agente |
| [frontend.md](frontend.md) | Padrões de cadastros, ações por ícones, busca/debounce e formulários/feedback | Implementação ou revisão do frontend |
| [paginacao.md](paginacao.md) | Contratos paginados, filtros, ordenação e índices | Listagens de Vendas, Clientes, Produtos, financeiro e Estoque |
| [analise-vendas.md](analise-vendas.md) | Indicadores comerciais, comparação, rateio, rankings e CSV | Aba gerencial da Central de Vendas; sem efeitos financeiros |
| [produtos.md](produtos.md) | Cadastro de Produtos e carga operacional única | Metadados, vínculos cadastrais e limites da carga inicial |
| [fornecedores.md](fornecedores.md) | Cadastro rapido/completo, manutencao, lookup e tenant | Fornecedor e futuras integracoes embutidas |
| [entradas-mercadoria.md](entradas-mercadoria.md) | Entrada manual, confirmacao, reversao, custos e contrato | Recebimento manual de mercadoria e futura importacao XML |
| [roadmap.md](roadmap.md) | Sequência de evolução e dependências | Escolha das próximas tarefas |
| [Producao / Oracle Cloud](../deploy/producao.md) | Perfil prod, Docker/Compose, Vercel, Supabase, Nginx/HTTPS e checklist | Preparacao de deploy e publicacao; Render abandonado |
| [Auditorias](../audits/) | Evidências históricas e diagnósticos | Investigação de um achado específico |

Os documentos devem distinguir comportamento implementado de arquitetura alvo. Um item descrito no roadmap ou na arquitetura alvo não comprova implementação.

## Regras transversais

- Toda funcionalidade deve seguir o princípio permanente de [segurança operacional e clareza dos processos](PROJECT_RULES.md#segurança-operacional-e-clareza-dos-processos).
- Data/hora operacional, regras de hoje/vencido e exibição usam `America/Sao_Paulo` como referência oficial. Fontes centralizadas e semântica dos contratos em [arquitetura.md](arquitetura.md#data-e-hora-oficial--brasília).
- O frontend não determina a empresa da operação.
- Movimentações de estoque devem preservar saldo e histórico.
- Faturamento deve integrar Venda, Estoque e Financeiro com consistência e proteção contra duplicidade.
- Forma de pagamento não é destino financeiro:
  - dinheiro → Caixa físico;
  - PIX/transferência → Conta Bancária;
  - débito/crédito → Recebível → liquidação bancária;
  - boleto → Conta a Receber → baixa bancária.
- A complexidade financeira deve ser processada nos bastidores, mantendo o PDV simples.

Consulte os documentos de domínio para os detalhes e o CURRENT_STATE.md para saber quais desses fluxos já estão implementados.

## Uso de evidências e atualização

Antes de corrigir um problema citado em auditoria ou tarefa anterior, confirme sua existência no código atual.

Se código e documentação divergirem, registre a diferença. O código comprova o comportamento implementado; as decisões oficiais definem o comportamento desejado.

Ao concluir uma mudança relevante:
- atualize CURRENT_STATE.md com o resultado verificado;
- atualize o documento do domínio se houver mudança arquitetural;
- atualize o roadmap se uma etapa ou dependência tiver mudado.

Evite duplicar o mesmo conteúdo em vários documentos. Este arquivo deve permanecer como resumo e guia de leitura.
