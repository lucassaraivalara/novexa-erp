# Decisão histórica: revogação de URLs de imagens

**Estado atual:** aprovada pelo Product Owner em PROD-IMG-002; o estado pendente abaixo é histórico e foi supersedido. Registro formal: `openspec/changes/prod-img-002-galeria-seguranca/decisions/PO-IMG-01-07.md`.

As observações seguintes descrevem a auditoria anterior à aprovação e não representam a implementação atual.

## Comportamento atual verificado

- URLs de imagem são assinadas pelo backend com validade máxima atual de 900 segundos; a assinatura confere a referência atual do produto ou imagem complementar.
- Remoção/substituição faz a rota de bytes resolver outra referência ou não encontrar a imagem; a URL antiga passa a falhar na origem após commit. Promoção/reordenação sem remover o arquivo preserva a referência.
- Alteração de publicação, elegibilidade ou situação da loja, sem alterar/remover a referência da imagem, não invalida uma URL já emitida. A rota de bytes não revalida essas regras; o acesso de origem pode durar até 900 segundos restantes.
- Bytes servidos usam cache privado de 300 segundos. Bytes já obtidos podem permanecer no navegador por até cinco minutos após a última busca bem-sucedida. O envelope pode chegar a 1.200 segundos para mudanças só de publicação/elegibilidade e a 300 segundos de cache local após remoção/substituição.
- Catálogo e detalhe têm TTL de 60 segundos e invalidação em memória por empresa após commit. Isso atualiza respostas futuras no ERP, mas não apaga bytes já obtidos nem controla cache privado do cliente.
- Portanto, invalidação de catálogo não equivale a revogação geral. Não prometer revogação imediata sem distinguir remoção da imagem de mudanças de publicação/elegibilidade.

## Alternativas para decisão

1. Manter validade atual de URL e cache privado por até cinco minutos; operação simples, janela residual limitada pela expiração e cache cliente.
2. Reduzir cache privado do proxy/cliente; diminui a janela local, com mais requisições e leitura de objetos.
3. Revalidar estado/eligibilidade e versão da mídia no proxy em cada acesso; revoga no servidor após mudança, mas aumenta dependência do banco e pode não apagar cópias já baixadas.

Não adotar alternativa nova nem aumentar acesso público sem aprovação. Documentar a escolha e atualizar contrato/ameaças antes de alterar TTL ou validação.

## Auditoria técnica para decisão do PO · 10/12/2026

Esta auditoria não aprova a política; a recomendação continua pendente.

- A configuração padrão do signer é 900 segundos, mas o código aceita valores entre 60 e 86.400 segundos. O limite máximo de 900 não é validado em runtime. Nenhuma configuração produtiva da galeria foi consultada; PROD-IMG-001 não está na release publicada 0.4.1/V85.
- As rotas OCI devolvem Cache-Control: private, max-age=300. Um navegador que carregue bytes perto do vencimento pode reutilizá-los por até cinco minutos após a última busca. Com validade efetiva de 900 segundos, o envelope estimado chega a cerca de 1.200 segundos desde a emissão; se configurado para 86.400, pode chegar a 86.700 segundos.
- Caminhos Supabase legados usam a URL pública já existente, sem assinatura deste signer e sem expiração representada (expiresAt nulo). A URL não recebe o limite de 900 segundos e depende dos controles já existentes no storage legado.
- A consulta pública valida loja ativa, empresa, publicação e elegibilidade em cache miss. O cache de resposta é local ao processo por até 60 segundos e o HTTP também permite cache público de 60 segundos. A invalidação após commit não é distribuída entre instâncias. Uma resposta já emitida pode continuar sendo servida dentro dessa janela.
- A rota de bytes valida a assinatura e a referência atual do produto/imagem, mas não revalida publicação, elegibilidade, estado da loja ou loja que originou o link. O link bearer não é assinado com publicId/lojaId; a galeria continua sendo compartilhada no produto mestre para lojas elegíveis.
- A invalidação do catálogo atualiza consultas futuras, mas não revoga URL já emitida nem bytes que o navegador já armazenou. Remover/substituir imagem pode impedir novo GET na origem após commit, sem apagar cópias de cache cliente.

Para que a recomendação de expiração natural fique tecnicamente delimitada, a decisão do PO precisa confirmar se o teto de 900 segundos se aplica apenas a novas imagens OCI, como tratar referências legadas sem expiração e se o isolamento por loja se refere à emissão sob publicação vigente ou também ao acesso posterior pelo URL bearer. Se o PO aprovar o teto, será necessária validação de configuração e teste que recuse TTL acima de 900; nenhuma alteração foi feita antes dessa aprovação.

Custos qualitativos: reduzir max-age aumenta chamadas e leituras de objeto; revalidar cada GET aumenta consultas e latência de banco; tokenização/revogação exige estado ou proxy adicional e esforço operacional. A aceitação da expiração natural não requer infraestrutura nova, mas conserva a janela residual acima. Preço monetário depende de região, modalidade, volume de bytes, cache e franquias; a estimativa hipotética está em imagens-custos.md do discovery.

## Resolução aprovada pelo PO — 2026-12-10

- URLs ERP assinadas têm teto obrigatório de 900 segundos; configurações inválidas falham no startup.
- O cache privado de bytes é limitado a 300 segundos e à validade restante da assinatura.
- A expiração natural é aceita para URLs comuns anteriormente emitidas. Retirada emergencial autorizada bloqueia emissão e leitura futura na origem.
- Referências Supabase permanecem legadas, com `expiresAt: null`; seu acesso público não é limitado pela assinatura ERP.
- Emissão pública exige contexto atual de loja, empresa, publicação e elegibilidade. O compartilhamento de uma URL pública legitimamente emitida é permitido até sua expiração.
- A política não revoga bytes já baixados ou ainda armazenados dentro do `max-age` permitido.
