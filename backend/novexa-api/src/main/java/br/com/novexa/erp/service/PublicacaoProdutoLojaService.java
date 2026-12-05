package br.com.novexa.erp.service;

import br.com.novexa.erp.dto.*;
import br.com.novexa.erp.entity.*;
import br.com.novexa.erp.repository.*;
import br.com.novexa.erp.security.UsuarioAutenticado;
import br.com.novexa.erp.time.TempoNovexa;
import br.com.novexa.erp.util.Paginacao;
import br.com.novexa.erp.storage.ArquivoStorageService;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly=true)
public class PublicacaoProdutoLojaService {
    private final LojaVirtualRepository lojas;
    private final ProdutoRepository produtos;
    private final PublicacaoProdutoLojaRepository publicacoes;
    private final ProdutoAuditoriaRepository auditoria;
    private final ElegibilidadePublicacaoService elegibilidade;
    private final DisponibilidadeLojaVirtualService disponibilidade;
    private final CatalogoPublicoLojaService catalogoPublico;
    private final EntityManager em;
    private final ArquivoStorageService arquivoStorage;

    public PublicacaoProdutoLojaService(LojaVirtualRepository lojas, ProdutoRepository produtos,
            PublicacaoProdutoLojaRepository publicacoes, ProdutoAuditoriaRepository auditoria,
            ElegibilidadePublicacaoService elegibilidade,
            DisponibilidadeLojaVirtualService disponibilidade, CatalogoPublicoLojaService catalogoPublico,
            EntityManager em,
            ArquivoStorageService arquivoStorage) {
        this.lojas=lojas; this.produtos=produtos; this.publicacoes=publicacoes; this.auditoria=auditoria;
        this.elegibilidade=elegibilidade; this.disponibilidade=disponibilidade; this.catalogoPublico=catalogoPublico; this.em=em;
        this.arquivoStorage=arquivoStorage;
    }

    public PaginaResponseDTO<PublicacaoProdutoLojaResponseDTO> listar(Long lojaId, Long empresaId,
            String busca, String situacao, int page, int size, String sort) {
        var loja = loja(lojaId, empresaId, false);
        String filtro = situacao == null || situacao.isBlank() ? "TODOS" : situacao.trim().toUpperCase(Locale.ROOT);
        if (!Set.of("TODOS", "PUBLICADOS", "NAO_PUBLICADOS", "DISPONIVEIS", "PENDENTES", "SEM_IMAGEM").contains(filtro))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Filtro de situação inválido.");
        Pageable pageable = Paginacao.criar(page, size, sort, Set.of("id", "nome"), Sort.Direction.ASC);
        var termo = busca == null ? "" : busca.trim();
        var pagina = Set.of("DISPONIVEIS", "PENDENTES", "SEM_IMAGEM").contains(filtro)
                ? filtrarPorEstado(loja, empresaId, lojaId, termo, filtro, pageable)
                : publicacoes.listarProdutos(empresaId, lojaId, termo, filtro, pageable);
        var ids = pagina.getContent().stream().map(ProdutoEntity::getId).toList();
        var vinculos = ids.isEmpty() ? Map.<Long, PublicacaoProdutoLojaEntity>of()
                : publicacoes.findByEmpresa_IdAndLoja_IdAndProduto_IdIn(empresaId, lojaId, ids).stream()
                .collect(Collectors.toMap(v -> v.getProduto().getId(), Function.identity()));
        return PaginaResponseDTO.de(pagina, p -> resposta(loja, p, vinculos.get(p.getId())));
    }

