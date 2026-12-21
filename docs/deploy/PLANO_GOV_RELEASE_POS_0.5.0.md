# Integração posterior GOV-RELEASE-001 / novexa-release

Publicação 0.5.0 concluída; esta preparação não integra a governança nem ativa controles externos.

Fontes consultadas: ERP GOV-RELEASE-001 2d759530 (worktree limpa); GIT-GOV-002 e diff local de docs/kb003-agent-protocol-git-gov-002; skill .agents/skills/novexa-release/SKILL.md; política, guia e validação GOV; protocolo 13 do Vault principal; inventário atual ERP/Site/Vault. O registro GIT-GOV-002 de 12/12 é histórico: sua candidata c1651747 e pendências não representam a publicação atual. O reconhecimento foi atualizado por consulta de metadados das 58 worktrees, sem descarte.

## Comparação e conflitos

| Fonte | Situação / conciliação necessária |
|---|---|
| GOV ERP 2d759530 | Simulação git merge-tree contra f549c969 terminou exit 0, sem conflito textual. Não houve merge ou alteração de refs/worktrees. Repetir contra a main documental final antes de integrar. |
| GIT-GOV-002 ERP | Alterações locais não commitadas em AGENTS.md, agent-workflow.md e templates TASK/HANDOFF; AGENTS e workflow também são modificados pela GOV. Revisão semântica manual necessária, sem escolher ours/theirs. Arquivos CLAUDE/GEMINI/Copilot já rastreados nessa frente também exigem conferência do estado completo. |
| Protocolo 13 Vault | Mantém hierarquia Git/migrations, manifesto, OpenSpec, Vault e decisões PO; exige separar implementado/testado/integrado/homologado/publicado e preservar decisões históricas. A raiz Vault está suja, inclusive instruções compartilhadas; escritor único e releitura imediatamente antes de editar. Não sobrescrever o protocolo. |
| Skill novexa-release | Usa manifesto externo ao checkout e helper check.py; o manifesto legado da 0.5.0 tem outro schema. Preparar adaptação/mapeamento explícito, sem inventar homologação nem marcar OCI/rollback aprovados. A mensagem original do PO é a evidência da autorização e aceitação do risco. |
| Política GOV | Reconfirmação por nova identidade, inclusive docs, e homologação distinta de autorização precisam ser harmonizadas com protocolo 13 e autorização vigente. Não aplicar retroativamente o piloto como gate da 0.5.0. |
| Controles externos | Lock compartilhado por ambiente, proteção de main e promoção protegida não estão implantados. Integrar documentação/helper não comprova esses controles; preparar janela e ação específica posterior. |
| Vault GOV 6a8dc6d | Worktree limpa própria; preservar raiz docs/kb004-encerramento (8 entradas locais) e kb004-consolidacao 6d7943d. Comparar notas Home/GOV e ponteiros com protocolo 13, antes de qualquer integração. |

## Sequência concreta para a próxima integração

1. Partir da main final 0.5.0, em worktree própria; preservar as 58 árvores e o checkout principal. Capturar os diffs locais GIT-GOV-002 para revisão, sem movê-los ou descartá-los.
2. Revisar AGENTS/workflow/PROJECT_RULES/política/índice/contexto como conjunto; manter hierarquia e estados do protocolo 13, autorização por escopo e distinção entre qualificação e publicação.
3. Integrar skill/helper/templates da GOV e conciliar os textos sobrepostos da GIT-GOV-002 por hunks. Não incorporar árvores ou evidências sintéticas como prova de produção.
4. Executar os testes direcionados do helper/piloto, OpenSpec strict e revisão de links/UTF-8 previstos na GOV. Reusar resultados antigos só após comprovar equivalência. Ensaiar retomada em sessão nova dos clientes sem descoberta automática da skill.
5. Atualizar o Vault em worktree documental própria, com revisão do escritor responsável; apontar a nota de estado e protocolo ao manifesto 0.5.0 e preservar o histórico 0.4.1. Não copiar dumps, credenciais ou dados comerciais.
6. Preparar PRs ERP/Vault separados e a proposta de controles externos. Não criar remote/repositório Site-Loja, proteção de branch ou lock externo nesta execução.

## Preservação e revisão posterior

Quadro completo: WORKTREES_POS_0.5.0_2026-12-21.md/CSV; Site/Vault: REPOS_SITE_VAULT_POS_0.5.0.csv. Não há exclusões autorizadas. Árvores limpas ancestrais são somente candidatas à revisão de arquivamento; limpar estado Git não comprova que evidências e dependências podem ser removidas. O registro ausente em diretório temporário exige revisão de metadados, sem prune. Nenhum arquivo, branch, worktree ou volume foi removido.