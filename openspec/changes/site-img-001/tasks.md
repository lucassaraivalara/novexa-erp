## 1. Contrato produtor ERP

- [x] 1.1 Consumir o endpoint, DTO e testes de elegibilidade/tenant da PROD-IMG-001 pelo contrato público estável.
- [x] 1.2 Registrar o marco CONTRACT READY e referenciar endpoint, exemplos, cache, expiração e compatibilidade.

## 2. Consumidor Site-Loja (repositório/tarefa próprios)

- [x] 2.1 Implementar consulta sob demanda no detalhe sem mudar o catálogo/cards; branch local `release/0.5.0`, commit `773fe4b` do repositório Site-Loja.
- [x] 2.2 Tratar ausência, timeout, fallback, URLs expiradas, cache por loja/produto e navegação no detalhe.
- [x] 2.3 Validar desktop e viewport móvel 390 px, controles de teclado, ausência de overflow e consulta somente ao abrir o detalhe; provider 3/3 e Playwright 4/4 com mocks sintéticos.
