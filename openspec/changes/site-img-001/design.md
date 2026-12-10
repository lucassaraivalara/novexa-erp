# Design: consumo de galeria pelo Site-Loja

## Contrato ERP

Depois do CONTRACT READY de PROD-IMG-001, consultar [`GET /v1/public/lojas/{publicId}/catalogo/produtos/{productRef}/imagens`](../../../docs/architecture/contrato-publico-galeria-imagens.md) apenas ao abrir o detalhe. `primary` é objeto com URL/expiração ou `null`; `gallery` é lista das posições complementares ordenadas. Elegível sem imagem retorna `200`, `primary: null`, `gallery: []`. Produto fora da loja, não publicado ou inelegível retorna 404 indistinguível.

O endpoint envia URLs temporárias assinadas, `expiresAt` por URL e a menor expiração do conjunto. Respeitar ETag/304 somente enquanto links continuam válidos. Cache de consulta ERP tem TTL de até 60 s e é invalidado após mutação; novas consultas refletem em até dois minutos. Imagem servida pelo ERP mantém validade padrão atual de 900 s e cache HTTP privado de 300 s. Invalidação não revoga links nem bytes já obtidos. Revisão definitiva de revogação permanece pendente do PO.

## Comportamento do consumidor (escopo de repositório separado)

Manter o `image` da listagem para card e fallback. Buscar a galeria sob demanda quando o detalhe abrir; compor a imagem principal com `gallery` sem duplicação. Em erro, timeout ou link expirado, manter principal legada e permitir uma revalidação limitada; cancelamento de requisições atrasadas e troca de loja/produto evitam resultados cruzados. Não solicitar imagens em listagens.

## Compatibilidade e privacidade

O catálogo ERP atual e `imagemUrl` continuam compatíveis. O contrato não expõe IDs internos, empresa ou caminhos OCI. `productRef` é opaco e sempre avaliado no contexto do `publicId`. O ERP não altera conteúdo, elegibilidade ou regras comerciais do Site-Loja; implementação e homologação do consumidor dependem de tarefa própria.
