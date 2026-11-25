# Spec Delta

## Purpose

Permitir a recupera??o segura do acesso por CPF e e-mail, com prote??o da identidade multiempresa e ativa??o controlada por ambiente.

## ADDED Requirements

### Requirement: Identifica??o sem exposi??o de contas
O sistema SHALL resolver o par CPF normalizado e e-mail normalizado para exatamente um usu?rio eleg?vel e sua empresa persistida, sem solicitar sele??o de empresa ou revelar correspond?ncias.

#### Scenario: Correspond?ncia eleg?vel
- **WHEN** CPF e e-mail correspondem a exatamente um usu?rio ativo com empresa ativa
- **THEN** a recupera??o ? vinculada exclusivamente a esse usu?rio e empresa e o link ? destinado ao e-mail cadastrado

#### Scenario: Correspond?ncia ausente ou amb?gua
- **WHEN** o par n?o corresponde, ? amb?guo, n?o possui e-mail v?lido ou pertence a usu?rio/empresa inativo
- **THEN** nenhum token utiliz?vel ? emitido e a resposta possui o mesmo status e mensagem da solicita??o eleg?vel, sem revelar e-mail, empresa ou exist?ncia de conta

### Requirement: Token tempor?rio e de uso ?nico
O sistema SHALL emitir token imprevis?vel com validade de 30 minutos, persistir somente seu hash e invalidar o token anterior ao aceitar nova solicita??o eleg?vel. Tokens e links completos SHALL permanecer fora de respostas p?blicas, logs e telemetria.

#### Scenario: Nova solicita??o aceita
- **WHEN** uma nova solicita??o eleg?vel passa pelos controles de abuso
- **THEN** o token anterior deixa de funcionar e apenas o novo token pode ser utilizado

#### Scenario: Token inv?lido
- **WHEN** um token expirado, consumido, revogado ou desconhecido ? apresentado
- **THEN** a senha permanece intacta e a interface orienta solicitar outro link sem expor dados da conta

### Requirement: Redefini??o at?mica e revoga??o
O sistema SHALL consumir o token e atualizar a senha com BCrypt na mesma transa??o, revogando as sess?es e os demais tokens de recupera??o. Mudan?a de e-mail ou estado de acesso SHALL impedir uso de tokens emitidos sob o contexto anterior.

#### Scenario: Confirma??es simult?neas
- **WHEN** duas requisi??es tentam consumir o mesmo token
- **THEN** somente uma redefine a senha e qualquer falha transacional desfaz tanto a troca quanto o consumo

#### Scenario: Redefini??o conclu?da
- **WHEN** uma redefini??o v?lida ? confirmada
- **THEN** os JWT anteriores s?o rejeitados e a pessoa retorna ao login, sem autentica??o autom?tica

### Requirement: Pol?tica consistente de novas senhas
O sistema SHALL exigir ao menos 15 caracteres e no m?ximo 72 bytes UTF-8 nas novas defini??es de senha, sem truncamento silencioso ou composi??o obrigat?ria de s?mbolos. A regra SHALL valer igualmente para cadastro, redefini??o administrativa e recupera??o, preservando autentica??o de senhas legadas.

#### Scenario: Nova senha fora da pol?tica
- **WHEN** uma nova senha viola os limites
- **THEN** a interface explica o requisito e o backend rejeita a altera??o sem consumir o token

#### Scenario: Compatibilidade e recupera??o administrativa
- **WHEN** um usu?rio utiliza senha legada no login ou um ADMIN recupera uma conta sem e-mail v?lido
- **THEN** o login mant?m seu comportamento atual e a redefini??o administrativa mant?m suas permiss?es e isolamento, aplicando a pol?tica somente ? nova senha

### Requirement: Prote??o contra abuso e enumera??o
O sistema SHALL limitar solicita??es e confirma??es por origem e identificador, independentemente de a conta existir, com armazenamento limitado e sem bloqueio do login por solicita??es de recupera??o. O fluxo SHALL evitar diferen?as observ?veis de resposta e tempo causadas pela exist?ncia da conta ou envio.

#### Scenario: Tentativas excessivas
- **WHEN** a frequ?ncia excede os limites configurados
- **THEN** novas emiss?es ou tentativas s?o limitadas com resposta n?o reveladora e sem invalidar tokens v?lidos por solicita??es recusadas

### Requirement: Envio desacoplado e simula??o local
O sistema SHALL separar o envio das regras de recupera??o e permitir simula??o apenas em ambiente local, sem envio externo. O simulador SHALL ser inacess?vel por API p?blica e imposs?vel de ativar em produ??o.

#### Scenario: Valida??o local completa
- **WHEN** o fluxo ? executado com dados sint?ticos e adaptador local
- **THEN** o link pode ser obtido por mecanismo restrito ao desenvolvimento local e utilizado at? a redefini??o, sem dom?nio, DNS ou provedor externo

### Requirement: Ativa??o produtiva controlada
O sistema SHALL manter solicita??o e confirma??o p?blicas desativadas por padr?o em produ??o at? configura??o e valida??o do envio real. A interface SHALL refletir essa disponibilidade e preservar o login existente.

#### Scenario: Produ??o sem envio qualificado
- **WHEN** a Fase 1 ? executada sob perfil produtivo ou sem configura??o real qualificada
- **THEN** nenhum token ? emitido ou consumido e nenhum envio ? tentado, mesmo com chamada direta ? API ou flag de habilita??o indevida

#### Scenario: Futura ativa??o da Fase 2
- **WHEN** dom?nio HTTPS, DNS, remetente e provedor forem qualificados e houver autoriza??o de ativa??o
- **THEN** o mesmo fluxo pode usar o adaptador real, com limites de envio, falhas e entrega validados antes da libera??o
