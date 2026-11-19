# Homologação final da Taxa de Entrega

## Registro da aprovação funcional

- Data informada: **18/11/2026**, horário não fornecido.
- Candidata aprovada funcionalmente: `0.1.0-rc.1`, branch `release/0.1.0`, composição identificada pelo manifesto da candidata.
- O Product Owner informou que a Taxa de Entrega ficou conforme esperado e confirmou também a validação de cancelamento e estorno.
- A homologação ocorreu no frontend `http://127.0.0.1:5180`, backend `http://127.0.0.1:18083`, banco de desenvolvimento `novexa_erp` e usuário habitual.
- Evidência: confirmação textual do Product Owner nesta sessão. Não foram fornecidos IDs de venda, horários, capturas ou logs; nenhum desses registros é alegado aqui.
- Esta aprovação é funcional. **Não autoriza deploy produtivo.** A aprovação operacional da publicação permanece pendente.
- A aplicação local usou JAR adaptado de SHA-256 `9c708ffb6fb06a3e107f9d8f3bd5e828c4e25ec2b8cedd5c6654aca2c02149d2`; o JAR qualificado para produção tem SHA-256 `f98bda9fdad04fdc8d1c2d31256d97ef0ff898a6484c4d9faec3c178a8c2c595`. A comparação de entradas encontrou diferenças somente em `application-local.properties` e `LiquidacaoAutomaticaCartaoScheduler.class`. As classes e recursos da Taxa de Entrega coincidem. O JAR local não deve ser publicado.
- A confirmação não detalha individualmente os cenários 1, 3, 4, 5 e 7 abaixo. Os cenários 2 e 6 estão cobertos pelo aceite resumido da funcionalidade e do cancelamento/estorno, sem evidência individual anexada.
- Em 19/11/2026 foi criado, sem alterar os dados de produção, um backup lógico de qualificação pré-V71 e preparado um build estático frontend com a URL pública da API. Isso não altera a aprovação funcional nem autoriza a publicação; detalhes constam no preflight e procedimento.

Verificação em 18/11/2026. A homologação funcional foi aprovada pelo Product Owner; o parecer de publicação permanece NO-GO enquanto faltarem autorização explícita, backup final preservando os arquivos existentes e artefato Vercel de promoção identificado. URL utilizada: http://127.0.0.1:5180. API: http://127.0.0.1:18083, health UP. Foram usados usuários existentes; não foram criados acessos ou dados por este agente.

## Identidade e alcance

Fonte funcional FE/BE: e9f426842ecff3c7962eaff2d9f5bc4f7aca4373; branch release/0.1.0 em 2d13759303e1106e577801da277e0dcf8acf3432. O processo Java 40072 usa o JAR de `target/local-homologacao-build/target`, perfil local e porta 18083. SHA-256: `9c708ffb6fb06a3e107f9d8f3bd5e828c4e25ec2b8cedd5c6654aca2c02149d2`. Comparação binária por entradas com o JAR qualificado remoto: somente `application-local.properties` e `LiquidacaoAutomaticaCartaoScheduler.class` diferem. O scheduler possui ConditionalOnProperty com padrão true; o perfil local embutido define false. Não transportar o JAR adaptado para produção.

Banco de homologação: novexa_erp/public, PostgreSQL 18.6, V71, 73 entradas de history, zero falhas. V54 SQL/DELETE e V64 fora de ordem preservados. Evidência de inicialização de 17/11 registra Flyway validate 72 resolvidas, zero migrations executadas e Hibernate validate PASS; não reiniciei o serviço para repetir o startup. Health atual não prova, isoladamente, nova execução de validate. A Vite responde com API_URL 18083. A homologação exercita dados locais reais de desenvolvimento: ações do PO criarão movimentações; este agente não executou vendas/cancelamentos.

O documento antigo HOMOLOGACAO_0.1.0.md descreve o ambiente sintético anterior. Este roteiro e `local-homologacao-banco-local-2026-11-17.json` descrevem o ambiente atual. A equivalência funcional não elimina diferenças do schema local nem substitui o ensaio isolado de upgrade V63→V71.

## Cenários do Product Owner

Preencher cada observação com ID da venda, empresa, horário e captura sem credenciais. Registrar aprovação da composição e não apenas do número da versão. Utilize somente registros e operações de desenvolvimento que você autorizar.

