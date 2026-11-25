# Design

## Context

A explora??o confirmou `UsuarioService` com BCrypt e `invalidarTokens()`, `JwtAuthenticationFilter` verificando `versaoToken` e redefini??o administrativa restrita a ADMIN/empresa. A V32 define CPF normalizado ?nico globalmente; a V43 define e-mail ?nico somente por empresa. E-mail n?o tem confirma??o de propriedade. O bot?o do login est? desabilitado e n?o h? infraestrutura de recupera??o/envio. Ver motiva??o em `proposal.md` e comportamento em `specs/recuperacao-senha/spec.md`.

## Goals / Non-Goals

**Goals:** Fase 1 local completa, extens?o m?nima dos servi?os existentes, tokens persistentes e concorr?ncia segura; Fase 2 futura claramente condicionada.

**Non-Goals:** mudar login para e-mail, selecionar empresa na recupera??o, trocar JWT, criar outro cadastro de identidades, reescrever senhas antigas, integrar provedor ou publicar na Fase 1.

## Decisions

- **Identidade:** consultar o par CPF + e-mail normalizados, verificar cardinalidade e elegibilidade e obter a empresa do registro encontrado. N?o reutilizar a consulta de login com `LIMIT 1` para resolver ambiguidades. Mesmo e-mail em empresas diferentes n?o cria sele??o se o CPF identifica o usu?rio. Nunca aceitar `empresaId` do cliente como autoridade.
- **Token:** 32 bytes de aleatoriedade criptogr?fica, codificados em URL; persistir SHA-256 com unicidade, usu?rio/empresa, emiss?o, expira??o e consumo/revoga??o. Registrar vers?o de acesso e digest do e-mail de destino para rejeitar contexto alterado. Preferir token opaco a JWT de recupera??o para facilitar revoga??o e uso ?nico.
- **Atomicidade:** serializar emiss?o/consumo no usu?rio, com ordem de locks consistente e verifica??o do token dentro da transa??o. Nova emiss?o revoga anteriores; consumo grava senha, revoga??o e invalida??o das sess?es atomicamente. Reaproveitar codifica??o BCrypt e invalida??o existentes; evitar bloqueio de todos os usu?rios da empresa para uma solicita??o p?blica. A V64 encerra links tamb?m por triggers de altera??o do contexto de usu?rio/situa??o da empresa, impedindo reutiliza??o ap?s restaurar o cadastro. A limpeza de expirados ocorre em transa??o anterior aos locks da opera??o.
- **Nova senha:** centralizar valida??o de m?nimo de 15 caracteres (pontos de c?digo), m?ximo de 72 bytes UTF-8, sem truncar/normalizar a senha ou exigir s?mbolos. Aplicar em todos os fluxos de defini??o; edi??o sem troca de senha e login legado permanecem v?lidos. Esse detalhamento ? proposta para aprova??o, n?o pol?tica j? implementada.
- **Contratos propostos:** dois POST p?blicos espec?ficos para solicitar (CPF + e-mail) e confirmar (token + nova senha), permitidos explicitamente no SecurityConfig apenas sob controle de habilita??o. N?o permitir `/auth/**` indiscriminadamente. Cliente HTTP p?blico n?o envia JWT antigo; preservar tratamento atual dos demais endpoints.
- **Enumera??o e abuso:** mensagem/status gen?ricos para solicita??es processadas, sem e-mail mascarado ou empresa. Separar entrega do tempo de resposta; testar diferen?as de tempo, sem tratar um atraso fixo como prote??o suficiente. Limites iniciais configur?veis: intervalo de 60 s e 5 solicita??es/h por CPF, 20/h por IP; confirma??o 10/min por IP e 5 por token. Aplicar tamb?m a identificadores inexistentes, sem bloquear login. Usar chaves HMAC para identificadores nos contadores, expira??o, tamanho limitado e limpeza; persistir contadores em PostgreSQL para n?o reiniciar a prote??o a cada restart, sem Redis. Validar cabe?alhos de IP somente de proxies confi?veis. Ajustes ap?s medi??o local n?o devem enfraquecer o contrato de prote??o.
- **Envio:** interface pequena de entrega, simulador em mem?ria restrito ao perfil local e testes, com acesso local fora da API p?blica e sem imprimir links em logs gerais. A Fase 1 permite leitura do link por ferramenta local de desenvolvimento vinculada a loopback, explicitamente indispon?vel em produ??o. Entrega ocorre somente ap?s commit da emiss?o; falha n?o altera a resposta p?blica nem concede acesso. N?o adicionar SMTP/SDK real nesta fase.
- **Link e frontend:** URL base configurada; nunca derivada de `Host`. Tela de solicita??o CPF + e-mail, feedback gen?rico e tela de nova senha com confirma??o. Preferir token em fragmento, removido do endere?o ao carregamento e enviado no corpo do POST, evitando logs de query/referrer; n?o persistir em localStorage nem expor a analytics. Validar comportamento no navegador. N?o autenticar automaticamente ap?s sucesso.
- **Ambientes/fases:** habilita??o p?blica desativada por padr?o, com backend como autoridade. Perfil produtivo recusa o simulador mesmo se flag estiver ligada; Fase 1 n?o fornece adaptador produtivo qualificado. A Fase 2 exige adaptador real, configura??o validada e autoriza??o pr?pria; ocultar/desabilitar o acesso no frontend n?o substitui o bloqueio dos dois POST.

## Risks / Trade-offs

- [E-mail incorreto ou compartilhado] ? permitir autoatendimento apenas com correspond?ncia exata; manter redefini??o administrativa existente, sem afirmar verifica??o de propriedade pr?via. Orientar revis?o dos cadastros antes da ativa??o real.
- [Solicita??es maliciosas invalidarem links] ? emiss?es recusadas por limite n?o revogam o token vigente; limites por CPF impedem contorno por altern?ncia de e-mail.
- [Concorr?ncia ou resposta perdida] ? uso ?nico transacional; ap?s sucesso, repeti??o n?o troca senha novamente. Link expirado/usado recebe orienta??o gen?rica para solicitar outro.
- [Custo/retens?o de registros an?nimos] ? ?ndices por hash/validade, limpeza em lotes limitados e contadores com prazo, sem carregar usu?rios/empresas completos ou logomarcas nas respostas.
- [Entrega real falhar ap?s commit] ? token expira e reemiss?o segue limites; na Fase 2 qualificar retry e observabilidade, sem persistir tokens brutos em filas/logs desprotegidos.

## Migration Plan

Na implementa??o, reservar vers?o incremental dispon?vel para tokens e contadores, sem alterar V32/V43 ou outras migrations aplicadas. Validar em PostgreSQL descart?vel equivalente, com dados sint?ticos e registros legados. Nenhum backfill de senha/e-mail ou envio em massa. Fase 1 permanece local; futura publica??o exige backup/recupera??o e preserva??o do schema, com conten??o por desativa??o do recurso, sem rollback destrutivo.

## Open Questions

Somente para a Fase 2: provedor, dom?nio/remetente, DNS exigido, limites contratados e tratamento de entrega. Essas escolhas n?o bloqueiam nem autorizam integra??o externa na Fase 1.
