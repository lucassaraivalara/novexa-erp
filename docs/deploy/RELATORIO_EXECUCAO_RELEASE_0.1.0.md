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
