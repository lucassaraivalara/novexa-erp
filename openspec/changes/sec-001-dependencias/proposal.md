# Proposal

## Why

A candidata SEC-001 atualizou dependências de produção e desenvolvimento, mas sua validação final deixou um erro em `CatalogoPublicacaoManualTest` e vários testes opt-in de PostgreSQL sem execução. A qualificação precisa separar uma fixture de teste desatualizada de uma regressão, validar as dependências backend em PostgreSQL 17.6 descartável e reconciliar as falhas intermitentes do runner frontend antes da integração.

## What Changes

- Reproduzir o erro Java na base `ab6107d` anterior às atualizações e na candidata `70be933`; alterar somente a fixture de teste se a divergência for comprovadamente preexistente, mantendo as asserções.
- Executar os testes opt-in relevantes usando um PostgreSQL 17.6 isolado, cobrindo autenticação, persistência, transações, estoque, vendas, financeiro e Flyway.
- Reconciliar os três casos frontend que falharam na suíte completa e passaram isoladamente, sem atualizar dependências adicionais.
- Registrar no OpenSpec o risco residual do JJWT e a avaliação futura necessária para Spring Boot 4.

## Capabilities

### New Capabilities

Nenhuma. Esta qualificação não altera comportamento do produto.

### Modified Capabilities

Nenhuma. Sem mudanças de requisitos funcionais; `skip_specs: true` registra a natureza exclusiva de verificação, teste e documentação desta change.

## Impact

- Teste unitário backend `CatalogoPublicacaoManualTest`, somente se a reprodução nas duas bases comprovar stub desatualizado.
- Testes de integração Java já existentes com propriedades PostgreSQL opt-in.
- Artefatos OpenSpec desta change para decisões, evidências e riscos residuais.
- Sem alteração de APIs, migrations, regras de negócio, dados produtivos ou publicação.
