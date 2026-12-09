# Etapa 05.1.1 — Revisão crítica e justificativa das alterações do Piloto V0

- **Agente:** Argon · worktree `argon` · branch `audit/ux-review`
- **Comparação:** baseline `b0c2d01a` × `HEAD` `1eebf456` (commits `1dc92a6d`, `22cec569`, `1eebf456`)
- **Natureza:** diagnóstico e proposta. **Nenhum código foi alterado nesta etapa.**
- **Evidências "antes":** `../etapa-03.2-auditoria-argon/screenshots/` · **"depois":** `../etapa-05.1-piloto-v0/screenshots/`

> [!WARNING]
> **Correção de registro:** a tabela comparativa do relatório 05.1 (`../etapa-05.1-piloto-v0/README.md`, seção 4.2) citou nomes de arquivos "antes" que não existem (ex.: `02-login-dark-1440.png`, `04-dashboard-admin-1440.png`). Os nomes corretos estão na seção 6 deste documento. O relatório 05.1 não foi editado nesta etapa.

---

## 1. Conclusão antecipada (resposta direta)

A percepção do responsável pelo produto está correta. O Piloto V0 foi **predominantemente estrutural e técnico**, não uma evolução visual significativa:

- A baseline já usava a mesma família tipográfica (Inter), a mesma biblioteca (MUI), um verde-petróleo quase idêntico (`#0E7C66` → `#0B6E5B`) e a mesma grade do Dashboard. A direção "Precisão de Balcão" foi definida como **contenção** (superfícies planas, menos sombra, menos cor). Aplicada sobre uma base já sóbria, ela produz uma diferença pequena — e em alguns pontos **retira identidade** em vez de acrescentar.
- As melhorias reais concentram-se em: contraste do login escuro, titularidade do caixa no Dashboard, `<h1>` único, largura útil no mobile, locale `ptBR`, tokens reativos e consultas paralelas. São ganhos importantes, mas em sua maioria **invisíveis** para quem compara as telas em tema claro no desktop.
- Houve **perdas de comportamento** que não foram declaradas no relatório 05.1: expansão do menu por hover, navegação por setas na Sidebar, interruptor "Fixar menu", troca de tema em 1 clique, composição visual do login e o símbolo gráfico da marca.

**O piloto não atingiu o objetivo de estabelecer uma referência visual significativamente superior.** Ele estabeleceu uma **fundação técnica** (tokens, tema, shell) sobre a qual essa referência pode ser construída.

---

## 2. Levantamento comparativo por alteração

Legenda de classificação: **TÉC** técnica · **VIS** visual · **FUN** funcional · **OPE** operacional · **EST** preferência estética.

### 2.1 Tokens, tema e componentes base (`TASK-UX-02`)

| # | Antes (`b0c2d01a`) | Depois (Piloto V0) | Motivo / achado | Benefício concreto | Perdas | Classe |
|---|---|---|---|---|---|---|
| T1 | `layoutTokens.ts` importava o tema claro e congelava `headerBg`/`borderColor` | Apenas métricas e chaves semânticas (`"background.default"`, `"divider"`) | `TEC-002` | Elimina vazamento de cor clara no tema escuro para futuros consumidores | Nenhuma | TÉC |
| T2 | Cores espalhadas entre `theme.ts`, `darkTokens.ts` e literais em páginas | `theme/tokens.ts` como fonte única (claro/escuro) | `TEC-002`, `UX-ARG-001` | Base para evoluir identidade sem caçar hex em 20 arquivos | Nenhuma | TÉC |
| T3 | Componentes MUI em inglês (`Open`, `Clear`, `No options`) | `ptBR` em `createTheme` | `UX-ARG-029` | Leitor de tela e tooltips em português em todos os `Autocomplete`/paginação | Nenhuma | FUN |
| T4 | Foco visível global só no tema escuro | `:focus-visible` 2px nos dois temas | `web-design-guidelines` (a11y) | Navegação por teclado legível no tema claro | Nenhuma | FUN |
| T5 | Botão `outlined` em pílula (999px) e `contained` em 6px | Todos em 6px | `UX-ARG-011`/consistência | Coerência entre botões lado a lado | Visual "pílula" dos secundários | EST |
| T6 | Cards com sombra leve, raio 10px | Sem sombra em repouso, raio 8px | Direção "Precisão de Balcão" | Marginal | Leve profundidade | **EST** |
| T7 | Texto principal `#101828`, canvas `#F7F9FB` | `#0F172A`, `#F5F7F9` | Paleta Slate | Imperceptível | Nenhuma | **EST** |
| T8 | `StatCard` exibia rótulo textual "Positivo/Atenção/Crítico" ao lado do ícone; valor 28px | `KpiCard` sem rótulo de tom, valor 22px, variante `compact`, `carregando`, `erro` | `UX-ARG-014` | Menos ruído; o componente passa a servir ao Dashboard | `StatCard` legado **não tinha consumidores**; a unificação real das 4 variantes (Contas a Pagar/Receber/Saldos, Loja) **não foi feita** | TÉC/VIS |
| T9 | `StatusChip` sem `CONFIRMADA`, `RASCUNHO`, `PARCIALMENTE_PAGA`, `NEGATIVO`; exibia o código cru (`ATIVO`) | Dicionário completo com rótulo em *Sentence case* | `UX-ARG-011` | Status distinguíveis por cor e legíveis | Telas que dependiam do texto em caixa alta mudam de aparência (`ATIVO` → `Ativo`) | VIS/FUN |
| T10 | IconButton pequeno 32px | 36px (44px em touch) | `UX-ARG-027` | Alvos maiores | Nenhuma | FUN |

