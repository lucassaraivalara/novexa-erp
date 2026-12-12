# Homologação isolada do Object Storage — release 0.5.0

## Ação necessária do PO

Disponibilizar um runtime OCI já autorizado e não produtivo, um bucket privado exclusivo com nome iniciado por `novexa-image-test-`, namespace/região e instance principal restrita a esse bucket. Confirmar quota e orçamento antes do uso. Não usar o bucket de produção, credenciais estáticas, dados comerciais reais ou compute pago novo.

O checkout atual não tem OCI CLI, identidade ou bucket de homologação; o daemon Docker local também não está acessível. Nenhum recurso OCI foi criado e nenhum teste chamou produção.

## Opção técnica, quotas e custo estimado — 12/12/2026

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
