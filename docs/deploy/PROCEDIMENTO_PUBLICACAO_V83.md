# Publicação V83 — Procedimento Controlado e Recuperação (Kit/Combo na Edição)

**Estado:** Procedimento pronto para janela autorizada; **não executado**. Nenhuma alteração em produção, push, merge ou deploy foi realizada.

- **Branch / Commit funcional:** `hotfix/produto-kit-combo-edicao` / `220583fe5115ea798915d5b29a774b948ce91d3d`
- **Commit de manifesto:** `2b30a118f0789c0cc6c74a4ec0362b5ff4a86348`
- **Imagem ARM64 candidata:** `novexa-api:kit-combo-v83-220583fe` (`sha256:2f352021534c54d625d02c784c76f206fa0a70a8ff8ceb90c7dfcd3e6f1a160b`)
- **Override Compose:** [compose.release-v83.yml](../../backend/novexa-api/compose.release-v83.yml) (`SPRING_FLYWAY_TARGET: "83"`)
- **Manifesto de artefatos e hashes:** [MANIFESTO_CANDIDATA_V83_KIT_COMBO.md](MANIFESTO_CANDIDATA_V83_KIT_COMBO.md)

---

## 1. Preflight e Conferência de Baseline (Obrigatórios antes da janela)

1. **Conferir estado produtivo atual (somente leitura):**
   - Container `novexa-api` ativo na VM ARM64 com imagem `novexa-api:postgres-audit-v82-4e21908` (`sha256:0d66d3cbb0706cdfbf8c221ebd86150b917d50281424ee7c7c15d32a5940e284`), saudável, sem reinícios recentes.
   - Histórico Flyway do banco produtivo em **V82** (74 migrations aplicadas até `82`, checksum `663722805`, nenhuma falha; `V54` e `V64–V70` ausentes).
2. **Conferir Git e `HEAD` remoto:**
   - Validar `origin/main` e `release/0.2.0-v82` em `ce74133dacef2cc3b2614a586c2dd82d0264d891` antes de integrar `hotfix/produto-kit-combo-edicao` (`0 behind`, sem conflito de migration V83).
   - Registrar SHA do frontend ERP em produção (`dpl_*` / alias `https://novexa-erp.vercel.app`) para eventual rollback.
3. **Backup PostgreSQL verificado e restauração em clone isolado:**
   - Executar imediatamente antes da janela: `sudo -n /usr/local/sbin/novexa-postgres-backup --no-prune` (preservar dumps/sidecars anteriores; confirmar log `retencao=disabled removidos=0` e SHA-256).
   - Validar `pg_restore --list` e restaurar em PostgreSQL 17.6 isolado com `--exit-on-error --single-transaction`.
   - Confirmar integridade V82 no clone e testar aplicação controlada até **V83** antes de prosseguir em produção.

---

## 2. Critérios de Interrupção Imediata (Stop-the-Line)

Interromper antes de aplicar qualquer mudança em produção caso ocorra:
- Divergência entre o container/schema em produção e o baseline esperado (`4e21908` / Flyway V82) ou `HEAD` remoto divergente sem reconciliação.
- Falha na criação do backup, divergência de SHA-256 ou erro no restore/teste isolado.
- Falha ou lock timeout (`lock_timeout = '5s'`) na execução transacional da `V83__flexibilizacao_conversao_kit_combo.sql` (nunca executar `flyway repair`, `outOfOrder` ou SQL manual fora de transação para forçar avanço).
- Readiness (`/actuator/health/readiness`) ou liveness (`/actuator/health/liveness`) diferente de HTTP 200 após startup, reinícios em loop ou erro crítico nos logs.

---

## 3. Sequência Exata de Publicação Controlada (Ordem Obrigatória: Backend → Frontend)

### Etapa 1 — Compatibilidade durante a transição e upload da imagem
- Transferir/carregar a imagem ARM64 exata `novexa-api:kit-combo-v83-220583fe` (`sha256:2f352021534c54d625d02c784c76f206fa0a70a8ff8ceb90c7dfcd3e6f1a160b`) para a VM Oracle ARM64 **sem rebuild no servidor** e conferir o ID via `docker image inspect`.
- **Ordem obrigatória:** publicar o **backend V83 antes** do frontend ERP na Vercel.
  - Motivo de transição: enquanto o backend estiver em V83 e o frontend ainda na versão V82, o ERP continua operando normalmente sem inconsistência (o switch `Kit/Combo` apenas permanece desabilitado na UI antiga até a troca na Vercel). Caso o frontend novo fosse publicado antes do backend V83, o usuário veria o switch habilitado e receberia rejeição HTTP ao salvar a conversão e 404 em `GET /produtos/{id}/conversao-kit`.