### 2.2 Login (`TASK-UX-03`)

Evidências: antes [01-login-desktop-1440.png](../etapa-03.2-auditoria-argon/screenshots/01-login-desktop-1440.png) (escuro) · [01b-login-light-1440.png](../etapa-03.2-auditoria-argon/screenshots/01b-login-light-1440.png) (claro) · [03-login-mobile-390-fullpage.png](../etapa-03.2-auditoria-argon/screenshots/03-login-mobile-390-fullpage.png) — depois [login-dark-1440.png](../etapa-05.1-piloto-v0/screenshots/login-dark-1440.png) · [login-light-1440.png](../etapa-05.1-piloto-v0/screenshots/login-light-1440.png) · [login-light-390.png](../etapa-05.1-piloto-v0/screenshots/login-light-390.png)

| # | Antes | Depois | Motivo / achado | Benefício | Perdas | Classe |
|---|---|---|---|---|---|---|
| L1 | No tema escuro, rótulos `CPF`/`Senha` e a marca do card eram praticamente invisíveis (1,16:1) | Rótulos 13,79:1 | `UX-ARG-001` (P0) | Login legível para quem usa tema escuro | — | **FUN** |
| L2 | Painel esquerdo com gradiente navy→verde, textura de pontos, headline com "crescer todos os dias." em gradiente, card ilustrativo "Faturamento hoje R$ 4.280,00 +12%", chips de módulos | Painel navy sólido, headline, 4 tópicos com check | `UX-ARG-008` + regra anti-padrão de `gradient-text` | Remove números fictícios que podiam ser confundidos com dados reais | **Composição visual, profundidade e personalidade da marca** | **EST** (ver seção 4) |
| L3 | Símbolo "N" desenhado (recorte geométrico com gradiente) | Quadrado verde com letra "N" tipográfica | Simplificação ao trocar CSS por componentes MUI | Nenhum | **Perda do símbolo gráfico da marca** | **Regressão de identidade** |
| L4 | "Esqueci minha senha" sempre visível; desabilitado com tooltip quando indisponível | Aparece somente se a recuperação estiver habilitada; senão, texto "Fale com o administrador" | `UX-ARG-008` (controle mudo) | Sem botão que não faz nada | Usuário não descobre que o recurso existe no produto | FUN (discutível) |
| L5 | Checkbox "Manter conectado" marcado e desabilitado | Removido | `UX-ARG-008` | Sem controle sem efeito | Nenhuma funcional (era decorativo) | FUN |
| L6 | "Fale com o suporte" desabilitado | Removido | `UX-ARG-008` | Idem | Ponto de suporte visual | FUN |
| L7 | Sem troca de tema no login | Botão de tema no canto superior | — | Usuário corrige tema antes de entrar | — | FUN |
| L8 | Mobile: card primeiro, painel institucional abaixo (rolagem) | Mobile: apenas o card | `UX-ARG-008` | Sem rolagem | Conteúdo institucional no mobile | OPE |
| L9 | `Login.css` | Estilos via `sx`; **`Login.css` ficou órfão no repositório** | — | — | Arquivo morto a remover | TÉC (pendência) |

