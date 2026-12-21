# Homologação isolada do Object Storage — release 0.5.0

## Estado final por direção do PO — 20/12/2026

Não executar homologação OCI com bucket nesta release e não solicitar inventário adicional de compartments, runtime, identidade ou policies. A integração OCI real e a preservação dos arquivos no rollback não foram homologadas; os gates continuam **NO-GO**. O PO avaliará expressamente esse risco antes da publicação.

O bucket de teste identificado é `novexa-image-test-v80-20261127`, em `sa-saopaulo-1`; a identidade de teste e a negação de escrita/exclusão no bucket produtivo não foram confirmadas porque o teste foi encerrado. Os guards locais exigem bucket, namespace `gr5dyfbsky1p` e região exatos antes de criar o cliente OCI. Eles foram compilados, mas nenhum teste OCI foi executado.

## Histórico de investigação encerrada — não executar nesta release

As propostas, consultas e comandos abaixo foram registrados antes da decisão final do PO. Permanecem como histórico e não constituem pedido, autorização ou próxima ação para esta release.

## Opção técnica, quotas e custo estimado — 12/12/2026 (histórico)

### Runtime e autenticação

O candidato usa `InstancePrincipalsAuthenticationDetailsProvider` no perfil não-local. O perfil `local` exclui esse cliente e usa armazenamento local; portanto, o backend local atual não consegue homologar OCI. Usar uma chave de usuário dedicada exigiria criar e manter um caminho de autenticação diferente no teste/configuração, mudança fora do escopo desta finalização. Não usar chave produtiva nem adicionar esse modo nesta RC.

Não é necessária VM adicional se continuar disponível a VM isolada de homologação utilizada no ensaio de restore 0.4.1 e o PO confirmar que ela não atende produção. Se não existir runtime isolado reutilizável, a implementação atual requer uma VM OCI autorizada com principal de instância. Forma mínima proposta: `VM.Standard.A1.Flex`, 1 OCPU / 6 GB, somente durante os testes, na região do bucket. Em subnet privada, sem IP público, com Service Gateway e rota somente ao Object Storage regional; esse gateway permite alcançar Object Storage sem expor a VM à internet. O código/build do candidato deve ser transferido à VM por canal aprovado, sem credenciais no repositório.

### Recursos, IAM e limites

1. Usar/criar o compartment dedicado `NovexaImgHomologacao`; bucket Standard privado `novexa-image-test-release-050`, no mesmo region do runtime. Sem acesso público, sem política de retenção, sem versionamento e somente imagens sintéticas. O PO cria o bucket pelo Console; a identidade de teste não recebe `manage buckets`.
2. Limitar o armazenamento do compartment a 1 GiB com política de quota OCI: `Set object-storage quota storage-bytes to 1073741824 in compartment NovexaImgHomologacao`. Rever essa quota após o teste e manter o prefixo `novexa-image-test-*` exigido pelo teste.
3. Para VM reutilizada ou nova, criar um dynamic group específico que corresponda somente ao OCID daquela instância: `All {instance.id = '<INSTANCE_OCID>'}`. Não selecionar todas as instâncias do compartment.
4. Associar uma policy no compartment de teste para só o bucket e as operações requeridas pelo cenário CRUD:

   ```text
   Allow dynamic-group NovexaImgRc050Test to manage objects in compartment id <COMPARTMENT_OCID> where all {target.bucket.name = 'novexa-image-test-release-050', any {request.permission = 'OBJECT_CREATE', request.permission = 'OBJECT_OVERWRITE', request.permission = 'OBJECT_READ', request.permission = 'OBJECT_DELETE'}}
   ```

   A policy não cria/exclui buckets. `GetNamespace` não exige permissão adicional no OCI; namespace/região/bucket são passados por configuração. Para o ensaio de rollback, suspender essa policy e deixar temporariamente apenas `read objects` para o mesmo bucket; confirmar que leitura funciona e exclusão é negada antes de iniciar o JAR 0.4.1.
