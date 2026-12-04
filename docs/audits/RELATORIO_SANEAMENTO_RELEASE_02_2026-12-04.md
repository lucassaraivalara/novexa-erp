# Saneamento final e qualificação — Release-02

**Estado:** candidata preparada para revisão técnica pontual; não publicada. **Parecer preliminar: NO-GO para produção nesta etapa; GO para revisão do Codex 01.**

## Identificação e base consultada

- Branch candidata: release/0.3.0-rc.1
- Commit de código/artefatos: be88c72d4d17e507584c8840005a22efc58e12a9
- Candidata UX12 incorporada: 19f94b23245e4ffe41cb4e07b9984de24a7d992f
- Baseline UX 06.5: 12cd9b7a8d9cbb3f012becdbf567db27da85f7ac
- Base produtiva V83 confirmada na cópia de auditoria: fb9ea28481ed1a8a7c524dea58ab2ab3bee0541d
- Snapshot UX13.2.1 auditado, mas excluído desta release: 475b9fa9de4b96bc2e9b9c0a81a7a26c697858fd
- Relatório independente de origem: auditoria-independente-release-v83-ux12-ux13-2026-12-04.md
- Worktree de release: C:\Users\lucas\AppData\Local\Temp\novexa-release02-candidate-20261204
- Este clone isolado não altera a worktree do Codex 02, o checkout preserve/main-local-20261130, bancos ou serviços de outros agentes.

A base UX12 é descendente da V83 e da baseline 06.5. São 39 commits de V83 até a UX12. O branch local main conhecido pela auditoria aponta para V82 (ce74133d); a integração final deve conferir a referência remota autorizada e não usar esse main local como base automática.

## Escopo consolidado

**Incluído:** Onda 0, Onda 1, Onda 2, TASK-UX-12, correção local de CORS que falhava em teste. O commit 06602d7 restaura o arquivo de skill existente na V83 e removido fora do escopo pela história UX12.

**Excluído:** TASK-UX-13.2.1. A change permanece separada, válida em strict e incompleta no snapshot 475b9fa (6/8 tarefas; gates externos não marcados). Nenhum arquivo ou commit da mudança de simplificação da publicação foi incorporado.

A comparação V83→UX12 registra 284 arquivos, 11.904 inserções e 1.434 remoções, majoritariamente documentação, evidências e frontend das ondas aprovadas. Não há migrations nem alteração de dependências Maven ou lockfile frontend. A UX12 não altera controllers/DTOs de domínio, contratos REST, motor de estoque ou modelo de composição; as alterações backend de imagem/armazenamento local ficam restritas ao profile local. O serviço OCI produtivo permanece preservado. A única exclusão da história observada foi .agents/skills/web-design-guidelines/SKILL.md, restaurada no branch de release.

O relatório anterior confirma preservação do pagamento padrão do PDV, TASK-UX-09 congelada, regras financeiras, estoque e matriz de permissões. Nenhuma alteração de permissões foi feita nesta etapa. As telas compartilhadas de caixa/financeiro foram incluídas nas ondas de UX e passaram nas evidências direcionadas já registradas.

## Achados, severidade e decisão