### 2.3 Navegação global (`TASK-UX-04`)

Evidências: antes [05-dashboard-admin-light-1440.png](../etapa-03.2-auditoria-argon/screenshots/05-dashboard-admin-light-1440.png) · [06-sidebar-3-colunas-sobrepostas.png](../etapa-03.2-auditoria-argon/screenshots/06-sidebar-3-colunas-sobrepostas.png) · [27b-contas-receber-1440-menu-recolhido.png](../etapa-03.2-auditoria-argon/screenshots/27b-contas-receber-1440-menu-recolhido.png) · [52-mobile-390x844-dashboard.png](../etapa-03.2-auditoria-argon/screenshots/52-mobile-390x844-dashboard.png) · [52b-mobile-390x844-menu-aberto.png](../etapa-03.2-auditoria-argon/screenshots/52b-mobile-390x844-menu-aberto.png) — depois [dashboard-admin-light-1440.png](../etapa-05.1-piloto-v0/screenshots/dashboard-admin-light-1440.png) · [dashboard-admin-light-1440-recolhida.png](../etapa-05.1-piloto-v0/screenshots/dashboard-admin-light-1440-recolhida.png) · [modulo-contas-receber-light-1366.png](../etapa-05.1-piloto-v0/screenshots/modulo-contas-receber-light-1366.png) · [dashboard-admin-light-390.png](../etapa-05.1-piloto-v0/screenshots/dashboard-admin-light-390.png) · [dashboard-admin-light-390-drawer.png](../etapa-05.1-piloto-v0/screenshots/dashboard-admin-light-390-drawer.png)

| # | Antes | Depois | Motivo / achado | Benefício | Perdas | Classe |
|---|---|---|---|---|---|---|
| N1 | Sidebar flutuante (margem 8px, raio 12px, sombra) com faixa navy de ícones (56px) **+** coluna branca (208px) que repetia os mesmos ícones | Coluna única encostada na borda, 244px | `UX-ARG-006` (ícones duplicados) | +36px de conteúdo em 1440px; sem ícones repetidos | **Faixa navy, que era o elemento de identidade mais forte do shell** | VIS/EST |
| N2 | Grupo (ex.: Financeiro) abria 3º painel sobreposto (até 528px), cobrindo o conteúdo | Grupo abre acordeão inline na própria coluna | `UX-ARG-006` (2 cliques, conteúdo coberto) | Destino visível sem sobrepor a tela | Com vários grupos abertos, a lista exige rolagem em 768px de altura (ver `modulo-contas-receber-light-1366.png`, "Recebimentos de cartão" cortado) — **novo problema** | OPE |
| N3 | Menu recolhido (56px) **expandia temporariamente ao passar o mouse**, sobrepondo o conteúdo | Recolhido (64px) **não expande por hover**; grupos abrem popover ao clicar | Decisão de simplificação, **sem achado que a exigisse** | Popover aprovado pelo PO | **Expansão por hover removida** | **Regressão funcional** |
| N4 | Interruptor "Fixar menu" no rodapé | Botão chevron "Recolher/Expandir" no topo da coluna (mesma chave `novexa-menu-fixed`) | Rodapé enxuto | Controle mais próximo da marca | Semântica "fixar" deixou de existir (hoje é só "aberto/fechado") | FUN |
| N5 | Teclado: `→` abria o painel e focava o 1º item; `←`/`Esc` fechavam e devolviam o foco ao grupo | Tab/Enter apenas; acordeão sem atalhos de seta; popover fecha com `Esc` (padrão MUI) | — | — | **Navegação por setas e retorno de foco controlado** | **Regressão a11y** |
| N6 | Tema (auto/claro/escuro) em 3 botões no rodapé — 1 clique | Menu "Aparência" no `AppHeader` — 2 cliques | Rodapé enxuto (spec 2.4) | Disponível também com menu recolhido e no mobile | Mais 1 clique | OPE/EST |
| N7 | Mobile: faixa de ícones fixa de 72px sempre visível | Sem faixa; botão menu no header abre Drawer + barra inferior (Início, PDV, Produtos, Menu) | `UX-ARG-024` | +72px (18,5%) de largura útil em 390px | Acesso direto por ícone a Estoque/Vendas/Financeiro (agora via "Menu") | **OPE** |
| N8 | `AppHeader` 64px com `<h1>` do título da página; no Dashboard, saudação como `<h1>` com emoji 👋 em card flutuante | `AppHeader` 52px com breadcrumb (`Financeiro › Contas a Receber`) sem `<h1>` | `UX-ARG-007` | Um único `<h1>` por tela; leitores de tela não anunciam o título duas vezes; +12px verticais | Título visível da página aparece duas vezes ainda (breadcrumb + `PageHeader`), só que sem duplicar a semântica | TÉC/FUN |
| N9 | — | Breadcrumb do grupo (ex.: "Financeiro") não é clicável fora de Configurações | — | — | Expectativa comum de breadcrumb navegável | Pendência |
| N10 | CTA "Vender" | CTA "Abrir PDV" (sidebar, header do Dashboard, ação rápida e card de caixa) | Clareza do destino | Rótulo mais explícito | **"Abrir PDV" aparece até 4 vezes na mesma tela** — redundância nova | **EST/regressão de foco** |
| N11 | Nomes acessíveis `"Cadastros (ícone)"`, `"Vender (ícone)"` | `"Cadastros"`, `"Abrir PDV"` | Simplificação | Nomes mais limpos | Quebra de contratos dos testes `layout`/`sidebar-fixar` | TÉC (custo de integração) |

