# Tasks

## 1. Decisão central e transição

- [x] 1.1 Ajustar o serviço compartilhado para decisão contextual: restrição estruturada prevalece; `PERMITIDO` continua explícito; `AUTOMATICA` sem vínculo ativo é indeterminado, e vínculo ativo/ação de publicar representam autorização operacional sem reclassificar produto.
- [x] 1.2 Cobrir estados, NCM/sem NCM, termos ambíguos, `RESTRITO` histórico, publicação individual/lote e ausência de conversão ou publicação em massa.

## 2. Publicação e administração

- [x] 2.1 Remover a confirmação/classificação separada da UI e rota administrativa; preservar a ação normal Publicar, o vínculo e sua auditoria existente.
- [x] 2.2 Manter filtros, indicadores e DTOs administrativos coerentes: vínculos ativos publicados, produtos não publicados com estado base, e filtro Publicáveis baseado no resultado da ação solicitada.
- [x] 2.3 Permitir despublicação em qualquer estado; republicação deve ser nova ação explícita.

## 3. Contrato público e sacola

- [x] 3.1 Catálogo consulta decisão contextual do vínculo ativo, preserva ETag/invalidação e omite restrições ou vínculos inativos.
- [x] 3.2 Sacola reutiliza a decisão para vínculo ativo e retorna `PRODUTO_NAO_PUBLICADO`, `PRODUTO_RESTRITO` ou `ELEGIBILIDADE_INDETERMINADA` coerentes, sem alterar regras de preço/estoque.
- [x] 3.3 Validar regressões em testes backend direcionados, build frontend, TypeScript, lint e OpenSpec strict.

## 4. Qualificação de ambientes e integração

- [ ] 4.1 Validar Flyway V83/checksum `1768329388`, inicialização, persistência e cenários críticos em PostgreSQL 17.6 isolado; não usar H2 como substituto.
  - Pendente: Docker Desktop não expõe o pipe do daemon e WSL retorna `E_ACCESSDENIED`; o ambiente local encontrado contém PostgreSQL 18. A validação H2 foi registrada somente como evidência direcionada, nunca como substituto.
- [x] 4.2 Executar a suíte oficial do ErpCatalogProvider e publicação/sacola do checkout Gemini em cópia temporária gravável, mantendo seu repositório intacto; provar modo `ERP_AUTHORITATIVE` sem fallback para estados explícitos.
- [x] 4.3 Revisar diff e estado Git, registrar evidências/impacto legado, confirmar ausência de migrations e preparar commit local para homologação, sem push ou deploy.