| Cenário e passos | Resultado esperado | Observado | Evidência | Aprovação |
|---|---|---|---|---|
| 1. Entrar no PDV, selecionar produto/quantidade, manter taxa zero e conferir resumo | Total = subtotal − desconto; nenhum acréscimo; fluxo comum preservado | Não descrito individualmente pelo PO | Sem evidência individual fornecida | Incluído no aceite funcional geral; detalhe pendente |
| 2. Repetir com taxa positiva, por exemplo 2,50, e abrir pagamento | Taxa separada; total = subtotal − desconto + taxa, sem duplicação | PO confirmou a Taxa de Entrega conforme esperado; resultado individual não detalhado | Confirmação textual do PO | Aprovado no aceite funcional resumido |
| 3. Antes de finalizar, trocar taxa de 2,50 para 5,00; reabrir diálogo | Valor anterior substituído; total recalculado uma única vez | Não descrito individualmente pelo PO | Sem evidência individual fornecida | Incluído no aceite funcional geral; detalhe pendente |
| 4. Conferir total, pagamentos e troco; finalizar uma vez | Pagamento corresponde ao total com taxa; troco correto; sem duplicação por repetição | Não descrito individualmente pelo PO | Sem evidência individual fornecida | Incluído no aceite funcional geral; detalhe pendente |
| 5. Consultar a venda faturada na Central e seu detalhe | Taxa e total preservados; pagamentos correspondem ao registrado | Não descrito individualmente pelo PO | Sem evidência individual fornecida | Incluído no aceite funcional geral; detalhe pendente |
| 6. Cancelar a venda de desenvolvimento autorizada e consultar estorno/estoque/caixa | Cancelamento coerente com pagamento original, estoque recomposto uma vez, sem resíduo ou estorno duplicado | PO confirmou validação do cancelamento e estorno; detalhes não fornecidos | Confirmação textual do PO | Aprovado no aceite resumido de cancelamento/estorno |
| 7. Repetir fluxo comum sem taxa, busca/quantidade/desconto e pagamento usual | PDV mantém operação, foco e cálculos anteriores | Não descrito individualmente pelo PO | Sem evidência individual fornecida | Incluído no aceite funcional geral; detalhe pendente |

## Parecer técnico e responsáveis

| Verificação | Resultado | Pendência / responsável |
|---|---|---|
| Serviços locais | APROVADO HTTP 200/UP | PO executar cenários acima |
| Equivalência funcional JAR | APROVADO para Taxa; duas adaptações locais identificadas | Release Manager usar somente imagem/JAR qualificado remoto |
| JAR no caminho target original | REPROVADO: SHA atual 46bddff56afbcef5fdb952917ab8545567fec208808fcfc27246dfb048946698, JAR fino | Não usar esse arquivo; qualificado preservado dentro da imagem remota |
| Imagem candidata | APROVADO: ARM64, image ID e SHA interno conferidos | Repetir identidade no instante do deploy |
| Flyway produtivo | APROVADO em leitura: V63, 62 SQL, zero falhas; todos checksums coincidem com pacote | Release Manager repetir consulta antes de aplicar somente V71 |
| Produção | APROVADO: Vercel READY, SHA 33ef688; Oracle imagem 7ccc3ee…, readiness UP | Sem alteração nesta tarefa |
| Backup | APROVADO integridade: 17/11 17:29 UTC, hash confere; procedimento presente | Operador gerar/verificar backup final antes do deploy; dump 17:29 não tem restore integral comprovado |
| Recuperação | APROVADO no ensaio documentado: restore 06:00 de 17/11 e upgrade V63→V71/Hibernate; imagem V71-aware presente | Não usar backend pré-V71 como rollback após venda com taxa |
| Homologação funcional | APROVADO pelo PO em 18/11/2026 | Confirmação textual; detalhes individuais limitados conforme seção de aprovação |
| Publicação | NO-GO | Falta autorização explícita; backup final sem pruning; gerar/identificar o artefato Vercel da candidata |

Evidências novas: `evidence-release010-final/production-readonly.txt` e `artifact-comparison.json`. Evidências históricas de recuperação, concorrência (5), tenant (2), FE (49) e backend estão na release em `docs/deploy/evidence-release-0.1.0/`. Não foram repetidos testes gerais. O preflight genérico da branch integrada não foi incorporado: exige outro formato de metadados de JAR e não reconhece automaticamente a revisão OCI de empacotamento distinta da fonte funcional. Foram usados hashes, conteúdo dos JARs, histórico real e manifesto específicos desta candidata.
