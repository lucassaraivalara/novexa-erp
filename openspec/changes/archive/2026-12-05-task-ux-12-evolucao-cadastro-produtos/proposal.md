# Proposal

## Why

O cadastro de produtos já reúne dados gerais, preço, estoque, fornecedores, composição, imagem e informações fiscais, mas a organização e as instruções não tornam os fluxos cotidianos suficientemente claros para pequenos comerciantes. Esta mudança melhora a operação dos recursos existentes, incluindo a configuração segura de produtos derivados por composição, sem criar um módulo de fabricação ou substituir as regras vigentes.

## What Changes

- Reorganizar visualmente o cadastro em abas e grupos claros, preservando identidade visual, temas, contratos, criação, edição, duplicação e cadastro rápido.
- Melhorar identificação, classificações, imagem, preço, custo, estoque, fornecedores e informações fiscais com rótulos, orientações, validações e estados acessíveis.
- Permitir cadastros contextuais de registros relacionados quando os fluxos e APIs existentes forem compatíveis, preservando o formulário principal.
- Apresentar a funcionalidade existente como Composição, mantendo o Kit/Combo reconhecível e simplificando seleção, quantidades, custo e disponibilidade.
- Expor a equivalência de venda avulsa como composição de um componente existente somente quando o consumo resultante puder ser representado exatamente na precisão atual do estoque; rejeitar configurações não representáveis sem arredondamento.
- Validar e documentar o comportamento integrado aplicável em produtos, fornecedores, imagem, estoque, venda, reversões e Loja Virtual usando exclusivamente dados sintéticos.

## Capabilities

### New Capabilities
- `produto-cadastro`: experiência e comportamento do cadastro de produto, incluindo organização dos dados existentes, classificações e fornecedores contextuais, imagem, informações fiscais opcionais, acessibilidade e preservação dos fluxos do formulário.

### Modified Capabilities
- `produto-kit-combo-conversao`: ampliar os requisitos de apresentação e configuração da composição existente para Kit/Combo e venda fracionada representável, mantendo as restrições, versionamento, snapshots e integridade da V83.

## Impact

- Frontend: formulário, diálogo, controles relacionados, cadastro rápido e testes de produtos.
- Backend: somente ajustes necessários e compatíveis com contratos existentes; sem novo domínio fiscal, motor de composição ou migration.
- Persistência e integrações: reutilizar produto, fornecedor, classificação, imagem, composição, estoque, PDV e Loja Virtual existentes; preservar as especificações permanentes da V83.
- Documentação: change OpenSpec, checkpoint da missão, evidências visuais e relatório final.