    private Page<ProdutoEntity> filtrarPorEstado(LojaVirtualEntity loja, Long empresaId, Long lojaId,
            String busca, String filtro, Pageable pageable) {
        List<ProdutoEntity> todos = new ArrayList<>();
        int pagina = 0;
        Page<ProdutoEntity> atual;
        do {
            atual = publicacoes.listarProdutos(empresaId, lojaId, busca, "TODOS",
                    PageRequest.of(pagina++, 400, pageable.getSort()));
            todos.addAll(atual.getContent());
        } while (atual.hasNext());
        Set<Long> publicados = publicacoes.findAllByEmpresa_IdAndLoja_IdOrderByProduto_IdAsc(empresaId, lojaId).stream()
                .filter(PublicacaoProdutoLojaEntity::isPublicado)
                .map(vinculo -> vinculo.getProduto().getId()).collect(Collectors.toSet());
        List<ProdutoEntity> filtrados = todos.stream().filter(produto -> {
            if (filtro.equals("SEM_IMAGEM")) return ElegibilidadePublicacaoService.semImagem(produto);
            var elegibilidadeAtual = disponibilidade.avaliar(produto).elegibilidade();
            if (filtro.equals("DISPONIVEIS")) {
                return !publicados.contains(produto.getId()) && loja.isAtivo() && elegibilidadeAtual.elegivel();
            }
            return possuiPendencias(loja, elegibilidadeAtual);
        }).toList();
        int inicio = Math.toIntExact(Math.min(pageable.getOffset(), filtrados.size()));
        int fim = Math.min(inicio + pageable.getPageSize(), filtrados.size());
        return new PageImpl<>(filtrados.subList(inicio, fim), pageable, filtrados.size());
    }

    private boolean possuiPendencias(LojaVirtualEntity loja, ElegibilidadePublicacaoService.Resultado estado) {
        return !loja.isAtivo() || !estado.elegivel() || !estado.pendencias().isEmpty();
    }

    public PublicacaoProdutoLojaResponseDTO consultar(Long lojaId, Long produtoId, Long empresaId) {
        var loja = loja(lojaId, empresaId, false);
        var produto = produtos.findByIdAndEmpresaId(produtoId, empresaId).orElseThrow(() -> naoEncontrado("Produto"));
        return resposta(loja, produto, publicacoes.findByEmpresa_IdAndLoja_IdAndProduto_Id(empresaId, lojaId, produtoId).orElse(null));
    }

    public PublicacaoProdutoLojaResumoDTO resumo(Long lojaId, Long empresaId) {
        var loja = loja(lojaId, empresaId, false);
        Set<Long> publicados = publicacoes.findAllByEmpresa_IdAndLoja_IdOrderByProduto_IdAsc(empresaId, lojaId).stream()
                .filter(PublicacaoProdutoLojaEntity::isPublicado)
                .map(vinculo -> vinculo.getProduto().getId()).collect(Collectors.toSet());
        long total = 0;
        long comAvisos = 0;
        long semImagem = 0;
        int pageNumber = 0;
        org.springframework.data.domain.Page<ProdutoEntity> page;
        do {
            page = publicacoes.listarProdutos(empresaId, lojaId, "", "TODOS",
                    PageRequest.of(pageNumber++, 400, Sort.by(Sort.Direction.ASC, "id")));
            for (ProdutoEntity produto : page.getContent()) {
                total++;
                var estado = disponibilidade.avaliar(produto);
                if (possuiPendencias(loja, estado.elegibilidade())) comAvisos++;
                if (ElegibilidadePublicacaoService.semImagem(produto)) semImagem++;
            }
        } while (page.hasNext());
        return new PublicacaoProdutoLojaResumoDTO(publicados.size(), Math.max(0, total - publicados.size()), comAvisos, semImagem);
    }

    @Transactional
    public PublicacaoProdutoLojaResultadoDTO alterar(Long lojaId, Long produtoId, boolean publicar, UsuarioAutenticado usuario) {
        return alterar(lojaId, produtoId, publicar, false, usuario);
    }

    @Transactional
    public PublicacaoProdutoLojaResultadoDTO alterar(Long lojaId, Long produtoId, boolean publicar,
            boolean confirmarAvisos, UsuarioAutenticado usuario) {
        var loja = loja(lojaId, usuario.empresaId(), true);
        var produto = bloquear(produtoId, usuario.empresaId()).orElseThrow(() -> naoEncontrado("Produto"));
        return alterar(loja, produto, publicar, confirmarAvisos, usuario.usuarioId());
    }

    @Transactional
    public List<PublicacaoProdutoLojaResultadoDTO> alterarLote(Long lojaId, List<Long> ids, boolean publicar, UsuarioAutenticado usuario) {
        return alterarLote(lojaId, ids, publicar, false, usuario);
    }

