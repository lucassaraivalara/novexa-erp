package br.com.novexa.erp.service;

import br.com.novexa.erp.entity.EmpresaEntity;
import br.com.novexa.erp.entity.OrigemMovimentacaoEstoque;
import br.com.novexa.erp.entity.ProdutoEntity;
import br.com.novexa.erp.entity.TipoMovimentacaoEstoque;
import br.com.novexa.erp.exception.ProdutoCodigoDuplicadoException;
import br.com.novexa.erp.exception.ProdutoInvalidoException;
import br.com.novexa.erp.exception.ProdutoNotFoundException;
import br.com.novexa.erp.repository.ProdutoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.com.novexa.erp.storage.ArquivoStorageService;
import br.com.novexa.erp.security.UsuarioAutenticado;
import org.springframework.web.multipart.MultipartFile;


import java.math.BigDecimal;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.Locale;

@Service
public class ProdutoService {
    private static final com.fasterxml.jackson.databind.ObjectMapper JSON = new com.fasterxml.jackson.databind.ObjectMapper();
    @org.springframework.beans.factory.annotation.Autowired private ComposicaoProdutoService composicoes;
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private PublicacaoProdutoLojaService publicacoesLoja;
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private CatalogoPublicoLojaService catalogoPublicoLojaService;
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private br.com.novexa.erp.repository.ItemVendaRepository itensVenda;
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private br.com.novexa.erp.repository.MovimentacaoEstoqueRepository movimentacoesEstoque;
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private br.com.novexa.erp.repository.EntradaMercadoriaRepository entradasMercadoria;
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private br.com.novexa.erp.repository.PublicacaoProdutoLojaRepository publicacoesProdutoLoja;
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private br.com.novexa.erp.storage.ProdutoImagemProcessador processadorImagem = new br.com.novexa.erp.storage.ProdutoImagemProcessador();

    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final long TAMANHO_MAXIMO_IMAGEM = 2L * 1024 * 1024;

    private final ProdutoRepository produtoRepository;
    private final EmpresaService empresaService;
    private final ArquivoStorageService arquivoStorageService;
    private final br.com.novexa.erp.repository.FornecedorRepository fornecedorRepository;

    private final br.com.novexa.erp.repository.CategoriaProdutoRepository categorias;
    private final br.com.novexa.erp.repository.SubcategoriaProdutoRepository subcategorias;
    private final br.com.novexa.erp.repository.MarcaRepository marcas;
    private final br.com.novexa.erp.repository.ProdutoFornecedorRepository vinculosFornecedores;
    private final br.com.novexa.erp.repository.UsuarioRepository usuarios;
    private final br.com.novexa.erp.repository.ProdutoAuditoriaRepository auditoria;
    private final br.com.novexa.erp.repository.ProdutoImagemRepository produtoImagens;
    private final ProdutoImagemLimpezaService limpezaImagens;
    private final MovimentacaoEstoqueService movimentacaoEstoque;

    public record CustoKitAntes(BigDecimal custo,
            List<br.com.novexa.erp.dto.ProdutoHistoricoPrecoResponseDTO.ComponenteResponsavel> componentes) { }

    public ProdutoService(
            ProdutoRepository produtoRepository,
            EmpresaService empresaService,
            @org.springframework.context.annotation.Lazy ArquivoStorageService arquivoStorageService,
            br.com.novexa.erp.repository.FornecedorRepository fornecedorRepository,
            br.com.novexa.erp.repository.CategoriaProdutoRepository categorias,
            br.com.novexa.erp.repository.SubcategoriaProdutoRepository subcategorias,
            br.com.novexa.erp.repository.MarcaRepository marcas,
            br.com.novexa.erp.repository.ProdutoFornecedorRepository vinculosFornecedores,
            br.com.novexa.erp.repository.UsuarioRepository usuarios,
            br.com.novexa.erp.repository.ProdutoAuditoriaRepository auditoria,
            br.com.novexa.erp.repository.ProdutoImagemRepository produtoImagens,
            ProdutoImagemLimpezaService limpezaImagens,
            MovimentacaoEstoqueService movimentacaoEstoque
    ) {
        this.produtoRepository = produtoRepository;
        this.empresaService = empresaService;
        this.arquivoStorageService = arquivoStorageService;
        this.fornecedorRepository = fornecedorRepository;
        this.categorias = categorias; this.subcategorias = subcategorias; this.marcas = marcas;
        this.vinculosFornecedores = vinculosFornecedores;
        this.usuarios = usuarios;
        this.auditoria = auditoria;
        this.produtoImagens = produtoImagens;
        this.limpezaImagens = limpezaImagens;
        this.movimentacaoEstoque = movimentacaoEstoque;
    }

    @Transactional
    public ProdutoEntity salvar(ProdutoEntity produto, Long empresaId) {
        return salvar(produto, empresaId, null);
    }

    @Transactional
    public ProdutoEntity salvar(ProdutoEntity produto, Long empresaId, Long fornecedorId) {
        return salvar(produto, empresaId, fornecedorId, null);
    }

    @Transactional
    public ProdutoEntity salvar(ProdutoEntity produto, Long empresaId, Long fornecedorId, br.com.novexa.erp.dto.ProdutoRequestDTO classificacao) {
        return salvar(produto, empresaId, fornecedorId, classificacao, null);
    }

