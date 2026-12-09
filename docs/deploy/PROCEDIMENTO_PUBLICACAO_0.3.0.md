# Procedimento operacional — Release 0.3.0

**Status:** publicação 0.3.0 concluída em 2026-12-05. Backend e frontend estão READY; gates de backup/restore, V83, imagem ARM64 e deployment Vercel passaram.

**Release:** branch release/0.3.0-rc.1; main e tag 0.3.0 no commit de código 86ed52986a67126f9b6cd8ad2c6d05bd28917e53. Binários construídos do commit be88c72d4d17e507584c8840005a22efc58e12a9. PostgreSQL V83, checksum 1768329388, nenhuma migration nova. TASK-UX-13.2.1 permanece fora desta release.

## Pré-flight já concluído

- VM `novexa-server`, `aarch64`, Docker 28.1.1; backend atual `novexa-api:kit-combo-v83-220583fe`, saudável, profile `prod`, readiness/liveness HTTP 200, `SPRING_FLYWAY_TARGET=83`.
- Backup do pre-flight anterior (não substitui o backup final registrado abaixo) `--no-prune`: `/var/backups/novexa-postgres/novexa-postgres-20261205T022705Z-33a0eab7.dump`, 1.768.625 bytes, SHA-256 `a7186332f51df2969d8856cba62a76791cc65955b200a73128b6b08166d12a9b`, sidecar correspondente, modo 0600, log `removidos=0`.
- Restore completo em PG 17.6 isolado; 75 migrations válidas, máximo V83, checksum igual, 203 FKs válidas.
- Imagem existente importada e iniciada em ARM64 emulado contra o clone: profile prod, Flyway sem migration pendente, Hibernate validate, readiness/liveness 200. Não reconstruir.
- Vercel: Preview candidato dpl_fvFm7KdAPEBQJozYLXrspafL1jT7 ficou READY antes do fast-forward. O deployment de produção dpl_4FHkhci9dxq9Rr1ZU6uEC8iS9sZX está READY no commit 86ed529, com alias oficial novexa-erp.vercel.app. O rollback anchor é dpl_FGDbcJbzBDEF79b8DZJadkqX342g. A variável VITE_API_URL permaneceu intacta e não foi revelada.
- A qualificação remota e local foi concluída; probes de leitura do domínio ERP, API e Site-Loja constam no registro de execução abaixo. Smoke autenticado real e leitura de URL assinada não foram feitos sem credencial produtiva de teste.

## Sequência operacional de referência

1. **Refs e diff:** reconfirmar `main` e `release/0.2.0-v83` em `fb9ea28481ed1a8a7c524dea58ab2ab3bee0541d`; revisar PR/diff autorizado da branch release. Parar se aparecer migration, TASK-UX-13.2.1, alteração extra, ou ancestry divergente.
2. **Backup fresco:** imediatamente antes da janela, rodar `sudo -n /usr/local/sbin/novexa-postgres-backup --no-prune`. Verificar arquivo/sidecar, modo, bytes, SHA, `removidos=0`, TOC com `pg_restore --list` e restore completo em clone PG 17.6 protegido. O backup deste pré-flight é evidência, não substitui o snapshot fresco caso haja intervalo.
3. **Ordem Vercel:** antes do merge, confirmar se a integração GitHub promove automaticamente commits de `main`. Se sim, publicar primeiro o backend e confirmar readiness; só então fazer o merge para permitir o deploy frontend. Se houver mecanismo de staging aprovado, manter o alias/domínio V83 até a readiness do backend. Não alterar setting compartilhado para contornar o fluxo.
4. **Imagem backend:** transferir a imagem aprovada `novexa-api:release02-0.3.0-rc.1-be88c72` pelo procedimento autorizado. Conferir no destino `linux/arm64`, index `sha256:2d8f7d2e1c6c7dca8324d99eaf867f55b24ddde14b538a63788635283fa6e840`, manifesto ARM64 `sha256:00f6b9562b158057b043de25a5e286e27cee0ebb9168013d362f49be405d5ca6`, config `sha256:7cabccddef629d7857cffabbd6d574100f174aa57378f5e588c5f3419c6b23e7` e JAR `a7fcaf5c2cd33034c7ab46e80bfdb21fc57cd94b7ba4ddcb94fb4b8b6499c9aa`. Registrar digest do registry após envio autorizado.
5. **Backend:** preservar compose/env/profile atuais; sem deploy do banco, sem migration e sem alteração de Object Storage. Atualizar somente `novexa-api`, sem recriar Nginx ou outros serviços. Confirmar Flyway V83/checksum, Hibernate validate, ARM64, liveness/readiness HTTP 200, estabilidade, zero reinícios/OOM e logs sem erro crítico.
6. **Merge e frontend:** após backend saudável, concluir merge controlado na `main`. Publicar/promover somente o deployment Vercel do commit aprovado; confirmar deployment ID, source SHA, VITE_API_URL oficial sem imprimir valor e rotas SPA. Não usar o ZIP local de loopback. Não mudar nem redeployar Site-Loja.
7. **Smoke não destrutivo:** usar conta de teste autorizada se disponível; `GET` health, CORS preflight da origem oficial, rotas SPA, catálogo público, produto/imagem existente e validação de sacola. Não concluir venda, cancelar venda, movimentar Caixa/Financeiro/estoque, fazer upload/deleção em bucket produtivo, ou publicar/despublicar produto real.
8. **Conferência final:** confirmar dados, saldos, histórico, imagens/URLs assinadas, Object Storage, multiempresa e Site-Loja sem mudanças inesperadas. Registrar IDs de deploy, SHA, image digest, checksum e health checks.

