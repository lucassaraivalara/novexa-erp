# Design: Galeria de imagens do produto

## Contexto verificado

Base `f2c4c72` (pacote publicado 0.4.0 em `b6d046a`; PostgreSQL 17.6/Flyway V85) já valida e converte uploads para WebP, grava chaves imutáveis no Oracle Object Storage, assina URLs com validade padrão de 900 segundos, serve bytes com cache privado de cinco minutos e possui fila durável/retry de limpeza V80. O cadastro persiste `produto.imagem_path`; consumidores administrativos e o catálogo público usam essa projeção. O catálogo público existente tem cache de 60 segundos e invalidação por empresa. Grades não devem carregar complementares.

O discovery comprovou esses fluxos e testes locais, mas não comprova comportamento ou custo da infraestrutura Oracle de produção. A suíte de navegador do discovery usou API simulada.

## Modelo e migration

Criar tabela `produto_imagem` (nome candidato) com ID opaco, `empresa_id`, `produto_id`, `posicao` 0–2, chave do objeto, bytes, dimensões opcionais e timestamps. FK composta produto/empresa, unicidade empresa/produto/posição e chave de objeto por produto. A principal ocupa posição 0; a ordenação é contígua após cada mutação. O serviço adquire lock da linha mestre do produto e verifica contagem dentro da transação, limitando a três mesmo sob concorrência.

Migration candidata V86, somente aditiva e sujeita a reserva pelo integrador. Backfill repetível insere uma linha posição 0 para cada `imagem_path` não vazio, sem baixar, reenviar, copiar ou renomear objetos. Reconcilia contagens/chaves e falha em divergências em vez de sobrescrever dados. Rollback de aplicação não remove a tabela, objetos ou migration.

`imagem_path` segue como projeção da posição 0 e os DTOs/URLs legados não mudam. Operações novas atualizam tabela e projeção na mesma transação. Upload e conversão verificam primeiro autorização e propriedade do produto. Enviar cada objeto com chave nova fora do lock curto; no lock, revalidar empresa, versão/posição e limite. Falha de gravação/confirmação agenda compensação pela fila existente. Remoção e substituição preservam referências anteriores até o commit; a limpeza verifica `produto_imagem` e `produto.imagem_path` antes de apagar qualquer chave.

Ao editar por endpoints legados, sincronizar a principal com a relação ou bloquear temporariamente esse escritor durante a migração/homologação. Para rollback com backend anterior, manter a migration, suspender escritas de imagem e a fila de limpeza, preservar objetos e reconciliar `imagem_path` com a galeria antes de reativar endpoints/limpeza no binário novo. O binário antigo lê/escreve apenas a coluna legada; sua substituição/remoção não gerencia complementares e pode divergir da tabela. Não executar downgrade automático.

## API administrativa

- `GET /produtos/{id}/imagens`: principal primeiro, até duas complementares em ordem, sem expor chaves OCI.
- `POST /produtos/{id}/imagens`: adiciona um arquivo; a primeira imagem fica principal.
- `PUT /produtos/{id}/imagens/{imageId}`: substitui somente esse arquivo.
- `PATCH /produtos/{id}/imagens/{imageId}/principal`: move sem reenviar bytes.
- `PATCH /produtos/{id}/imagens/{imageId}/posicao`: reordena complementares.
- `DELETE /produtos/{id}/imagens/{imageId}`: remove uma posição e compacta; remover principal promove a primeira complementar.

Reutilizar autenticação, empresa derivada da sessão, permissões existentes do cadastro, limites do processador (10 MiB de entrada, 2 MiB WebP, dimensões e concorrência existentes), formato/conversão WebP e armazenamento OCI. Não aceitar IDs de outro tenant. Respostas identificam falhas por arquivo; retry não repete arquivos concluídos. A integração frontend continua sendo uma operação separada do salvamento do produto, com retry sem criar outro produto.

## Contrato público (CONTRACT READY após endpoint e testes)