    @Transactional
    public ProdutoEntity salvar(ProdutoEntity produto, Long empresaId, Long fornecedorId,
            br.com.novexa.erp.dto.ProdutoRequestDTO classificacao, Long usuarioId) {
        EmpresaEntity empresa = buscarEmpresa(empresaId);
        BigDecimal estoqueInicial = classificacao == null ? null : classificacao.getEstoqueInicial();
        produto.setEmpresa(empresa);
        if (classificacao != null && classificacao.getComponentes() != null && composicoes != null)
            composicoes.bloquearAlteracoesPreco(empresaId);
        aplicarClassificacao(produto, empresaId, classificacao);
        produto.setFornecedorPrincipal(buscarFornecedor(fornecedorId, empresaId));
        prepararDados(produto, null);
        if (estoqueInicial != null && estoqueInicial.signum() > 0) {
            if (!Boolean.TRUE.equals(empresa.getControlaEstoque()))
                throw new ProdutoInvalidoException("O controle de estoque está desativado para esta empresa.");
            if (!Boolean.TRUE.equals(produto.getControlaEstoque()))
                throw new ProdutoInvalidoException("Produto sem controle de estoque não recebe estoque inicial.");
            if (produto.isComposto())
                throw new ProdutoInvalidoException("Kit/Combo não recebe estoque físico. Movimente os componentes.");
            if (!Boolean.TRUE.equals(produto.getAtivo()))
                throw new ProdutoInvalidoException("Produto inativo não recebe estoque inicial.");
            if (usuarioId == null)
                throw new ProdutoInvalidoException("Informe o usuário responsável pelo estoque inicial.");
        }
        validarCodigosDuplicados(produto, empresaId, null);

        // Mesma ordem da edição: componentes antes do numerador adquirido no INSERT.
        if (classificacao != null && classificacao.getComponentes() != null)
            composicoes.bloquearEdicao(null, empresaId, classificacao.getComponentes());

        if (classificacao != null) validarVinculos(produto, empresaId, classificacao);
        var salvo=produtoRepository.save(produto);
        if (classificacao != null) composicoes.gravar(salvo, classificacao);
        if (classificacao != null) gravarVinculos(salvo, empresaId, classificacao);
        if (estoqueInicial != null && estoqueInicial.signum() > 0) {
            movimentacaoEstoque.movimentar(empresaId, salvo.getId(), usuarioId,
                    TipoMovimentacaoEstoque.ENTRADA, OrigemMovimentacaoEstoque.MANUAL,
                    estoqueInicial, "Estoque inicial no cadastro do produto");
        }
        return salvo;
    }

    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<ProdutoEntity> listarPagina(Long empresaId, String busca,
            String campoBusca, String situacao, String situacaoEstoque, int page, int size, String sort) {
        return listarPagina(empresaId, busca, campoBusca, situacao, situacaoEstoque, page, size, sort, null, null, null);
    }

    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<ProdutoEntity> listarPagina(Long empresaId, String busca,
            String campoBusca, String situacao, String situacaoEstoque, int page, int size, String sort,
            Long categoriaId, Long subcategoriaId, Long marcaId) {
        // A subcategoria isolada é um filtro válido, sem exigir seleção redundante da categoria.
        if (categoriaId != null) buscarCategoria(categoriaId, empresaId);
        if (marcaId != null) buscarMarca(marcaId, empresaId);
        if (subcategoriaId != null) {
            var sub = buscarSubcategoria(subcategoriaId, empresaId);
            if (categoriaId != null && !categoriaId.equals(sub.getCategoria().getId()))
                throw new ProdutoInvalidoException("A subcategoria não pertence à categoria selecionada.");
        }
        var pageable = br.com.novexa.erp.util.Paginacao.criar(page, size, sort,
                java.util.Set.of("id", "codigoInterno", "nome", "precoVenda", "estoqueAtual", "estoqueMinimo", "ativo"),
                org.springframework.data.domain.Sort.Direction.ASC);
        if (campoBusca != null && !java.util.Set.of("nome", "codigoInterno", "codigoBarras").contains(campoBusca))
            throw br.com.novexa.erp.util.Paginacao.invalida("Campo de busca invalido.");
        if (situacao != null && !java.util.Set.of("ativos", "inativos", "todos").contains(situacao))
            throw br.com.novexa.erp.util.Paginacao.invalida("Situacao invalida.");
        if (situacaoEstoque != null && !java.util.Set.of("baixo", "zerado", "negativo", "normal", "semControle").contains(situacaoEstoque))
            throw br.com.novexa.erp.util.Paginacao.invalida("Situacao de estoque invalida.");
        if (pageable.getSort().stream().anyMatch(o -> o.getProperty().equals("estoqueAtual")))
            pageable=org.springframework.data.domain.PageRequest.of(pageable.getPageNumber(),pageable.getPageSize(),org.springframework.data.domain.Sort.by(pageable.getSort().stream().map(o -> new org.springframework.data.domain.Sort.Order(o.getDirection(),o.getProperty().equals("estoqueAtual")?"saldoDisponivel":o.getProperty())).toList()));
        Boolean ativo = "ativos".equals(situacao) ? Boolean.TRUE : "inativos".equals(situacao) ? Boolean.FALSE : null;
        return produtoRepository.listarPagina(empresaId, ativo,
                busca == null ? "" : busca.trim(), campoBusca, situacaoEstoque, categoriaId, subcategoriaId, marcaId, pageable);
    }

    public ProdutoEntity buscarPorId(Long id, Long empresaId) {
        buscarEmpresa(empresaId);

        return produtoRepository.findByIdAndEmpresaId(id, empresaId)
                .orElseThrow(() -> new ProdutoNotFoundException(
                        "Produto não encontrado para a empresa informada."
                ));
    }

    @Transactional(readOnly = true)
    public br.com.novexa.erp.dto.ProdutoHistoricoPrecoResponseDTO consultarHistoricoPrecos(
            Long produtoId, Long empresaId, String tipo, int page, int size) {
        var produto = buscarPorId(produtoId, empresaId);
        var campos = switch (tipo == null ? "TODOS" : tipo.trim().toUpperCase(Locale.ROOT)) {
            case "TODOS" -> List.of("preco_custo", "preco_custo_calculado", "preco_venda");
            case "CUSTO" -> List.of("preco_custo", "preco_custo_calculado");
            case "VENDA" -> List.of("preco_venda");
            default -> throw br.com.novexa.erp.util.Paginacao.invalida("tipo deve ser TODOS, CUSTO ou VENDA.");
        };
        var pageable = br.com.novexa.erp.util.Paginacao.criar(page, size, "dataHora,desc",
                Set.of("dataHora"), org.springframework.data.domain.Sort.Direction.DESC);
        var pagina = auditoria.listarHistoricoPrecos(empresaId, produtoId, campos, pageable);
        var ultimaAlteracao = auditoria
                .findFirstByEmpresaIdAndProdutoIdAndOrigemIsNotNullAndCampoInOrderByDataHoraDescIdDesc(
                        empresaId, produtoId, List.of("preco_custo", "preco_custo_calculado", "preco_venda"))
                .map(a -> a.dataHora)
                .orElse(null);
        var historico = br.com.novexa.erp.dto.PaginaResponseDTO.de(pagina, a ->
                new br.com.novexa.erp.dto.ProdutoHistoricoPrecoResponseDTO.Item(
                        a.id,
                        "preco_custo_calculado".equals(a.campo) ? "CUSTO_CALCULADO"
                                : "preco_custo".equals(a.campo) ? "CUSTO" : "VENDA",
                        new BigDecimal(a.valorAnterior),
                        new BigDecimal(a.valorNovo),
                        percentualVariacao(new BigDecimal(a.valorAnterior), new BigDecimal(a.valorNovo)),
                        a.dataHora,
                        a.usuario.getNomeUsuario(),
                        a.origem.name(),
                        a.motivo,
                        lerComponentesResponsaveis(a.componentesResponsaveis)));
        return new br.com.novexa.erp.dto.ProdutoHistoricoPrecoResponseDTO(
                produto.getId(), produto.getNome(), produto.getCodigoInterno(),
                produto.getCustoCalculado(), produto.getPrecoVenda(), ultimaAlteracao, historico);
    }

