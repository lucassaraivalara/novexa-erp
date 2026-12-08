# Padrões de UX/UI

Propostas para tarefas de Evolução Operacional. Não substituem contratos de negócio nem tornam obrigatória uma reformulação global.

## Tokens disponíveis na baseline

Usar o tema MUI existente em frontend/src/theme/theme.ts e frontend/src/theme/darkTokens.ts.

| Token | Tema claro | Tema escuro |
|---|---|---|
| Fundo da página | #F7F9FB | #0E1828 |
| Superfície | #FFFFFF | #1B2B40 |
| Texto principal | #101828 | #E5EDF6 |
| Texto secundário | #5D6B7A | #B1C1D3 |
| Divisória | #E4E8EC | #34495F |
| Acento primário | #0E7C66 | #62D0BA |

Inter é a família tipográfica preferida, com fallbacks de sistema. O corpo usa 14 px e altura de linha 1.5; legenda usa 12 px. Campos têm altura mínima de 44 px. Números devem alinhar com algarismos tabulares. Controles e superfícies reutilizam os raios já definidos no tema.

## Componentes para reutilizar

- CampoTexto para texto e orientações compatíveis com MUI.
- CampoMonetario para custo e preço.
- CampoQuantidade para saldo e quantidades, mantendo precisão e formatação atuais.
- Switch, Alert, Tooltip, IconButton, Dialog, Tabs e FormActions do MUI/padrão já usado.
- Serviços, validações e feedback existentes do domínio, sem duplicar regras na tela.

Não criar componente global ou sistema de estilos para uma única tarefa sem necessidade demonstrada.

## Hierarquia e contêineres

- Usar título de seção, alinhamento, espaçamento e divisórias leves para separar grupos.
- Reservar contorno para campos, grupos que exigem interação independente e conteúdo realmente elevado.
- Evitar colocar um painel com borda dentro de outro painel com borda.
- Dar maior peso visual ao dado operacional mais consultado, como saldo e unidade.
- Em tabelas e números, alinhar valores e unidades; não usar somente cor para comunicar situação.

## Labels e ajuda

- Manter rótulos visíveis acima ou junto aos campos. Não depender de placeholder.
- Manter como texto auxiliar a orientação curta necessária durante a digitação.
- Para a explicação extensa, avaliar ícone de informação com texto completo acessível por foco, hover e toque.
- Não substituir erros, avisos de consequência ou instruções essenciais por tooltip.
- Nomear botões de ícone com aria-label e preservar foco visível.
- Em mobile, permitir abrir a ajuda por toque sem cobrir o campo nem exigir hover.

## Tema e acessibilidade

- Ler cores do tema MUI em vez de fixar cores por estado ou modo.
- Garantir contraste em superfícies, texto secundário, erros, alertas e foco nos dois temas.
- Preservar navegação por teclado, foco visível e ordem de leitura coerente.
- Manter nomes acessíveis e mensagens de feedback anunciáveis quando o componente atual já oferece esse padrão.
- Não reduzir alvos de toque abaixo dos tamanhos que o tema já adota para mobile.

## Layout responsivo

- Desktop: agrupar campos relacionados em colunas equilibradas, evitar larguras muito diferentes sem motivo e não esticar um controle curto pelo espaço restante.
- Tablet: reduzir colunas antes de deixar labels ou ajuda comprimidos.
- Mobile: uma coluna, rótulo e ajuda sem truncamento, botão acessível por toque e sem rolagem horizontal da página.
- Para campos numéricos, preservar unidade, precisão e leitura mesmo quando o campo ocupa toda a largura.
- Verificar pelo menos 1440 px, 1024 px e 390 px quando uma implementação visual for autorizada; registrar evidência real da aplicação.

## Proposta EVO-001

A proposta específica de Preços e estoque, seus estados simples e Kit/Combo, pendências de homologação e prévia clicável estão em [EVO-001](tarefas/EVO-001-precos-estoque.md). O protótipo usa somente os tokens acima e não é código integrado ao frontend.
