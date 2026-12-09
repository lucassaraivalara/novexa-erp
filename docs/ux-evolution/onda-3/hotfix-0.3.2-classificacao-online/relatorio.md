# Relatório | Hotfix 0.3.2 — Classificação online

**Data:** 07/12/2026
**Candidata:** `hotfix/0.3.2-classificacao-online`, baseada na produção `0.3.1` (`a428b18c251509be3b9c9eb330178c717536b921`).
**Estado:** publicada e saudável em produção em 07/12/2026; código funcional `98784e1192f59d111b9669d4cb9eb5ffbeff45d9`, tag anotada `0.3.2`.

## Resumo

O bloqueio anterior vinha de expressões regulares no nome e categoria, sem prova de enquadramento. Um acerto criava `CLASSIFICACAO_PENDENTE`, bloqueava publicação e abria revisão ADMIN com justificativa e confirmação. A correção remove essa heurística e usa o NCM já cadastrado somente para códigos que identificam diretamente produtos para fumar/inalar ou dispositivos DEF cuja oferta online é vedada.

A candidata remove essa heurística e o fluxo específico de revisão. O lojista publica com a ação normal, individual ou em lote, quando os critérios operacionais existentes são atendidos: loja ativa, produto ativo, simples, preço positivo, sem registro histórico `RESTRITO` e sem NCM coberto por restrição sanitária online. Nenhum produto é publicado automaticamente. Avisos cadastrais/informativos não pedem uma segunda confirmação. A elegibilidade do ERP não certifica a legalidade do produto; NCM ausente ou preenchido incorretamente limita a identificação.

**Gates técnicos:** backend H2 39/39, frontend 28/28, PostgreSQL 17.6 26/26; TypeScript/build/lint/OpenSpec strict aprovados; Flyway V83 checksum `1768329388`, sem migration nova.

## Causa e histórico

Na produção 0.3.1, `backend/novexa-api/src/main/java/br/com/novexa/erp/service/ElegibilidadePublicacaoService.java` continha:

- `SINAL_DE_REVISAO` para o nome e `SINAL_DE_CATEGORIA` para a categoria;
- normalização de acentos, caixa e pontuação em `normalizar`;
- `requerRevisaoDeClassificacao`, que convertia qualquer correspondência com classificação `AUTOMATICA` em `CLASSIFICACAO_PENDENTE`.

A lista incluía nomes de produtos, acessórios, marcas e termos ambíguos. Exemplo comprovado: `pipe` encontrava também **Pipe wrench**, uma chave para tubulação. A própria mensagem de revisão dizia que o sinal não confirmava uma proibição.

A origem documental está em `openspec/changes/definicao-publicacao-loja-virtual/specs/publicacao-loja-virtual/spec.md`, RN27, e em `tasks.md`, tarefa 1.10, que instituiu triagem textual, revisão ADMIN, justificativa e auditoria. O design dessa change também separa as aprovações comerciais/regulatórias do piloto Mustache (tarefas 0.6/4.2) dessa triagem por produto. O código da triagem não consultava esses registros de aprovação nem uma base legal: a decisão era exclusivamente textual. Esta candidata não altera o Site-Loja nem os gates próprios do piloto Mustache.

## Comportamento entregue

