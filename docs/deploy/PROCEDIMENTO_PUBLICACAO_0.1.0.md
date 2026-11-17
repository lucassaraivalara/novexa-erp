# Publicação da release 0.1.0

Este procedimento prepara uma publicação isolada da Taxa de Entrega no PDV. A publicação exige homologação operacional explícita do Product Owner. Até essa aprovação, mantenha o status NO-GO.

## Artefatos

- Branch: `release/0.1.0`.
- Commit do código de aplicação do JAR qualificado: `e9f426842ecff3c7962eaff2d9f5bc4f7aca4373`.
- Revisão OCI e código de build da primeira imagem: `eff5f9d374a829b860ec1593196d4ce3c1fcc9e8`.
- Commit do Dockerfile de empacotamento do JAR qualificado: `6e2fdc0619a50e9413d397df73efdbaf07392039`.
- Imagem: `novexa-api:0.1.0-rc.1`.
- Image ID imutável da candidata e do artefato de recuperação: `sha256:9538905733eec63a3788d7ac6db4cc5d26a44ae632595365d6835124cec4d9c1` (Linux ARM64).
- Alias V71-aware de recuperação: `novexa-api:0.1.0-v71-recovery`. Ambos os tags apontam para esse ID, que contém o JAR exato já qualificado, SHA-256 `f98bda9fdad04fdc8d1c2d31256d97ef0ff898a6484c4d9faec3c178a8c2c595`.
- Plataforma alvo: Linux ARM64 da VM Oracle.
- Migration da release: somente V71. O artefato contém V1 a V63, exceto o arquivo V54 ausente, e V71. V64 a V70 ficam fora.
- O startup mantém Flyway habilitado, `validate-on-migrate=true`, `baseline-on-migrate=false`, `clean-disabled=true` e Hibernate `ddl-auto=validate`.

Os commits diferem porque `e9f4268` identifica o código da aplicação que gerou o JAR qualificado; `eff5f9d` é a revisão OCI usada na primeira composição do container e inclui os arquivos de release. `backend/novexa-api/src/main` não mudou entre eles. `6e2fdc0` adicionou o Dockerfile de empacotamento do JAR validado. O JAR e seu SHA foram transferidos por SCP ao host, conferidos antes do build local; a imagem não depende de registry.

## Reproduzir o empacotamento do JAR qualificado

O build de recuperação usa o artefato previamente testado no clone PostgreSQL, SHA-256 `f98bda9fdad04fdc8d1c2d31256d97ef0ff898a6484c4d9faec3c178a8c2c595`. Como `.dockerignore` exclui `target`, preparar um diretório temporário contendo somente `Dockerfile.runtime` como `Dockerfile` e `target/novexa-api-0.1.0-rc.1.jar`, verificar o hash acima e executar:

```bash
sudo docker build --pull \
  --build-arg APP_VERSION=0.1.0-rc.1 \
  --build-arg VCS_REF=eff5f9d374a829b860ec1593196d4ce3c1fcc9e8 \
  --build-arg FLYWAY_MIGRATIONS=V1-V63-except-V54,V71 \
  -t novexa-api:0.1.0-rc.1 \
  -t novexa-api:0.1.0-v71-recovery \
  /tmp/novexa-release-010-recovery-context
```

Depois, conferir que ambos os tags retornam o image ID do manifesto e que o conteúdo de `/app/app.jar` ainda possui o SHA-256 qualificado. O tag local não substitui uma digest de registry; não houve push.

## Gate imediatamente antes da publicação

Em 17/11/2026, a leitura direta e somente leitura confirmou o container anterior em execução, image ID `sha256:7ccc3ee323b08383c2b1411b0c4a6990673c3c43a3e3c904b4c7020838541951`, e Flyway V63/checksum `-1070743001`, sem migrations falhas. A query retornou zero linhas para V54 e V64–V71, inclusive V71. O backup `novexa-postgres-20261117T172925Z-e22ad42f.dump` foi criado às 17:29:27 UTC, 1.612.209 bytes, SHA-256 `1119018398f7eb1c2c4ebe6d6dff486087c1977aca7c82020d123c2eda9123e3`; o manifesto bate e `pg_restore --list` passou. Esse dump não foi restaurado integralmente; a restauração integral qualificada continua sendo a do backup das 06:00 UTC. Repetir a leitura e gerar um backup final antes de eventual publicação posterior.