    @Transactional
    public List<PublicacaoProdutoLojaResultadoDTO> alterarLote(Long lojaId, List<Long> ids, boolean publicar,
            boolean confirmarAvisos, UsuarioAutenticado usuario) {
        if (ids == null || ids.isEmpty() || ids.size()>100 || ids.stream().anyMatch(id -> id == null || id<=0)
                || new HashSet<>(ids).size()!=ids.size())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe de 1 a 100 produtos distintos.");
        var loja = loja(lojaId, usuario.empresaId(), true);
        var encontrados = new HashMap<Long, ProdutoEntity>();
        // Ordem estável entre lojas; serializa criação do par e concorre com edição do Produto.
        new TreeSet<>(ids).forEach(id -> bloquear(id, usuario.empresaId()).ifPresent(p -> encontrados.put(id,p)));
        return ids.stream().map(id -> encontrados.containsKey(id) ? alterar(loja, encontrados.get(id), publicar, confirmarAvisos, usuario.usuarioId())
                : new PublicacaoProdutoLojaResultadoDTO(id, false, null, false, "PRODUTO_NAO_ENCONTRADO")).toList();
    }

    @Transactional
    public ClassificacaoOnlineDTO revisarClassificacao(Long lojaId, Long produtoId,
            RevisaoClassificacaoOnlineRequestDTO pedido, UsuarioAutenticado usuario) {
        if (usuario.perfil() != PerfilUsuario.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Somente ADMIN pode revisar a classificação regulatória.");
        }
        if (pedido.classificacao() == ClassificacaoOnline.AUTOMATICA) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A revisão precisa registrar PERMITIDO ou RESTRITO.");
        }
        String justificativa = pedido.justificativa() == null ? "" : pedido.justificativa().trim();
        if (justificativa.length() < 20 || justificativa.length() > 1000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe uma justificativa de 20 a 1000 caracteres.");
        }
        var loja = loja(lojaId, usuario.empresaId(), true);
        var produto = bloquear(produtoId, usuario.empresaId()).orElseThrow(() -> naoEncontrado("Produto"));
        var revisor = em.find(UsuarioEntity.class, usuario.usuarioId());
        if (revisor == null || revisor.getEmpresa() == null || !Boolean.TRUE.equals(revisor.getAtivo())
                || revisor.getPerfil() != PerfilUsuario.ADMIN
                || !Objects.equals(revisor.getEmpresa().getId(), usuario.empresaId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Usuário sem permissão para revisar esta classificação.");
        }
        ClassificacaoOnline anterior = produto.getClassificacaoOnline() == null
                ? ClassificacaoOnline.AUTOMATICA : produto.getClassificacaoOnline();
        String justificativaAnterior = produto.getClassificacaoOnlineJustificativa();
        Long revisorAnterior = produto.getClassificacaoOnlineRevisorId();
        if (anterior != pedido.classificacao() || !Objects.equals(justificativaAnterior, justificativa)
                || !Objects.equals(revisorAnterior, usuario.usuarioId())) {
            produto.setClassificacaoOnline(pedido.classificacao());
            produto.setClassificacaoOnlineJustificativa(justificativa);
            produto.setClassificacaoOnlineRevisorId(usuario.usuarioId());
            produto.setClassificacaoOnlineRevisadoEm(TempoNovexa.agora());
            produtos.saveAndFlush(produto);
            registrarRevisaoClassificacao(produto, revisor, anterior, pedido.classificacao(), justificativa);
            invalidarSeInelegivel(produto, usuario.usuarioId());
            catalogoPublico.invalidarEmpresaAposCommit(loja.getEmpresa().getId());
        }
        return new ClassificacaoOnlineDTO(produto.getClassificacaoOnline(), produto.getClassificacaoOnlineJustificativa(),
                produto.getClassificacaoOnlineRevisorId(), produto.getClassificacaoOnlineRevisadoEm());
    }

    private Optional<ProdutoEntity> bloquear(Long id, Long empresaId) {
        var produto = produtos.findByIdAndEmpresaIdWithLock(id, empresaId);
        produto.ifPresent(em::refresh);
        return produto;
    }

