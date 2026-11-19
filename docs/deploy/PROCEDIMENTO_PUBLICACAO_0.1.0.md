# Publicação da release 0.1.0

## Reconfirmação de 18–19/11/2026 e execução posterior

Este roteiro não foi executado. O Product Owner aprovou funcionalmente a Taxa de Entrega, inclusive cancelamento e estorno, em 18/11/2026; autorização explícita de publicação continua necessária. Ver `HOMOLOGACAO_RELEASE_0.1.0.md` para os limites das evidências por cenário. Não copiar o JAR fino atual de target nem o JAR adaptado de homologação. O JAR qualificado continua na imagem remota; SHA interno `f98bda9fdad04fdc8d1c2d31256d97ef0ff898a6484c4d9faec3c178a8c2c595`. Fonte FE/BE `e9f4268`; HEAD da branch `2d13759` inclui o controle local do scheduler e documentação além da candidata, sem nova funcionalidade.

Em 19/11/2026 foi criado um backup lógico não-pruning e oito backups anteriores foram conferidos como preservados. O build estático preparado está em `frontend/.release-artifacts/0.1.0-rc.1`, com a URL API produtiva verificada; detalhes e hashes estão em `evidence-release-0.1.0/backup-qualification-20261119T014309Z.json` e `frontend-build-20261119.json`. Vercel CLI 66.2.0 está disponível via npx, mas a sessão não está autenticada (`whoami`: Logged out); não houve login, link de projeto nem `vercel build`, então `.vercel/output` ainda não existe. O Preview `dpl_CWj79nrQmjS12nRUeanC6yTFUdSt` vem da branch `feat/pdv-taxa-entrega`, cuja árvore frontend diverge da release em 27 arquivos; não é promovível. A ajuda do CLI confirma que a publicação direta `vercel deploy --prebuilt --prod` é suportada e não depende de Preview.

Reconfirmados por leitura: Oracle ativa 7ccc3ee323b08383c2b1411b0c4a6990673c3c43a3e3c904b4c7020838541951; candidata 9538905733eec63a3788d7ac6db4cc5d26a44ae632595365d6835124cec4d9c1, ARM64; labels version 0.1.0-rc.1/revision eff5f9d; produção com 62 migrations SQL até V63, zero falhas, sem V54 e V64–V71; 62 checksums comparados, nenhuma divergência. V71 esperada -1147503807. Vercel alias aponta a dpl_J59U2y6SXwdEnSo5zGZCGUTznbWn, READY, fonte 33ef688. Aprovação humana continua pendente.

### Sequência vinculante, após autorização