### 2.4 Dashboard (`TASK-UX-05`)

Evidências: antes [05-dashboard-admin-light-1440.png](../etapa-03.2-auditoria-argon/screenshots/05-dashboard-admin-light-1440.png) · [42-dashboard-dark-1440.png](../etapa-03.2-auditoria-argon/screenshots/42-dashboard-dark-1440.png) · [57-operador-dashboard-1440.png](../etapa-03.2-auditoria-argon/screenshots/57-operador-dashboard-1440.png) — depois [dashboard-admin-light-1440.png](../etapa-05.1-piloto-v0/screenshots/dashboard-admin-light-1440.png) · [dashboard-admin-dark-1440.png](../etapa-05.1-piloto-v0/screenshots/dashboard-admin-dark-1440.png) · [dashboard-operador-light-1440.png](../etapa-05.1-piloto-v0/screenshots/dashboard-operador-light-1440.png)

| # | Antes | Depois | Motivo / achado | Benefício | Perdas | Classe |
|---|---|---|---|---|---|---|
| D1 | Card "Caixa operacional" mostrava "Caixa aberto" e "Vender" **para qualquer usuário**, sem dizer de quem era o caixa | Mostra `Operador: <nome>`; distingue "Seu caixa aberto"/"Sua sessão" de "Aberto por outro operador", com orientação e CTA "Gerenciar caixas" | `UX-ARG-002` (P0) | O usuário sabe, antes de clicar, se conseguirá vender | — | **FUN/OPE — principal ganho do piloto** |
| D2 | Resumo e últimas vendas consultados em sequência | 3 consultas em paralelo (`Promise.allSettled`), incluindo sessões abertas | `UX-ARG-034` | Tela completa mais cedo; falha de uma consulta não derruba as outras | +1 requisição por carga | TÉC |
| D3 | Saudação com emoji no header + subtítulo "Aqui está o que está acontecendo…" + linha "Movimento de hoje · data" à direita | Saudação como `<h1>` no corpo, "Movimento de hoje · data" como subtítulo, botões "Atualizar" e "Abrir PDV" | `UX-ARG-007` | Menos linhas no topo | Tom acolhedor do emoji | EST |
| D4 | KPIs com ícone à esquerda do título, valor no rodapé, altura 136px | Ícone à direita, valor logo abaixo, ~106px | `UX-ARG-014` | ~30px verticais | — | **EST** |
| D5 | Chip "Faturada" verde sólido | Chip tonal com ponto | `UX-ARG-011` | Coerência com o restante dos status | Leitura instantânea de "concluído" um pouco menor | EST |
| D6 | Cores literais em ícones/alertas | Tokens semânticos | `TEC-002` | Coerência no escuro | — | TÉC |
| D7 | — | Botão "Atualizar" | Recarregar sem F5 | Pequeno | — | FUN |

