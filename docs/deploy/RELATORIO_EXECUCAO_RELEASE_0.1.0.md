# Relatório de execução da release 0.1.0

## A. Resumo executivo

NO-GO de produção. Candidata funcional 0.1.0-rc.1 composta, versionada, testada e commitada em ambiente isolado. Não houve merge, push, tag estável, deploy ou alteração produtiva. Esta execução avança Fases 02–05 até o gate de publicação.

## B. Consolidação Git

Worktree: `.worktrees/release-0.1.0`; branch `release/0.1.0`; base remota reconfirmada pelo conector GitHub `33ef6883b3afd177528e55f7f7d97f55cbeaedfd`. Commit funcional `e9f426842ecff3c7962eaff2d9f5bc4f7aca4373`. Main permaneceu em 6d299eb, staging e arquivos de outros worktrees preservados. Seleção exata: 20 arquivos do staged de `.release-pdv-taxa-candidata`, sem transporte integral. Nenhum conflito textual exigiu sobrescrever trabalho paralelo. Arquivos listados em git show do commit. Branch não enviada: gatilhos de deploy de branch não foram comprovados.

## C. Matriz funcional

[Matriz definitiva](MATRIZ_RELEASE_0.1.0.md). Taxa de Entrega é o único delta funcional incluído. Devoluções permanece incompleta; Loja/modalidade ficam para pacote posterior com cadeia qualificada. Estoque e melhorias financeiras já publicadas não foram reaplicados. Aprovação visual histórica da candidata Loja não foi atribuída à candidata Taxa.

## D. Banco e migrations

Baseline produtiva administrativa não disponível; V63 permanece apenas referência histórica. Nenhum teste apontou ao banco operacional novexa_erp. Criado banco descartável novexa_release_010_20261116; ensaios usam schemas UUID removidos pelo teste. A cadeia exata é V1–V63, sem arquivo V54, e V71. Teste corrigido de target70 para target63, pois V70 não existe nesta composição. Qualificados instalação limpa, upgrade com venda histórica, constraints, Flyway validate e Hibernate validate. V71 SQL preservado. Esse resultado não comprova o clone do histórico produtivo. Aplicar V71 antes de V64–V70 exige reconhecer e qualificar a futura migração fora de ordem; nenhum outOfOrder/repair/baseline foi usado para esconder problemas.

## E. Testes

Backend: 348 reportados, 344 aprovados, 4 desabilitados existentes; zero erros/falhas na composição final dos relatórios. VendaHttpTest, VendaPrazoHttpTest, VendaServiceTest, CancelamentoVendaServiceTest e TaxaEntregaMigrationPostgresTest. A primeira rodada expôs target70 incorreto; só o teste PostgreSQL foi reexecutado depois da correção. Quatro skips permanecem limitação explícita, não aprovação de concorrência PostgreSQL. Frontend: 49 testes PDV/Central, TypeScript e Vite build aprovados. Maven package 0.1.0-rc.1 aprovado. Falhas iniciais de acesso ao cache Maven no sandbox resolvidas executando os mesmos comandos autorizados fora dele; sem alterar dependências. Logs locais qualification-*.log não commitados; resultados e hashes em evidence-release-0.1.0. Nenhum E2E produtivo/destrutivo executado. Docker não disponível no PATH; imagem/digest não inventados.

## F. Versionamento

Maven/npm e lockfile em 0.1.0-rc.1; CHANGELOG.md e RELEASE_POLICY.md. Manifesto RELEASE_MANIFEST_0.1.0-rc.1.json referencia o commit funcional e hashes dos scripts/artefatos. JAR local `backend/novexa-api/target/novexa-api-0.1.0-rc.1.jar`; frontend `frontend/dist`. Sem nova API pública de versão e sem tag de produção fictícia.

## G. OpenSpec

Change governanca-releases-erp reutilizada e validada. Tarefas de composição/teste/versionamento registradas; produção, backup e homologação permanecem abertas. Change de taxa transportada da origem com seus marcadores históricos; não arquivada nem artificialmente concluída. Nenhuma spec consolidada alterada.

## H. Deploy

Não executado: NO-GO. Alias Vercel reconfirmado em dpl_J59U2y6SXwdEnSo5zGZCGUTznbWn; preview mais recente não equivale a produção. Não há acesso SSH configurado disponível (somente known_hosts), portanto digest/commit/backend/PG/Flyway reais e backup não foram reconfirmados. Ambiente público e Site-Loja STATIC não foram modificados. Nenhum serviço local existente foi reiniciado.