### Etapa 2 — Aplicação da migration V83 e subida do backend ARM64
1. Validar a composição Compose sem imprimir segredos: `docker compose <arquivos-vigentes> -f compose.release-v83.yml config -q`.
2. Subir apenas o serviço `novexa-api` sem recriar Nginx ou outros serviços:
   `docker compose <arquivos-vigentes> -f compose.release-v83.yml up -d --no-build --no-deps novexa-api`.
3. Verificar nos logs estruturados:
   - `Migrating schema ... to version "83 - flexibilizacao conversao kit combo"` e conclusão sem erro (`75` migrations no histórico, `V83` checksum `1768329388`).
   - `Initialized JPA EntityManagerFactory` (Hibernate `ddl-auto=validate` aprovado).
   - `Started NovexaApiApplication` e `Horário oficial Novexa: America/Sao_Paulo`.
4. Confirmar HTTP 200 local e via HTTPS/Nginx para `/actuator/health/liveness` e `/actuator/health/readiness`, sem alterar Nginx nem `CORS_ALLOWED_ORIGINS`.

### Etapa 3 — Publicação do frontend ERP na Vercel
1. Após confirmação de saúde do backend V83, promover o deployment de produção da Vercel a partir do código aprovado (`hotfix/produto-kit-combo-edicao` integrado na base autorizada).
2. Preservar o deployment anterior READY na Vercel para rollback imediato. Não alterar `Site-Loja` (fora de escopo).

---

## 4. Smoke Pós-Publicação (Dados Sintéticos Autorizados)

Em empresa/usuário sintéticos autorizados para a janela (sem alterar produtos, saldos ou pedidos reais de clientes):
1. Criar produto simples sintético com entrada/movimentação e saldo físico positivo.
2. Abrir edição → aba **Kit/Combo** → ativar `Produto composto (Kit/Combo)` → validar exibição das orientações contextuais (saldo residual e histórico) e diálogo de confirmação → adicionar componente → salvar → reabrir o cadastro confirmando ID, código interno e composição v1 persistidos.
3. Confirmar `GET /produtos` / tela **Estoque → Saldo** exibindo disponibilidade virtual separada de `Saldo físico residual`, e validar venda do kit consumindo componente + regularização auditada do saldo residual.
4. Confirmar tentativa de conversão de produto que já é componente de outro Kit retornando bloqueio específico de kit aninhado (HTTP 409) e preservação integral caso a composição falhe.
5. Remover/inativar apenas os registros sintéticos de fumaça ao final, se aplicável ao procedimento da empresa sintética.

---

## 5. Estratégia de Recuperação e Limitações do Retorno à V82

1. **Falha antes ou durante a V83:** como `V83` executa em transação com `lock_timeout = '5s'`, falha de lock/DDL reverte a transação automaticamente deixando o banco intacto em V82; manter imagem `novexa-api:postgres-audit-v82-4e21908` e abortar publicação para investigação.
2. **Falha funcional no frontend após deploy:** reverter primeiro o deployment Vercel para a revisão anterior preservada (o backend V83 permanece 100% retrocompatível com o frontend anterior).
3. **Rollback emergencial do backend para V82 (`novexa-api:postgres-audit-v82-4e21908`) após `V83` já aplicada:**
   - **Não restaurar backup produtivo automaticamente** caso já existam novas operações gravadas após a publicação; **priorizar correção progressiva (forward-fix)** para preservar todos os dados e histórico transacional.
   - Caso seja imprescindível voltar o binário para `novexa-api:postgres-audit-v82-4e21908` mantendo a `V83` aplicada no banco:
     - **Flyway e Hibernate compatíveis:** validado em PostgreSQL 17.6 com Flyway 11.7.2 (`target=82`, `validateOnMigrate=true`) — a V82 inicia normalmente ignorando a `V83` futura aplicada e passa Hibernate `validate` (pois `V83` apenas removeu `ck_composto_sem_saldo`, sem alterar colunas).
     - **Limitações operacionais explícitas da V82 caso algum produto já tenha sido convertido em V83 com saldo físico residual (`composto = true` e `estoque_atual != 0`):**
       - Leitura, PDV, cálculo de disponibilidade virtual, edição de kit já convertido, vendas de kit e cancelamentos históricos (`reverterSaidaVenda` / `reverterEntradaCompra`) **continuam funcionando** sem erro de constraint e sem corromper `estoque_atual`.
       - Novas conversões `simples → Kit/Combo`, regularização manual do saldo residual (`AJUSTE` para `0` / `SAIDA` manual no kit) e devoluções de vendas pré-conversão desses itens **voltam a ficar bloqueadas com HTTP 409** na V82 até a publicação de um forward-fix compatível com V83.
       - Não recriar `ck_composto_sem_saldo` nem executar downgrade/restore automático enquanto houver kits convertidos com `estoque_atual != 0`.
4. **Encerramento após publicação confirmada:** arquivar a change OpenSpec `fix-kit-combo-existing-product` e atualizar [producao.md](producao.md) e [CURRENT_STATE.md](../architecture/CURRENT_STATE.md) com os identificadores efetivos da janela.