| ID | Achado e evidência | Severidade / impacto | Resolução ou recomendação |
|---|---|---|---|
| R02-CORS-01 | application-local.properties:27 usava só 127.0.0.1:5173, enquanto LocalProfileConfigurationTest exigia localhost:5173 e 127.0.0.1:5173. A falha era uma divergência real do profile local, não do profile prod nem um teste obsoleto. | Média, bloqueava a qualificação local; sem impacto produtivo. | Resolvido no commit be88c72: defaults explícitos para as duas origens loopback, mantendo LOCAL_CORS_ALLOWED_ORIGINS como override. Preflight da porta 5181 respondeu 200 e ecoou somente a origem permitida. application-prod.properties não mudou. |
| R02-UX13-02 | A UX13 remove heurística textual da elegibilidade compartilhada. A auditoria independente encontrou a política de exposição sem aprovação e status históricos RESTRITO não reconciliados; documentos também divergem sobre ativação da Loja. | Bloqueador para publicar UX13. Não bloqueia a alternativa V83 + UX12. | UX13 foi excluída; os controles V83 permanecem. Não há escrita ou reclassificação de produtos históricos. A contagem documentada (9 vínculos, 1 publicado, 8 não publicados) é evidência de snapshot anterior, não leitura produtiva desta etapa. RESTRITO pode refletir restrição legítima ou classificação conservadora; sem política aprovada e evidência por produto, não liberar em lote. |
| R02-PG-03 | A validação anterior usou PG 18.6; produção é PG 17.6. Esta etapa executou migrations e aplicação contra PostgreSQL 17.6 sintético. | Risco resolvido para compatibilidade técnica do schema. | Flyway habilitado; 75 migrations aplicadas até V83, zero falhas, checksum V83 1768329388, Hibernate validate e readiness passaram no processo local. Não existem migrations acima da V83 na candidata. |
| R02-FLYWAY-04 | Os testes automatizados usam Flyway desabilitado por configuração de teste; isso não representa o profile local/prod. | Risco controlado/resolvido por runtime real. | application-local.properties e application-prod.properties mantêm Flyway habilitado. Inicialização real em banco limpo e no banco já em V83 validou migrations e checksum. |
| R02-LOJA-05 | O clone UX12 anterior não tinha Loja Virtual. | Lacuna do ambiente anterior, não defeito da release. | Criamos Loja sintética na API PG 17.6, ativamos e publicamos explicitamente um produto sintético; catálogo público retornou 1 item e validação de sacola passou. Nenhum produto foi publicado automaticamente. Integração visual do Site-Loja em produção não foi alterada nem implantada. |
| R02-OBJ-06 | Upload direto ao Object Storage da Oracle não foi homologado nesta etapa. O smoke da UX12 usou armazenamento local/mocks. | Risco controlável; não altera objetos produtivos nem o caminho OCI existente. | O helper sintético validou upload, leitura, remoção e reenvio no profile local. A integração Oracle real não foi invocada. Antes de uma janela, se o fluxo de imagem for critério operacional, testar em bucket isolado com objeto sintético; nunca usar bucket de clientes para homologar. |
| R02-COMP-07 | Composição representa consumo em milésimos: 1/10 e 1/20 exatos; 1/6 e 1/12 são recusados. Embalagem aberta/fechada não é entidade separada. | Limitação funcional conhecida e documentada, sem arredondamento nem alteração de saldo nesta release. | Preservar a regra. Comunicar disponibilidade como equivalência vendável, não como quantidade física de embalagens abertas. Nenhuma migration ou mudança de estoque foi feita. |
| R02-DEV-08 | Devoluções seguem bloqueadas pelo gate global; o relatório UX12 anterior mediu HTTP 423. | Limitação preexistente, fora das ondas desta publicação. | Não foi habilitada nem contornada. Manter gate e validar numa tarefa própria quando política fiscal/comercial for aprovada. |
| R02-CATEG-09 | A auditoria anterior encontrou falha isolada de categoria somente na bateria frontend paralela; o arquivo isolado havia passado. | Intermitência de execução paralela; sem falha funcional reproduzida. | O arquivo categorias-produtos.test.mjs passou 7/7 em três execuções seriais (21/21). A bateria completa não foi repetida. |
| R02-LINT-10 | Lint mantém dois avisos react-hooks/incompatible-library em formulários do Financeiro já existentes; zero erros. | Não bloqueador, sem relação com esta release. | Registrar; não alterar para obter aprovação artificial. |
| R02-SKIP-11 | KitProdutoPostgresTest registrou dois skips herdados para concorrência de fechamento/entrada, anotados em VendaHttpTest como dependentes de PostgreSQL. | Lacuna de execução do teste-base, não falha da candidata. | Os mesmos dois cenários passaram em TaxaEntregaConcorrenciaPostgresTest contra schema separado em PG 17.6 (2/2, zero skip). |

### Decisão regulatória da Loja Virtual

