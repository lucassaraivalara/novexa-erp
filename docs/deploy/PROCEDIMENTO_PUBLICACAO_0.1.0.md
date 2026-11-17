# Publicação da release 0.1.0

Este procedimento prepara uma publicação isolada da Taxa de Entrega no PDV. A publicação exige homologação operacional explícita do Product Owner. Até essa aprovação, mantenha o status NO-GO.

## Artefatos

- Branch: `release/0.1.0`.
- Commit de origem da imagem: preencher com o commit que contém o Dockerfile de release.
- Imagem: `novexa-api:0.1.0-rc.1`.
- Alias V71-aware de recuperação: `novexa-api:0.1.0-v71-recovery`. Ele aponta para o mesmo image ID da candidata e não representa uma implementação de código alternativa.
- Plataforma alvo: Linux ARM64 da VM Oracle.
- Migration da release: somente V71. O artefato contém V1 a V63, exceto o arquivo V54 ausente, e V71. V64 a V70 ficam fora.
- O startup mantém Flyway habilitado, `validate-on-migrate=true`, `baseline-on-migrate=false`, `clean-disabled=true` e Hibernate `ddl-auto=validate`.

## Gate imediatamente antes da publicação

1. Conferir que o container ativo continua no image ID aprovado para a baseline e que os metadados de deploy vinculam esse ID ao commit produtivo registrado no manifesto.
2. Confirmar que o histórico do banco continua em V63, com checksum V63 `-1070743001`, sem falhas e sem alterações desde o clone qualificado. Divergência em versão, checksum ou histórico interrompe o procedimento.
3. Criar um novo backup pelo procedimento operacional vigente. Conferir manifesto SHA-256 e integridade do arquivo antes de continuar. A restauração Supabase de 17/11 qualifica o fluxo, mas não substitui o backup do instante da publicação.
4. Confirmar que os dois nomes locais da imagem apontam para o mesmo image ID e que os labels version, revision e migration set correspondem ao manifesto.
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

Depois de V71 aplicada, não restaurar backup sobre produção, remover a coluna, usar `repair` ou voltar à imagem anterior. Para falha de container/configuração, reativar a tag `novexa-api:0.1.0-v71-recovery`, que aponta para o mesmo image ID V71-aware. Se o defeito estiver no código da candidata, interromper novas operações de venda afetadas e publicar uma correção progressiva baseada em V71. A imagem anterior não é compatível com a validação Flyway/schema da V71 nem com vendas de taxa positiva.

Preservar o backup e os registros financeiros. A recuperação é feita por código compatível com o schema existente, nunca por downgrade de banco.

## Estado atual

Nenhum deploy, migration produtiva, merge ou push está autorizado por este documento. O gate manual do Product Owner continua obrigatório.