## I. Recuperação

Plano em RELEASE_POLICY.md. Preservar deployment, digest e backup recuperável antes de publicação. V71 muda fórmula de total; binário anterior não é rollback automaticamente seguro após vendas com taxa positiva. Não desfazer schema ou histórico; preferir correção progressiva compatível. Nenhum backup foi criado como se substituísse a recuperação produtiva comprovada.

## J. Pendências impeditivas

1. Disponibilizar canal administrativo autorizado de leitura para container/schema/histórico produtivos e confirmar backup recente com restauração viável.
2. Homologar operacionalmente a composição Taxa de Entrega e concluir qualificação de concorrência atualmente desabilitada.
3. Qualificar sequência contra clone do histórico real e confirmar a estratégia de lacuna V64–V70 antes de aprovar V71 produtiva.
4. Construir imagem com digest/OCI revision e executar smoke de staging coerente antes do GO.

Próximo passo é fechar esses gates nesta branch. Nenhum novo prompt técnico é necessário para decisões rotineiras, mas não existe autorização para inventar acesso, homologação ou ignorar gates.


## K. Fechamento dos gates em 17/11/2026

Decisao atual: NO-GO. Nenhuma alteracao produtiva. Continuidade sobre cc0040d, sem reconstruir a composicao funcional.

| Bloqueador original | Resultado atual | Evidencia/limite |
|---|---|---|
| Baseline produtiva | Bloqueado por acesso | SSH BatchMode ao host Oracle conhecido recusado por publickey. Alias Vercel permanece dpl_J59U2y6SXwdEnSo5zGZCGUTznbWn. UP publico nao comprova digest/schema |
| V71/copia produtiva | Parcial | SQL identico a cc0040d normalizando LF/CRLF, identico byte a byte ao JAR; V64-V70 ausentes no JAR. Ensaio PostgreSQL sintetico reaproveitado/ampliado. Nao substitui copia do historico produtivo atual |
| Concorrencia | Resolvido para escopo testado | 5 testes PostgreSQL concorrentes sem skips e 2 de isolamento adicionais aprovados. Os 4 skips anteriores sao 2 metodos herdados duas vezes. Nao se habilitou H2 artificialmente |
| Backup e recuperacao | Bloqueado por acesso/infra | Sem backup produtivo recente disponivel para inspecao. Evidencia herdada schema-runtime-qualification.json comprova restore V62->V63 em 05/11, nao V71 atual. Nao atribuir a ela qualificação inexistente. Restore integral Supabase requer imagem/extensoes compativeis, incluindo supabase_vault; Docker nao disponivel nesta maquina. Nenhum dump real copiado/exposto |
| Homologacao operacional | Ambiente pronto; PO pendente | 5180/18083, dados sinteticos, login HTTP real e roteiro HOMOLOGACAO_0.1.0.md. Smoke real sem taxa/com taxa, retry, consulta e cancelamento aprovado; saldo final estoque100/caixa0 |

O teste adicional de rollback reproduz a formula anterior subtotal-desconto sobre venda com taxa positiva: o banco rejeita a gravacao. Portanto, backend antigo nao e rollback operacional seguro para esse estado. Preservar V71, bloquear temporariamente novas operacoes afetadas e usar imagem de recuperacao V71-aware previamente qualificada; remover taxa de dados ou schema nao e procedimento de rollback. Nenhuma imagem de recuperacao nova foi construida ou declarada validada. Frontend anterior so pode retornar com backend V71-aware e tratamento explicito para a entrada de taxa; o rollback de UI nao reescreve vendas existentes.

Compatibilidade futura: V64-V70 continuam excluidas deste pacote. Sua introducao apos V71 exigira qualificacao/autorizacao propria de sequencia e historico, sem outOfOrder global. Compatibilidade futura nao foi declarada aprovada pela simples validacao do pacote atual.

Rastreabilidade: commits originais e9f4268/a9bf348/cc0040d possuem autor Git configurado Lucas Saraiva; isso e metadado Git e nao prova aprovacao funcional do PO. Novos commits desta rodada contem apenas testes e evidencias dos gates. Nenhum push foi realizado, pois gatilhos remotos nao foram comprovados como seguros.

Para GO ainda faltam: acesso administrativo autorizado, baseline real e backup recente restauravel em laboratorio Supabase compativel; qualificacao contra esse historico; imagem/digest recuperavel e homologacao explicita do PO. O PO precisa apenas prover o mecanismo de acesso ja autorizado e registrar o resultado do roteiro manual. Nao ha pedido generico de nova aprovacao tecnica.

