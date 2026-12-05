## ADDED Requirements

### Requirement: Descrição opcional na publicação
O backend SHALL avaliar a publicação sem gerar aviso, confirmação ou impedimento pela ausência de descrição. A descrição cadastral e a projeção pública da versão 0.3.0 SHALL ser preservadas.

#### Scenario: Produto elegível sem descrição
- **WHEN** o produto sem descrição não possui outros avisos ou bloqueios
- **THEN** a publicação pode ser efetuada diretamente e o produto não integra o total de avisos e bloqueios

#### Scenario: Produto sem imagem
- **WHEN** o produto não tem imagem cadastrada
- **THEN** a gestão mostra o aviso Sem imagem, mantém a confirmação aplicável e o Site-Loja mantém o fallback existente

### Requirement: Indicadores como filtros do catálogo administrativo
O catálogo administrativo SHALL exibir os quatro totais do conjunto completo da loja, com contagem única por produto em cada indicador, e permitir usar cada card como filtro combinado com a busca.

#### Scenario: Alternar filtros e buscar
- **WHEN** o lojista alterna o card ou escolhe Todos ou Publicáveis
- **THEN** a página volta ao início, a busca é preservada e apenas a situação selecionada determina a listagem

#### Scenario: Não publicados inclui bloqueados
- **WHEN** o lojista seleciona Não publicados
- **THEN** são incluídos todos os produtos sem publicação ativa na loja, inclusive produtos com bloqueio

#### Scenario: Sem imagem independe de publicação
- **WHEN** o lojista seleciona Sem imagem
- **THEN** produtos publicados ou não são consultados pela mesma regra do indicador

### Requirement: Detalhamento de publicação compacto
A coluna Publicação SHALL mostrar a situação do vínculo e as contagens de avisos ou bloqueios. O detalhamento SHALL ser aberto por teclado ou ponteiro sem aumentar a altura da linha.

#### Scenario: Consultar aviso ou bloqueio
- **WHEN** o lojista abre as pendências de um produto
- **THEN** o popover exibe as mensagens e a orientação aplicável sem repetir a ação Editar cadastro
