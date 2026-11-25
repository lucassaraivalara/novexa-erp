# Ambientes locais independentes

Um único desenvolvedor continua no ambiente autorizado. Abra uma segunda branch/worktree somente quando houver trabalho paralelo real e base integrada autorizada, seguindo [agent-workflow.md](../architecture/agent-workflow.md). Não crie banco, serviço ou worktree apenas para preencher este padrão.

Antes de iniciar processos, consulte [README.md](../../README.md) e as configurações locais: o ambiente principal documenta PostgreSQL em `localhost:5432` (banco `novexa_erp`), API `8080` e Vite `5173`; há também homologações históricas em `8082`, `5189` e `5190`. Confirme as portas ocupadas na sessão atual e atribua outras livres à tarefa. Registre as portas escolhidas no handoff; não as trate como reservas permanentes.

| Recurso | Ambiente principal documentado | Segunda frente, quando necessária |
|---|---|---|
| API | `8080`, profile `local` | Porta livre exclusiva, profile local e origem de dados própria |
| Vite | `5173`, `VITE_API_URL=http://localhost:8080` | Porta livre exclusiva, `VITE_API_URL` da API da tarefa |
| PostgreSQL | `localhost:5432/novexa_erp` | Banco de desenvolvimento exclusivo ou instância descartável; nunca `novexa_erp` |
| Builds e configuração | `target/`, `node_modules/`, `.env` no worktree principal | Diretórios e arquivos mutáveis próprios do worktree; segredos fora do Git |

Use usuário PostgreSQL local limitado ao banco da tarefa. Confira `application-local.properties`, Compose e Vite antes de iniciar para impedir conexão acidental a outra instância. Desenvolvedores secundários não recebem credenciais ou acesso à produção. Se uma mudança requer migration, valide em banco descartável e coordene o número com o integrador; nunca ajuste um banco divergente com `repair`, `clean` ou `outOfOrder` automaticamente.