    private PublicacaoProdutoLojaResultadoDTO alterar(LojaVirtualEntity loja, ProdutoEntity produto, boolean publicar,
            boolean confirmarAvisos, Long usuarioId) {
        invalidarSeInelegivel(produto, usuarioId);
        var existente = publicacoes.findByEmpresa_IdAndLoja_IdAndProduto_Id(loja.getEmpresa().getId(), loja.getId(), produto.getId()).orElse(null);
        var regra = elegibilidade.avaliar(produto);
        List<PendenciaPublicacaoLojaDTO> pendencias = new ArrayList<>(regra.pendencias());
        if (publicar && !loja.isAtivo()) pendencias.add(pendenciaLojaInativa());
        String motivo = publicar && !loja.isAtivo() ? "LOJA_INATIVA" : publicar && !regra.elegivel() ? regra.motivo().name() : null;
        if (motivo != null) return new PublicacaoProdutoLojaResultadoDTO(produto.getId(), false,
                existente != null && existente.isPublicado(), false, motivo, pendencias);
        if (publicar && regra.exigeConfirmacao() && !confirmarAvisos) {
            return new PublicacaoProdutoLojaResultadoDTO(produto.getId(), false,
                    existente != null && existente.isPublicado(), false, "CONFIRMACAO_AVISOS_NECESSARIA", pendencias);
        }
        var vinculo = existente;
        if (vinculo == null) {
            vinculo = new PublicacaoProdutoLojaEntity();
            vinculo.setEmpresa(loja.getEmpresa()); vinculo.setLoja(loja); vinculo.setProduto(produto);
            publicacoes.saveAndFlush(vinculo); // O vínculo nasce despublicado; true exige esta ação explícita.
        }
        boolean anterior = vinculo.isPublicado();
        boolean alterado = existente == null || anterior != publicar;
        if (alterado) {
            if (publicar && confirmarAvisos && regra.exigeConfirmacao()) {
                registrarConfirmacaoAvisos(vinculo, regra.pendencias(), usuarioId);
            }
            vinculo.setPublicado(publicar);
            registrar(vinculo, existente == null ? "SEM_VINCULO" : String.valueOf(anterior), publicar, usuarioId);
            catalogoPublico.invalidarEmpresaAposCommit(loja.getEmpresa().getId());
        }
        return new PublicacaoProdutoLojaResultadoDTO(produto.getId(), true, publicar, alterado, null, pendencias);
    }

    /** Chamado na mesma transação da edição: correção posterior exige republicação explícita. */
    @Transactional
    public void invalidarSeInelegivel(ProdutoEntity produto, Long usuarioId) {
        if (elegibilidade.avaliar(produto).elegivel()) return;
        for (var vinculo : publicacoes.findAllByEmpresa_IdAndProduto_IdOrderByLoja_IdAsc(produto.getEmpresa().getId(), produto.getId())) {
            if (vinculo.isPublicado()) {
                vinculo.setPublicado(false);
                registrar(vinculo, "true", false, usuarioId);
                catalogoPublico.invalidarEmpresaAposCommit(produto.getEmpresa().getId());
            }
        }
    }