## L. Acesso, baseline e recuperação em 17/11/2026

A falha SSH foi resolvida usando a identidade privada já documentada com `-i` e `IdentitiesOnly=yes`. A tentativa anterior omitiu a identidade documentada; o agente SSH estava indisponível (`ssh-add -l` não encontrou socket). Nenhuma chave foi copiada, impressa ou alterada.

- Backend ativo: container `novexa-api`, image ID `sha256:7ccc3ee323b08383c2b1411b0c4a6990673c3c43a3e3c904b4c7020838541951`, criado em 05/11/2026. O JAR não contém metadado Git, porém os registros remotos `image-result.json` e `production-result.json` vinculam esse image ID ao commit `1d29b443380dfea6ae3bfb955e04d4ed0233e070`, V63 e checksum `-1070743001`. O image ID do container ativo coincide. A ancestralidade Git confirma que esse commit está na baseline do candidato. A rastreabilidade foi comprovada por evidência de deploy, apesar dos metadados ausentes no JAR/imagem.
- O backup diário de 17/11/2026 06:00 UTC foi verificado por SHA-256 (`7e9c9b61b3b0a5771f7d9e205082d9a768f566b00494746ee2a484015fd39a3f`) e restaurado integralmente em contêiner temporário Supabase/PostgreSQL 17.6.1.178, rede Docker interna, volume apenas tmpfs e sem saída para rede externa. O clone reportou Flyway V63, zero falhas e 817 vendas. O contêiner e a rede foram removidos após a validação.
- O JAR exato `0.1.0-rc.1` validou as 63 migrations resolvidas, aplicou somente V71 (`-1147503807`), iniciou com Hibernate `ddl-auto=validate` e preservou as 817 vendas. V64–V70 não foram executadas. Depois da migration, não há vendas com taxa nula, taxa diferente de zero ou divergência da fórmula total.
- Nenhuma migration ou escrita foi feita no banco operacional. Não se habilitou `outOfOrder`, `repair` ou `baseline`.

A restauração lógica e a compatibilidade da candidata com o snapshot V63 foram comprovadas. A origem do backend ativo foi rastreada por dois registros de deploy que apontam para o image ID atual e para `1d29b443380dfea6ae3bfb955e04d4ed0233e070`; esse commit é ancestral da baseline do candidato. A imagem Docker candidata e o artefato de recuperação foram construídos; evidências e identificadores estão na seção M. Após V71, a recuperação deve manter o schema e usar o artefato V71-aware. A homologação operacional explícita do Product Owner continua pendente.

**Decisão: NO-GO para publicação.** A baseline e a restauração foram comprovadas. A imagem candidata está preparada; a homologação operacional explícita do Product Owner permanece pendente.


## M. Artefatos finais e recuperação V71 em 17/11/2026

- Build Docker ARM64 a partir da branch isolada release/0.1.0. A imagem novexa-api:0.1.0-rc.1 tem ID imutável sha256:9538905733eec63a3788d7ac6db4cc5d26a44ae632595365d6835124cec4d9c1. O JAR foi qualificado a partir do código de aplicação do commit e9f426842ecff3c7962eaff2d9f5bc4f7aca4373; o label OCI revision aponta para eff5f9d374a829b860ec1593196d4ce3c1fcc9e8 e o empacotador do JAR qualificado está no commit 6e2fdc0619a50e9413d397df73efdbaf07392039. A plataforma é Linux ARM64 e os labels registram versão 0.1.0-rc.1 e migrations V1-V63-except-V54,V71.
- O tag novexa-api:0.1.0-v71-recovery aponta ao mesmo ID da candidata e contém o JAR exato testado sobre a restauração, SHA-256 f98bda9fdad04fdc8d1c2d31256d97ef0ff898a6484c4d9faec3c178a8c2c595. O runtime Java 21 foi verificado em container sem rede. Não houve startup da aplicação, conexão com banco, aplicação de migration ou substituição do container ativo.
- A imagem inicialmente compilada pelo Docker continha um JAR recompilado com SHA-256 diferente. O tag candidato foi apontado ao image ID que contém o JAR qualificado. A imagem anterior, ID sha256:072deefbafafbe9896d9a6f873f3338c487e6ed9342c0026af09cacb521c23aa, foi preservada localmente sem tag e não integra o manifesto da release.
- A recuperação qualificada mantém o schema V71 e os 817 registros de venda comprovados no clone. Trocar para o tag de recuperação só restaura o mesmo código qualificado diante de falha de empacotamento ou runtime. Não é rollback funcional independente. Em defeito funcional, interromper as operações afetadas e preparar hotfix compatível com V71; nunca voltar ao backend pré-V71 após taxas positivas nem restaurar backup sobre produção. Uma eventual reversão do frontend exige compatibilidade validada e mantém o backend V71.
- As fontes e o JAR qualificado contêm a V71, sem migrations V64-V70. A aplicação isolada anterior confirmou que apenas V71 foi aplicada. O digest de registry permanece ausente porque não houve push; o image ID local é a identidade imutável disponível.
- Commits desta preparação: eff5f9d374a829b860ec1593196d4ce3c1fcc9e8 para Dockerfile/manifesto inicial e 6e2fdc0619a50e9413d397df73efdbaf07392039 para Dockerfile.runtime. Ambos estão exclusivamente na branch release/0.1.0, sem push.