**Avaliação honesta do Dashboard:** comparando `05-dashboard-admin-light-1440.png` com `dashboard-admin-light-1440.png`, a composição é praticamente a mesma (6 KPIs, caixa + ações rápidas, vendas + alertas). Fora o D1, as mudanças são de acabamento.

---

## 3. Menu lateral — proposta de refinamento (para aprovação)

### 3.1 Objetivo

Combinar, sem conflito: menu **fixado expandido**, menu **recolhido**, **expansão temporária por hover**, **submenus flutuantes ao clicar**, **teclado** e **touch**, preservando a escolha do usuário.

### 3.2 Modelo de estados

```mermaid
stateDiagram-v2
    [*] --> Fixado: preferência fixado=true
    [*] --> Recolhido: preferência fixado=false
    Fixado --> Recolhido: Recolher (clique ou atalho)
    Recolhido --> Fixado: Fixar (clique no pino)
    Recolhido --> ExpandidoTemporario: hover com intenção (dispositivo com mouse e opção ativa)
    ExpandidoTemporario --> Recolhido: ponteiro sai (atraso de tolerância) / Esc / navegação
    ExpandidoTemporario --> Fixado: clique no pino
    Recolhido --> SubmenuFlutuante: clique, Enter ou seta direita no ícone de grupo
    SubmenuFlutuante --> Recolhido: Esc, seta esquerda, clique fora ou navegação
```

| Estado | Largura reservada no layout | Apresentação | Clique em grupo |
|---|---|---|---|
| **Fixado** | 244px | Coluna completa, acordeão inline | Abre/fecha acordeão |
| **Recolhido** | 64px | Rail de ícones com tooltip | **Submenu flutuante (popover)** — comportamento aprovado |
| **Expandido temporário** | 64px (sobrepõe o conteúdo, sem deslocá-lo) | Coluna completa de 244px por cima, com sombra de elevação | Abre/fecha acordeão |
| **Submenu flutuante** | 64px | Popover ao lado do ícone | — |

### 3.3 Regras para evitar conflito entre hover e clique

1. **Intenção de hover:** a expansão temporária só ocorre após o ponteiro permanecer ~250ms sobre o rail. Passagens rápidas não expandem.
2. **Clique vence hover:** se o usuário clicar em um ícone de grupo antes do atraso, abre-se o submenu flutuante e o temporizador de hover é cancelado. Enquanto um submenu flutuante estiver aberto, o hover não expande.
3. **Hover vence submenu já aberto?** Não. Se o rail expandir por hover, qualquer submenu flutuante aberto é fechado e o grupo correspondente aparece aberto no acordeão — um único mecanismo visível por vez.
4. **Saída com tolerância:** ao sair da coluna temporária, ela recolhe após ~300ms; voltar ao menu nesse intervalo cancela o recolhimento (evita fechamento acidental na diagonal).
5. **Sem deslocamento de layout:** o estado temporário é sobreposto (`position: absolute`), nunca empurra o conteúdo — mesmo comportamento da baseline.
6. **Preferência do usuário:** além de "Fixar menu", uma opção **"Expandir ao passar o mouse"** (padrão: ligada), persistida em `localStorage` (ex.: `novexa-menu-hover`). Quem não gosta de hover desliga e passa a usar só os submenus flutuantes.
7. Um **pino** no topo da coluna expandida (temporária ou fixada) alterna "Fixar/Desafixar", recuperando a semântica original do interruptor.

### 3.4 Teclado