    private void registrar(PublicacaoProdutoLojaEntity vinculo, String antes, boolean depois, Long usuarioId) {
        var usuario = usuarioId == null ? null : em.find(UsuarioEntity.class, usuarioId);
        if (usuario == null || usuario.getEmpresa() == null
                || !Objects.equals(usuario.getEmpresa().getId(), vinculo.getEmpresa().getId()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Usuário responsável indisponível para auditar publicação.");
        var registro = new ProdutoAuditoriaEntity();
        registro.empresa=vinculo.getEmpresa(); registro.produto=vinculo.getProduto(); registro.usuario=usuario;
        registro.campo="publicacao_loja_"+vinculo.getLoja().getId(); registro.valorAnterior=antes;
        registro.valorNovo=String.valueOf(depois); registro.dataHora=TempoNovexa.agora();
        auditoria.save(registro);
    }

    private void registrarConfirmacaoAvisos(PublicacaoProdutoLojaEntity vinculo,
            List<PendenciaPublicacaoLojaDTO> pendencias, Long usuarioId) {
        var usuario = usuarioId == null ? null : em.find(UsuarioEntity.class, usuarioId);
        if (usuario == null || usuario.getEmpresa() == null
                || !Objects.equals(usuario.getEmpresa().getId(), vinculo.getEmpresa().getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Usuário responsável indisponível para auditar a confirmação.");
        }
        String codigos = pendencias.stream().filter(PendenciaPublicacaoLojaDTO::confirmavel)
                .map(PendenciaPublicacaoLojaDTO::codigo).distinct().collect(Collectors.joining(","));
        var registro = new ProdutoAuditoriaEntity();
        registro.empresa = vinculo.getEmpresa();
        registro.produto = vinculo.getProduto();
        registro.usuario = usuario;
        registro.campo = "publicacao_aviso_confirmado";
        registro.valorAnterior = codigos.length() > 200 ? codigos.substring(0, 200) : codigos;
        registro.valorNovo = "CONFIRMADO|loja=" + vinculo.getLoja().getId();
        registro.dataHora = TempoNovexa.agora();
        auditoria.save(registro);
    }

    private void registrarRevisaoClassificacao(ProdutoEntity produto, UsuarioEntity revisor,
            ClassificacaoOnline anterior, ClassificacaoOnline depois, String justificativa) {
        var registro = new ProdutoAuditoriaEntity();
        registro.empresa = produto.getEmpresa();
        registro.produto = produto;
        registro.usuario = revisor;
        registro.campo = "classificacao_online";
        registro.valorAnterior = anterior.name();
        String valor = depois.name() + "|" + justificativa;
        registro.valorNovo = valor.length() > 200 ? valor.substring(0, 200) : valor;
        registro.dataHora = TempoNovexa.agora();
        auditoria.save(registro);
    }

    private PendenciaPublicacaoLojaDTO pendenciaLojaInativa() {
        return new PendenciaPublicacaoLojaDTO("LOJA_INATIVA", PendenciaPublicacaoLojaDTO.Categoria.LOJA,
                "Loja inativa", "Uma loja inativa não recebe novos produtos publicados.", List.of("situação da loja"),
                "Ative a loja para publicar produtos.", PendenciaPublicacaoLojaDTO.Acao.ATIVAR_LOJA, false);
    }

    private PublicacaoProdutoLojaResponseDTO resposta(LojaVirtualEntity loja, ProdutoEntity produto, PublicacaoProdutoLojaEntity vinculo) {
        var estado=disponibilidade.avaliar(produto);
        boolean publicado=vinculo!=null && vinculo.isPublicado();
        String motivo=!loja.isAtivo() ? "LOJA_INATIVA" : estado.elegibilidade().elegivel() ? null : estado.elegibilidade().motivo().name();
        List<PendenciaPublicacaoLojaDTO> pendencias = new ArrayList<>(estado.elegibilidade().pendencias());
        if (!loja.isAtivo()) pendencias.add(pendenciaLojaInativa());
        return new PublicacaoProdutoLojaResponseDTO(produto.getId(), produto.getNome(),
                arquivoStorage.obterUrlPublica(produto.getImagemPath(), loja.getEmpresa().getId(), produto.getId()),
                produto.getCodigoInterno(), produto.getCodigoBarras(), produto.getUnidadeMedida(),
                produto.getPrecoVenda(), publicado,
                publicado && motivo==null, motivo, estado,
                produto.getCategoria() == null ? null : produto.getCategoria().getId(),
                produto.getCategoria() == null ? null : produto.getCategoria().getNome(), pendencias,
                new ClassificacaoOnlineDTO(produto.getClassificacaoOnline(), produto.getClassificacaoOnlineJustificativa(),
                        produto.getClassificacaoOnlineRevisorId(), produto.getClassificacaoOnlineRevisadoEm()));
    }

    private LojaVirtualEntity loja(Long id, Long empresaId, boolean lock) {
        var loja=(lock ? lojas.buscarComLock(id, empresaId) : lojas.findByIdAndEmpresaId(id, empresaId))
                .orElseThrow(() -> naoEncontrado("Loja virtual"));
        if (lock) em.refresh(loja);
        return loja;
    }

    private ResponseStatusException naoEncontrado(String recurso) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, recurso+" não encontrado.");
    }
}