1. Conferir que o container ativo continua no image ID aprovado para a baseline e que os metadados de deploy vinculam esse ID ao commit produtivo registrado no manifesto.
2. Confirmar que o histórico do banco continua em V63, com checksum V63 `-1070743001`, sem falhas e sem alterações desde o clone qualificado. Divergência em versão, checksum ou histórico interrompe o procedimento.
3. Criar um novo backup pelo procedimento operacional vigente. Conferir manifesto SHA-256 e integridade do arquivo antes de continuar. A restauração Supabase de 17/11 qualifica o fluxo, mas não substitui o backup do instante da publicação.
4. Confirmar que os dois nomes locais apontam para o image ID acima e que os labels version, revision e migration set correspondem ao manifesto. A imagem não foi enviada a registry; o identificador imutável disponível é o image ID local.
5. Confirmar aprovação manual do Product Owner para a composição homologada. Sem aprovação, não executar os comandos de aplicação abaixo.
6. Confirmar que nenhuma migration V64 a V70 está selecionada. Não usar `outOfOrder`, `repair` ou `baseline`.

## Aplicação

A VM Oracle atualmente combina os Compose abaixo, nesta ordem:

```text
/home/ubuntu/novexa-erp/backend/novexa-api/compose.prod.yml
/home/ubuntu/novexa-release20-20261028/compose.sprint20.yml
/home/ubuntu/novexa-financeiro-encargos-20261029/compose.encargos.yml
/home/ubuntu/novexa-sprint22-20261103/compose.sprint22.yml
/home/ubuntu/novexa-sprint225-20261103/compose.sprint225.yml
/home/ubuntu/novexa-sprint23b1-20261104/compose.sprint23b1.yml
/home/ubuntu/novexa-sprint23cd-20261105/compose.sprint23cd.yml
```

Copiar `compose.release-0.1.0.yml` para `/home/ubuntu/novexa-release-0.1.0/` sem incluir credenciais. Validar a configuração sem imprimir o resultado, mantendo os defaults e overrides operacionais registrados:

```bash
sudo docker compose \
  -f /home/ubuntu/novexa-erp/backend/novexa-api/compose.prod.yml \
  -f /home/ubuntu/novexa-release20-20261028/compose.sprint20.yml \
  -f /home/ubuntu/novexa-financeiro-encargos-20261029/compose.encargos.yml \
  -f /home/ubuntu/novexa-sprint22-20261103/compose.sprint22.yml \
  -f /home/ubuntu/novexa-sprint225-20261103/compose.sprint225.yml \
  -f /home/ubuntu/novexa-sprint23b1-20261104/compose.sprint23b1.yml \
  -f /home/ubuntu/novexa-sprint23cd-20261105/compose.sprint23cd.yml \
  -f /home/ubuntu/novexa-release-0.1.0/compose.release-0.1.0.yml config --quiet
```

Após repetir os gates e registrar autorização, aplicar somente o serviço backend:

```bash
sudo docker compose \
  -f /home/ubuntu/novexa-erp/backend/novexa-api/compose.prod.yml \
  -f /home/ubuntu/novexa-release20-20261028/compose.sprint20.yml \
  -f /home/ubuntu/novexa-financeiro-encargos-20261029/compose.encargos.yml \
  -f /home/ubuntu/novexa-sprint22-20261103/compose.sprint22.yml \
  -f /home/ubuntu/novexa-sprint225-20261103/compose.sprint225.yml \
  -f /home/ubuntu/novexa-sprint23b1-20261104/compose.sprint23b1.yml \
  -f /home/ubuntu/novexa-sprint23cd-20261105/compose.sprint23cd.yml \
  -f /home/ubuntu/novexa-release-0.1.0/compose.release-0.1.0.yml \
  up -d --no-build --no-deps novexa-api
```

O Compose usa `pull_policy: never`; não há pull de registry. O startup deve validar o histórico V63, aplicar somente V71 e concluir Hibernate validate. Confirmar image ID executado, readiness, health, Flyway V71/checksum `-1147503807`, zero migrations falhas e ausência de V64 a V70. Executar apenas smoke tests não destrutivos autorizados.

## Interrupção e recuperação

Interromper se qualquer gate divergir, houver falha de checksum, aplicação de uma migration diferente de V71, Hibernate validate falhar, readiness não recuperar dentro do limite operacional ou aparecer regressão crítica em logs/health. Não testar venda real para diagnosticar.

Antes de V71 aplicada, se o backend novo não iniciar, manter a instância anterior ativa e interromper a tentativa. Depois de V71 aplicada, nunca remover a coluna, usar `repair`, restaurar backup sobre produção ou voltar ao binário anterior. Para falha de empacotamento/runtime, ativar `novexa-api:0.1.0-v71-recovery`, que contém o JAR exato validado no clone V71. Os tags candidata e recuperação têm o mesmo código, portanto trocar de tag não corrige defeito funcional. Se houver falha funcional, interromper as operações afetadas e publicar hotfix compatível com V71; se a falha estiver limitada à interface de taxa, avaliar retorno do frontend anterior mantendo este backend V71-aware. Não retornar ao binário pré-V71 após vendas com taxa positiva.

Preservar o backup e os registros financeiros. A recuperação é feita por código compatível com o schema existente, nunca por downgrade de banco.

## Estado atual

Nenhum deploy, migration produtiva, merge ou push está autorizado por este documento. O gate manual do Product Owner continua obrigatório.
