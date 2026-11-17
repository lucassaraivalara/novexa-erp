# Política de releases

Versão do produto MAJOR.MINOR.PATCH. PATCH corrige sem quebra; MINOR acrescenta funcionalidade compatível; MAJOR quebra contrato. Durante 0.x, quebra exige MINOR e plano explícito. Candidatas usam -rc.N. Frontend e backend compartilham a versão do pacote, mas seus commits e deployments são registrados separadamente.

Composição excepcional em release/<versão> baseada no main remoto comprovado. Preservar main/staging/worktrees. Commitar somente arquivos revisados; push de main pode acionar produção. Branch remota só após confirmar gatilhos. Tag estável somente depois do deploy confirmado. CHANGELOG descreve o pacote, manifesto registra ambiente/artefatos, OpenSpec registra requisitos e evidências.

Gates: identidade atual de produção, scope exato, homologação requerida, compilação/testes, Flyway conhecido, backup recente e recuperação, compatibilidade e autorização. Se faltar um gate, manter candidata e NO-GO. Não usar Flyway desabilitado para encobrir incompatibilidade.

Para publicar: consultar alias Vercel/SHA, container Oracle/digest/labels/health e Flyway somente em metadados; conferir backup e restauração; comparar scripts qualificados; construir imagem imutável com OCI revision; validar em isolamento; aplicar apenas migrations aprovadas; publicar backend compatível antes do frontend; smoke não destrutivo e monitoramento; preencher manifesto final com horários/artefatos. Não usar ambiente local como baseline produtiva.

Recuperação: preservar digest anterior, deployment e backup validado. Voltar frontend somente se contrato compatível. V71 permanece: vendas com taxa positiva impedem presumir compatibilidade do backend anterior. Preferir correção progressiva/binário compatível; restore de dados exige decisão separada sobre transações posteriores. Não remover coluna, executar repair ou editar histórico.

A sequência desta candidata é V1–V63 (sem V54) e V71. V64–V70 não entram no pacote. Antes de produção, confirmar V54 DELETED se existir no destino e qualificar a cópia do histórico real; o ensaio vazio não resolve esse gate. Publicar V71 antes das versões menores torna a futura introdução de V64–V70 uma mudança fora de ordem a qualificar e autorizar separadamente. Não habilitar outOfOrder genericamente.


## Gate operacional atualizado em 17/11/2026

O acesso SSH funciona com a identidade privada já documentada, usando `-i` e `IdentitiesOnly=yes`. O container ativo coincide com `image-result.json` e `production-result.json` do deploy Sprint23CD, que vinculam o image ID ao commit `1d29b443380dfea6ae3bfb955e04d4ed0233e070`, V63 e checksum `-1070743001`. Esse commit é ancestral da baseline release.

O backup de 17/11 foi verificado por hash e restaurado integralmente em clone isolado Supabase/PostgreSQL 17.6.1.178. O JAR candidato validou V63, aplicou somente V71, passou Hibernate validate e preservou 817 vendas. Não houve alteração de produção.

A imagem V71-aware da release e seu alias de recuperação estão sendo preparados no host ARM64, sem iniciar container de produção. O deploy permanece NO-GO até a imagem/labels serem verificados e o Product Owner concluir a homologação operacional. Procedimento, baseline imediatamente anterior, aplicação e recuperação estão em [PROCEDIMENTO_PUBLICACAO_0.1.0.md](PROCEDIMENTO_PUBLICACAO_0.1.0.md).