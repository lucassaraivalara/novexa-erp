# Política de releases

Versão do produto MAJOR.MINOR.PATCH. PATCH corrige sem quebra; MINOR acrescenta funcionalidade compatível; MAJOR quebra contrato. Durante 0.x, quebra exige MINOR e plano explícito. Candidatas usam -rc.N. Frontend e backend compartilham a versão do pacote, mas seus commits e deployments são registrados separadamente.

Composição excepcional em release/<versão> baseada no main remoto comprovado. Preservar main/staging/worktrees. Commitar somente arquivos revisados; push de main pode acionar produção. Branch remota só após confirmar gatilhos. Tag estável somente depois do deploy confirmado. CHANGELOG descreve o pacote, manifesto registra ambiente/artefatos, OpenSpec registra requisitos e evidências.

Gates: identidade atual de produção, scope exato, homologação requerida, compilação/testes, Flyway conhecido, backup recente e recuperação, compatibilidade e autorização. Se faltar um gate, manter candidata e NO-GO. Não usar Flyway desabilitado para encobrir incompatibilidade.

Para publicar: consultar alias Vercel/SHA, container Oracle/digest/labels/health e Flyway somente em metadados; conferir backup e restauração; comparar scripts qualificados; construir imagem imutável com OCI revision; validar em isolamento; aplicar apenas migrations aprovadas; publicar backend compatível antes do frontend; smoke não destrutivo e monitoramento; preencher manifesto final com horários/artefatos. Não usar ambiente local como baseline produtiva.

Recuperação: preservar digest anterior, deployment e backup validado. Voltar frontend somente se contrato compatível. V71 permanece: vendas com taxa positiva impedem presumir compatibilidade do backend anterior. Preferir correção progressiva/binário compatível; restore de dados exige decisão separada sobre transações posteriores. Não remover coluna, executar repair ou editar histórico.

A sequência desta candidata é V1–V63 (sem V54) e V71. V64–V70 não entram no pacote. Antes de produção, confirmar V54 DELETED se existir no destino e qualificar a cópia do histórico real; o ensaio vazio não resolve esse gate. Publicar V71 antes das versões menores torna a futura introdução de V64–V70 uma mudança fora de ordem a qualificar e autorizar separadamente. Não habilitar outOfOrder genericamente.


## Gate operacional confirmado em 17/11/2026

A tentativa administrativa SSH BatchMode foi recusada por publickey. Antes de deploy, disponibilizar acesso autorizado sem copiar chaves/secrets para Git. Consultar somente digest/labels/health e metadados Flyway; registrar backup recente e validar restore em imagem PostgreSQL/Supabase que contenha as mesmas extensoes/versoes (incluindo supabase_vault se presente). Restore public anterior nao prova recuperacao integral.

O teste PostgreSQL reproduziu a formula de total anterior sobre venda com taxa positiva e recebeu violacao da constraint V71. A recuperacao requer imagem V71-aware previamente construida e qualificada; voltar simplesmente ao backend anterior nao e um procedimento aprovado. Preservar coluna, historico e vendas. Sem essa imagem e backup recuperavel, manter NO-GO.

Roteiro manual e ambiente local em HOMOLOGACAO_0.1.0.md. Aprovar a composicao testada, nao apenas a versao nominal. Somente depois preencher digest e baseline reais do manifesto e executar o fluxo de publicacao. Nenhum push de branch sem verificar o efeito da integracao Vercel.
