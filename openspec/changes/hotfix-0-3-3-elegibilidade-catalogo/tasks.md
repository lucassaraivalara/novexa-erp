# Tasks

## 1. Decisão central de elegibilidade

- [x] 1.1 Estender a decisão compartilhada para produzir `APPROVED`, `RESTRICTED` ou `INDETERMINATE`, preservando motivos e avisos operacionais; cobrir cada estado, NCM, texto ambíguo e classificação histórica em testes unitários.
- [x] 1.2 Reutilizar o estado no resumo/listagem administrativa e na publicação individual/em lote; provar por testes que resultados não aprovados não têm sucesso e que elegibilidade não altera saldo/estoque.

## 2. Declaração explícita no ERP

- [x] 2.1 Criar operação autenticada que muda somente `AUTOMATICA` para `PERMITIDO`, com mesmo escopo de permissão da publicação, lock multiempresa, auditoria, metadados existentes e invalidação pós-commit; testar rejeição de `RESTRITO`/NCM coberto e ausência de publicação automática.
- [x] 2.2 Integrar uma ação individual e sem modal à tela Minha Loja Virtual para resolver apenas `INDETERMINATE`; testar que não exige ADMIN/justificativa, preserva busca/filtros da 0.3.2 e não publica produto despublicado.

## 3. Contrato público e sacola

- [x] 3.1 Expor `elegibilidadeOnline` e razão estável nos DTOs administrativos/públicos; catalogar apenas vínculos publicados e aprovados, preservando isolamento, ETag e campos existentes; testar o JSON e o filtro.
- [x] 3.2 Fazer a validação da sacola usar o mesmo resultado e retornar `PRODUTO_RESTRITO` ou `ELEGIBILIDADE_INDETERMINADA` com o estado explícito; validar produto aprovado, restrito, indeterminado, despublicado, preço e estoque.

## 4. Qualificação e documentação

- [x] 4.1 Executar a qualificação PostgreSQL 17.6/V83 se a instância isolada estiver disponível; não havia PostgreSQL 17.6 nem Docker, a indisponibilidade foi registrada e os testes direcionados disponíveis passaram em H2 sintético, sem produção.
- [x] 4.2 Validar o contrato com o ErpCatalogProvider real do checkout Gemini executado em memória, sem gravar no repositório externo; provar que o ID APPROVED aparece, os estados RESTRICTED/INDETERMINATE são filtrados e fallbackEvaluatedCount=0; documentar compatibilidade, motivo, integração e limites. A suíte Vite externa não foi executada porque tentou escrever um cache dentro do checkout protegido (EPERM).
- [x] 4.3 Executar build, TypeScript, lint, testes direcionados e `openspec validate hotfix-0-3-3-elegibilidade-catalogo --strict`; revisar diff, estado Git, V83, worktrees e evidências antes de registrar a candidata local.

## Estado dos gates (2026-12-08)

- Backend: 53 testes direcionados passaram em H2 sintético, sem Flyway; build/compilação passou.
- Frontend: npm run build, lint dos três arquivos fonte e 29 testes Playwright de Minha Loja Virtual passaram.
- Integração: ErpCatalogProvider real, carregado em memória do checkout externo, apresentou somente o ID aprovado e não usou fallback para nenhum dos três estados explícitos.
- OpenSpec strict passou; nenhuma migration foi criada; baseline V83 preservada.
- PostgreSQL 17.6 não estava disponível; Docker indisponível e somente PostgreSQL 18 instalado. Qualificação PG17.6 permanece pendente para liberar publicação coordenada.

## Workflow follow-up

- Arquivar a change somente após homologação do proprietário e publicação coordenada dos dois repositórios.
- Não fazer push, merge ou deploy nesta tarefa.