A documentação oficial da Anvisa restringe publicidade de produtos fumígenos e proíbe publicidade/comercialização de dispositivos eletrônicos para fumar, com exceções e detalhes próprios de exposição física. Por isso, retirar a heurística textual sem política estruturada aprovada não é seguro. Esta candidata preserva integralmente o comportamento V83 e não pretende certificar a política V83 como parecer jurídico. Fontes: Anvisa, Propaganda e Exposição (https://www.gov.br/anvisa/pt-br/setorregulado/regularizacao/tabaco/propaganda-e-exposicao) e Cigarro eletrônico/RDC 855 (https://www.gov.br/anvisa/pt-br/assuntos/tabaco/danos-a-saude/cigarro-eletronico).

Para retomar a UX13, o responsável precisa aprovar a regra comercial/regulatória estruturada, definir como revisar os registros RESTRITO existentes e validar ativação do Site-Loja com dados sintéticos. Isso fica separado da publicação das ondas e da UX12.

## Verificações executadas

| Verificação | Resultado |
|---|---|
| Ancestralidade V83 e baseline UX 06.5 | Confirmada; candidate UX12 19f94b2 deriva de ambas. |
| Migrations | Zero arquivos novos desde V83; não reservar V84. |
| OpenSpec UX12 strict | PASS; 26/26 tarefas completas no change existente. |
| OpenSpec UX13.2.1 strict no snapshot auditado | PASS de validade; change permanece in-progress, 6/8 e gates externos abertos. |
| LocalProfileConfigurationTest + ProductionConfigTest | 32/32 PASS, zero skips. |
| Build backend/JAR | BUILD SUCCESS, empacotado offline após o commit de código. |
| KitProdutoPostgresTest em PG 17.6 | 184 executados, 182 PASS, 0 falhas, 2 skips conhecidos de concorrência. |
| Dois cenários de concorrência Caixa/Venda com override PostgreSQL | 2/2 PASS em schema isolado; schemas temporários do teste foram removidos pelo próprio teste. |
| PostgreSQL limpo → V83 | Flyway aplicou 75 migrations, zero falhas; checksum V83 1768329388. |
| Banco sintético já em V83 | Flyway validou 75 migrations, reportou schema atualizado, sem migration pendente; Hibernate validate. |
| Backup/restauração sintéticos | Dump custom 355.714 bytes, 778 entradas TOC conforme o cabeçalho de pg_restore --list (789 foi erro documental de contagem), SHA-256 9d3a6e90ad46821b73f28e7ad4844cadc236b80f431f8bdd9bf50554cb92bf8b. Restore separado em PG 17.6 manteve V83, checksum e contagens: 2 empresas, 3 usuários, 6 produtos, 3 vendas. |
| API autenticada / isolamento multiempresa | Admin A listou 6 produtos; Admin B listou 0 e recebeu 404 em produto da empresa A. |
| Venda/estoque/cancelamento | Três vendas sintéticas criadas; a venda 1 foi cancelada pela API, status CANCELADA, com movimentos de entrada restaurando o estoque. |
| Loja Virtual e catálogo público | Loja sintética ativada, publicação explícita do produto UX03-001, catálogo com 1 item e sacola permitida/sem divergências. |
| Ciclo de imagem local | Upload, leitura, remoção, verificação 404 e reenvio aprovados no profile local; não equivale ao Object Storage Oracle. |
| CORS preflight runtime | HTTP 200; Access-Control-Allow-Origin=http://localhost:5181. |
| Frontend build/TypeScript | PASS; 1.892 módulos, 110 arquivos no dist, 2.135.982 bytes. |
| Frontend lint | 0 erros; 2 avisos existentes no Financeiro. |
| Categorias | 21/21 em três execuções seriais. |
| Imagem OCI ARM64 | Construída para linux/arm64; JAR extraído confere com SHA do JAR. Em container ARM64 emulado, readiness retornou HTTP 200/UP; login sintético autenticado e leitura de produtos passaram contra PG 17.6. |

Não foram repetidos testes de suíte integral já aprovados nos relatórios UX12/UX13. Não foram usados bancos produtivos, bucket produtivo, serviços remotos, checkout de agente ou credenciais de cliente.

## Pendências sobre a revisão pontual do HEAD final

1. Reconfirmar na hora da consolidação a referência autorizada de origin/main e release/0.2.0-v83; os valores acima são as referências imutáveis verificadas pela auditoria local.

2. Gerar Preview Vercel a partir da revisão aprovada usando a variável VITE_API_URL já configurada no ambiente; seu valor não foi consultado. O ZIP local entregue aponta apenas para 127.0.0.1:8091 e não é artefato promovível à produção.
3. Antes da janela de publicação, criar backup produtivo no procedimento no-prune, verificar sidecar/hash/listagem e restaurar clone representativo PG 17.6.
4. Revisão pontual do Codex 01 e aprovação operacional da janela. Não fazer push, merge, deploy ou escrita produtiva nesta etapa.

## Recomendações ao Codex 02 e integrador

- Use esta alternativa da UX12 se a intenção for publicar as ondas e o cadastro de produtos agora; não incorpore TASK-UX-13.2.1 até haver política aprovada.
- Preserve a fix CORS local be88c72; não flexibilize o profile prod nem substitua por origens wildcard.
- Use apenas commits autorizados da Onda 0–2 e UX12. Não importar arquivos de worktrees ativas.
- Não reserve V84: a release não contém migration.
- Reconfira o estado de Loja/RESTRITO apenas por procedimento read-only autorizado; sem reclassificação em lote.
- Mantenha pagamentos, estoque, permissões e TASK-UX-09 intactos.
- Para teste de Object Storage, usar bucket isolado e dados sintéticos.

## Estratégia de publicação preparada

1. Conferir a branch/commit remoto produtivo e validar que release/0.3.0-rc.1 é descendente da base V83 aprovada.
2. Conferir hashes e labels da imagem; não reconstruir na VM. Produzir o Preview Vercel com o ambiente já configurado.
3. No início da janela, backup não-prune e restore de validação em PG 17.6. A V83 permanece a versão máxima do Flyway.
4. Publicar backend ARM64 primeiro; confirmar liveness/readiness e logs. Depois promover o frontend ERP da mesma candidata. Site-Loja não recebe novo deploy porque não há alteração em seu repositório/contrato.
5. Smoke não destrutivo: login autorizado, health, CORS da origem Vercel, produtos, imagem existente, catálogo público e validação de sacola. Não concluir venda, movimentar Caixa/Financeiro nem usar dados de clientes.
6. Confirmar que bancos, imagens/chaves de Object Storage e catálogo Site-Loja continuam íntegros; registrar imagem, deployment IDs, hashes e resultado.

## Rollback

Como não há migration nova, o rollback normal é apenas de aplicação: restaurar a imagem/backend e deployment frontend V83 anterior registrados no preflight. Manter o schema V83; não executar downgrade, Flyway repair/outOfOrder nem restore do banco como primeira resposta. O dump só será restaurado se a validação operacional comprovar corrupção, com procedimento aprovado. Não apagar objetos ou imagens; não promover alteração do Site-Loja.

## Parecer

**GO para revisão do Codex 01 da alternativa V83 + UX Evolution ondas 0–2 + TASK-UX-12. A qualificação local ARM64/PG 17.6 passou. NO-GO para publicação em produção agora**, pois backup/restore do snapshot produtivo, preview Vercel com ambiente oficial, reconfirmação remota e autorização da janela não foram executados e não cabem nesta etapa sem push/deploy/acesso invasivo.

A política/legal e a reconciliação histórica bloqueiam somente a UX13.2.1. A alternativa mantém os controles V83 e permite avançar as evoluções concluídas sem alegar que a UX13 ou um parecer legal estejam concluídos.
## Ambiente local mantido para revisão

- ERP frontend preview: `http://127.0.0.1:5181/` (bundle preview local aponta para a API Java em `http://127.0.0.1:8091`).
- Backend candidato: `http://127.0.0.1:8091`; runtime `linux/arm64` emulado: `http://127.0.0.1:8092`.
- PostgreSQL sintético 17.6: `127.0.0.1:55439`, banco principal `novexa_release02_v83`; dump restaurado em `novexa_release02_restore`.
- Readiness HTTP 200 observado nos dois backends e HTTP 200 no preview frontend. O smoke autenticado ARM64 usou a credencial sintética de administrador.
- Credenciais sintéticas ficam fora do repositório em `C:\Users\lucas\AppData\Local\Temp\novexa-release02-synthetic-credentials.env`. Consulte as chaves `UX_ADMIN_CPF` / `UX_ADMIN_PASSWORD`, `UX_OPERATOR_CPF` / `UX_OPERATOR_PASSWORD` ou `UX_OTHER_ADMIN_CPF` / `UX_OTHER_ADMIN_PASSWORD`; não copiar esses valores para commits ou logs.