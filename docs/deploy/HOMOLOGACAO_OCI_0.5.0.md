# Homologação isolada do Object Storage — release 0.5.0

## Ação necessária do PO

Disponibilizar um runtime OCI já autorizado e não produtivo, um bucket privado exclusivo com nome iniciado por `novexa-image-test-`, namespace/região e instance principal restrita a esse bucket. Confirmar quota e orçamento antes do uso. Não usar o bucket de produção, credenciais estáticas, dados comerciais reais ou compute pago novo.

O checkout atual não tem OCI CLI, identidade ou bucket de homologação; o daemon Docker local também não está acessível. Nenhum recurso OCI foi criado e nenhum teste chamou produção.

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

1. Identifique o artefato 0.4.1 cujo SHA-256 é `ebf4fb7deed816ef59e379b744aefa0360dba7f935bd7f5b1c56228e11f5a3e8`; não substitua por recompilação sem correspondência exata.
2. Use somente dados e objetos sintéticos no banco/bucket isolados, com o schema V86 aplicado. Antes do rollback, congele as escritas da galeria e confirme que a fila de limpeza está vazia.
3. Remova temporariamente da instance principal as permissões de exclusão de objetos e versões. Verifique leitura permitida e exclusão negada; não inicie o binário antigo enquanto o scheduler puder remover objetos.
4. Inicie o artefato exato 0.4.1. Confirme readiness, validação de schema e Flyway sem downgrade. Verifique a contagem/referência de cada imagem e compare os SHA-256 dos bytes armazenados antes e depois.
5. Mantenha V86 e os objetos complementares. Não execute `clean`, `repair`, downgrade de schema nem restore automático do banco. Se a validação falhar, reative a candidata nova antes de liberar escritores.
6. Depois de reativar a candidata e reconciliar referências/fila, restaure as permissões de exclusão e encerre o ambiente isolado conforme a política do PO.

O JAR 0.4.1 passou anteriormente em PostgreSQL 17.6/V86 sintéticos quanto a Hibernate/Flyway/readiness e preservação de referências. Esse resultado não substitui este ensaio OCI com bytes nem homologa o rollback operacional.