`GET /v1/public/lojas/{publicId}/catalogo/produtos/{productRef}/imagens`, sem autenticação adicional além da superfície pública existente. `publicId` é o identificador público UUID da loja; `productRef` é o identificador opaco publicado e restrito à loja. Validar loja ativa, empresa, vínculo publicado e a mesma elegibilidade do catálogo antes de assinar qualquer URL. Responder 404 indistinguível para inexistente, não publicado ou inelegível; não retornar IDs internos, empresa, caminho de bucket ou metadados do arquivo.

Resposta 200:

```json
{
  "productRef": "<product-ref>",
  "primary": { "url": "https://erp.example.invalid/imagens/...", "expiresAt": "<UTC>" },
  "gallery": [
    { "url": "https://erp.example.invalid/imagens/...", "position": 1, "expiresAt": "<UTC>" },
    { "url": "https://erp.example.invalid/imagens/...", "position": 2, "expiresAt": "<UTC>" }
  ],
  "expiresAt": "<menor-expiração-do-conjunto>"
}
```

Sem imagens, retornar `primary: null` e `gallery: []`. `gallery` contém apenas complementares em ordem crescente. URLs usam assinatura/expiração atuais; nunca são referências diretas ao bucket. 304 depende de ETag e corpo ainda utilizável; 400 para identificador malformado; 404 para loja/produto não disponível. Não embutir imagens complementares na listagem.

## Cache e revogação

Usar cache bounded em memória e invalidação por empresa após commit no processo que recebeu a mutação; TTL de detalhe de no máximo 60 s e ETag estável para o mesmo corpo. Catálogo já tem TTL de 60 s. Novas consultas devem refletir alterações em até dois minutos, sem promessa de atualização instantânea em caches externos. O padrão do signer é 900 s, mas a configuração atual aceita 60–86.400 s; o limite recomendado de 900 s não é imposto pelo código. Endpoint OCI de imagem mantém private, max-age=300. Caminhos legados Supabase podem retornar a URL pública existente sem assinatura e com expiresAt nulo. Renovar resposta/ETag antes do vencimento e nunca devolver 304 para um conjunto de URLs expirado.

Invalidação de catálogo não revoga por si só uma URL emitida. A rota de bytes resolve e valida a referência atual: remoção/substituição falha na origem após commit, mas mudança apenas de publicação/elegibilidade pode deixar a URL utilizável até expirar o prazo assinado configurado (900 s por padrão; configuração aceita até 86.400 s). Bytes já obtidos podem permanecer no cache privado por mais 300 s (envelope de até 1.200 s com o padrão ou 86.700 s no máximo configurável; até 300 s de cache local após remoção/substituição). Caminhos Supabase legados podem não ter expiração assinada. A política definitiva de revogação está separada em `decisions/PO-URL-REVOCATION.md`; manter expiração atual, revogar no proxy ou reduzir cache privado são alternativas para decisão do PO. Não mudar o alcance atual de acesso nesta entrega.

## Interface

Adicionar componente/serviço de galeria na seção atual de imagem de `ProdutoForm`, com principal destacada, duas posições complementares, contador, inclusão, preview, substituição, remoção, promoção/reordenação, progresso e erro/retry individual. Usar tokens MUI e placeholder já existente. Para remover principal, explicar a promoção antes de confirmar. Em telas estreitas, controles quebram linha e complementares ficam em grade; operar por teclado. Não criar aba, painel ou etapa e não alterar regras do formulário. Desktop/mobile, tema claro/escuro serão verificados.

## Compatibilidade, performance e riscos

Campos legados de produto e publicação continuam disponíveis e contêm somente a principal. Consultas PDV, estoque, listagem administrativa e lista pública não consultam `produto_imagem`; só endpoint de detalhe carrega complementares. Invalidação acontece após commit. Medir requisições e bytes transferidos na mesma suíte antes/depois, separando ambiente simulado do Oracle real. Não introduzir variantes ou serviços novos sem medição e aprovação.

Principais gates: V86 confirmada/reservada, backfill/reexecução e rollback em PostgreSQL 17.6 isolado; limite sob concorrência; referências cruzadas e falhas DB/OCI; contratos antigos; isolamento e autorização; ausência de carga extra em listagens; cliente Site-Loja não alterado.
