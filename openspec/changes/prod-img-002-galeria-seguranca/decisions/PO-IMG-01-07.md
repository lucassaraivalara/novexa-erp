# Decisões do Product Owner — PROD-IMG-002

**Estado:** aprovadas expressamente por Lucas Saraiva para implementação nesta tarefa.

1. **PO-IMG-01 — URLs assinadas:** validade máxima obrigatória de 900 segundos.
2. **PO-IMG-02 — Cache de bytes:** cache privado de até 300 segundos, limitado à validade restante da assinatura.
3. **PO-IMG-03 — Revogação normal:** links já emitidos para imagens comuns podem permanecer utilizáveis até a expiração natural. Retiradas emergenciais têm bloqueio separado.
4. **PO-IMG-04 — Supabase legado:** preservar a leitura das referências existentes; `expiresAt` continua nulo quando não houver assinatura. Preparar migração idempotente futura para OCI sem tocar dados/objetos produtivos.
5. **PO-IMG-05 — Multi-tenancy:** impedir emissão em contexto de empresa/loja indevido; o compartilhamento de URL pública legitimamente emitida durante sua validade é permitido.
6. **PO-IMG-06 — Concorrência:** todos os escritores autorizados devem preservar as invariantes da galeria.
7. **PO-IMG-07 — Rollback:** publicação depende do teste do artefato exato 0.4.1 sobre V86.

Esta decisão substitui o estado pendente de revogação registrado no change `prod-img-001`. A reserva oficial da migration V86 é uma dependência operacional independente e continua pendente até confirmação do integrador.
