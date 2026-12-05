# Procedimento operacional — Release 0.3.0

**Status:** gates técnicos de SSH, backup/restore, banco V83 e imagem ARM64 aprovados. Nenhum push, merge, deploy ou promoção foi autorizado/executado nesta etapa. A publicação exige autorização final.

**Candidata:** `release/0.3.0-rc.1`; código `be88c72d4d17e507584c8840005a22efc58e12a9`; HEAD documental consultado antes deste adendo `ccdbfeb308d4e09075f5b07bca031cdd93ac7a66`. **Schema:** V83, checksum `1768329388`, zero migrations novas. TASK-UX-13.2.1 permanece fora desta branch.

## Pré-flight já concluído

- VM `novexa-server`, `aarch64`, Docker 28.1.1; backend atual `novexa-api:kit-combo-v83-220583fe`, saudável, profile `prod`, readiness/liveness HTTP 200, `SPRING_FLYWAY_TARGET=83`.
- Backup oficial `--no-prune`: `/var/backups/novexa-postgres/novexa-postgres-20261205T022705Z-33a0eab7.dump`, 1.768.625 bytes, SHA-256 `a7186332f51df2969d8856cba62a76791cc65955b200a73128b6b08166d12a9b`, sidecar correspondente, modo 0600, log `removidos=0`.
- Restore completo em PG 17.6 isolado; 75 migrations válidas, máximo V83, checksum igual, 203 FKs válidas.
- Imagem existente importada e iniciada em ARM64 emulado contra o clone: profile prod, Flyway sem migration pendente, Hibernate validate, readiness/liveness 200. Não reconstruir.
- Vercel produção atual `dpl_FGDbcJbzBDEF79b8DZJadkqX342g` no commit V83 é rollback anchor. Preview candidato não existe. `VITE_API_URL` sensível é compartilhada por Preview e Production; não descriptografar, não alterar e não criar Preview conectado à produção.
- A alternativa local foi qualificada (frontend build/TS/testes + preview local e API sintética). O smoke Vercel/domínio/CORS ainda precisa ocorrer após backend saudável, usando apenas requests de leitura.

## Sequência da janela autorizada

1. **Refs e diff:** reconfirmar `main` e `release/0.2.0-v83` em `fb9ea28481ed1a8a7c524dea58ab2ab3bee0541d`; revisar PR/diff autorizado da branch release. Parar se aparecer migration, TASK-UX-13.2.1, alteração extra, ou ancestry divergente.
2. **Backup fresco:** imediatamente antes da janela, rodar `sudo -n /usr/local/sbin/novexa-postgres-backup --no-prune`. Verificar arquivo/sidecar, modo, bytes, SHA, `removidos=0`, TOC com `pg_restore --list` e restore completo em clone PG 17.6 protegido. O backup deste pré-flight é evidência, não substitui o snapshot fresco caso haja intervalo.
3. **Ordem Vercel:** antes do merge, confirmar se a integração GitHub promove automaticamente commits de `main`. Se sim, publicar primeiro o backend e confirmar readiness; só então fazer o merge para permitir o deploy frontend. Se houver mecanismo de staging aprovado, manter o alias/domínio V83 até a readiness do backend. Não alterar setting compartilhado para contornar o fluxo.
4. **Imagem backend:** transferir a imagem aprovada `novexa-api:release02-0.3.0-rc.1-be88c72` pelo procedimento autorizado. Conferir no destino `linux/arm64`, index `sha256:2d8f7d2e1c6c7dca8324d99eaf867f55b24ddde14b538a63788635283fa6e840`, manifesto ARM64 `sha256:00f6b9562b158057b043de25a5e286e27cee0ebb9168013d362f49be405d5ca6`, config `sha256:7cabccddef629d7857cffabbd6d574100f174aa57378f5e588c5f3419c6b23e7` e JAR `a7fcaf5c2cd33034c7ab46e80bfdb21fc57cd94b7ba4ddcb94fb4b8b6499c9aa`. Registrar digest do registry após envio autorizado.
5. **Backend:** preservar compose/env/profile atuais; sem deploy do banco, sem migration e sem alteração de Object Storage. Atualizar somente `novexa-api`, sem recriar Nginx ou outros serviços. Confirmar Flyway V83/checksum, Hibernate validate, ARM64, liveness/readiness HTTP 200, estabilidade, zero reinícios/OOM e logs sem erro crítico.
6. **Merge e frontend:** após backend saudável, concluir merge controlado na `main`. Publicar/promover somente o deployment Vercel do commit aprovado; confirmar deployment ID, source SHA, VITE_API_URL oficial sem imprimir valor e rotas SPA. Não usar o ZIP local de loopback. Não mudar nem redeployar Site-Loja.
7. **Smoke não destrutivo:** usar conta de teste autorizada se disponível; `GET` health, CORS preflight da origem oficial, rotas SPA, catálogo público, produto/imagem existente e validação de sacola. Não concluir venda, cancelar venda, movimentar Caixa/Financeiro/estoque, fazer upload/deleção em bucket produtivo, ou publicar/despublicar produto real.
8. **Conferência final:** confirmar dados, saldos, histórico, imagens/URLs assinadas, Object Storage, multiempresa e Site-Loja sem mudanças inesperadas. Registrar IDs de deploy, SHA, image digest, checksum e health checks.

## Critérios de parada

Interromper diante de refs divergentes; backup/sidecar/hash/restore inválidos; checksum ou integridade divergentes; migration inesperada; imagem/digest/arquitetura incorretos; readiness/liveness falhos; Vercel apontando para origem inesperada; contrato incompatível; reinício/OOM; ou mudança de dados/imagens/estoque/financeiro.

## Rollback

1. Reverter backend para a imagem V83 registrada antes da janela e confirmar health.
2. Reverter alias frontend para o deployment Vercel V83 atual registrado (`dpl_FGDbcJbzBDEF79b8DZJadkqX342g`), sem expor ou usar produção como Preview.
3. Manter PostgreSQL em V83. Não executar downgrade, `repair`, `clean`, `outOfOrder` nem restore automático como rollback comum.
4. Preservar Site-Loja, dados, objetos, referências e URLs assinadas. Se houver evidência de corrupção, interromper operações e aplicar o plano de recuperação aprovado usando o backup verificado.

**Parecer:** preparado para autorização final; não executar push, merge, deploy ou promoção antes dela.