## Registro efetivo da publicação — 2026-12-05

- Referências remotas imediatamente antes da integração: main e release/0.2.0-v83 em fb9ea28481ed1a8a7c524dea58ab2ab3bee0541d; release/0.3.0-rc.1 em 86ed52986a67126f9b6cd8ad2c6d05bd28917e53. A main foi avançada por fast-forward normal para 86ed529; a tag anotada 0.3.0 foi criada nesse commit.
- Backup final: /var/backups/novexa-postgres/novexa-postgres-20261205T031750Z-b7d06e22.dump, 1.768.625 bytes, SHA-256 8df065a0ad920a0ea4b6943a47d5046dae4fa9d490b1da70cc07fc077236e514, sidecar e arquivo modo 0600, pg_restore --list e restore completos aprovados em PostgreSQL 17.6 isolado.
- Restore: 75 migrations válidas, V83 checksum 1768329388, 203 FKs validadas, zero índices inválidos. O container foi iniciado sem rede pública. Não foi necessário V84.
- Backend: artefato aprovado importado sem rebuild como novexa-api:release02-0.3.0-rc.1-be88c72. Plataforma ARM64, manifesto OCI sha256:00f6b9562b158057b043de25a5e286e27cee0ebb9168013d362f49be405d5ca6, config/Image ID sha256:7cabccddef629d7857cffabbd6d574100f174aa57378f5e588c5f3419c6b23e7 e JAR SHA-256 a7fcaf5c2cd33034c7ab46e80bfdb21fc57cd94b7ba4ddcb94fb4b8b6499c9aa. Container d350963ce1fc7784ec0345d734d44cd8e4dca20f8b1c5600c6cfd35266034b04 healthy, zero reinícios/OOM, readiness/liveness 200; Flyway validou V83 sem aplicar migration; Hibernate validate passou.
- Frontend: após health do backend, fast-forward acionou Vercel. Deployment dpl_4FHkhci9dxq9Rr1ZU6uEC8iS9sZX ficou READY, source SHA correto e domínio oficial associado. O bundle de produção aponta para a API oficial, sem loopback; build executou tsc -b e vite build. As rotas SPA /, /produtos e /financeiro retornaram 200.
- Integrações e smoke: preflight CORS para a origem oficial 200; API GET /produtos sem token retornou 401. Catálogo com identificador sintético inválido retornou 400. Site-Loja permaneceu no deployment dpl_DjAhU6SYooHefjBLnEU5vntVE2vp READY; página pública HTTP 200, sem novo deploy. Não houve venda, pedido, alteração de estoque/financeiro, alteração cadastral ou escrita no Object Storage.
- Rollback disponível: backend V83 novexa-api:kit-combo-v83-220583fe, Image ID sha256:ca8e2825e6dab9de0be3795a697d2b966373606680798950af72737714bb4926; frontend V83 dpl_FGDbcJbzBDEF79b8DZJadkqX342g. Banco mantido em V83; sem downgrade e sem restore automático.
## Critérios de parada

Interromper diante de refs divergentes; backup/sidecar/hash/restore inválidos; checksum ou integridade divergentes; migration inesperada; imagem/digest/arquitetura incorretos; readiness/liveness falhos; Vercel apontando para origem inesperada; contrato incompatível; reinício/OOM; ou mudança de dados/imagens/estoque/financeiro.

## Rollback

1. Reverter backend para a imagem V83 registrada antes da janela e confirmar health.
2. Reverter alias frontend para o deployment Vercel V83 atual registrado (`dpl_FGDbcJbzBDEF79b8DZJadkqX342g`), sem expor ou usar produção como Preview.
3. Manter PostgreSQL em V83. Não executar downgrade, `repair`, `clean`, `outOfOrder` nem restore automático como rollback comum.
4. Preservar Site-Loja, dados, objetos, referências e URLs assinadas. Se houver evidência de corrupção, interromper operações e aplicar o plano de recuperação aprovado usando o backup verificado.

**Parecer:** publicação concluída e saudável. A versão 0.3.0 permanece ativa em produção; smoke autenticado, URL assinada e upload OCI seguem limitações explicitadas acima.