- `Tab` entra no rail sem disparar expansão (foco não é hover).
- No rail recolhido: `Enter`, `Espaço` ou `→` em um grupo abrem o submenu flutuante com foco no primeiro item; `↑`/`↓` percorrem itens; `Esc` ou `←` fecham e **devolvem o foco ao ícone** (restaura o contrato da baseline).
- Na coluna expandida: `→` abre o acordeão do grupo e foca o 1º subitem; `←` fecha e volta ao grupo; `Esc` recolhe a coluna temporária.
- Atalho opcional para alternar fixação (ex.: `Ctrl+B` já é usado no PDV — sugerir `Ctrl+\`), a validar com o PO.

### 3.5 Touch

- Detecção por capacidade, não por largura: `(hover: hover) and (pointer: fine)` habilita hover; caso contrário, hover fica desativado.
- **Tablet (≥ 600px, touch):** rail recolhido; toque no ícone de grupo abre o submenu flutuante; o pino/botão de expandir abre a coluna sobreposta com fundo escurecido, fechando ao tocar fora ou navegar.
- **Mobile (< 600px):** manter Drawer + barra inferior (ganho de 72px), **sujeito à validação do PO**, que ainda não comentou esse ponto. Alternativa: barra inferior com Início, PDV, Vendas e Menu (Produtos é menos frequente para o caixa).

### 3.6 Ajustes associados

- Abrir por padrão **apenas o grupo da rota atual** no acordeão (hoje Cadastros e Vendas abrem sempre e empurram Financeiro para baixo da dobra em 768px).
- Restaurar a faixa navy como elemento de identidade do rail recolhido (opcional, ver seção 5).
- Manter nomes acessíveis estáveis e alinhar os testes `layout`/`sidebar-fixar` com o Codex.
- Arquivos afetados: `Sidebar.tsx`, `MainLayout.tsx`, possivelmente `layoutTokens.ts` — todos de alto risco de conflito (edição serializada).

---

## 4. Tela de login — justificativa e avaliação

**Por que foi removida:** a decisão juntou três motivos: (a) corrigir o contraste do tema escuro; (b) remover o card com números fictícios e o `gradient-text`, listados como anti-padrões na direção visual; (c) migrar `Login.css` para estilos do tema.

**A remoção era necessária?** **Não.** Revisando a causa raiz:

- O problema de contraste estava **somente no card de acesso**: `Login.css` fixava cores escuras de texto (`#273848`, `#14273a`) sobre o `Paper`, que no tema escuro fica escuro. O painel esquerdo era sempre escuro e legível nos dois temas. Bastava trocar as cores do card por tokens do tema.
- A responsividade podia ser resolvida ocultando o card ilustrativo e os chips abaixo de 900px.
- O card "R$ 4.280,00 +12%" era uma preocupação legítima (dados fictícios em tela de produto), mas resolvível com uma ilustração claramente esquemática, sem apagar a composição inteira.

**Conclusão:** a remoção da composição visual e a troca do símbolo gráfico foram **preferência estética** aplicada além do necessário. Resultou em perda de identidade.

**Evolução futura registrada (não implementar agora):**
> **LOGIN-ID-01 — Login com identidade própria do Novexa ERP.** Restaurar o símbolo "N" geométrico como ativo de marca (SVG versionado); compor o painel institucional com elementos do próprio produto — por exemplo, recorte esquemático da barra de comandos do PDV, cupom/etiqueta de preço, leitor de código de barras ou miniatura do Dashboard com dados rotulados como ilustrativos —; manter a correção de contraste via tokens; manter o mobile sem rolagem. Prioridade sugerida: P2, após a aprovação da linguagem visual do shell.

---

## 5. Avaliação crítica

### 5.1 O que é evolução real da experiência

| Mudança | Por quê |
|---|---|
| Titularidade do caixa no Dashboard (D1) | Evita a contradição que levava o operador ao bloqueio no PDV |
| Contraste do login escuro (L1) | Era um bloqueio P0 de acesso |
| +72px de largura no mobile (N7) | 18,5% de área útil recuperada |
| `<h1>` único e breadcrumb (N8) | Acessibilidade e orientação |
| `ptBR`, foco visível no claro, alvos maiores (T3, T4, T10) | Acessibilidade e coerência |
| Grupos sem painel sobreposto (N2) + popover no recolhido | Aprovado pelo PO |

### 5.2 O que é estrutural (necessário, mas invisível)

Tokens reativos (T1, T2), consultas paralelas (D2), `KpiCard`/`StatusChip` canônicos (T8, T9). Valor real para as próximas ondas, pouco perceptível hoje.

### 5.3 O que foi preferência estética

Sombra zero e raio 8px (T6), ajuste fino da paleta (T7), botões sem pílula (T5), KPIs reorganizados (D4), chip tonal (D5), remoção do emoji (D3), composição do login (L2).

### 5.4 Regressões a corrigir

1. Expansão por hover da Sidebar (N3).
2. Navegação por setas e retorno de foco (N5).
3. Semântica de "Fixar menu" (N4).
4. Símbolo gráfico da marca (L3) e faixa navy do shell (N1).
5. Redundância de "Abrir PDV" (N10).
6. Acordeão abrindo grupos que não são da rota atual (N2).
7. `Login.css` órfão (L9).
8. Seis suítes de teste desalinhadas (custo de integração com o Codex).

### 5.5 O piloto atingiu o objetivo?

**Parcialmente.** Atingiu o objetivo técnico (fundação e shell sem regressão de rotas, build/lint limpos, 0 overflow). **Não atingiu** o objetivo de referência visual significativamente superior: a direção escolhida privilegiou contenção sobre expressividade, e a base anterior já era visualmente competente.

### 5.6 Oportunidades que ficaram de fora

- **Hierarquia visual do Dashboard:** um indicador principal em destaque (faturamento do dia com comparação a ontem) em vez de 6 cards iguais; gráfico simples de vendas por hora reutilizando Recharts sob lazy load.
- **Pílula de status do caixa no `AppHeader`** (prevista na spec 2.4 e não implementada) — levaria o D1 para todas as telas.
- **Breadcrumb navegável** e **KPIs clicáveis** levando à listagem filtrada.
- **Identidade de marca no shell:** faixa navy, símbolo "N", uso deliberado do verde para estados ativos.
- **Densidade de listagens:** `AppTable` com coluna de ações fixa (Onda 2) — é onde o usuário mais sentiria diferença no dia a dia.
- **Datas `dd/mm/aaaa`** nos filtros (ainda `mm/dd/yyyy`, visível em Contas a Receber).
- **Busca global / paleta de comandos** (ex.: `Ctrl+K`) para operadores frequentes.
- **Estados vazios ilustrados** e mensagens com ação direta.

---

## 6. Evidências comparativas (nomes corretos)

| Tela | Antes (`etapa-03.2-auditoria-argon/screenshots/`) | Depois (`etapa-05.1-piloto-v0/screenshots/`) |
|---|---|---|
| Login escuro 1440 | `01-login-desktop-1440.png` | `login-dark-1440.png` |
| Login claro 1440 | `01b-login-light-1440.png` | `login-light-1440.png` |
| Login mobile 390 | `03-login-mobile-390-fullpage.png` | `login-light-390.png`, `login-dark-390.png` |
| Dashboard ADMIN claro 1440 | `05-dashboard-admin-light-1440.png` | `dashboard-admin-light-1440.png` |
| Dashboard escuro 1440 | `42-dashboard-dark-1440.png` | `dashboard-admin-dark-1440.png` |
| Dashboard 1366 | `45-notebook-1366x768-dashboard.png` | `dashboard-admin-light-1366.png` |
| Dashboard 1024 | `49-tablet-1024x768-dashboard.png` | `dashboard-admin-light-1024.png` |
| Dashboard mobile | `52-mobile-390x844-dashboard.png` | `dashboard-admin-light-390.png` |
| Menu mobile aberto | `52b-mobile-390x844-menu-aberto.png` | `dashboard-admin-light-390-drawer.png` |
| Sidebar com grupo aberto | `06-sidebar-3-colunas-sobrepostas.png` | `dashboard-admin-light-1440.png` (acordeão) |
| Menu recolhido | `27b-contas-receber-1440-menu-recolhido.png` | `dashboard-admin-light-1440-recolhida.png` |
| Dashboard OPERADOR | `57-operador-dashboard-1440.png` | `dashboard-operador-light-1440.png` |
| Produtos escuro | `43b-produtos-dark-1440.png` | `modulo-produtos-dark-1366.png` |

> Limitação: o estado "expandido por hover" da baseline não foi capturado na Etapa 03.2; recomenda-se capturá-lo a partir de `b0c2d01a` caso o PO queira o comparativo visual desse comportamento.

---

## 7. Decisões solicitadas ao responsável pelo produto

1. Aprovar o modelo de estados da Sidebar (seção 3), incluindo a opção "Expandir ao passar o mouse" (padrão ligada).
2. Confirmar se o mobile mantém Drawer + barra inferior e quais 4 atalhos a barra deve ter.
3. Autorizar uma **Etapa 05.1.2** de correção das regressões (5.4) e de reforço de identidade (faixa navy, símbolo, Dashboard com indicador principal, pílula de caixa no header), antes da Onda 2.
4. Confirmar o registro de **LOGIN-ID-01** como evolução futura.
