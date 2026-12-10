# Contrato público da galeria de imagens do produto

> **Status: CONTRACT READY — 2026-12-10.** ERP `feat/prod-img-001-galeria`, baseado no commit `f2c4c72de573753af09f2974af4ce456de21d4d6` (0.4.0/V85). Endpoint e DTOs estão implementados e testáveis para iniciar SITE-IMG-001 em repositório próprio. Testes do contrato público: 5 aprovados; bytes assinados: 2 aprovados. A migration V86 foi qualificada separadamente em PostgreSQL 17.6 isolado. Não inclui validação Oracle real.

**Addendum PROD-IMG-002:** a forma do JSON e a rota continuam CONTRACT READY. A branch de segurança limita assinaturas a 900 segundos, revalida o contexto vigente antes de cache hit/304, usa `Cache-Control: public, max-age=0, must-revalidate` nas consultas de catálogo legado e galeria aditiva, e limita cache privado de bytes a `min(300, validade restante)`. Retiradas emergenciais auditadas bloqueiam emissão em todos os serviços ERP e leitura na origem. Este addendum não altera a resposta JSON.

## Identificação

- Change: `PROD-IMG-001`.
- Consumidor previsto: `SITE-IMG-001`, em repositório separado.
- Endpoint: `GET /v1/public/lojas/{publicId}/catalogo/produtos/{productRef}/imagens`.
- Esta consulta é sob demanda. As listas públicas existentes continuam retornando somente a imagem principal legada.

## Escopo e autorização

`publicId` é o UUID público da loja. `productRef` é a referência opaca publicada, com até 120 caracteres, consultada sempre no contexto dessa loja. O ERP verifica loja ativa, publicação, produto ativo, vínculo e empresa correspondente, além da elegibilidade vigente no catálogo, antes de assinar URLs. O endpoint não altera publicação, elegibilidade ou regras comerciais.

O contrato não retorna IDs internos, empresa, bucket ou chaves OCI em campos JSON. A URL da principal mantém a rota legada para preservar compatibilidade; URLs complementares usam identificadores opacos da galeria.

## Resposta

Uma galeria disponível retorna `200 application/json`:

```json
{
  "productRef": "ref-sintetica-7d91",
  "primary": {
    "url": "https://erp.example.invalid/imagens/produtos/21/42?expires=1796915700&signature=<assinatura>",
    "expiresAt": "2026-12-10T15:15:00Z"
  },
  "gallery": [
    {
      "url": "https://erp.example.invalid/imagens/produtos/galeria/57ec61f2-a6e5-4b18-904c-fddc688a51f0?expires=1796915700&signature=<assinatura>",
      "position": 1,
      "expiresAt": "2026-12-10T15:15:00Z"
    },
    {
      "url": "https://erp.example.invalid/imagens/produtos/galeria/b306cad1-7118-4463-8edc-64c57663e11f?expires=1796915700&signature=<assinatura>",
      "position": 2,
      "expiresAt": "2026-12-10T15:15:00Z"
    }
  ],
  "expiresAt": "2026-12-10T15:15:00Z"
}
```

`primary` é `null` quando não há imagens. `gallery` contém somente complementares, em ordem crescente a partir da posição `1`; a principal não se repete na lista. `expiresAt` no nível superior é a menor expiração entre as URLs assinadas, em ISO-8601 UTC; sem URLs assinadas, é `null`. Uma galeria elegível sem imagens ainda retorna `200`:

```json
{
  "productRef": "ref-sintetica-7d91",
  "primary": null,
  "gallery": [],
  "expiresAt": null
}
```

## Status e cache

| Status | Comportamento |
| --- | --- |
| `200` | Galeria elegível; corpo contém principal e complementares disponíveis. |
| `304` | `If-None-Match` corresponde ao ETag e a representação armazenada ainda está utilizável; sem corpo. |
| `400` | UUID público malformado ou referência ausente, em branco ou maior que 120 caracteres. |
| `404` | Loja ausente/inativa ou produto desconhecido, não publicado, inativo, inelegível ou fora do vínculo/empresa. Os casos de produto não disponível são indistinguíveis. |
| `503` | Projeção da principal e relação da galeria estão divergentes; não assinar URLs até reconciliação. |

Respostas `200` e `304` levam ETag SHA-256 e `Cache-Control: public, max-age=0, must-revalidate`, com `Vary: Accept-Encoding, Origin`. O serviço pode reutilizar snapshot interno por até 60 segundos somente depois de revalidar loja ativa, empresa, publicação, produto, elegibilidade e caminhos de imagens retirados. A resposta aditiva exige revalidação HTTP a cada consulta. O catálogo/listagem legado mantém snapshot interno por até 60 segundos, mas valida loja, vínculo, elegibilidade e referência de imagem antes de responder; seus headers também exigem revalidação. URLs comuns já emitidas não recebem nova expiração quando repetidas.

O backend recusa configuração de TTL fora de 1–900 segundos e verifica assinatura e expiração antes de entregar bytes. A resposta usa `Cache-Control: private, max-age=min(300, validade restante em segundos inteiros)`; quando resta menos de um segundo, usa `private, no-store, max-age=0`. Respostas de erro não são armazenáveis. Remoção/substituição impede novos acessos pela URL antiga após commit; promoção/reordenação mantém a referência. A despublicação/inelegibilidade impede novas assinaturas no endpoint, mas uma URL comum legitimamente emitida pode continuar utilizável na origem até sua expiração natural (máximo de 900 segundos). Retirada emergencial marcada no ERP bloqueia futuras leituras na origem ERP, inclusive para URLs anteriores. Para URLs públicas Supabase legadas, a marcação impede nova emissão pelo ERP, mas não revoga links já emitidos no storage externo; a retirada urgente exige ação autorizada na origem Supabase. Cache privado já obtido pode permanecer até seu `max-age` restante, no máximo 300 segundos e limitado pela expiração da assinatura; arquivos já baixados não são revogados. URLs públicas Supabase legadas não possuem assinatura ERP nem prazo representado e continuam sujeitas aos controles próprios do storage legado; `expiresAt` permanece nulo.

## Compatibilidade e uso

- O contrato legado de `imagemUrl` na lista pública não muda.
- PDV, estoque e listagens administrativas/públicas não consultam nem recebem complementares.
- O consumidor chama esta rota somente ao abrir o detalhe/galeria, usando `productRef` da listagem e o `publicId` da mesma loja.
- `304` pode ser usado apenas enquanto o corpo cacheado e suas URLs permanecerem utilizáveis; ao revalidar, substituir a URL expirada em vez de reutilizá-la.
- Nunca persistir, decompor ou construir URLs a partir de IDs internos ou caminhos OCI.

## Qualificação

A migration candidata V86 foi executada em PostgreSQL 17.6 isolado, sem acesso ao Object Storage. Os testes de contrato usam respostas/arquivos sintéticos e não qualificam a infraestrutura Oracle. A política de expiração é a configuração existente; revogação imediata continua fora do contrato aprovado.
