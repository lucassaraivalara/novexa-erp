# Continuidade — imagens de produtos OCI — 27/11/2026

Esta nota atualiza o parecer inicial em [migração OCI](migracao-imagens-oci-2026-11-27.md). Trabalho feito apenas na worktree `fix/produto-imagem-upload`, derivada do commit `d2fe00f`; nenhuma alteração foi feita no checkout principal, na worktree de integração ou no repositório Site-Loja.

## Correção local

- Incluída a migration nova `V80__cria_fila_limpeza_imagens_produto.sql`; migrations V79 não foram alteradas. A fila persiste chave, empresa/produto, tentativas e próxima execução, sem guardar binário. Não tem FK para produto, para permitir limpar a imagem mesmo após exclusão do cadastro.
- Substituição, remoção, rollback e compensação de upload ambíguo registram primeiro a tarefa em transação independente. O scheduler tenta novamente com espera exponencial (1–60 minutos), só exclui chave OCI que corresponda ao tenant/produto e não esteja referenciada no PostgreSQL. `404` de exclusão OCI é tratado como já removido. Referências legadas Supabase não entram na fila nem são excluídas.
- Acrescentado `oci-java-sdk-common-httpclient-jersey` 3.97.2. A suíte Spring havia mostrado que o SDK OCI v3 não tem provider HTTP por padrão; o cliente OCI agora é lazy para não consultar IMDS durante inicialização local. O container ainda precisa de rota autorizada até IMDS e Object Storage.
- `docs/deploy/producao.md` registra migration, worker e requisito de SDK.

## Catálogo e cache

- Revisão somente de leitura do Site-Loja em `C:\Users\lucas\IdeaProjects\site-loja`, branch `feat/mustache-1.0-candidate`: `app/src/lib/catalog-provider.ts` consome `imagemUrl`, envia `If-None-Match`/`cache: no-cache` e mantém snapshot em memória por 60 s. Os cards usam a URL como `img src`.
- No commit local conhecido da integração pública (`d26a5c8`, migration V78), o backend mantém o catálogo serializado por 60 s e calcula o ETag sobre o corpo completo, incluindo `imagemUrl` assinado. A URL de imagem tem validade padrão de 900 s e resposta de imagem cache privado por 5 min. A revalidação normal do catálogo, portanto, renova a assinatura antes de expirar.
- **Bloqueio de composição confirmado:** o `CatalogoPublicoLojaService` em `d26a5c8` ainda chama `obterUrlPublica(caminho)` sem empresa/produto. A implementação OCI exige `obterUrlPublica(caminho, empresaId, produtoId)`. Na branch de publicação, a chamada deve passar os IDs da entidade autorizada; não adicionar método público sem tenant. Essa adaptação e smoke do Site-Loja continuam pendentes.
- Não houve navegação visual nem request público real do catálogo. A revisão de código não prova comportamento em CDN/browser.

## Validação executada

- Backend direcionado: 26 testes, 0 falhas/erros — fila/retry, persistência do serviço de produto e SDK mock. A migration V80 passou em teste H2 separado (1/1). O teste de integração OCI real foi ignorado pela guarda: não há bucket de teste configurado.
- Suíte backend inteira compilou e executou 2.980 testes: 0 falhas de assertion, 267 erros e 1.024 skips; **BUILD FAILURE**. Os erros ocorreram em suítes fora do fluxo de imagem; por exemplo, `BuscaPaginadaHttpTest` insere `contas_pagar` sem o campo obrigatório `principal_quitado`. Não comparei a suíte com o commit base; os testes de produto, OCI e migration desta alteração passaram.
- Frontend ERP: teste direcionado 3/3 e `npm run build` passou (TypeScript/Vite).
- GET somente de leitura do readiness da API pública respondeu `health=UP`; isso não identifica commit, bucket ou acesso OCI.
- Vercel mostrou ERP e Site-Loja como `READY` em deployment `production`, mas o deployment ERP mais recente tem `source=cli` e metadados Git vazios. O Site-Loja tem SSO nos deployments. Nenhum deployment foi criado/promovido nesta tarefa.

## Estado de infraestrutura e release

Não há OCI CLI ou sessão de administração OCI acessível neste ambiente. O teste exige bucket isolado `novexa-image-test-*`, IAM/Instance Principal, IMDS do container e saída HTTPS OCI; nenhum desses elementos foi alterado ou comprovado. Também não há acesso autorizado ao backup atual do PostgreSQL. A migration V80 **não foi aplicada**.

O ramo `integration/pos-release-0.2.0` tem alterações locais não commitadas e representa composição V78; o commit local de composição `d26a5c8` contém V78 e não contém V79. O backend produtivo atual não foi identificado por digest/schema, então o estado de V79 no banco não está comprovado. Não aplicar V80 até confirmar como V79 entra na composição, para não antecipar uma migration de versão superior. O procedimento do projeto exige baseline confirmada, backup recente e recuperação validada antes de migration/deploy. Sem esses gates e sem resolver a chamada sem tenant no catálogo, não é seguro integrar nem publicar.

## Parecer

**GO para revisão local do código e testes direcionados. NO-GO para integração/publicação em produção.** Para liberar: provisionar bucket privado de teste e Dynamic Group/policy da VM; habilitar sessão de operação OCI/VM com acesso IMDS/egress para qualificação; identificar a branch/digest e versão Flyway atuais; executar e validar backup/restore antes de V80; compor a chamada do catálogo com IDs autorizados e validar em preview com o Site-Loja. Não migrar nem excluir imagens Supabase existentes.