- Removidos o reconhecimento por palavras-chave, o motivo `CLASSIFICACAO_PENDENTE`, o modal e a chamada ADMIN.
- Adicionado bloqueio pela classificação NCM já persistida: `2402*` (charutos/cigarros), `24031*` (tabaco para fumar), `24041*` (produtos para inalação sem combustão) e `85434000` (dispositivos eletrônicos para fumar). O restante das posições 2403/2404 e acessórios genéricos não são bloqueados por aproximação.
- Removidos o endpoint `PUT /lojas-virtuais/{lojaId}/produtos/{produtoId}/classificacao-online` e seus DTOs de comando; a rota antiga não persiste revisão.
- Publicação explícita individual e em lote permanece vinculada à loja e às permissões normais. Avisos não exigem confirmação redundante.
- `RESTRITO` explícito continua bloqueando publicação e é filtrado pelo catálogo/sacola via a elegibilidade compartilhada. Histórico, justificativa, revisor, data, auditoria, entidade e schema não foram removidos ou reclassificados.
- Produto inativo, preço ausente/zero, composto e loja inativa conservam seus impedimentos existentes. Ausência de imagem, categoria e estoque baixo/zerado permanecem avisos informativos, conforme a regra existente.
- O motivo `PRODUTO_RESTRITO_NCM` é aplicado na mesma elegibilidade compartilhada por publicação, catálogo e sacola; editar o NCM requer conferência fiscal e o produto continua bloqueado enquanto o código estiver no cadastro.
- O cliente antigo que envia `confirmarAvisos` ainda é tolerado como campo ignorado; resposta mantém alias de compatibilidade `confirmavel` enquanto a UI nova consome `informativo`.
- Os cards, filtros, indicadores, pesquisa e layout da 0.3.1 foram preservados. Não há mudança de Site-Loja nem migration.

## Demonstração de elegibilidade e bloqueios

Fixtures totalmente sintéticas do ambiente H2, empresa/loja próprias:

| Produto | Estado e motivo | Resultado |
|---|---|---|
| `Pipe wrench - synthetic demo` (categoria Tools, classificação `AUTOMATICA`, preço R$ 10, ativo e simples) | Palavra `pipe` era correspondência da lista antiga; sem restrição histórica | Exibiu **Publicar**; um clique publicou, sem modal, com `PUT` 200. O aviso de imagem continuou informativo. É demonstração de elegibilidade operacional da aplicação, não parecer legal. |
| `Produto com restrição histórica — teste sintético` | Campo histórico persistido `RESTRITO` | Continua não publicado, sem ação **Publicar**. Popover informa que o registro histórico permanece ativo. |
| `Produto inativo — teste sintético` | Produto inativo | Continua não publicado e sem ação **Publicar**. |
| `Cigarro sintético — NCM 24022000` | Produto ativo e simples, mas o NCM corresponde a cigarro de tabaco | Bloqueado por `PRODUTO_RESTRITO_NCM`; o mesmo código deve ser recusado por catálogo e sacola. |
| `Acessório de tubulação — NCM 82041200` | Nome/categoria com termo ambíguo, NCM fora das classes cobertas | Sem bloqueio por texto; continua elegível conforme os critérios operacionais. |

Não há produto pedindo revisão textual. `RESTRITO`, NCM coberto e falhas operacionais bloqueiam publicação. Um eventual desbloqueio de `RESTRITO` precisa de processo posterior auditável e não foi criado aqui. NCM ausente, classificação fiscal errada e acessórios DEF com códigos genéricos não são detectados automaticamente; o ERP não certifica elegibilidade legal nesses casos. Nenhum item real foi inspecionado.

## Validação

- Backend direcionado anterior: **34 testes aprovados** antes da revisão regulatória. **39/39 testes H2 aprovados após a inclusão do NCM; 26/26 testes direcionados de publicação HTTP e sacola aprovados em PostgreSQL 17.6.**
- Frontend produtivo Vercel `dpl_DyMY6af8KH6HHBwbwsd5pvTYXK5U`, READY em `https://novexa-erp.vercel.app`.
- `npm run build` — aprovado (TypeScript + Vite).
- ESLint nos arquivos frontend tocados — aprovado.
- OpenSpec strict: `openspec validate hotfix-0-3-2-classificacao-online --strict` aprovado.
- Navegador real contra frontend Vite e backend Spring em H2 — login sintético, listagem, publicação explícita (HTTP 200), ausência de modal e preservação visual do bloqueio `RESTRITO`; nenhuma exceção de página. Fontes Google não carregaram por rede restrita do ambiente, sem impacto funcional.
- Banco: backup produtivo restaurado em PostgreSQL 17.6 isolado; checksum/sidecar conferidos, 75 migrations validas e V83/checksum `1768329388`. JPA/startup da candidata contra o clone aprovado, readiness/liveness 200 e nenhuma migration aplicada.

