# Publicação V80 — procedimento preparado, não executado

Somente após autorização explícita. O manifesto `MANIFESTO_CANDIDATA_V80_IMAGENS.md` identifica os artefatos. O backend deve preceder o frontend administrativo; a publicação Site-Loja é coordenada com o responsável pelo commit `110355f`.

## Preflight na janela autorizada

1. Conferir por leitura o container atual V79 (`novexa-api`, imagem `4d0267c33062ff0925224480c0eb22b3616e4f7143c0193592d2e3eb89c32a5f`), health, reinícios, configuração Compose vigente e histórico Flyway até V79 sem falhas. Se houver divergência, parar e reconciliar antes de aplicar o override. Não inferir produção a partir de `main`.
2. Conferir commit funcional `3c98af9`, SHA do JAR, SHA da V80 e ID ARM64 no manifesto. A imagem local preparada na VM é `novexa-api:v80-candidate-3c98af9`; exigir o ID aprovado, sem rebuild durante implantação. Não utilizar tags mutáveis como `latest`.
3. Confirmar bucket privado, região/namespace e gate IAM PASS registrado. A imagem usa Instance Principal; manter conectividade IMDS e Object Storage da rede `novexa_default`. Não adicionar credenciais estáticas nem ampliar IAM.
4. Executar `sudo -n /usr/local/sbin/novexa-postgres-backup --no-prune` imediatamente antes da migration. Esse modo cria um backup novo e pula a retenção, sem alterar dumps ou sidecars anteriores. Registrar horário, origem V79, destino privado, tamanho e SHA-256; exigir log `retencao=disabled removidos=0`, arquivo/sidecar íntegros, inventário anterior preservado e `pg_restore --list` aprovado. Restaurar o arquivo em Supabase PostgreSQL 17.6 descartável com `--exit-on-error --single-transaction`, usando a imagem qualificada e isolada, e conferir Flyway V79. Prosseguir somente com restauração integral aprovada. Se o argumento não for reconhecido, o log não confirmar zero remoções, o hash divergir, ou qualquer etapa de restore falhar, interromper antes da migration. Não executar o modo padrão de retenção em preparação de release.
5. Combinar breve janela de manutenção para evitar gravações durante troca de backend e migrations. Preservar imagem V79 e artefatos V80 de recuperação. Não executar restauração sobre produção como rollback automático.

## Implantação controlada

1. Em diretório de release próprio na VM, colocar o override `backend/novexa-api/compose.release-v80.yml`. Usar a mesma lista de Compose já vigente na produção e acrescentar esse override por último. Não usar automaticamente os overrides históricos da release 0.2.0.
2. Executar primeiro `docker compose` com essa lista e `config -q` (não imprimir configuração com segredos). Verificar que continuam a ser usados os segredos e referências legadas Supabase existentes e que apenas as configurações públicas do override mudam.
3. Executar o equivalente a `docker compose [lista vigente + override V80] up -d --no-build --no-deps novexa-api`. Não recriar Nginx, scheduler externo ou outros serviços. O startup Flyway deve aplicar somente V80; target explícito 80, Hibernate `validate`, `clean` desabilitado. Não executar SQL manual, `repair`, `outOfOrder` ou apagar histórico.
4. Exigir readiness e liveness UP, sem reinícios e logs sem erros; conferir Flyway V79 preservada e V80 aplicada com sucesso. Comparar checksum da V80 ao arquivo qualificado; não alterar migrations anteriores.
5. Publicar o frontend ERP do mesmo código funcional `3c98af9`, com `VITE_API_URL=https://163-176-231-214.sslip.io`, pelo procedimento Vercel vigente e preservar o deployment anterior. O ZIP em target registra o build local aprovado; registrar o novo deployment/SHA Vercel efetivo.

## Smoke após implantação

1. Com usuário/empresa sintéticos autorizados para a janela, criar produto de teste sem movimentar estoque. Fazer upload WebP, salvar, reabrir e recuperar imagem. Registrar apenas IDs sintéticos, chave OCI e hashes; não incluir JWT, assinatura HMAC, dados pessoais ou segredos no relatório.
2. Conferir por leitura `imagem_path` com a chave OCI correta, sem binário/Base64 no banco. Substituir imagem e confirmar nova chave/URL/ETag, limpeza da anterior e esvaziamento da fila. Remover imagem somente do próprio produto sintético. Não listar/excluir objetos de clientes ou legados Supabase.
3. Com outra empresa sintética, exigir rejeição de leitura autenticada/alteração/exclusão do produto alheio. URL HMAC é um acesso temporário por assinatura e deve falhar se empresa/produto/chave/assinatura forem adulterados ou se expirar.
4. Confirmar catálogo apenas para produtos comercialmente aprovados, `imagemUrl` HMAC HTTPS completa, `image/webp`, cache privado 300 s, TTL HMAC 900 s e ETag do corpo. Revalidação com ETag atual pode retornar 304 durante cache de 60 s; após renovação, substituição ou remoção deve receber corpo/ETag atualizado.
5. Coordenar publicação Site-Loja do commit `110355f` (ou descendente revisado), preservando bloqueios comerciais. Fazer smoke da vitrine/categoria/sacola e renovação deduplicada de URL. Não liberar produtos reais para viabilizar testes.
6. Confirmar funcionamento das consultas ERP de produtos, estoque, financeiro e health sem criar operações financeiras ou alterar saldos. Registrar container/digest/deployment, versões Flyway, testes, hora e responsável no manifesto final.

## Recuperação

- Antes da V80 ou de novas referências OCI, preservar baseline e interromper se qualquer gate falhar; imagem V79 anterior permanece disponível.
- Após aplicar V80, manter tabela/fila e histórico Flyway. A migration é aditiva, mas o backend V79 não é uma recuperação segura para novas referências OCI: não voltar automaticamente a V79 depois de gravar `imagem_path` OCI.
- Para falha de runtime, reinstanciar o mesmo artefato V80 qualificado; para falha funcional, conter uploads e preparar hotfix compatível com V80, preservando referências e fila. Frontend pode retornar ao deployment anterior somente após conferir compatibilidade com backend V80.
- Não restaurar banco nem excluir objetos para desfazer um deploy rotineiro. Restauração é ação de incidente separada, com autorização e análise das gravações posteriores. Preservar todos os arquivos legados Supabase e objetos OCI referenciados.
