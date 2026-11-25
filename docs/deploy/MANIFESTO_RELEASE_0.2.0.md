# Manifesto da candidata Novexa ERP 0.2.0

**Estado:** candidata local preparada; sem publicacao em registry, Oracle Cloud ou Vercel.

## Identidade

- Branch: `integration/pos-release-0.2.0`
- Commit: `d26a5c819c6ff61534f445bd9fcdbfdaf5b471b7`
- JAR: `backend/novexa-api/target/novexa-api-0.1.0-rc.1.jar`
- SHA-256 do JAR: `947130268951e4c4b168a1f5e4c9359f80d474ae7e72a9edd000f001cf1d9913`
- Imagem local: `novexa-api:0.2.0-rc.1-arm64-d26a5c8-94713026`
- Plataforma: `linux/arm64`
- Digest OCI local: `sha256:a5cfb78c4688e21ee0b0c8c8a8b369fcfb88aae5824341c6701494d2071aa27d`
- Image ID: `sha256:a5cfb78c4688e21ee0b0c8c8a8b369fcfb88aae5824341c6701494d2071aa27d`
- Runtime base local: `novexa-api:0.1.0-rc.1-arm64-f761bae-9609a056`, digest `sha256:9b52a6f71c742116d38bf2052e35a5d0d704bf947dd7d9277b902868ecbf6a66`
- O JAR extraido da imagem confere com o SHA-256 aprovado.

Labels OCI:

- `org.opencontainers.image.version=0.2.0`
- `org.opencontainers.image.revision=d26a5c819c6ff61534f445bd9fcdbfdaf5b471b7`
- `com.novexa.release=0.2.0`
- `com.novexa.jar.sha256=947130268951e4c4b168a1f5e4c9359f80d474ae7e72a9edd000f001cf1d9913`
- `com.novexa.flyway.migrations=V72-V78`

## Conteudo

Incluidos: gestao Minha Loja/Loja Virtual, catalogo, publicacao e validacao de sacola; modalidade de venda com validacao de quantidades; devolucoes, estornos, creditos e compensacoes; codigo de recuperacao de senha.

Migrations: V72 recuperacao de senha; V73-V75 devolucoes e compensacoes; V76 Loja Virtual; V77 modalidade de venda; V78 referencia de produto publicado. V64-V70 nao fazem parte desta composicao.

## Disponibilidade em producao

- Devolucoes: codigo integrado, operacoes bloqueadas ate validacao fiscal e autorizacao comercial. Flags backend permanecem `false` por padrao; o build frontend usou `VITE_DEVOLUCOES_ATIVADAS=false`.
- Recuperacao de senha: indisponivel no profile `prod`; habilitacao somente no profile `local`. Nao ha provedor de email de producao qualificado.
- Minha Loja e modalidade de venda: disponiveis conforme regras de acesso/publicacao e validacoes implementadas.

## Evidencias tecnicas

- PostgreSQL 17.6 ARM64 descartavel: baseline Flyway V71 validado (`71|1|0`, maximo V71, uma V71, nenhuma V64-V70).
- Upgrade V71->V78: sete migrations aplicadas, zero falhas, zero V64-V70 (`78|7|0|0`); `vendas.taxa_entrega` presente.
- Hibernate `validate` aprovado; readiness `/actuator/health/readiness` respondeu HTTP 200.
- Backend direcionado: 134 testes aprovados, zero falhas. Tres testes adicionais passaram, incluindo cinco rotas HTTP de devolucoes bloqueadas.
- Frontend direcionado: 86 aprovados, zero falhas, tres skips justificados; validacao adicional: 21 aprovados, zero falhas, tres skips.
- Build Production: sucesso, 109 arquivos; arvore SHA-256 `69cd54430a93b8ae5f485d618dd94ae8d91f0abcad28d70ff410d14699c4b83d`; `index.html` SHA-256 `42a1f9d8d1e5df98ca321a5b300275750e6a00c1292f9f8e40811dcfaf5cdc16`.
- Qualificacao PostgreSQL/readiness usou recursos descartaveis, removidos ao final. Nenhum banco persistente foi aberto.

## Pendencias operacionais

1. Commit funcional e manifesto identificam a candidata; nenhuma publicacao de aplicacao ocorreu.
2. Transferir ou publicar a imagem por procedimento autorizado e conferir novamente o digest.
3. Executar backend e frontend em procedimento separado, com autorizacao explicita, verificando Flyway V78, readiness e comunicacao frontend/API.
4. Preservar devolucoes desativadas e recuperacao de senha indisponivel em producao.

Este manifesto e um registro separado da composicao candidata. A imagem ainda nao foi transferida para a Oracle e o frontend ainda nao foi promovido na Vercel.
