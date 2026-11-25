# Tasks

## Encerramento t?cnico da Fase 1 ? 2026-11-08

Implementa??o local conclu?da; os 9/9 itens verific?veis da Fase 1 est?o marcados como conclu?dos. A valida??o manual adicional do Product Owner n?o foi realizada e n?o ? requisito para este encerramento. A Fase 2 permanece pendente da defini??o e qualifica??o de dom?nio/remetente e provedor de e-mail, al?m de autoriza??o pr?pria para integra??o e ativa??o produtiva. Esta change permanece aberta e n?o arquivada.

O checklist implement?vel cobre somente a Fase 1 local. A Fase 2 abaixo ? planejamento futuro e exige provedor/dom?nio definidos e autoriza??o pr?pria; o APPLY da Fase 1 n?o autoriza integra??o externa ou ativa??o produtiva.

## 1. Fase 1 ? Persist?ncia e identidade

- [x] 1.1 Criar migration incremental dispon?vel para tokens e controles de abuso, com ?ndices, v?nculos de empresa e limpeza limitada; verificar Flyway/Hibernate em PostgreSQL descart?vel e preserva??o de usu?rios legados.
- [x] 1.2 Resolver CPF + e-mail sem sele??o amb?gua, com empresa obtida do usu?rio; testar par incorreto, duplicidade defensiva, mesmo e-mail em empresas diferentes, usu?rios/empresas inativos e aus?ncia de e-mail v?lido.

## 2. Fase 1 ? Seguran?a e redefini??o

- [x] 2.1 Implementar emiss?o, hash, expira??o de 30 minutos, substitui??o e consumo transacional; testar concorr?ncia de emiss?o/consumo, uso repetido, expira??o, contexto alterado e rollback real no PostgreSQL descart?vel.
- [x] 2.2 Centralizar pol?tica de novas senhas nos fluxos de cadastro, atualiza??o com senha, redefini??o administrativa e recupera??o; testar Unicode/limites em bytes, senha rejeitada sem consumo do token, BCrypt, revoga??o de JWT e compatibilidade do login legado/permiss?es administrativas.
- [x] 2.3 Implementar endpoints p?blicos espec?ficos, respostas gen?ricas e limites por identificador/IP/token, inclusive inexistentes; verificar enumera??o por conte?do/status/tempo, concorr?ncia dos limites, restart, proxies n?o confi?veis e aus?ncia de dados sens?veis nos logs. Documentar par?metros e limites de reten??o no documento arquitetural respons?vel.

## 3. Fase 1 ? Envio e isolamento de ambientes

- [x] 3.1 Criar interface de envio e adaptador simulado somente local, com leitura de link restrita ao ambiente de desenvolvimento; testar entrega ap?s commit, falha simulada, aus?ncia de envio externo e de token nas respostas/logs. Documentar como validar localmente sem expor o simulador.
- [x] 3.2 Implementar bloqueio por padr?o de solicita??o e confirma??o produtivas e recusa de simulador no perfil prod; testar configura??o ausente, combina??o indevida de perfis/flags e chamadas diretas, preservando login, JWT e rotas protegidas.

## 4. Fase 1 ? Frontend e valida??o integrada local

- [x] 4.1 Reutilizar a tela/padr?es do login para solicita??o CPF + e-mail, nova senha/confirmac?o, feedback gen?rico e disponibilidade por ambiente; testar formul?rios, erro, token inv?lido, retorno ao login e cliente p?blico sem JWT antigo. Verificar desktop/mobile, acessibilidade e aus?ncia de persist?ncia/vazamento do token na URL, storage e analytics.
- [x] 4.2 Executar integra??o navegador ? HTTP ? PostgreSQL descart?vel ? entrega simulada ? redefini??o ? login, incluindo rejei??o das sess?es antigas e recupera??o administrativa de conta sem e-mail; executar build/TypeScript/lint e testes direcionados, registrar evid?ncias concisas e atualizar somente a documenta??o arquitetural afetada.

## Workflow follow-up

- Fase 2 futura: escolher provedor e dom?nio/remetente com o Product Owner; qualificar DNS, HTTPS e credenciais, volume/limites e pol?tica de falhas/entrega, sem migrar identidades ou alterar o contrato de recupera??o.
- Implementar futuramente o adaptador real com testes de envio, falha, retry seguro, privacidade, entrega e consumo; impedir token bruto em persist?ncia auxiliar desprotegida. A conclus?o da Fase 1 n?o comprova esses resultados.
- Ativar produ??o somente ap?s envio real validado, configura??o de seguran?a qualificada, revis?o dos e-mails cadastrais, plano de conten??o por desativa??o e autoriza??o de RELEASE. Dom?nio/provedor e custos permanecem decis?es futuras.
- Manter a change dispon?vel para revis?o do Product Owner; n?o iniciar APPLY, integra??o externa, publica??o ou arquivamento nesta proposta.
