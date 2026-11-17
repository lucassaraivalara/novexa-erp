# Changelog

## 0.1.0-rc.1 (16/11/2026, candidata local, não publicada)

- Taxa de entrega opcional no PDV, preservada no rascunho, contratos e histórico.
- Total comercial inclui taxa; pagamentos/cancelamento usam o fluxo existente.
- V71 adiciona taxa zero ao legado e atualiza a constraint do total.
- Versionamento SemVer e manifesto de release.
- Não inclui Devoluções, recuperação de senha, Loja Virtual ou ativação ERP do Site-Loja.

A baseline anterior é o commit 33ef688; não se atribui versão retroativa à produção.

### Qualificacao adicional em 17/11/2026

- Concorrencia PostgreSQL e isolamento de empresas qualificados sem skips nos cenarios selecionados.
- Homologacao local preparada; smoke HTTP real aprovado. Sem deploy ou aprovacao operacional automatica.
- Imagens Linux ARM64 candidata e V71-aware empacotadas com o JAR qualificado; image ID e hashes constam do manifesto. Nenhuma imagem foi iniciada contra produção.