## Evidências

- `evidencias/antes-0.3.1-revisao-classificacao.png` — versão 0.3.1, modal, opções permitido/restrito, confirmação ADMIN e justificativa mínima.
- `evidencias/depois-integrado-h2-antes.png` — tela atual com três fixtures, uma ação direta e bloqueios remanescentes.
- `evidencias/depois-integrado-h2-publicado.png` — resultado após o clique explícito, sem modal.
- `evidencias/depois-integrado-h2-restrito-viewport.png` — popover compacto explicando a restrição histórica sem expandir a linha.
- `evidencias/antes-publicacao-direta.png` e `depois-publicacao-direta.png` — teste de frontend da publicação de produto com aviso informativo.
- `evidencias/desktop.png` e `mobile.png` — avaliação visual da UI preservada da 0.3.1.
- `evidencias/navegador-login.png` — tela de autenticação local.
- `evidencias/ambiente-homologacao-pronto.png` : estado local pronto para o propriet:rio: nenhum item publicado; o produto demonstrativo eleg:vel continua com **Publicar** dispon:vel.

## OpenSpec, Git e ambiente de homologação

- Change arquivada em `openspec/changes/archive/2026-12-07-hotfix-0-3-2-classificacao-online/`; requisitos sincronizados a spec permanente `openspec/specs/publicacao-loja-virtual/spec.md`.
- Baseline preservada: `a428b18c251509be3b9c9eb330178c717536b921`; V83 mantida, sem migrations.
- Branch isolada `hotfix/0.3.2-classificacao-online` publicada; commit `98784e1192f59d111b9669d4cb9eb5ffbeff45d9` integrado por fast-forward na `main`. Tag anotada `0.3.2`.
- Frontend produtivo Vercel `dpl_DyMY6af8KH6HHBwbwsd5pvTYXK5U`, READY em `https://novexa-erp.vercel.app`.
- Backend produtivo ARM64 `novexa-api:hotfix-0.3.2-98784e1`; readiness/liveness 200, Flyway em V83.
- Acesso sintético: CPF `12345678909`, senha `senhaTeste123`; empresa `Empresa sintética Hotfix 0.3.2`, loja `Loja de homologação 0.3.2`.
- Os dois serviços ficaram em execução para a homologação. O produto `Pipe wrench` foi publicado apenas dentro do H2 volátil; ao reiniciar o backend, o banco `create-drop` é recriado.

## Limites para a avaliação

A regra do NCM deriva das descrições oficiais da NCM e das restrições de venda/propaganda online publicadas pela Anvisa. Cobertura é parcial: o NCM é opcional, pode estar incorreto e acessórios/peças DEF podem usar classificações genéricas, não reconhecíveis sem falsos positivos. Nesses casos o fluxo não afirma conformidade legal. A avaliação não altera os gates de aprovação comercial/regulatória do piloto Mustache. Nenhum produto real foi publicado ou analisado.

## Base normativa consultada

- RDC Anvisa 840/2023, art. 9º, II: proibição de comercializar produtos fumígenos derivados do tabaco pela internet: https://www.gov.br/anvisa/pt-br/composicao/diretoria-colegiada/reunioes-da-diretoria/votos-dos-circuitos-deliberativos-1/2024/cd-1065-2024-voto.pdf
- RDC Anvisa 855/2024: proibições referentes a DEF, inclusive acessórios, peças e refis: https://www.gov.br/anvisa/pt-br/assuntos/tabaco/danos-a-saude/cigarro-eletronico
- NCM (MDIC): descrições 2402, 2403.1 e 2404.1: https://www.gov.br/mdic/pt-br/assuntos/camex/estrategia-comercial/arquivos-listas/anexo_i_20230107_vigente_res_412_e_413.pdf
- Siscomex: NCM 85434000 identificado como dispositivos de vaporização: https://www.gov.br/siscomex/pt-br/noticias/noticias-siscomex-importacao/Comunicados/importacao-no-2025-062