**Estado final: NO-GO para deploy.** Gates de imagem e recuperação passaram. Permanecem obrigatórios a homologação operacional explícita do Product Owner, novo backup verificado no instante da publicação e conferência somente leitura imediata da imagem, histórico Flyway e saúde produtiva. A leitura somente de metadados após o build confirmou que o container de produção continua no image ID sha256:7ccc3ee323b08383c2b1411b0c4a6990673c3c43a3e3c904b4c7020838541951, em execução desde 05/11/2026; nenhum container foi reiniciado. Nenhum deploy, migration produtiva, merge ou push ocorreu.


## N. Pré-deploy controlado em 17/11/2026

- A imagem candidata e o alias de recuperação continuam no host Oracle com o mesmo ID sha256:9538905733eec63a3788d7ac6db4cc5d26a44ae632595365d6835124cec4d9c1. O JAR interno confere com SHA-256 já qualificado f98bda9fdad04fdc8d1c2d31256d97ef0ff898a6484c4d9faec3c178a8c2c595. A aplicação foi compilada no commit e9f4268; o OCI revision é eff5f9d, pois esse é o snapshot do build da imagem. Não há mudanças em backend/novexa-api/src/main entre esses commits. O Dockerfile.runtime está em 6e2fdc0. O JAR chegou por SCP, seu hash foi conferido no destino e a imagem foi construída localmente no host.
- A leitura somente de metadados confirmou que o container produtivo continua em execução no image ID sha256:7ccc3ee323b08383c2b1411b0c4a6990673c3c43a3e3c904b4c7020838541951, iniciado em 05/11/2026. O backend ativo permanece associado ao commit 1d29b443380dfea6ae3bfb955e04d4ed0233e070 por registros de deploy, apesar de não ter metadados Git dentro da imagem.
- Consulta SQL direta em transação somente leitura ao banco postgres confirmou V63, checksum -1070743001, zero migrations falhas e zero registros de V71. A consulta de versões não encontrou linhas V54 nem V64 a V71, inclusive DELETE. O artefato candidato contém somente os scripts históricos V1-V63 presentes, exceto V54, e V71. Assim, no estado observado, V71 é a única migration nova selecionada.
- O job oficial de backup criou /var/backups/novexa-postgres/novexa-postgres-20261117T172925Z-e22ad42f.dump, 1.612.209 bytes, SHA-256 1119018398f7eb1c2c4ebe6d6dff486087c1977aca7c82020d123c2eda9123e3. O manifesto do job bate e a leitura do archive com pg_restore --list passou. O dump das 17:29 não foi restaurado integralmente; a restauração integral anterior foi feita sobre o backup das 06:00, com 817 vendas preservadas e qualificação V63 para V71. Antes de uma publicação futura, repetir o backup e a leitura da baseline.
- Não foi encontrada homologação operacional explícita do Product Owner para a composição exata 0.1.0-rc.1. O roteiro registra que a aprovação não foi atribuída automaticamente. Por isso, nenhum comando de publicação foi executado: sem V71 produtiva, sem restart, sem troca de imagem, sem alterações no frontend e sem smoke em produção.

**Decisão desta execução: NO-GO.** O pré-deploy seguro está registrado; a homologação operacional explícita permanece pendente. A imagem antiga não pode ser usada após gravações com taxa positiva. A recuperação V71-aware usa o JAR qualificado; defeito funcional exige contenção e hotfix compatível com o schema V71.
