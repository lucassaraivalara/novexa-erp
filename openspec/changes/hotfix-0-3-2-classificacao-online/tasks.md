# Tasks

## 1. Elegibilidade e contratos do backend

- [x] 1.1 Remover os critérios textuais e manter os bloqueios operacionais e o `RESTRITO` histórico na elegibilidade compartilhada; validar com testes de nome/categoria ambíguos, inativo, preço inválido, composto e restrição explícita.
- [x] 1.2 Remover endpoint e comando de revisão ADMIN sem alterar entidade, dados ou auditoria; validar que a rota antiga não grava dados e que publicação individual/em lote segue explícita.
- [x] 1.3 Confirmar por testes que catálogo e sacola respeitam a elegibilidade atualizada e continuam recusando `RESTRITO` histórico.
- [x] 1.4 Identificar restrições sanitárias com os NCMs estruturados já cadastrados, sem inferir bloqueio por texto; cobrir os códigos diretamente aplicáveis e evitar ampliar a regra para classes não fundamentadas.
- [x] 1.5 Confirmar por testes PostgreSQL os bloqueios de NCM em publicação individual/lote, catálogo e sacola, junto da publicação direta de falso positivo textual com classe permitida.

## 2. Fluxo de publicação no frontend

- [x] 2.1 Remover chamada, modal, campos, justificativa e confirmação de revisão; preservar os cards, filtros, contadores, pesquisa e avisos da 0.3.1, validando os cenários do módulo.

## 3. Validação da candidata local

- [x] 3.1 Rodar testes direcionados e validar `openspec validate --strict`; revisar diff para confirmar ausência de migration, publicação automática, mudanças no Site-Loja e regressões dos filtros.
- [x] 3.2 Iniciar candidata isolada em ambiente sintético, capturar evidências antes/depois e documentar produtos de demonstração que publicam direto e motivos dos bloqueios restantes.
- [x] 3.3 Qualificar a candidata em PostgreSQL 17.6 isolado com Flyway V83/checksum e validar o mapeamento JPA sem criar migration.
- [ ] 3.4 Concluir build, TypeScript, lint, smoke, Git e qualificação dos artefatos da release 0.3.2.
