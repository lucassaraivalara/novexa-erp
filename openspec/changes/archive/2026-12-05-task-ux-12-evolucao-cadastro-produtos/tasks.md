# Tasks

## 1. Referência e ambiente

- [x] 1.1 Capturar e revisar a baseline visual do cadastro em desktop/mobile e temas claro/escuro em `docs/ux-evolution/onda-3-produtos/evidencias/antes`.
- [x] 1.2 Confirmar branch, ancestralidade, referência de recuperação, clone sintético V83 e preview isolado; manter o checkpoint.

## 2. Estrutura visual e dados gerais

- [x] 2.1 Reorganizar o formulário em abas reconhecíveis, preservando contratos e cadastro rápido; adicionar relações ARIA e navegação por teclado.
- [x] 2.2 Criar categoria, subcategoria e marca no contexto do produto e selecionar o registro salvo sem perder o formulário.
- [x] 2.3 Preservar criação, edição, duplicação, cancelamento e reabertura; mover foco à aba e ao campo do primeiro erro.
- [x] 2.4 Registrar telas, testes e diff, limitando os commits aos arquivos da change.

## 3. Preços, custos, estoque e unidades

- [x] 3.1 Separar aquisição/custo, comercialização e estoque; identificar custos informados ou calculados e manter o saldo somente para leitura.
- [x] 3.2 Preservar preço independente, unidades inteiras/decimais, estoque mínimo e controles existentes por empresa e produto.

## 4. Fornecedores e vínculos contextuais

- [x] 4.1 Organizar fornecedor principal e adicionais, referência e conversão de compra sem alterar relacionamento ou snapshots.
- [x] 4.2 Reutilizar o cadastro rápido de fornecedor dentro do produto; validar sucesso, cancelamento, erro e retry.
- [x] 4.3 Conferir feedback, seleção após criação e preservação dos valores do produto.

## 5. Composição, Kit/Combo e venda avulsa

- [x] 5.1 Apresentar Kit/Combo como Composição e manter elegibilidade, histórico, versionamento e bloqueios de aninhamento.
- [x] 5.2 Representar venda avulsa com componente UN/UN e equivalência exata; confirmar 10/20 e recusar 6/12 sem arredondar.
- [x] 5.3 Validar na cópia PostgreSQL V83 custo, preço independente, entrada, disponibilidade, venda, baixa e cancelamento/estorno; consultar a elegibilidade de devolução.
- [x] 5.4 Preservar contratos V83 e documentar as limitações encontradas sem alterar a especificação permanente.
- [x] 5.5 Atualizar checkpoint e evidências da composição.

## 6. Imagens

- [x] 6.1 Melhorar a hierarquia da imagem e preservar prévia, limites, upload único, falha parcial e retry.
- [x] 6.2 Validar JPG/PNG/WebP e falhas recuperáveis nos testes browser/serviço; manter a integração de Object Storage fora de produção.

## 7. Fiscal e completude cadastral

- [x] 7.1 Organizar NCM/CEST e mensagens; manter ambos opcionais, validar os tamanhos existentes e não inferir tributação.
- [x] 7.2 Avaliar identificação, classificação, custo/preço, unidades/estoque, compra/fornecedores, composição, imagem, fiscal e Loja Virtual.
- [x] 7.3 Registrar lacunas e recomendações no relatório sem criar domínio, persistência ou migration fiscal.

## 8. Homologação integrada e candidata

- [x] 8.1 Rodar build/TypeScript, lint, testes frontend integrais e testes backend de composição, entrada e devolução; validar o ciclo crítico no PostgreSQL sintético.
- [x] 8.2 Homologar os fluxos existentes no navegador autenticado e os demais cenários direcionados em browser tests.
- [x] 8.3 Revisar manualmente desktop 1366/1920, mobile 390, claro/escuro, abas, scroll e legibilidade; registrar capturas antes/depois.
- [x] 8.4 Revisar regressões, isolamento, OpenSpec, alcance Git e documentação; corrigir a regressão de unidade ausente encontrada na suíte.
- [x] 8.5 Produzir relatório e roteiro de homologação; manter serviços locais, change aberta e baseline preservada.

## Evidências e limites verificados

- `npm run build`: aprovado; executa `tsc -b` e Vite.
- `npm run lint`: sem erros; dois avisos preexistentes em formulários do Financeiro.
- Suíte frontend final: 850 testes, 846 aprovados, 4 ignorados, 0 falhas.
- Testes backend direcionados: 247 executados, 0 falhas, 2 ignorados.
- PostgreSQL da cópia: 18.6; PostgreSQL 17.6 não disponível nesta sessão.
- A venda avulsa consumiu 0,050 da origem por venda; o cancelamento restaurou o saldo exatamente.
- A rota de devoluções respondeu HTTP 423 por bloqueio global prévio de validação fiscal/ativação comercial. A interface informa essa regra; nenhum gate ou regra foi alterado.
- A cópia sintética não contém Loja Virtual; a publicação de produto composto não foi transacionada. A regra de elegibilidade vigente é preservada e informada na interface.
- O fluxo de imagem foi validado com testes browser e serviço; nenhuma escrita foi feita no Object Storage produtivo.

## Release 0.3.0

- Publicada em produção em 2026-12-05 a partir do commit 86ed52986a67126f9b6cd8ad2c6d05bd28917e53; tag 0.3.0 criada.
- Qualificação PostgreSQL 17.6: restore isolado do backup fresco aprovado, Flyway validou as 75 migrations até V83, checksum 1768329388, Hibernate validate e integridade referencial aprovados; sem migration nova.
- Imagem ARM64 aprovada implantada sem rebuild; readiness/liveness 200, container healthy sem reinício/OOM. Frontend Vercel READY no domínio oficial após backend saudável.
- Smokes produtivos foram somente leitura; autenticação UI, dados reais de módulos, URL assinada de imagem e upload OCI não foram testados nesta janela. Evidências e limites em docs/deploy/MANIFESTO_RELEASE_0.3.0-rc.1.md.
- TASK-UX-13.2.1 permanece fora desta release e não foi arquivada.