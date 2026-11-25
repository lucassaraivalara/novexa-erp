# Proposal

## Why

O login ainda n?o oferece recupera??o por e-mail. Preparar um fluxo seguro permite recuperar acesso sem depender exclusivamente do ADMIN, preservando a identidade multiempresa e a revoga??o de sess?es existente.

## What Changes

- Fase 1: solicita??o por CPF + e-mail, redefini??o por token de 30 minutos, uso ?nico, prote??o contra abuso e envio simulado exclusivamente local.
- Reutilizar BCrypt, vers?o de revoga??o de JWT e recupera??o administrativa existente; aplicar pol?tica consistente nas novas defini??es de senha, sem invalidar senhas legadas no login.
- Preparar envio desacoplado e bloqueio de recupera??o p?blica em produ??o, inclusive quando configurada indevidamente com simulador.
- Fase 2 futura: qualificar dom?nio, DNS, remetente e adaptador real antes da ativa??o produtiva, mediante autoriza??o pr?pria.

## Capabilities

### New Capabilities

- `recuperacao-senha`: recupera??o segura de acesso por CPF e e-mail, pol?tica de novas senhas e controle de ativa??o por ambiente.

### Modified Capabilities

Nenhuma especifica??o existente. O invent?rio atual est? vazio.

## Impact

- Futuras altera??es em autentica??o, servi?o/reposit?rio de usu?rios, rotas p?blicas de login e configura??es de ambiente; persist?ncia incremental de tokens e controles de abuso.
- Preservar o contrato de login, JWT de sess?o, permiss?es e isolamento por empresa. A Fase 1 n?o integra provedor, n?o instala infraestrutura externa nem ativa produ??o.
- Refer?ncias arquiteturais: `docs/architecture/SYSTEM_CONTEXT.md`, `arquitetura.md` e `frontend.md`; sem duplicar sua documenta??o.