1. **Product Owner:** registrar aceite dos sete cenários, horário, composição e autorização de publicação. Se houver defeito, interromper e qualificar nova candidata.
2. **Release Manager:** rodar na raiz `python scripts/local/release010_prod_readonly.py` e `python scripts/local/release010_artifacts.py` com o acesso SSH existente. Exigir baseline V63, zero falhas e checksumMismatches vazio. Esses scripts não migram o banco. Se baseline mudar, requalificar a diferença antes de prosseguir.
3. **Operador Oracle:** imediatamente antes do deploy, executar `python scripts/local/release010_safe_backup.py` no worktree `release/0.1.0`. Esse procedimento executa `pg_dump` custom via cliente PostgreSQL 17.6 isolado, TLS verificado, grava nome exclusivo no destino root 0700, valida com `pg_restore --list`, calcula SHA-256 e compara os backups anteriores. Não chama `/usr/local/sbin/novexa-postgres-backup` e não contém limpeza, pruning ou sobrescrita. Prosseguir somente se a baseline antes/depois continuar V63, checksum `-1070743001`, zero falhas, archive validado e backups anteriores preservados. Não restaurar sobre produção.
4. **Operador Oracle:** executar `sudo docker image inspect -f '{{.Id}}' novexa-api:0.1.0-rc.1` e o mesmo para `novexa-api:0.1.0-v71-recovery`; ambos devem retornar o ID acima. A cópia de compose.release-0.1.0.yml deve conter somente o override já qualificado. Não reconstruir imagem nem usar latest.
5. **Operador Oracle:** usar os comandos Compose completos da seção Aplicação abaixo, primeiro `config -q` e depois `up -d --no-build --no-deps novexa-api`. Isso inicia o backend qualificado, cujo startup aplica somente V71. Não aplicar SQL manual nem desabilitar Flyway para fazê-lo iniciar.
6. **Operador Oracle:** `curl -fsS http://127.0.0.1:8080/actuator/health/readiness` deve retornar UP; `sudo docker inspect -f '{{.Image}}' novexa-api` deve retornar a imagem candidata. Repetir o coletor e exigir V71/-1147503807, zero falhas e zero V64–V70. Se qualquer condição falhar, conter antes do frontend.
7. **Release Manager/Vercel:** trabalhar no worktree `release/0.1.0`, projeto `prj_rtyWqjFsk91WYSoJARJ9Ssgfd594`, Node 24.x. O CLI pode ser invocado sem instalação global por `npx --yes vercel@66.2.0`. Primeiro conferir `npx --yes vercel@66.2.0 whoami`; se estiver desconectado, o responsável deve autenticar interativamente com `npx --yes vercel@66.2.0 login`. Não automatizar nem contornar essa autenticação. Depois, executar `npx --yes vercel@66.2.0 link --project novexa-erp` e conferir o projectId em `.vercel/project.json`. Não imprimir arquivos de ambiente. Definir explicitamente `$env:VITE_API_URL='https://163-176-231-214.sslip.io'`, valor observado no bundle público produtivo e validado por readiness. Executar `npx --yes vercel@66.2.0 pull --yes --environment=production` e `npx --yes vercel@66.2.0 build --prod`; comparar `.vercel/output` com os hashes de `frontend-build-20261119.json`. Divergência exige requalificação. Preview não é necessário para publicar diretamente e não foi criado. **Somente após autorização explícita e todos os gates:** `npx --yes vercel@66.2.0 deploy --prebuilt --prod`. Esse comando publica de fato; nunca usar `main` como origem.
8. **Operador/PO:** consultar health/readiness público, abrir login, PDV e consulta sem finalizar venda ou cancelar registros reais. Smoke produtivo deve ser somente leitura; operações de negócio reais exigem autorização própria. Conferir CORS para https://novexa-erp.vercel.app e navegação SPA direta.
9. **Release Manager:** registrar deployment Vercel, image ID Oracle, SHA do JAR, histórico antes/depois, timestamps, backup, resultados de smoke e aprovador no manifesto. Não marcar publicada antes dessas evidências. Nenhuma tag ou publicação foi executada nesta tarefa.

### Contenção

Se V71 ainda não foi aplicada, interromper a tentativa e preservar a baseline. Após V71, não remover coluna/histórico nem restaurar banco automaticamente. A imagem de recuperação tem o mesmo código da candidata: serve para recuperar instalação/runtime, não corrige defeito funcional. Para erro funcional, suspender as operações afetadas por procedimento operacional acordado e preparar hotfix V71-aware, preservando registros financeiros. Frontend anterior só pode voltar mantendo backend V71-aware e confirmando compatibilidade. Nunca voltar automaticamente ao backend V63 depois de vendas com taxa positiva.

O backup de qualificação foi concluído sem pruning; gere outro imediatamente antes de eventual publicação se a baseline ou a atualidade tiver mudado. A autorização humana permanece pendente. A indisponibilidade do CLI Vercel local não autoriza escolher outro projeto ou construir outro artefato sem rastreabilidade.

Este procedimento prepara uma publicação isolada da Taxa de Entrega no PDV. A homologação funcional foi informada como aprovada, mas a publicação permanece NO-GO enquanto faltarem autorização explícita do Product Owner, reconfirmação do backup imediatamente antes da publicação e artefato Vercel prebuilt/identificado a partir da candidata.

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
3. Criar um backup novo sem pruning com `python scripts/local/release010_safe_backup.py`. Conferir sidecar, SHA-256, `pg_restore --list`, Flyway V63 e confirmação de preservação de todos os arquivos anteriores. A restauração Supabase de 17/11 qualifica o fluxo, mas não substitui o backup do instante da publicação.
4. Confirmar que os dois nomes locais apontam para o image ID acima e que os labels version, revision e migration set correspondem ao manifesto. A imagem não foi enviada a registry; o identificador imutável disponível é o image ID local.
5. Confirmar a autorização explícita do Product Owner para a composição homologada. O aceite funcional registrado em `HOMOLOGACAO_RELEASE_0.1.0.md` não equivale a essa autorização. Sem aprovação, não executar os comandos de aplicação abaixo.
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
