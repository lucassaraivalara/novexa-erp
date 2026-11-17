# Homologacao operacional 0.1.0-rc.1

Ambiente preparado em 17/11/2026. Frontend http://127.0.0.1:5180 e backend http://127.0.0.1:18083, banco exclusivo novexa_release010_manual_20261117, PostgreSQL 18.6. Somente dados sinteticos. Flyway habilitado e Hibernate validate aprovado. JAR qualificado de e9f4268, SHA256 no gates-artifact.json; fontes funcionais permanecem iguais, commits posteriores refinam testes/documentacao.

Credenciais sinteticas entregues no arquivo local temporario novexa-release010-acesso.txt, fora do Git. Login HTTP validado. Empresa Homologacao Taxa, produto RC010-001 (R$10, saldo 100), caixa sintetico e Dinheiro configurados. Sessao de caixa de homologacao ja aberta. Duas vendas sinteticas canceladas permanecem no historico como evidencia do smoke. Nao sao dados comerciais reais.

## Roteiro do Product Owner

1. Entrar e conferir a empresa Homologacao Taxa.
2. Abrir PDV, adicionar duas unidades do produto sintetico, deixar taxa zero e conferir R$20.
3. Finalizar em Dinheiro; consultar total e pagamento no historico; cancelar e conferir recomposicao de estoque/caixa.
4. Repetir com taxa R$2,50; conferir total R$22,50, taxa separada no pagamento e detalhe.
5. Reabrir o dialogo da taxa e verificar a entrada em centavos (1, 15 e 150).
6. Confirmar taxa no rascunho, conferir pagamento/troco e cancelar. Registrar aprovacao ou problema com a URL/versao testada.

Nenhuma aprovacao operacional foi atribuida automaticamente. Testes de tenant e concorrencia foram executados separadamente em schemas descartaveis; nao precisam ser simulados manualmente. Os servicos 5180/18083 devem permanecer ativos. O ambiente e local, nao preview remoto publicado. As instancias anteriores 5173-5176/18081 foram preservadas.
