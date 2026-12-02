# Controle de tarefas e responsabilidades

| Responsavel | Branch | Escopo atual | Arquivos | Estado |
|---|---|---|---|---|
| Integracao UX | `integration/ux-evolution` | Saneamento de CORS, armazenamento local, seed sintetico e homologacao da Etapa 03.0.1 | `backend/novexa-api/src/main/resources/application-local.properties`, `backend/novexa-api/src/main/java/br/com/novexa/erp/config/OciObjectStorageConfig.java`, `backend/novexa-api/src/main/java/br/com/novexa/erp/storage/OracleObjectStorageService.java`, `backend/novexa-api/src/main/java/br/com/novexa/erp/storage/LocalFileStorageService.java`, `backend/novexa-api/src/test/java/br/com/novexa/erp/storage/LocalFileStorageServiceTest.java`, `scripts/ux-evolution-env.ps1`, `scripts/ux-evolution-seed.py`, `docs/ux-evolution/**` | Correcoes e seed validados; Codex/Argon/Copilot sem sincronizacao por processos preexistentes e atividade nao confirmada |
| Copilot | `chore/ux-quality` | Qualidade, testes de regressao e documentacao compartilhada | `docs/ux-evolution/**` | Sem alteracoes nesta etapa |
| Codex | `feat/ux-development` | Nenhuma implementacao iniciada | Nenhum | Aguardando Etapa posterior |
| Argon | `audit/ux-review` | Nenhuma auditoria iniciada | Nenhum | Aguardando Etapa posterior |

Nenhum agente possui permissao implicita para editar arquivos cuja responsabilidade nao esteja registrada nesta tabela.