## Qualificação final e publicação — 07/12/2026

### Código, Git e OpenSpec

- Commit de código publicado: `98784e1192f59d111b9669d4cb9eb5ffbeff45d9`, filho direto da produção 0.3.1 `a428b18c251509be3b9c9eb330178c717536b921`. A branch candidata foi enviada; `main` recebeu fast-forward sem force.
- Tag anotada `0.3.2` aponta para o commit de código acima. A consolidação documental posterior pode avançar `main` sem alterar o commit de código identificado pela tag.
- Não há migrations novas. Flyway validou 75 migrations e permaneceu em V83/checksum `1768329388`. A change foi sincronizada à spec permanente; a nota de supersessão foi adicionada à proposta histórica sem editar RN27.
- O checkout preserva o diretório não rastreado e alheio `docs/audits/assets/loja-virtual-redesign/`; ele não foi incluído no commit da release nem alterado.

### Artefato e backup

- Backend produtivo ARM64 `novexa-api:hotfix-0.3.2-98784e1`; readiness/liveness 200, Flyway em V83.
- Backup fresco `novexa-postgres-20261207T165254Z-97d73e17.dump`, 1.775.317 bytes, SHA-256 `f7a4c4e7463b7158bd6345f5670988f136f3adecde7d63bf6b111dec4dd8cee7`; sidecar SHA-256 `526a3a3d4b7136e1898946d861735d9578ff2f020a7d2957abb35c152679e1c1`; `--no-prune`, zero remoções.
- Restore do backup em PostgreSQL 17.6 isolado passou: V83/checksum correto; 203 FKs validadas, zero FKs ou índices inválidos; 625 produtos, 1 loja e 18 publicações no clone. A candidata iniciou contra clone V83 e não aplicou migrations.

### Deploy e smoke

- Backend Oracle ARM64 iniciou com Flyway habilitado e Hibernate validate; readiness/liveness HTTP 200, container saudável e zero reinícios. Logs confirmam V83 sem migrations aplicadas.
- Frontend Vercel: `dpl_DyMY6af8KH6HHBwbwsd5pvTYXK5U`, `READY`, source SHA `98784e1192f59d111b9669d4cb9eb5ffbeff45d9`, alias oficial `https://novexa-erp.vercel.app`. O build executou `tsc -b && vite build`.
- Smoke de produção sem autenticação: `/`, `/minha-loja-virtual`, readiness e liveness HTTP 200; CORS da origem oficial 200. Não houve publicação/despublicação de produto, escrita no catálogo ou Object Storage. Site-Loja e checkout não foram alterados.
- Não havia credencial de conta produtiva autorizada, portanto não houve acesso autenticado à grade nem consulta autenticada de produtos. Nenhum CRUD comercial foi executado.

### Rollback e limites

- Backend anterior: `novexa-api:hotfix-0.3.1-02f3cf5`, image ID `sha256:3ad7041575de3b8b8ee6d6c0b96320aa36c781f9ec40133b61c0a145debe274a`. Frontend anterior: deployment `dpl_9qQstfLVwFmjsgoySRqhz2G3KZbn`. Rollback de aplicação preserva PostgreSQL V83; sem downgrade ou restore automático.
- NCM é controle proporcional baseado apenas nos códigos estruturados incluídos na change; ausência ou incorreção cadastral do NCM não constitui certificação jurídica. Cobertura fora desses códigos permanece uma decisão futura.
- O build Vercel reportou 12 advisories npm (10 moderados, 1 alto, 1 crítico), presentes na baseline 0.3.1 e não alterados neste hotfix.

**Parecer:** GO — 0.3.2 publicada; serviços saudáveis e schema V83 preservado.
