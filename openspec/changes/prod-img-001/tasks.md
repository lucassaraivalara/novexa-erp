## 1. Persistência e compatibilidade

- [x] 1.1 Inspecionar constraints atuais de Produto, fila V80 e permissões; fechar DDL candidata V86 sem alterar migrations publicadas.
- [x] 1.2 Implementar relação, backfill idempotente e integridade de tenant/posição/limite; sincronizar projeção legada.
- [x] 1.3 Cobrir rollback de aplicação sobre schema novo, escritores legados, referência da limpeza e reconciliação sem remover objetos; registrar que binário antigo pode divergir e exige suspensão de escritas/limpeza e reconciliação antes da retomada.

## 2. API e consistência

- [x] 2.1 Implementar consulta e mutações individuais (incluir, substituir, promover, ordenar, remover), limite sob concorrência e autorização antes do processamento.
- [x] 2.2 Integrar WebP, Object Storage configurado, compensação/limpeza existente e invalidação após commit; preservar imagens válidas em falhas parciais. Testes de armazenamento são sintéticos; OCI real permanece sem qualificação.
- [x] 2.3 Testar contratos antigos, isolamento entre empresas, produtos inativos, duplicação, Kit/Combo, múltiplas lojas e fila de limpeza.

## 3. Contrato público (ERP)

- [x] 3.1 Implementar consulta sob demanda por loja e `productRef`, paridade de publicação/elegibilidade e ausência de complementares nas listagens.
- [x] 3.2 Estabilizar DTO, ordenação, sem-imagens, erros, ETag/cache, expiração e exemplos sintéticos; testar autorização e atualização até dois minutos.
- [x] 3.3 Declarar CONTRACT READY com base, endpoint, testes e limitações para iniciar SITE-IMG-001 em repositório próprio; ver [contrato](../../../docs/architecture/contrato-publico-galeria-imagens.md).

## 4. Interface do cadastro

- [x] 4.1 Implementar componente/serviço da galeria na área atual de imagens, sem refatorar o formulário nem perder estado de outros campos.
- [x] 4.2 Cobrir inclusão, preview, substituição/remoção individual, principal, ordem, limite, progresso e retry apenas de falhas.
- [x] 4.3 Verificar teclado, desktop/mobile 390/1366 px, tema claro/escuro e erros acessíveis.

## 5. Qualificação local e entrega

- [x] 5.1 Aplicar migration candidata em PostgreSQL 17.6 isolado; testar backfill/reexecução/rollback de aplicação e concorrência. Não tocar produção.
- [x] 5.2 Executar testes backend/frontend e Playwright pertinentes; registrar se OCI real isolado não estiver disponível e não chamar simulação de teste Oracle.
- [x] 5.3 Comparar requisições e carregamento antes/depois; registrar capturas e evidências sintéticas de ambiente/credenciais sem segredos em [medição UI](../../../docs/audits/prod-img-001-medicao-ui.md).
- [x] 5.4 Atualizar documentação ERP e notas PROD-IMG-001/SITE-IMG-001 após CONTRACT READY; registrar revogação pendente, base, migration, limitações e GO/NO-GO. Instruções consultadas na branch remota do ERP docs/novexa-brain-kb003 (babc5358); Vault atualizado no checkout local docs/discovery-night-001-loja-imagens (f735c46, origin/main 318f1cd). O arquivo local não rastreado BUG-EST-001 foi preservado.
