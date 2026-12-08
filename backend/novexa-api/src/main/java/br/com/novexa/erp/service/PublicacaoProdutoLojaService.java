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
        var pagina = Set.of("PUBLICADOS", "NAO_PUBLICADOS", "DISPONIVEIS", "PENDENTES", "SEM_IMAGEM").contains(filtro)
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
            boolean publicacaoAtiva = publicados.contains(produto.getId());
            boolean publicadoNoCatalogo = publicacaoAtiva && loja.isAtivo() && elegibilidadeAtual.elegivel();
            if (filtro.equals("PUBLICADOS")) return publicadoNoCatalogo;
            if (filtro.equals("NAO_PUBLICADOS")) return !publicadoNoCatalogo;
            if (filtro.equals("DISPONIVEIS")) {
                return !publicacaoAtiva && loja.isAtivo() && elegibilidadeAtual.elegivel();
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
        Set<Long> vinculadosComoPublicados = publicacoes.findAllByEmpresa_IdAndLoja_IdOrderByProduto_IdAsc(empresaId, lojaId).stream()
                .filter(PublicacaoProdutoLojaEntity::isPublicado)
                .map(vinculo -> vinculo.getProduto().getId()).collect(Collectors.toSet());
        long total = 0;
        long publicadosNoCatalogo = 0;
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
                if (loja.isAtivo() && vinculadosComoPublicados.contains(produto.getId())
                        && estado.elegibilidade().elegivel()) publicadosNoCatalogo++;
                if (possuiPendencias(loja, estado.elegibilidade())) comAvisos++;
                if (ElegibilidadePublicacaoService.semImagem(produto)) semImagem++;
            }
        } while (page.hasNext());
        return new PublicacaoProdutoLojaResumoDTO(publicadosNoCatalogo,
                Math.max(0, total - publicadosNoCatalogo), comAvisos, semImagem);
    }

    @Transactional
    public ConfirmacaoElegibilidadeOnlineDTO confirmarElegibilidadeOnline(Long lojaId, Long produtoId,
            UsuarioAutenticado usuario) {
        var loja = loja(lojaId, usuario.empresaId(), true);
        var produto = bloquear(produtoId, usuario.empresaId())
                .orElseThrow(() -> naoEncontrado("Produto"));
        var atual = elegibilidade.avaliar(produto);
        if (atual.elegibilidadeOnline() == ElegibilidadePublicacaoService.StatusOnline.RESTRICTED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "O produto possui uma restrição conhecida e não pode ser autorizado para exposição online.");
        }
        if (produto.getClassificacaoOnline() == ClassificacaoOnline.PERMITIDO) {
            return new ConfirmacaoElegibilidadeOnlineDTO(produtoId, true, false,
                    atual.elegibilidadeOnline(), atual.motivoElegibilidade());
        }

        var usuarioAuditoria = usuario(usuario.usuarioId(), loja.getEmpresa().getId());
        produto.setClassificacaoOnline(ClassificacaoOnline.PERMITIDO);
        produto.setClassificacaoOnlineRevisorId(usuarioAuditoria.getId());
        produto.setClassificacaoOnlineRevisadoEm(TempoNovexa.agora());
        produtos.saveAndFlush(produto);

        var registro = new ProdutoAuditoriaEntity();
        registro.empresa = loja.getEmpresa();
        registro.produto = produto;
        registro.usuario = usuarioAuditoria;
        registro.campo = "classificacao_online";
        registro.valorAnterior = String.valueOf(ClassificacaoOnline.AUTOMATICA);
        registro.valorNovo = String.valueOf(ClassificacaoOnline.PERMITIDO);
        registro.dataHora = TempoNovexa.agora();
        auditoria.save(registro);
        catalogoPublico.invalidarEmpresaAposCommit(loja.getEmpresa().getId());

        return new ConfirmacaoElegibilidadeOnlineDTO(produtoId, true, true,
                ElegibilidadePublicacaoService.StatusOnline.APPROVED, "PERMITIDO_EXPLICITO");
    }

    @Transactional
    public PublicacaoProdutoLojaResultadoDTO alterar(Long lojaId, Long produtoId, boolean publicar, UsuarioAutenticado usuario) {
        var loja = loja(lojaId, usuario.empresaId(), true);
        var produto = bloquear(produtoId, usuario.empresaId()).orElseThrow(() -> naoEncontrado("Produto"));
        return alterar(loja, produto, publicar, usuario.usuarioId());
    }

    @Transactional
    public List<PublicacaoProdutoLojaResultadoDTO> alterarLote(Long lojaId, List<Long> ids, boolean publicar, UsuarioAutenticado usuario) {
        if (ids == null || ids.isEmpty() || ids.size()>100 || ids.stream().anyMatch(id -> id == null || id<=0)
                || new HashSet<>(ids).size()!=ids.size())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe de 1 a 100 produtos distintos.");
        var loja = loja(lojaId, usuario.empresaId(), true);
        var encontrados = new HashMap<Long, ProdutoEntity>();
        // Ordem estável entre lojas; serializa criação do par e concorre com edição do Produto.
        new TreeSet<>(ids).forEach(id -> bloquear(id, usuario.empresaId()).ifPresent(p -> encontrados.put(id,p)));
        return ids.stream().map(id -> encontrados.containsKey(id) ? alterar(loja, encontrados.get(id), publicar, usuario.usuarioId())
                : new PublicacaoProdutoLojaResultadoDTO(id, false, null, false, "PRODUTO_NAO_ENCONTRADO")).toList();
    }

    private Optional<ProdutoEntity> bloquear(Long id, Long empresaId) {
        var produto = produtos.findByIdAndEmpresaIdWithLock(id, empresaId);
        produto.ifPresent(em::refresh);
        return produto;
    }

    private PublicacaoProdutoLojaResultadoDTO alterar(LojaVirtualEntity loja, ProdutoEntity produto, boolean publicar,
            Long usuarioId) {
        invalidarSeInelegivel(produto, usuarioId);
        var existente = publicacoes.findByEmpresa_IdAndLoja_IdAndProduto_Id(loja.getEmpresa().getId(), loja.getId(), produto.getId()).orElse(null);
        var regra = elegibilidade.avaliar(produto);
        List<PendenciaPublicacaoLojaDTO> pendencias = new ArrayList<>(regra.pendencias());
        if (publicar && !loja.isAtivo()) pendencias.add(pendenciaLojaInativa());
        String motivo = publicar && !loja.isAtivo() ? "LOJA_INATIVA" : publicar && !regra.elegivel() ? regra.motivo().name() : null;
        if (motivo != null) return new PublicacaoProdutoLojaResultadoDTO(produto.getId(), false,
                existente != null && existente.isPublicado() && loja.isAtivo() && regra.elegivel(), false, motivo, pendencias);
        var vinculo = existente;
        if (vinculo == null) {
            vinculo = new PublicacaoProdutoLojaEntity();
            vinculo.setEmpresa(loja.getEmpresa()); vinculo.setLoja(loja); vinculo.setProduto(produto);
            publicacoes.saveAndFlush(vinculo); // O vínculo nasce despublicado; true exige esta ação explícita.
        }
        boolean anterior = vinculo.isPublicado();
        boolean alterado = existente == null || anterior != publicar;
        if (alterado) {
            vinculo.setPublicado(publicar);
            registrar(vinculo, existente == null ? "SEM_VINCULO" : String.valueOf(anterior), publicar, usuarioId);
            catalogoPublico.invalidarEmpresaAposCommit(loja.getEmpresa().getId());
        }
        return new PublicacaoProdutoLojaResultadoDTO(produto.getId(), true, publicar, alterado, null, pendencias);
    }

    /** Chamado na mesma transação da edição: correção posterior exige republicação explícita. */
    @Transactional
    public void invalidarSeInelegivel(ProdutoEntity produto, Long usuarioId) {
        var estadoAtual = elegibilidade.avaliar(produto);
        if (estadoAtual.elegivel()) return;
        if (estadoAtual.elegibilidadeOnline() == ElegibilidadePublicacaoService.StatusOnline.INDETERMINATE
                && estadoAtual.motivo() == ElegibilidadePublicacaoService.Motivo.ELEGIBILIDADE_INDETERMINADA) return;
        for (var vinculo : publicacoes.findAllByEmpresa_IdAndProduto_IdOrderByLoja_IdAsc(produto.getEmpresa().getId(), produto.getId())) {
            if (vinculo.isPublicado()) {
                vinculo.setPublicado(false);
                registrar(vinculo, "true", false, usuarioId);
                catalogoPublico.invalidarEmpresaAposCommit(produto.getEmpresa().getId());
            }
        }
    }

    private void registrar(PublicacaoProdutoLojaEntity vinculo, String antes, boolean depois, Long usuarioId) {
        var usuario = usuario(usuarioId, vinculo.getEmpresa().getId());
        var registro = new ProdutoAuditoriaEntity();
        registro.empresa=vinculo.getEmpresa(); registro.produto=vinculo.getProduto(); registro.usuario=usuario;
        registro.campo="publicacao_loja_"+vinculo.getLoja().getId(); registro.valorAnterior=antes;
        registro.valorNovo=String.valueOf(depois); registro.dataHora=TempoNovexa.agora();
        auditoria.save(registro);
    }

    private UsuarioEntity usuario(Long usuarioId, Long empresaId) {
        var usuario = usuarioId == null ? null : em.find(UsuarioEntity.class, usuarioId);
        if (usuario == null || usuario.getEmpresa() == null
                || !Objects.equals(usuario.getEmpresa().getId(), empresaId))
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Usuário responsável indisponível para registrar a operação.");
        return usuario;
    }

    private PendenciaPublicacaoLojaDTO pendenciaLojaInativa() {
        return new PendenciaPublicacaoLojaDTO("LOJA_INATIVA", PendenciaPublicacaoLojaDTO.Categoria.LOJA,
                "Loja inativa", "Uma loja inativa não recebe novos produtos publicados.", List.of("situação da loja"),
                "Ative a loja para publicar produtos.", PendenciaPublicacaoLojaDTO.Acao.ATIVAR_LOJA, false);
    }

    private PublicacaoProdutoLojaResponseDTO resposta(LojaVirtualEntity loja, ProdutoEntity produto, PublicacaoProdutoLojaEntity vinculo) {
        var estado=disponibilidade.avaliar(produto);
        boolean publicacaoAtiva=vinculo!=null && vinculo.isPublicado();
        String motivo=!loja.isAtivo() ? "LOJA_INATIVA" : estado.elegibilidade().elegivel() ? null : estado.elegibilidade().motivo().name();
        List<PendenciaPublicacaoLojaDTO> pendencias = new ArrayList<>(estado.elegibilidade().pendencias());
        if (!loja.isAtivo()) pendencias.add(pendenciaLojaInativa());
        boolean exposicaoPermitida = loja.isAtivo() && estado.elegibilidade().elegivel();
        boolean publicado = publicacaoAtiva && exposicaoPermitida;
        return new PublicacaoProdutoLojaResponseDTO(produto.getId(), produto.getNome(),
                arquivoStorage.obterUrlPublica(produto.getImagemPath(), loja.getEmpresa().getId(), produto.getId()),
                produto.getCodigoInterno(), produto.getCodigoBarras(), produto.getUnidadeMedida(),
                produto.getPrecoVenda(), publicado, publicacaoAtiva,
                exposicaoPermitida, motivo, estado,
                produto.getCategoria() == null ? null : produto.getCategoria().getId(),
                produto.getCategoria() == null ? null : produto.getCategoria().getNome(), pendencias);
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