    private BigDecimal percentualVariacao(BigDecimal anterior, BigDecimal novo) {
        if (anterior.signum() == 0) return null;
        return novo.subtract(anterior).multiply(BigDecimal.valueOf(100))
                .divide(anterior, 4, java.math.RoundingMode.HALF_UP);
    }

    private List<br.com.novexa.erp.dto.ProdutoHistoricoPrecoResponseDTO.ComponenteResponsavel>
    lerComponentesResponsaveis(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return JSON.readValue(json, new com.fasterxml.jackson.core.type.TypeReference<>() { });
        } catch (com.fasterxml.jackson.core.JsonProcessingException erro) {
            throw new IllegalStateException("Snapshot de componentes do histórico inválido.", erro);
        }
    }

    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public void registrarHistoricoPreco(
            ProdutoEntity produto,
            String campo,
            BigDecimal valorAnterior,
            BigDecimal valorNovo,
            Long usuarioId,
            br.com.novexa.erp.entity.OrigemHistoricoPrecoProduto origem,
            String motivo) {
        registrarHistoricoPreco(produto, campo, valorAnterior, valorNovo, usuarioId, origem, motivo, List.of());
    }

    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public void registrarHistoricoPreco(
            ProdutoEntity produto,
            String campo,
            BigDecimal valorAnterior,
            BigDecimal valorNovo,
            Long usuarioId,
            br.com.novexa.erp.entity.OrigemHistoricoPrecoProduto origem,
            String motivo,
            List<br.com.novexa.erp.dto.ProdutoHistoricoPrecoResponseDTO.ComponenteResponsavel> componentesResponsaveis) {
        if (valorAnterior == null || valorNovo == null || valorAnterior.compareTo(valorNovo) == 0) return;
        if (!"preco_custo".equals(campo) && !"preco_custo_calculado".equals(campo) && !"preco_venda".equals(campo))
            throw new IllegalArgumentException("Campo de preço inválido para histórico.");
        if (origem == null) throw new IllegalArgumentException("A origem da alteração de preço é obrigatória.");
        if (usuarioId == null)
            throw new ProdutoInvalidoException("Usuário autenticado obrigatório para registrar alteração de preço.");

        var usuario = usuarios.findByIdAndEmpresaId(usuarioId, produto.getEmpresa().getId())
                .orElseThrow(() -> new ProdutoInvalidoException(
                        "Usuário responsável indisponível para registrar o histórico de preços."));
        var registro = new br.com.novexa.erp.entity.ProdutoAuditoriaEntity();
        registro.empresa = produto.getEmpresa();
        registro.produto = produto;
        registro.campo = campo;
        registro.valorAnterior = valorAnterior.setScale(2).toPlainString();
        registro.valorNovo = valorNovo.setScale(2).toPlainString();
        registro.usuario = usuario;
        registro.origem = origem;
        registro.motivo = motivo;
        if (componentesResponsaveis != null && !componentesResponsaveis.isEmpty()) {
            try {
                registro.componentesResponsaveis = JSON.writeValueAsString(componentesResponsaveis);
            } catch (com.fasterxml.jackson.core.JsonProcessingException erro) {
                throw new IllegalStateException("Não foi possível salvar os componentes responsáveis pelo custo.", erro);
            }
        }
        registro.dataHora = br.com.novexa.erp.time.TempoNovexa.agora();
        auditoria.save(registro);
    }

    @org.springframework.transaction.annotation.Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public void bloquearAlteracoesPreco(Long empresaId) {
        if (composicoes != null) composicoes.bloquearAlteracoesPreco(empresaId);
    }

    @org.springframework.transaction.annotation.Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public Map<Long, CustoKitAntes> capturarCustosKitsAfetados(Long empresaId, Collection<Long> componenteIds) {
        if (composicoes == null || componenteIds == null || componenteIds.isEmpty()) return Map.of();
        var kits = composicoes.kitsAfetados(empresaId, new java.util.TreeSet<>(componenteIds));
        if (kits.isEmpty()) return Map.of();
        var kitIds = kits.stream().map(ProdutoEntity::getId).sorted().toList();
        var componentesPorKit = new java.util.TreeMap<Long, List<br.com.novexa.erp.dto.ProdutoHistoricoPrecoResponseDTO.ComponenteResponsavel>>();
        for (var componente : composicoes.atuais(empresaId, kitIds)) {
            componentesPorKit.computeIfAbsent(componente.produto.getId(), ignorado -> new java.util.ArrayList<>())
                    .add(new br.com.novexa.erp.dto.ProdutoHistoricoPrecoResponseDTO.ComponenteResponsavel(
                            componente.componente.getId(), componente.componente.getNome()));
        }
        var resultado = new java.util.TreeMap<Long, CustoKitAntes>();
        for (var kitId : kitIds) {
            var componentes = componentesPorKit.getOrDefault(kitId, List.of()).stream()
                    .sorted(java.util.Comparator.comparing(
                            br.com.novexa.erp.dto.ProdutoHistoricoPrecoResponseDTO.ComponenteResponsavel::id))
                    .toList();
            resultado.put(kitId, new CustoKitAntes(
                    composicoes.custoCalculadoAtualizado(empresaId, kitId), componentes));
        }
        return resultado;
    }

    @org.springframework.transaction.annotation.Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public void registrarCustosKitsAfetados(Map<Long, CustoKitAntes> custosAntes,
            Map<Long, BigDecimal> custosComponentesAntes, Map<Long, BigDecimal> custosComponentesDepois,
            Long empresaId, Long usuarioId, br.com.novexa.erp.entity.OrigemHistoricoPrecoProduto origem, String motivo) {
        if (custosAntes == null || custosAntes.isEmpty()) return;
        var idsAlterados = new HashSet<Long>();
        custosComponentesAntes.forEach((id, antes) -> {
            var depois = custosComponentesDepois.get(id);
            if (antes != null && depois != null && antes.compareTo(depois) != 0) idsAlterados.add(id);
        });
        if (idsAlterados.isEmpty()) return;
        custosAntes.forEach((kitId, snapshot) -> {
            var responsaveis = snapshot.componentes().stream()
                    .filter(componente -> idsAlterados.contains(componente.id())).toList();
            if (responsaveis.isEmpty()) return;
            var produto = buscarPorId(kitId, empresaId);
            var custoNovo = composicoes.custoCalculadoAtualizado(empresaId, kitId);
            registrarHistoricoPreco(produto, "preco_custo_calculado", snapshot.custo(), custoNovo,
                    usuarioId, origem, motivo, responsaveis);
        });
    }

    @Transactional(readOnly = true)
    public List<ProdutoEntity> buscarPorTermo(Long empresaId, String termo) {
        buscarEmpresa(empresaId);

        if (termo == null || termo.isBlank()) {
            return List.of();
        }

        return produtoRepository.buscarPorTermo(empresaId, termo.trim(),
                org.springframework.data.domain.PageRequest.of(0, 10));
    }
    @Transactional
    public ProdutoEntity salvarImagem(
            Long produtoId,
            MultipartFile arquivo,
            UsuarioAutenticado usuarioAutenticado
    ) {
        ProdutoEntity produto = produtoRepository
                .findByIdAndEmpresaIdWithLock(produtoId, usuarioAutenticado.empresaId())
                .orElseThrow(() -> new ProdutoNotFoundException(
                        "Produto não encontrado para a empresa informada."
                ));
        List<br.com.novexa.erp.entity.ProdutoImagemEntity> galeria = produtoImagens
                .findAllByEmpresaIdAndProduto_IdOrderByPosicaoAsc(usuarioAutenticado.empresaId(), produtoId);
        if (!galeria.isEmpty() && !java.util.Objects.equals(produto.getImagemPath(), galeria.get(0).getObjetoPath())) {
            throw new ProdutoInvalidoException("A galeria está em reconciliação; tente novamente.");
        }

        MultipartFile arquivoPreparado = prepararImagemWebp(arquivo);

        String caminhoAntigo = produto.getImagemPath();

        String novoCaminho = arquivoStorageService.salvarImagemProduto(
                usuarioAutenticado.empresaId(), produto.getId(), arquivoPreparado);
        try {
            if (galeria.isEmpty()) {
                var principal = new br.com.novexa.erp.entity.ProdutoImagemEntity();
                principal.setEmpresaId(usuarioAutenticado.empresaId());
                principal.setProduto(produto);
                principal.setPosicao((short) 0);
                principal.setObjetoPath(novoCaminho);
                principal.setTamanhoBytes(arquivoPreparado.getSize());
                produtoImagens.saveAndFlush(principal);
            } else {
                var principal = galeria.get(0);
                if (principal.getPosicao() != 0)
                    throw new ProdutoInvalidoException("A galeria está em reconciliação; tente novamente.");
                principal.setObjetoPath(novoCaminho);
                principal.setTamanhoBytes(arquivoPreparado.getSize());
                produtoImagens.saveAndFlush(principal);
            }
            produto.setImagemPath(novoCaminho);
            ProdutoEntity produtoSalvo = produtoRepository.saveAndFlush(produto);
            limparImagensAposTransacao(novoCaminho, caminhoAntigo,
                    usuarioAutenticado.empresaId(), produto.getId());
            return produtoSalvo;
        } catch (RuntimeException erroPersistencia) {
            agendarLimpeza(novoCaminho, usuarioAutenticado.empresaId(), produto.getId());
            throw erroPersistencia;
        }
    }

    @Transactional
    public ProdutoEntity removerImagem(Long produtoId, UsuarioAutenticado usuarioAutenticado) {
        ProdutoEntity produto = produtoRepository
                .findByIdAndEmpresaIdWithLock(produtoId, usuarioAutenticado.empresaId())
                .orElseThrow(() -> new ProdutoNotFoundException("Produto não encontrado para a empresa informada."));

        String caminhoAntigo = produto.getImagemPath();
        List<br.com.novexa.erp.entity.ProdutoImagemEntity> galeria = produtoImagens
                .findAllByEmpresaIdAndProduto_IdOrderByPosicaoAsc(usuarioAutenticado.empresaId(), produtoId);
        if (!galeria.isEmpty()) {
            if (!java.util.Objects.equals(caminhoAntigo, galeria.get(0).getObjetoPath()))
                throw new ProdutoInvalidoException("A galeria está em reconciliação; tente novamente.");
            produtoImagens.delete(galeria.remove(0));
            for (int i = 0; i < galeria.size(); i++) galeria.get(i).setPosicao((short) i);
            if (!galeria.isEmpty()) produtoImagens.saveAll(galeria);
            produtoImagens.flush();
        }
        produto.setImagemPath(galeria.isEmpty() ? null : galeria.get(0).getObjetoPath());
        ProdutoEntity produtoSalvo = produtoRepository.saveAndFlush(produto);

        removerImagemAnteriorAposCommit(caminhoAntigo, usuarioAutenticado.empresaId(), produto.getId());

        return produtoSalvo;
    }


    @Transactional
    public ProdutoEntity atualizar(
            Long id,
            ProdutoEntity dadosNovos,
            Long empresaId) {
        return atualizar(id, dadosNovos, empresaId, null, false);
    }

    @Transactional
    public ProdutoEntity atualizar(Long id, ProdutoEntity dadosNovos, Long empresaId,
                                  Long fornecedorId, boolean fornecedorInformado) {

        return atualizar(id, dadosNovos, empresaId, fornecedorId, fornecedorInformado, null);
    }

    @Transactional
    public ProdutoEntity atualizar(Long id, ProdutoEntity dadosNovos, Long empresaId,
                                  Long fornecedorId, boolean fornecedorInformado, br.com.novexa.erp.dto.ProdutoRequestDTO classificacao) {
        return atualizar(id, dadosNovos, empresaId, fornecedorId, fornecedorInformado, classificacao, null);
    }

    @Transactional(readOnly = true)
    public br.com.novexa.erp.dto.ContextoConversaoKitDTO consultarContextoConversaoKit(Long id, Long empresaId) {
        ProdutoEntity produto = buscarPorId(id, empresaId);
        boolean vendasAnt = itensVenda != null && itensVenda.existsVendaFaturadaComProduto(empresaId, id);
        long vendasAbertas = itensVenda == null ? 0L : itensVenda.contarVendasAbertasComProduto(empresaId, id);
        boolean movsAnt = movimentacoesEstoque != null && movimentacoesEstoque.existsByEmpresaIdAndProdutoId(empresaId, id);
        long entradasRascunho = entradasMercadoria == null ? 0L : entradasMercadoria.contarEntradasRascunhoComProduto(empresaId, id);
        boolean publicadoLoja = publicacoesProdutoLoja != null && publicacoesProdutoLoja.existsByEmpresa_IdAndProduto_IdAndPublicadoTrue(empresaId, id);
        var dependentes = composicoes == null ? List.<ComposicaoProdutoService.Dependente>of() : composicoes.kitsDependentes(id, empresaId);
        return new br.com.novexa.erp.dto.ContextoConversaoKitDTO(
                produto.isComposto(),
                produto.getEstoqueAtual() == null ? ZERO : produto.getEstoqueAtual(),
                produto.getUnidadeMedida(),
                Boolean.TRUE.equals(produto.getControlaEstoque()),
                produto.getPrecoCusto() == null ? ZERO : produto.getPrecoCusto(),
                vendasAnt,
                movsAnt,
                entradasRascunho > 0,
                entradasRascunho,
                vendasAbertas > 0,
                vendasAbertas,
                publicadoLoja,
                dependentes
        );
    }

    @Transactional
    public ProdutoEntity atualizar(Long id, ProdutoEntity dadosNovos, Long empresaId,
                                  Long fornecedorId, boolean fornecedorInformado, br.com.novexa.erp.dto.ProdutoRequestDTO classificacao,
                                  Long usuarioAuditoriaId) {
        // Ownership antes de qualquer validacao de composicao: produto de outra empresa deve 404.
        buscarEmpresa(empresaId);
        bloquearAlteracoesPreco(empresaId);
        ProdutoEntity produtoExistente = produtoRepository.findByIdAndEmpresaIdWithLock(id, empresaId)
                .orElseThrow(() -> new ProdutoNotFoundException("Produto não encontrado para a empresa informada."));
        if (classificacao != null && classificacao.getComponentes() != null) composicoes.bloquearEdicao(id, empresaId, classificacao.getComponentes());
        else if (composicoes != null) composicoes.bloquearEdicao(id,empresaId,java.util.List.of());
        var compostoAntes = produtoExistente.isComposto();
        var controlaEstoqueAntes = produtoExistente.getControlaEstoque();
        var precoCustoAntes = produtoExistente.getPrecoCusto();
        var precoVendaAntes = produtoExistente.getPrecoVenda();
        var estoqueFisicoAntes = produtoExistente.getEstoqueAtual();
        var ativoAntes = produtoExistente.getAtivo();
        var composicaoVersaoAntes = produtoExistente.getComposicaoVersao();
        var custoCalculadoAntes = produtoExistente.getCustoCalculado();
        boolean componentesInformados = classificacao != null && classificacao.getComponentes() != null;
        var composicaoAntes = componentesInformados && composicoes != null
                ? composicoes.atuais(empresaId, List.of(id)) : List.<br.com.novexa.erp.entity.ComponenteProdutoEntity>of();
        Map<Long, CustoKitAntes> kitsDependentesAntes = !compostoAntes && precoCustoAntes != null
                && dadosNovos.getPrecoCusto() != null && precoCustoAntes.compareTo(dadosNovos.getPrecoCusto()) != 0
                ? capturarCustosKitsAfetados(empresaId, List.of(id)) : Map.of();
        if (classificacao != null && classificacao.getComposto() != null) {
            if (compostoAntes && !Boolean.TRUE.equals(classificacao.getComposto())) {
                throw new ProdutoInvalidoException("A conversão de Kit/Combo para produto simples não é permitida nesta operação.");
            }
            if (!compostoAntes && Boolean.TRUE.equals(classificacao.getComposto()) && composicoes != null) {
                var kits = composicoes.kitsDependentes(id, empresaId);
                if (!kits.isEmpty()) {
                    String dependentes = kits.stream()
                            .map(ComposicaoProdutoService.Dependente::nome)
                            .collect(Collectors.joining(", "));
                    throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT,
                            "Este produto é componente de outro(s) Kit/Combo(s) (" + dependentes + "). Remova-o dessas composições antes de convertê-lo em Kit/Combo, pois kits aninhados não são permitidos.");
                }
            }
        }
        aplicarClassificacao(produtoExistente, empresaId, classificacao);
        prepararDados(dadosNovos, produtoExistente);
        // Vazio na edição preserva o código; geração é exclusiva da criação.
        if (dadosNovos.getCodigoInterno() == null) {
            dadosNovos.setCodigoInterno(produtoExistente.getCodigoInterno());
        }
        if (composicoes != null) composicoes.validarAlteracaoFisica(produtoExistente,dadosNovos);
        validarCodigosDuplicados(dadosNovos, empresaId, id);
        if (fornecedorInformado) produtoExistente.setFornecedorPrincipal(buscarFornecedor(fornecedorId, empresaId));

        produtoExistente.setCodigoInterno(dadosNovos.getCodigoInterno());
        produtoExistente.setCodigoBarras(dadosNovos.getCodigoBarras());
        produtoExistente.setNome(dadosNovos.getNome());
        produtoExistente.setDescricao(dadosNovos.getDescricao());
        produtoExistente.setUnidadeMedida(dadosNovos.getUnidadeMedida());
        produtoExistente.setPrecoCusto(dadosNovos.getPrecoCusto());
        produtoExistente.setPrecoVenda(dadosNovos.getPrecoVenda());
        produtoExistente.setEstoqueMinimo(dadosNovos.getEstoqueMinimo());
        produtoExistente.setControlaEstoque(dadosNovos.getControlaEstoque());
        produtoExistente.setAtivo(dadosNovos.getAtivo());

        if (classificacao != null) composicoes.gravar(produtoExistente, classificacao);
        if (classificacao != null) validarVinculos(produtoExistente, empresaId, classificacao);
        var salvo = produtoRepository.saveAndFlush(produtoExistente);
        if (!compostoAntes && !salvo.isComposto()) {
            registrarHistoricoPreco(salvo, "preco_custo", precoCustoAntes, salvo.getPrecoCusto(),
                    usuarioAuditoriaId, br.com.novexa.erp.entity.OrigemHistoricoPrecoProduto.CADASTRO_PRODUTO, null);
        }
        registrarHistoricoPreco(salvo, "preco_venda", precoVendaAntes, salvo.getPrecoVenda(),
                usuarioAuditoriaId, br.com.novexa.erp.entity.OrigemHistoricoPrecoProduto.CADASTRO_PRODUTO, null);
        if (!kitsDependentesAntes.isEmpty()) {
            registrarCustosKitsAfetados(kitsDependentesAntes, Map.of(id, precoCustoAntes),
                    Map.of(id, salvo.getPrecoCusto()), empresaId, usuarioAuditoriaId,
                    br.com.novexa.erp.entity.OrigemHistoricoPrecoProduto.CADASTRO_PRODUTO, null);
        }
        if (componentesInformados && salvo.isComposto() && composicoes != null) {
            var composicaoDepois = composicoes.atuais(empresaId, List.of(id));
            var responsaveis = diferencaComposicao(composicaoAntes, composicaoDepois);
            var custoCalculadoDepois = composicoes.custoCalculadoAtualizado(empresaId, id);
            registrarHistoricoPreco(salvo, "preco_custo_calculado", custoCalculadoAntes, custoCalculadoDepois,
                    usuarioAuditoriaId, br.com.novexa.erp.entity.OrigemHistoricoPrecoProduto.CADASTRO_PRODUTO,
                    null, responsaveis);
        }
        if (publicacoesLoja != null) publicacoesLoja.invalidarSeInelegivel(produtoExistente, usuarioAuditoriaId);
        if (classificacao != null) gravarVinculos(salvo, empresaId, classificacao);
        if (usuarioAuditoriaId != null) {
            registrarAuditoria(produtoExistente, "composto", compostoAntes, produtoExistente.isComposto(), usuarioAuditoriaId);
            if (!compostoAntes && produtoExistente.isComposto()) {
                if (estoqueFisicoAntes != null && estoqueFisicoAntes.signum() != 0) {
                    registrarAuditoria(produtoExistente, "saldo_fisico_residual", estoqueFisicoAntes.toPlainString(), estoqueFisicoAntes.toPlainString() + " (preservado)", usuarioAuditoriaId);
                }
            }
            registrarAuditoria(produtoExistente, "controla_estoque", controlaEstoqueAntes, produtoExistente.getControlaEstoque(), usuarioAuditoriaId);
            registrarAuditoria(produtoExistente, "ativo", ativoAntes, produtoExistente.getAtivo(), usuarioAuditoriaId);
            registrarAuditoria(produtoExistente, "composicao", "v" + composicaoVersaoAntes, "v" + produtoExistente.getComposicaoVersao(), usuarioAuditoriaId);
        }
        return salvo;
    }

    private List<br.com.novexa.erp.dto.ProdutoHistoricoPrecoResponseDTO.ComponenteResponsavel>
    diferencaComposicao(List<br.com.novexa.erp.entity.ComponenteProdutoEntity> antes,
            List<br.com.novexa.erp.entity.ComponenteProdutoEntity> depois) {
        var anteriores = antes.stream().collect(java.util.stream.Collectors.toMap(
                componente -> componente.componente.getId(), componente -> componente));
        var atuais = depois.stream().collect(java.util.stream.Collectors.toMap(
                componente -> componente.componente.getId(), componente -> componente));
        var ids = new java.util.TreeSet<Long>();
        ids.addAll(anteriores.keySet()); ids.addAll(atuais.keySet());
        var resultado = new java.util.ArrayList<br.com.novexa.erp.dto.ProdutoHistoricoPrecoResponseDTO.ComponenteResponsavel>();
        for (var componenteId : ids) {
            var anterior = anteriores.get(componenteId);
            var atual = atuais.get(componenteId);
            boolean mudou = anterior == null || atual == null
                    || anterior.quantidade.compareTo(atual.quantidade) != 0
                    || anterior.fator.compareTo(atual.fator) != 0
                    || !java.util.Objects.equals(anterior.unidade, atual.unidade);
            if (mudou) {
                var componente = atual != null ? atual : anterior;
                resultado.add(new br.com.novexa.erp.dto.ProdutoHistoricoPrecoResponseDTO.ComponenteResponsavel(
                        componenteId, componente.componente.getNome()));
            }
        }
        return List.copyOf(resultado);
    }

    private void registrarAuditoria(ProdutoEntity produto, String campo, Object valorAnterior, Object valorNovo, Long usuarioId) {
        if (java.util.Objects.equals(valorAnterior, valorNovo)) return;
        var usuario = usuarios.findByIdAndEmpresaId(usuarioId, produto.getEmpresa().getId())
                .orElseThrow(() -> new ProdutoInvalidoException("Usuário responsável indisponível para registrar a auditoria."));
        var registro = new br.com.novexa.erp.entity.ProdutoAuditoriaEntity();
        registro.empresa = produto.getEmpresa();
        registro.produto = produto;
        registro.campo = campo;
        registro.valorAnterior = String.valueOf(valorAnterior);
        registro.valorNovo = String.valueOf(valorNovo);
        registro.usuario = usuario;
        registro.dataHora = br.com.novexa.erp.time.TempoNovexa.agora();
        auditoria.save(registro);
    }

    @Transactional(readOnly = true)
    public List<br.com.novexa.erp.entity.ProdutoFornecedorEntity> vinculosFornecedores(Long produtoId, Long empresaId) {
        return vinculosFornecedores.findByProdutoIdAndEmpresaId(produtoId, empresaId);
    }

    @Transactional(readOnly = true)
    public Map<Long, List<br.com.novexa.erp.entity.ProdutoFornecedorEntity>> vinculosFornecedoresPorProdutos(
            Collection<Long> produtoIds, Long empresaId) {
        if (produtoIds == null || produtoIds.isEmpty()) return Map.of();
        return vinculosFornecedores.findByProdutoIdInAndEmpresaId(produtoIds, empresaId).stream()
                .collect(Collectors.groupingBy(v -> v.getProduto().getId()));
    }

    private List<br.com.novexa.erp.dto.FornecedorVinculoDTO> validarVinculos(
            ProdutoEntity produto, Long empresaId, br.com.novexa.erp.dto.ProdutoRequestDTO dados) {
        if (dados == null || !dados.isFornecedoresAdicionaisInformado()) return List.of();
        var lista = dados.getFornecedoresAdicionais() == null
                ? List.<br.com.novexa.erp.dto.FornecedorVinculoDTO>of()
                : dados.getFornecedoresAdicionais();
        Set<Long> vistos = new HashSet<>();
        for (var v : lista) {
            if (v.getFornecedorId() == null)
                throw new ProdutoInvalidoException("Informe o fornecedor de cada vínculo adicional.");
            if (!vistos.add(v.getFornecedorId()))
                throw new ProdutoInvalidoException("Fornecedor repetido na lista de vínculos adicionais.");
            // O fornecedor principal pode constar nos vínculos: a tabela é a carteira de códigos
            // de fabricante/fator por fornecedor, alimentada também pela memória da entrada (V52).
            buscarFornecedor(v.getFornecedorId(), empresaId);
        }
        return lista;
    }

    private void gravarVinculos(ProdutoEntity produto, Long empresaId, br.com.novexa.erp.dto.ProdutoRequestDTO dados) {
        var lista = validarVinculos(produto, empresaId, dados);
        if (dados == null || !dados.isFornecedoresAdicionaisInformado()) return;
        vinculosFornecedores.deleteByProdutoIdAndEmpresaId(produto.getId(), empresaId);
        for (var v : lista) {
            var vinculo = new br.com.novexa.erp.entity.ProdutoFornecedorEntity();
            vinculo.setEmpresa(produto.getEmpresa());
            vinculo.setProduto(produto);
            vinculo.setFornecedor(buscarFornecedor(v.getFornecedorId(), empresaId));
            vinculo.setCodigoReferencia(v.getCodigoReferencia() == null || v.getCodigoReferencia().isBlank()
                    ? null : v.getCodigoReferencia().trim());
            vinculo.setFatorConversao(v.getFatorConversao());
            vinculosFornecedores.save(vinculo);
        }
    }

    @Transactional
    public void inativar(Long id, Long empresaId, Long usuarioId) {
        ProdutoEntity produto = buscarPorId(id, empresaId);
        if (composicoes != null) composicoes.bloquearEdicao(id, empresaId, java.util.List.of());
        var anterior = produto.getAtivo();
        produto.setAtivo(false);
        if (publicacoesLoja != null) publicacoesLoja.invalidarSeInelegivel(produto, usuarioId);
        registrarAuditoria(produto, "ativo", anterior, false, usuarioId);
        produtoRepository.save(produto);
    }

    private void aplicarClassificacao(ProdutoEntity produto, Long empresaId, br.com.novexa.erp.dto.ProdutoRequestDTO dados) {
        if (dados == null) return;
        if (dados.isNcmInformado()) produto.setNcm(dados.getNcm());
        if (dados.isCestInformado()) produto.setCest(dados.getCest());
        var categoria = dados.isCategoriaInformada() ? buscarCategoria(dados.getCategoriaId(), empresaId) : produto.getCategoria();
        var subcategoria = dados.isSubcategoriaInformada() ? buscarSubcategoria(dados.getSubcategoriaId(), empresaId) : produto.getSubcategoria();
        var marca = dados.isMarcaInformada() ? buscarMarca(dados.getMarcaId(), empresaId) : produto.getMarca();
        if (subcategoria != null && (categoria == null || !categoria.getId().equals(subcategoria.getCategoria().getId())))
            throw new ProdutoInvalidoException("A subcategoria deve pertencer à categoria selecionada. Remova ou selecione outra subcategoria.");
        produto.setCategoria(categoria); produto.setSubcategoria(subcategoria); produto.setMarca(marca);
    }

    private br.com.novexa.erp.entity.CategoriaProdutoEntity buscarCategoria(Long id, Long empresaId) {
        if (id == null) return null;
        return categorias.findByIdAndEmpresaId(id, empresaId).orElseThrow(() ->
            new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND,
                "Categoria não encontrada para a empresa informada."));
    }

    private br.com.novexa.erp.entity.SubcategoriaProdutoEntity buscarSubcategoria(Long id, Long empresaId) {
        if (id == null) return null;
        return subcategorias.findByIdAndEmpresaId(id, empresaId).orElseThrow(() ->
            new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND,
                "Subcategoria não encontrada para a empresa informada."));
    }

    private br.com.novexa.erp.entity.MarcaEntity buscarMarca(Long id, Long empresaId) {
        if (id == null) return null;
        return marcas.findByIdAndEmpresaId(id, empresaId).orElseThrow(() ->
            new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND,
                "Marca não encontrada para a empresa informada."));
    }

    private EmpresaEntity buscarEmpresa(Long empresaId) {
        return empresaService.buscarPorId(empresaId);
    }

    private br.com.novexa.erp.entity.FornecedorEntity buscarFornecedor(Long id, Long empresaId) {
        if (id == null) return null;
        return fornecedorRepository.findByIdAndEmpresaId(id, empresaId).orElseThrow(() ->
            new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND,
                "Fornecedor não encontrado para a empresa informada."));
    }

    private void prepararDados(ProdutoEntity produto, ProdutoEntity produtoExistente) {
        produto.setCodigoInterno(normalizarCodigoInterno(produto.getCodigoInterno()));
        produto.setCodigoBarras(normalizarCodigoBarras(produto.getCodigoBarras()));
        produto.setNome(validarTextoObrigatorio(produto.getNome(), "O nome do produto é obrigatório."));
        String unidadeMedida = validarTextoObrigatorio(
                produto.getUnidadeMedida(),
                "A unidade de medida é obrigatória."
        ).toUpperCase(Locale.ROOT);
        produto.setUnidadeMedida("UN.".equals(unidadeMedida) ? "UN" : unidadeMedida);

        produto.setPrecoCusto(valorOuAnterior(
                produto.getPrecoCusto(),
                produtoExistente == null ? ZERO : produtoExistente.getPrecoCusto()
        ));
        produto.setPrecoVenda(valorObrigatorio(produto.getPrecoVenda(), "O preço de venda é obrigatório."));
        // estoqueAtual não deve ser alterado via cadastro/edição de produto.
        // Para novo produto, inicia com ZERO. Para edição, preserva o valor existente.
        if (produtoExistente != null) {
            produto.setEstoqueAtual(produtoExistente.getEstoqueAtual());
        } else {
            produto.setEstoqueAtual(ZERO);
        }
        produto.setEstoqueMinimo(valorOuAnterior(
                produto.getEstoqueMinimo(),
                produtoExistente == null ? ZERO : produtoExistente.getEstoqueMinimo()
        ));
        produto.setControlaEstoque(valorBooleanoOuAnterior(
                produto.getControlaEstoque(),
                produtoExistente == null || produtoExistente.getControlaEstoque()
        ));
        produto.setAtivo(valorBooleanoOuAnterior(
                produto.getAtivo(),
                produtoExistente == null || produtoExistente.getAtivo()
        ));

        validarValorNaoNegativo(produto.getPrecoCusto(), "O preço de custo não pode ser negativo.");
        validarValorNaoNegativo(produto.getPrecoVenda(), "O preço de venda não pode ser negativo.");
        if (produtoExistente == null) {
            validarValorNaoNegativo(produto.getEstoqueAtual(), "O estoque atual não pode ser negativo.");
        }
        validarValorNaoNegativo(produto.getEstoqueMinimo(), "O estoque mínimo não pode ser negativo.");
    }

    private void validarCodigosDuplicados(
            ProdutoEntity produto,
            Long empresaId,
            Long produtoId) {

        if (produto.getCodigoInterno() != null) {
            boolean codigoInternoDuplicado = produtoId == null
                    ? produtoRepository.existsByEmpresaIdAndCodigoInterno(
                    empresaId,
                    produto.getCodigoInterno()
            )
                    : produtoRepository.existsByEmpresaIdAndCodigoInternoAndIdNot(
                    empresaId,
                    produto.getCodigoInterno(),
                    produtoId
            );

            if (codigoInternoDuplicado) {
                throw new ProdutoCodigoDuplicadoException(
                        "Já existe um produto com este código interno na empresa informada."
                );
            }
        }

        if (produto.getCodigoBarras() != null) {
            boolean codigoBarrasDuplicado = produtoId == null
                    ? produtoRepository.existsByEmpresaIdAndCodigoBarras(
                    empresaId,
                    produto.getCodigoBarras()
            )
                    : produtoRepository.existsByEmpresaIdAndCodigoBarrasAndIdNot(
                    empresaId,
                    produto.getCodigoBarras(),
                    produtoId
            );

            if (codigoBarrasDuplicado) {
                throw new ProdutoCodigoDuplicadoException(
                        "Já existe um produto com este código de barras na empresa informada."
                );
            }
        }
    }

    private String normalizarCodigoInterno(String codigoInterno) {
        if (codigoInterno == null || codigoInterno.isBlank()) {
            return null;
        }

        String normalizado = codigoInterno.trim().toUpperCase(Locale.ROOT);
        if (normalizado.length() > 60 || normalizado.codePoints().noneMatch(Character::isLetterOrDigit)
                || normalizado.codePoints().anyMatch(Character::isISOControl)) {
            throw new ProdutoInvalidoException("Informe um código interno de até 60 caracteres, com letras ou números e sem caracteres de controle.");
        }
        return normalizado;
    }

    private String normalizarCodigoBarras(String codigoBarras) {
        if (codigoBarras == null || codigoBarras.isBlank()) {
            return null;
        }

        return codigoBarras.replaceAll("\\s", "");
    }

    private String validarTextoObrigatorio(String valor, String mensagem) {
        if (valor == null || valor.isBlank()) {
            throw new ProdutoInvalidoException(mensagem);
        }

        return valor.trim();
    }

    private BigDecimal valorObrigatorio(BigDecimal valor, String mensagem) {
        if (valor == null) {
            throw new ProdutoInvalidoException(mensagem);
        }

        return valor;
    }

    private BigDecimal valorOuAnterior(BigDecimal valor, BigDecimal valorPadrao) {
        return valor == null ? valorPadrao : valor;
    }

    private Boolean valorBooleanoOuAnterior(Boolean valor, Boolean valorPadrao) {
        return valor == null ? valorPadrao : valor;
    }

    private void validarValorNaoNegativo(BigDecimal valor, String mensagem) {
        if (valor.compareTo(ZERO) < 0) {
            throw new ProdutoInvalidoException(mensagem);
        }
    }

    private MultipartFile prepararImagemWebp(MultipartFile arquivo) {
        br.com.novexa.erp.storage.ProdutoImagemProcessador processador = this.processadorImagem != null
                ? this.processadorImagem
                : new br.com.novexa.erp.storage.ProdutoImagemProcessador();
        return processador.prepararArquivoWebp(arquivo);
    }

    private void removerImagemAnteriorAposCommit(String caminhoAntigo, Long empresaId, Long produtoId) {
        if (caminhoAntigo == null || caminhoAntigo.isBlank()) return;
        if (org.springframework.transaction.support.TransactionSynchronizationManager.isSynchronizationActive()) {
            org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
                    new org.springframework.transaction.support.TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            invalidarCatalogoPublico(empresaId);
                            agendarLimpeza(caminhoAntigo, empresaId, produtoId);
                        }
                    });
        } else {
            invalidarCatalogoPublico(empresaId);
            agendarLimpeza(caminhoAntigo, empresaId, produtoId);
        }
    }

    private void limparImagensAposTransacao(String caminhoNovo, String caminhoAntigo,
                                            Long empresaId, Long produtoId) {
        if (!org.springframework.transaction.support.TransactionSynchronizationManager.isSynchronizationActive()) {
            invalidarCatalogoPublico(empresaId);
            agendarLimpeza(caminhoAntigo, empresaId, produtoId);
            return;
        }
        org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
                new org.springframework.transaction.support.TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        invalidarCatalogoPublico(empresaId);
                        agendarLimpeza(caminhoAntigo, empresaId, produtoId);
                    }

                    @Override
                    public void afterCompletion(int status) {
                        if (status != STATUS_COMMITTED)
                            agendarLimpeza(caminhoNovo, empresaId, produtoId);
                    }
                });
    }

    private void agendarLimpeza(String caminho, Long empresaId, Long produtoId) {
        try {
            limpezaImagens.agendar(caminho, empresaId, produtoId);
        } catch (RuntimeException erro) {
            org.slf4j.LoggerFactory.getLogger(ProdutoService.class)
                    .error("Falha ao registrar limpeza de imagem de produto (empresa={}, produto={})",
                            empresaId, produtoId);
        }
    }

    private void invalidarCatalogoPublico(Long empresaId) {
        if (catalogoPublicoLojaService != null) catalogoPublicoLojaService.invalidarEmpresa(empresaId);
    }
}
