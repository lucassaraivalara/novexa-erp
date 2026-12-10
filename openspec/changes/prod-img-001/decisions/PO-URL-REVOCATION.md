# Decisão pendente: revogação de URLs de imagens

**Estado:** pendente de Product Owner. Não bloqueia implementação independente da galeria, do endpoint sob demanda nem da invalidação de cache.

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
