# Design

## Context

A 0.3.1 mantinha triagem regex em `ElegibilidadePublicacaoService`, com revisão ADMIN por nome/categoria. A evidência era textual e gerava falsos positivos. O cadastro já contém NCM opcional, validado com oito dígitos e persistido no produto; não há outro identificador regulatório estruturado. A mesma elegibilidade é reutilizada por publicação, catálogo e sacola.

A Anvisa veda venda de produtos fumígenos derivados do tabaco pela internet (RDC 840/2023, art. 9º, II) e mantém a proibição de comercialização e propaganda dos dispositivos eletrônicos para fumar, inclusive acessórios, peças e refis (RDC 855/2024). A change aplica somente códigos NCM existentes que descrevem diretamente produtos fumígenos para fumar/inalar ou dispositivos DEF. Ela não classifica produtos por texto e não cria uma declaração legal.

## Goals / Non-Goals

**Goals:**
- Retirar a inferência textual como condição de elegibilidade e confirmar os resultados pela mesma regra compartilhada em publicação, catálogo e sacola.
- Bloquear códigos NCM estruturados que correspondam diretamente aos produtos com oferta online vedada.
- Remover a revisão administrativa específica do produto e manter os impedimentos operacionais e o `RESTRITO` explicitamente persistido.
- Reaproveitar a tela e os filtros da 0.3.1, removendo só elementos relacionados à revisão.

**Non-Goals:**
- Criar um classificador fiscal amplo ou validar automaticamente a correção do NCM cadastrado.
- Criar fluxo substituto de aprovação, novos campos/migrations ou alterar registros históricos.
- Alterar Site-Loja, contratos de catálogo que não dependam da elegibilidade, permissões gerais ou processo de publicação explícita.

## Decisions

1. **Remover os padrões textuais por completo.** A revisão anterior considerou sinais textuais uma triagem, mas acessórios, marcas e descrições ambíguas não comprovam enquadramento. Não há nova heurística. Produtos elegíveis também não podem ter classificação histórica `RESTRITO` ou NCM diretamente abrangido pelas classes legais documentadas.
2. **Manter uma única fonte de elegibilidade.** Catálogo, sacola, publicação individual/lote e listagem continuam chamando o serviço existente; não criar condição divergente no controller ou frontend.
3. **Remover somente a operação de revisão.** Excluir rota e DTO de comando, estados/dialog/chamada frontend e ações específicas ADMIN. Preservar entidade, enum, colunas, registros e auditorias; `RESTRITO` continua bloqueio explícito e não editável por este fluxo.
4. **Usar NCM exato por prefixo descrito na nomenclatura.** Bloquear `2402*`, `24031*`, `24041*` e o código completo `85434000`. Não bloquear os demais subitens de 2403/2404 nem peças eletrônicas genéricas apenas por proximidade textual/tributária.
5. **Não certificar produtos sem NCM ou com classificação não coberta.** O cadastro mantém NCM opcional. A ausência de NCM não cria impedimento por si só; a operação só declara a elegibilidade conforme os critérios do ERP. O relatório lista cobertura parcial para acessórios DEF com NCM genérico e para erros de classificação cadastrada.
6. **Preservar o hotfix 0.3.1.** Alterar o arquivo de tela sobre a base atual, sem restaurar a versão anterior que antecedeu os cards e filtros operacionais.
7. **Sem migration e sem publicação automática.** A mudança é de regra de aplicação. O vínculo não publicado permanece inativo; operações persistem apenas na ação normal de publicação.

## Risks / Trade-offs

- **[Cobertura fiscal parcial]** NCM é opcional e pode ser preenchido incorretamente; alguns acessórios DEF usam códigos genéricos não identificáveis sem criar falsos positivos. Os bloqueios implementados são baseados nas descrições NCM de produtos finais para fumar/inalar e DEF. A elegibilidade do ERP não é parecer jurídico. Revisar cobertura com especialista fiscal antes de prometer detecção completa de acessórios.
- **[Registro RESTRITO incorreto continua bloqueado]** Sem a revisão ADMIN, uma restrição legada incorreta não pode ser removida nesta change. Mitigação: não apagar nem liberar registros; tratar eventual correção por processo posterior auditável.
- **[Integração temporal]** Clientes antigos podem continuar tentando chamar a rota removida; a rota não deve gravar dados. A atualização de frontend e backend será coordenada na candidata local.

## Migration Plan

Nenhuma migration. Atualizar backend e frontend juntos na candidata 0.3.2. Rollback de aplicação retorna à versão anterior; o schema e as classificações permanecem intactos.

## Referências oficiais consultadas

- Anvisa, RDC 840/2023, art. 9º, II: proíbe comercialização de produtos fumígenos derivados do tabaco pela internet: https://www.gov.br/anvisa/pt-br/composicao/diretoria-colegiada/reunioes-da-diretoria/votos-dos-circuitos-deliberativos-1/2024/cd-1065-2024-voto.pdf
- Anvisa, RDC 855/2024: mantém proibições para DEF, inclusive acessórios, peças e refis: https://www.gov.br/anvisa/pt-br/assuntos/tabaco/danos-a-saude/cigarro-eletronico
- MDIC, NCM: descrição das posições 2402, 2403.1, 2404.1 e códigos do capítulo 24: https://www.gov.br/mdic/pt-br/assuntos/camex/estrategia-comercial/arquivos-listas/anexo_i_20230107_vigente_res_412_e_413.pdf
- NCM 8543.40.00 para cigarros eletrônicos/dispositivos de vaporização: https://www.gov.br/siscomex/pt-br/noticias/noticias-siscomex-importacao/Comunicados/importacao-no-2025-062
## Rastreabilidade da causa

Na baseline 0.3.1 (`a428b18`), `ElegibilidadePublicacaoService` normalizava nome/categoria (acentos, caixa e pontuação) e aplicava `SINAL_DE_REVISAO` / `SINAL_DE_CATEGORIA`. A correspondência, inclusive termos ambíguos como `pipe`, fazia um item `AUTOMATICA` gerar `CLASSIFICACAO_PENDENTE`. A origem funcional foi a RN27 e a tarefa 1.10 de `definicao-publicacao-loja-virtual`, que pediam revisão textual ADMIN; o código não consultava prova regulatória ou lista oficial. As aprovações comerciais/regulatórias do piloto previstas nas tarefas 0.6 e 4.2 são gates distintos e não foram alterados nesta change.

A candidata retira somente essa heurística de publicação. `RESTRITO` já persistido e os bloqueios operacionais permanecem; `AUTOMATICA` sem bloqueio passa pelo conjunto operacional já existente, sem que isso seja apresentado como atestado legal. O detalhe e as evidências da validação estão em `docs/ux-evolution/onda-3/hotfix-0.3.2-classificacao-online/relatorio.md`.