5. Se a VM precisar ser criada, aplicar quotas do compartment para no máximo 1 OCPU A1 e 6 GB (`compute-core/standard-a1-core-count` e `compute-memory/standard-a1-memory-count`, restringidas à availability domain escolhida), e verificar a quota de block volume antes do lançamento. Terminar a instância e remover o boot volume depois; parar a VM não remove o volume.
6. Configurar no runtime `OCI_OBJECT_STORAGE_IT=true`, `OCI_OBJECT_STORAGE_API_IT=true`, `OCI_IMAGE_TEST_REGION`, `OCI_IMAGE_TEST_NAMESPACE` e `OCI_IMAGE_TEST_BUCKET`, conforme os comandos abaixo. Ao fim, revogar a policy, confirmar remoção dos objetos sintéticos, encerrar a instância descartável e remover o bucket/compartment conforme retenção aprovada.

### Estimativa de custo

- O cenário gera apenas objetos WebP sintéticos pequenos e menos de 50 mil requests; se a tenancy ainda tiver franquia, fica dentro da faixa sem custo: 10 GiB de Standard e 50 mil requests/mês em tenancy paga; 20 GiB combinados e 50 mil requests/mês em tenancy Always Free. O limite de 1 GiB na quota evita crescimento inadvertido. Excedentes no price list público de referência: US$ 0,0255/GB-mês Standard e US$ 0,0034 por 10 mil requests; confirmar no Cost Estimator para região/contrato da tenancy.
- VM A1: as franquias OCI atualmente documentadas são 1.500 OCPU-h e 9.000 GB-h/mês (equivalente a 2 OCPU/12 GB) na home region, compartilhadas com outros usos da tenancy; 1 OCPU/6 GB durante quatro horas consome 4 OCPU-h e 24 GB-h. A capacidade Always Free não é garantida. Se a quota grátis não estiver disponível, a tabela Oracle Brasil indica aproximadamente R$ 0,052357/OCPU-h e R$ 0,00785355/GB-h: cerca de R$ 0,10/h ou R$ 0,40 por quatro horas de VM. O boot volume mínimo é 47 GB; há franquia documentada de 200 GB de block volume, sujeita ao uso atual da tenancy. Fora dela, a referência global de block storage é US$ 0,0255/GB-mês (aprox. US$ 1,20/mês por 47 GB antes de desempenho/taxas regionais). Verificar o orçamento no Console antes de criar; orçamento gera alerta, não bloqueio de cobrança.
- Caminho de menor custo: reutilizar a VM isolada já existente com principal restrito ao bucket. Sem essa VM, usar A1 apenas se o PO confirmar quota gratuita/capacidade; se a tenancy não tiver franquia disponível, pedir autorização explícita para o teto de quatro horas e custo estimado de R$ 0,40 mais eventual volume antes de criar.

### Ações do PO no Console OCI

1. Confirmar região/home region, compartment de homologação e se a VM usada no restore isolado 0.4.1 segue disponível e isolada. Se não, aprovar criação temporária A1 e quota de custo acima.
2. Confirmar saldo de franquia/quota e orçamento; criar o bucket privado de teste e a quota `storage-bytes` de 1 GiB.
3. Confirmar/criar dynamic group pelo OCID exato da VM e a policy por bucket/operação acima; criar a rota Service Gateway privada ao Object Storage regional se ainda não existir.
4. Autorizar a transferência do candidato local para essa VM pelo canal corporativo aprovado e a execução dos dois testes listados no roteiro. Aprovar a janela para o backup/restore e rollback sintético isolado; não conceder qualquer acesso ao bucket ou banco produtivo.
5. Após a evidência, revogar permissões e decidir se bucket/compartment devem ser mantidos para auditoria ou excluídos.

