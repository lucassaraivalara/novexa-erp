# Proposal

## Why

Na versão 0.3.1, a correspondência de palavras no nome ou na categoria cria `CLASSIFICACAO_PENDENTE` e bloqueia produtos sem comprovar que sejam proibidos. O proprietário relata revisão ADMIN, justificativa mínima e confirmação para esses produtos; a correção remove essa triagem textual e retorna a publicação ao conjunto de critérios operacionais vigentes.

## What Changes

- Remover a heurística de palavras-chave e a revisão interna de classificação do fluxo de publicação.
- Remover modal, justificativa, confirmação adicional, endpoint e exigência de perfil ADMIN específicos dessa revisão.
- Manter os critérios existentes de produto ativo, simples, preço positivo e loja ativa.
- Manter bloqueio de registros explicitamente classificados como `RESTRITO`, incluindo catálogo e validação da sacola; preservar os campos e auditorias existentes sem alterar dados ou migrations.
- Aplicar bloqueio objetivo, sem consultar nome/categoria, para os NCMs de produtos fumígenos de fumar (`2402*`, `2403.1*`), produtos destinados à inalação sem combustão (`2404.1*`) e dispositivos eletrônicos para fumar (`8543.40.00`), cuja oferta online é vedada pelas normas sanitárias brasileiras.
- Manter a ação de publicação explícita e preservar integralmente filtros, indicadores e avisos introduzidos na 0.3.1.
- Não alterar o Site-Loja, não inferir restrição pelo texto e não tratar NCM ausente ou diferente dos códigos cobertos como certificação de legalidade.

## Capabilities

### New Capabilities
- `publicacao-loja-virtual`: publicação explícita por loja, com elegibilidade baseada nas regras operacionais e sem inferência de restrição por nome/categoria.

### Modified Capabilities

Nenhuma especificação permanente existe ainda em `openspec/specs/`; a definição base permanece numa change OpenSpec ativa. Esta change registra o delta da TASK-UX-13.2.1 sem sincronizar uma especificação parcial.

## Impact

- Backend Novexa: serviço de elegibilidade/publicação, controller e DTOs da revisão; catálogo e sacola continuam usando a elegibilidade compartilhada.
- Frontend Novexa: tela Minha Loja Virtual, tipos e client, preservando os filtros do hotfix 0.3.1.
- Testes direcionados de publicação, catálogo, sacola e interface.
- Sem migration, alteração de configuração, alteração do Site-Loja ou acesso a produção.