Referências Oracle: [Always Free e franquias](https://docs.oracle.com/en-us/iaas/Content/FreeTier/freetier_topic-Always_Free_Resources.htm), [quota Object Storage](https://docs.oracle.com/en-us/iaas/Content/Quotas/Concepts/resourcequotas_topic-Object_Storage_Quotas.htm), [quota Compute](https://docs.oracle.com/en-us/iaas/Content/Quotas/Concepts/resourcequotas_topic-Compute_Quotas.htm), [policy Object Storage](https://docs.oracle.com/en-us/iaas/Content/Identity/policyreference/objectstoragepolicyreference.htm), [preços Oracle Brasil](https://www.oracle.com/br/cloud/price-list/) e [price list global](https://www.oracle.com/br/a/ocom/docs/corporate/pricing/oracle-paas-and-iaas-global-price-list.pdf).

## Revalidação do ambiente autorizado — 2026-12-14

- A sessão atual não tem a CLI `oci`, o arquivo `~/.oci/config`, variáveis `OCI_*` nem conector MCP de OCI. Sem identidade autenticada, não foi possível inventariar a tenancy; a disponibilidade da VM isolada anterior, do bucket ou da instance principal permanece não confirmada.
- A CLI Docker está instalada, mas o acesso ao engine local foi negado em `npipe://./pipe/docker_engine`; nenhum teste de integração PostgreSQL foi iniciado nesta sessão.
- Nenhum recurso OCI foi provisionado, nenhum bucket produtivo foi usado, e não houve cobrança nem mutação em produção.
- Para desbloquear, o PO precisa confirmar/reutilizar um runtime OCI não produtivo isolado e disponibilizar o bucket privado de teste, região/namespace e acesso por instance principal descritos acima; qualquer provisionamento depende de quota e orçamento aprovados.

## Revalidação RC-050-OCI-001 — 2026-12-20

- A verificação local confirmou novamente ausência da CLI `oci`, de `~/.oci/config`, de variáveis `OCI_*` e de conector MCP OCI. Não foi possível inventariar a tenancy nem confirmar runtime, bucket, namespace, região ou instance principal.
- O Docker CLI está instalado, mas `docker info` foi negado pelo engine em `npipe://./pipe/docker_engine`. Não havia configuração SSH nem agente SSH ativo para a verificação remota somente leitura do backend produtivo; sua versão e saúde permanecem não verificadas nesta rodada.
- `OracleObjectStorageIntegrationTest` e `ProdutoImagemOciApiIntegrationTest` não foram iniciados. Nenhum objeto sintético foi criado, lido ou excluído; nenhum bucket produtivo, recurso OCI, dado comercial ou serviço produtivo foi acessado ou alterado.
- **Gate OCI: NO-GO. Gate rollback: NO-GO.** A compatibilidade anterior do JAR 0.4.1 com PostgreSQL 17.6/V86 sintético não comprova preservação de bytes OCI. Desbloqueio: PO/infra confirma runtime não produtivo já autorizado e bucket privado `novexa-image-test-*`, região/namespace, instance principal restrita ao bucket e quota/orçamento. Criação de runtime, custo ou mudança de permissões exige autorização específica.

## Recuperação de infraestrutura RC-050-INFRA-001 — 2026-12-20

- A instalação Docker Desktop/CLI está presente. Uma chamada direta do sandbox ao engine foi negada; uma aprovação pontual do Codex permitiu acesso read-only ao Docker Engine 29.9.3, sem desabilitar o sandbox globalmente.
- Os containers locais existentes são `novexa-api:release02-0.3.0-rc.1-be88c72` na porta loopback 8092 e `postgres:17.6` na porta 55439. Compartilham a rede privada `novexa-release02-net-20261204`; a API antiga aponta para o banco. Não usar para candidato, não consultar dados, não parar nem modificar. O Docker local pode hospedar um banco sintético novo quando os testes OCI forem desbloqueados.
- Windows OpenSSH está instalado, mas o perfil atual não tem `~/.ssh/config`, identidade privada padrão ou agente ativo. Os registros históricos mostram SSH com identidade explícita `-i` e `IdentitiesOnly=yes`, porém o caminho dessa identidade não está nos registros consultados e nenhum arquivo de chave foi encontrado no diretório SSH padrão. Não gerar chave substituta.
- OCI CLI, `~/.oci/config`, variáveis `OCI_*` e conector MCP OCI estão ausentes. O código candidato usa `InstancePrincipalsAuthenticationDetailsProvider` fora do perfil `local`; o perfil local usa armazenamento em arquivo. Não há autenticação local por usuário OCI já implementada, e não será adicionada nesta brief.
- A VM produtiva documentada é `163.176.231.214`, com referência histórica de região `sa-saopaulo-1`. Um GET ao readiness público retornou HTTP 200/UP; `/actuator/info` retornou 401. A imagem atual, namespace, bucket, IAM, estado de processos e Flyway ao vivo não puderam ser confirmados sem SSH/OCI.
- A última evidência de restore 0.4.1 usou `/usr/local/sbin/novexa-postgres-backup --no-prune` e container PostgreSQL 17.6 isolado, em rede interna sem porta publicada. Nenhum backup foi criado nesta tarefa.

### Arquitetura mínima

1. Reutilizar somente um runtime OCI **não produtivo** já disponível, se PO/infra confirmar sua identidade e isolamento. A instance principal deve pertencer a um dynamic group restrito ao OCID dessa VM e ter acesso apenas aos objetos do bucket de teste. A VM produtiva e a sua principal não são alternativas de teste.
2. Executar candidato + testes Maven nesse runtime, com PostgreSQL 17.6 descartável no mesmo ambiente privado e migrations até V86. O backend em Windows/Docker não consegue usar o instance principal da OCI; executar o perfil `local` usa armazenamento local e não qualifica Object Storage real.
3. Usar bucket privado `novexa-image-test-release-050`, limite de 1 GiB e dados sintéticos. Policy restrita a `OBJECT_CREATE`, `OBJECT_OVERWRITE`, `OBJECT_READ` e `OBJECT_DELETE` nesse bucket. No ensaio 0.4.1, a policy de delete deve ficar suspensa e a leitura permitida; qualquer mudança IAM exige aprovação específica do PO.
4. Se não houver VM isolada, a proposta mínima é `VM.Standard.A1.Flex`, 1 OCPU/6 GB por até 4 horas, subnet privada sem IP público e Service Gateway somente ao Object Storage regional. Terminar a VM e apagar seu boot volume depois; parar a VM não remove o volume. Limpar objetos sintéticos e, conforme retenção aprovada, bucket/compartment e policy.

### Estimativa atual de custo e limite proposto

A estimativa de 12/12 acima fica supersedida por este cálculo da lista pública atual: A1 a US$ 0,013106 por OCPU-hora e US$ 0,0019659 por GB-hora; 1 OCPU/6 GB por 4 horas equivale a cerca de **US$ 0,10** de compute. O boot volume mínimo documentado é 47 GB; a tarifa publicada é US$ 0,0334203/GB-mês, ou cerca de **US$ 1,57** se mantido por um mês. Para teto sintético de 100 MB e 1.000 requests, storage e requests ficam em cerca de **US$ 0,0038/mês**, antes de egress/impostos. Custo listado estimado do primeiro mês: até **US$ 1,68**, sem assumir franquia gratuita; somente com aprovação e teto recomendado de **US$ 5** (não inclui excedentes, impostos ou variação contratual/regional). A franquia A1 de 1.500 OCPU-h/9.000 GB-h e 200 GB de block volume pode cobrir a execução se elegível e houver saldo; saldo/quota da tenancy não estão confirmados. Fontes: [preços OCI Brasil](https://www.oracle.com/br/cloud/iaas-paas/) e [recursos Always Free](https://docs.oracle.com/en-us/iaas/Content/FreeTier/freetier_topic-Always_Free_Resources.htm).

**Bloqueio atual:** não há runtime/bucket/identity não produtivos confirmados nem identidade SSH local. Não provisionar VM, bucket, policy ou quota até o PO confirmar reutilização existente ou autorizar explicitamente o teto e o escopo acima.

## Teste de armazenamento e API

Executar no runtime de homologação com instance principal e somente os dados sintéticos criados pelos testes. Configure `OCI_IMAGE_TEST_REGION`, `OCI_IMAGE_TEST_NAMESPACE` e `OCI_IMAGE_TEST_BUCKET` no ambiente isolado. Os testes requerem as flags `OCI_OBJECT_STORAGE_IT=true` e `OCI_OBJECT_STORAGE_API_IT=true`.

```powershell
cd backend/novexa-api
$env:OCI_OBJECT_STORAGE_IT = 'true'
$env:OCI_OBJECT_STORAGE_API_IT = 'true'
$env:OCI_IMAGE_TEST_REGION = '<regiao-do-bucket-de-teste>'
$env:OCI_IMAGE_TEST_NAMESPACE = '<namespace-do-bucket-de-teste>'
$env:OCI_IMAGE_TEST_BUCKET = 'novexa-image-test-release-050'
.\mvnw.cmd -Dtest=OracleObjectStorageIntegrationTest,ProdutoImagemOciApiIntegrationTest test
```

Os testes existentes fazem upload, leitura, substituição, exclusão e confirmação de ausência do objeto; a API também cobre URL assinada, empresa distinta e ausência de efeitos em estoque. Preserve o prefixo e os bloqueios contra o bucket produtivo definidos nos próprios testes. Registre o resultado e os checksums dos objetos sintéticos; confirme que o `finally` dos testes os removeu.

## Ensaio operacional de rollback

1. O JAR 0.4.1 exato foi localizado em `.worktrees/bug-est-001/backend/novexa-api/target/novexa-api-0.4.1.jar` (76,848,053 bytes); SHA-256 conferido em 12/12/2026: `ebf4fb7deed816ef59e379b744aefa0360dba7f935bd7f5b1c56228e11f5a3e8`. O manifesto 0.4.1 associa-o à imagem qualificada `novexa-api:0.4.1-640b97b0` e image ID `sha256:1b6239a0f97bca349137a9fbedf271085002c7196ac33fcbe8fddbf9cf126e44`. Antes de transferir para o ambiente isolado, recalcular o SHA-256; não use o JAR de mesmo nome em `integration-prod-img-galeria`, que tem digest diferente, nem substitua por recompilação.
2. Use somente dados e objetos sintéticos no banco/bucket isolados, com o schema V86 aplicado. Antes do rollback, congele as escritas da galeria e confirme que a fila de limpeza está vazia.
3. Remova temporariamente da instance principal as permissões de exclusão de objetos e versões. Verifique leitura permitida e exclusão negada; não inicie o binário antigo enquanto o scheduler puder remover objetos.
4. Inicie o artefato exato 0.4.1. Confirme readiness, validação de schema e Flyway sem downgrade. Verifique a contagem/referência de cada imagem e compare os SHA-256 dos bytes armazenados antes e depois.
5. Mantenha V86 e os objetos complementares. Não execute `clean`, `repair`, downgrade de schema nem restore automático do banco. Se a validação falhar, reative a candidata nova antes de liberar escritores.
6. Depois de reativar a candidata e reconciliar referências/fila, restaure as permissões de exclusão e encerre o ambiente isolado conforme a política do PO.

O JAR 0.4.1 passou anteriormente em PostgreSQL 17.6/V86 sintéticos quanto a Hibernate/Flyway/readiness e preservação de referências. Esse resultado não substitui este ensaio OCI com bytes nem homologa o rollback operacional.

## Atualização RC-050-INFRA-002 — 2026-12-20

A conexão SSH de leitura foi feita com a identidade existente indicada pelo PO, mantendo a verificação da identidade do servidor. O host `novexa-server` está em `sa-saopaulo-1`, Ubuntu 20.04.6 ARM64, `VM.Standard.A1.Flex`, 2 vCPUs/12,2 GB RAM e aproximadamente 48,3 GB de disco raiz. Docker/Nginx estavam ativos. O container do backend `novexa-api:0.4.1-640b97b0` estava healthy, sem reinícios observados; liveness e readiness HTTP 200. A image ID `sha256:1b6239a0f97bca349137a9fbedf271085002c7196ac33fcbe8fddbf9cf126e44` coincide com o manifesto produtivo. O bind do container é loopback `127.0.0.1:8080`.

O perfil produtivo usa Instance Principals e expõe somente a configuração não sensível de região `sa-saopaulo-1`, namespace `gr5dyfbsky1p` e bucket `novexa-produto-imagens`. Esse bucket é produtivo e permanece proibido para testes. O mecanismo efetivo da aplicação está configurado, mas a policy IAM, dynamic group e escopo real de permissões ainda dependem de leitura autorizada no Console. PostgreSQL 17.6/Flyway V85 é a última evidência read-only de 14/12; não foi reconsultado via SSH.

### Conclusão sobre compute e custo

A1 pode ser Always Free apenas na home region e dentro do saldo compartilhado da tenancy. A documentação Oracle informa 1.500 OCPU-h e 9.000 GB-h mensais para A1, além de 200 GB combinados de boot/block volume; capacidade de host pode faltar. A VM produtiva observada já é A1 2/12, portanto não se assume que haja saldo ou quota simultânea para uma segunda VM. O Console precisa confirmar home region, consumo agregado, quotas e disponibilidade regional.

Se aprovada e fora da franquia, 1 OCPU/6 GB por quatro horas custa aproximadamente US$ 0,10; um boot volume mínimo de 47 GB mantido por mês acrescenta cerca de US$ 1,57. Um teto sintético de 100 MB e 1.000 requests acrescenta aproximadamente US$ 0,004. Estimativa conservadora do primeiro mês: ~US$ 1,68, sem impostos, egress nem cobranças de rede/performance não verificadas. Teto sugerido para autorização: US$ 5. Nenhum custo ou provisionamento está autorizado nesta brief. [Preço A1 e Object Storage/Block Volume](https://www.oracle.com/br/cloud/iaas-paas/) e [franquias Always Free](https://docs.oracle.com/en-us/iaas/Content/FreeTier/freetier_topic-Always_Free_Resources.htm).

### Consulta read-only que falta no Console OCI

O PO/administrador deve confirmar: home region; compartment e runtime não produtivos existentes; OCID, shape, AD e VCN/subnet privada; quota e uso restante de A1/memória/block volume; disponibilidade de host; namespace, região e buckets privados existentes; rota Service Gateway ao Object Storage; dynamic group e policies efetivas; saldo Always Free e estimativa de custo. Não é preciso ampliar a identidade produtiva para essa consulta.

Sem runtime não produtivo, a arquitetura mínima proposta é VM temporária ARM64 1 OCPU/6 GB, PostgreSQL 17.6 descartável, V86 e bucket privado dedicado com limite de 1 GiB. Colocar a VM em subnet privada sem IP público e limitar a Instance Principal àquele bucket. Executar o artefato candidato nessa VM e transferi-lo por OCI Bastion ou VPN/canal privado já aprovado; validar SHA-256 contra o manifesto antes de executar. Não presumir que a identidade SSH destinada à produção seja autorizada no runtime candidato. Operações de upload/read/overwrite/delete recebem somente os direitos de objeto necessários nesse bucket; no ensaio 0.4.1 de rollback, suspender delete e manter leitura. Não conceder `manage buckets`.

Verificação local do artefato para transferência (20/12/2026): `backend/novexa-api/target/novexa-api-0.5.0-rc.1.jar`, 76.905.679 bytes, SHA-256 `B47281D34F590663ED3569F4E3A4EC5114EDED57507BD651DE6B5A06963CCD24`, igual ao manifesto. Recalcular o SHA-256 no runtime antes da execução.

**Estado:** nenhuma policy/rota/recurso foi criada ou modificada; nenhum teste OCI foi executado; nenhum dado produtivo foi consultado além de metadados de serviço/configuração não sensíveis. Gate OCI e gate rollback continuam **NO-GO**. O próximo passo concreto é a confirmação read-only acima no Console; qualquer criação/custo/mudança IAM depende de autorização específica do PO.

## Resolução RC-050-OCI-RESOLUTION-001 — 2026-12-20

- **A, runtime e bucket OCI existentes:** não comprovados. A autenticação de plano de controle não está disponível localmente e o inventário de outros compartments/buckets não foi feito.
- **B, Docker local com identidade de teste:** o estado atual não suporta esse caminho sem código de teste. `OciObjectStorageConfig` e `OracleObjectStorageIntegrationTest` instanciam Instance Principal; `ProdutoImagemOciApiIntegrationTest` ativa o mesmo bean. O perfil `local` usa armazenamento em arquivo. O SDK aceita provider alternativo, como mostra `OracleObjectStorageClientInitializationTest`, mas a suíte OCI não seleciona provider local. Não há `oci`, config OCI nem variáveis OCI locais. Um API-key demandaria provider exclusivo de teste e não resolveria o rollback com o JAR 0.4.1 exato, que também usa Instance Principal.
- **C, VM atual:** rejeitada. Ela executa o backend produtivo e está configurada para o bucket `novexa-produto-imagens`; sem policy efetiva confirmada, não se comprova bloqueio de escrita/exclusão nesse bucket. O serviço não pode disputar recursos com testes.
- **D, VM nova:** não autorizada nem provisionada. Só é necessária se o Console confirmar que não há runtime OCI não produtivo reutilizável. Para qualificar também o rollback, o runtime precisa fornecer Instance Principal isolado.
- Os guards atuais aceitam qualquer nome começado por `novexa-image-test-`, em vez de um nome exato aprovado. As chaves seguem o padrão `empresas/{id}/produtos/{id}/...`, sem prefixo textual de teste. Nenhum teste foi executado. Antes de qualquer PUT/DELETE, será necessário fixar o bucket aprovado no guard, usar dados sintéticos identificáveis e comprovar que a identidade não tem escrita/exclusão no bucket produtivo.

**Única ação necessária agora:** o PO/administrador consulta o Console OCI em modo de leitura e retorna: se há VM não produtiva compatível com ARM64/Instance Principal (OCID/shape/AD); bucket privado existente (nome exato, região e namespace); policy efetiva desse principal e confirmação de que não alcança escrita/exclusão no bucket produtivo; quotas/Always Free e via privada de administração. Se não houver VM isolada, a opção de menor custo que cobre também o rollback é A1 1 OCPU/6 GB temporária, junto de bucket de teste e policy/dynamic group de escopo mínimo. Não exige usuário/chave API; exige autorização para VM, bucket e IAM. Compute por 4h: ~US$ 0,10; volume de 47 GB por um mês: ~US$ 1,57; teto conservador proposto US$ 5. A franquia não está confirmada e a produção já usa A1 2/12. Nenhum recurso ou custo foi autorizado.

## Redescoberta do bucket e bloqueio de identidade — 2026-12-20

- O PO confirmou no Console o bucket privado existente `novexa-image-test-v80-20261127`, em `sa-saopaulo-1`, compartment raiz. O inventário de instâncias cobriu apenas esse compartment e encontrou `novexa-server`, que é produção; outros compartments ainda não foram verificados. Namespace, versionamento e regras de retenção efetivas do bucket ainda precisam de confirmação.
- O bucket aparece no procedimento anterior como recurso a criar; não há registro de teste OCI executado nele. Esse procedimento propôs a Dynamic Group `novexa-backup-vm` e execução na `novexa-server`, sem comprovar a policy aplicada ou isolamento do grupo. O manifesto V80 registra que a Instance Principal produtiva fez CRUD em `novexa-produto-imagens`; essa identidade não é elegível para teste.
- Os dois testes agora exigem o destino exato `novexa-image-test-v80-20261127` / `gr5dyfbsky1p` / `sa-saopaulo-1` e falham antes de construir o cliente OCI quando qualquer variável diverge. A sessão local continua sem OCI CLI/configuração e sem engine Docker acessível. Nenhum teste ou acesso a objeto foi realizado.
- **Direção posterior do PO:** não executar homologação OCI com bucket nesta release e não solicitar inventário adicional de compartments, VM, identidade ou policies. A integração real e o rollback de arquivos permanecem **não homologados / NO-GO**; o PO avaliará expressamente a limitação antes da publicação. Nenhum teste ou recurso foi autorizado.
