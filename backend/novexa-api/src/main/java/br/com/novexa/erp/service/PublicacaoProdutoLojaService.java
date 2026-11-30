package br.com.novexa.erp.service;

import br.com.novexa.erp.dto.*;
import br.com.novexa.erp.entity.*;
import br.com.novexa.erp.repository.*;
import br.com.novexa.erp.security.UsuarioAutenticado;
import br.com.novexa.erp.time.TempoNovexa;
import br.com.novexa.erp.util.Paginacao;
import br.com.novexa.erp.storage.ArquivoStorageService;
import jakarta.persistence.EntityManager;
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
        if (!Set.of("TODOS", "PUBLICADOS", "DISPONIVEIS", "PENDENTES").contains(filtro))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Filtro de situação inválido.");
        var pagina = publicacoes.listarProdutos(empresaId, lojaId, busca == null ? "" : busca.trim(), filtro,
                Paginacao.criar(page, size, sort, Set.of("id", "nome"), Sort.Direction.ASC));
        var ids = pagina.getContent().stream().map(ProdutoEntity::getId).toList();
        var vinculos = ids.isEmpty() ? Map.<Long, PublicacaoProdutoLojaEntity>of()
                : publicacoes.findByEmpresa_IdAndLoja_IdAndProduto_IdIn(empresaId, lojaId, ids).stream()
                .collect(Collectors.toMap(v -> v.getProduto().getId(), Function.identity()));
        return PaginaResponseDTO.de(pagina, p -> resposta(loja, p, vinculos.get(p.getId())));
    }

    public PublicacaoProdutoLojaResponseDTO consultar(Long lojaId, Long produtoId, Long empresaId) {
        var loja = loja(lojaId, empresaId, false);
        var produto = produtos.findByIdAndEmpresaId(produtoId, empresaId).orElseThrow(() -> naoEncontrado("Produto"));
        return resposta(loja, produto, publicacoes.findByEmpresa_IdAndLoja_IdAndProduto_Id(empresaId, lojaId, produtoId).orElse(null));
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

    private PublicacaoProdutoLojaResultadoDTO alterar(LojaVirtualEntity loja, ProdutoEntity produto, boolean publicar, Long usuarioId) {
        invalidarSeInelegivel(produto, usuarioId);
        var existente = publicacoes.findByEmpresa_IdAndLoja_IdAndProduto_Id(loja.getEmpresa().getId(), loja.getId(), produto.getId()).orElse(null);
        var regra = elegibilidade.avaliar(produto);
        String motivo = publicar && !loja.isAtivo() ? "LOJA_INATIVA" : publicar && !regra.elegivel() ? regra.motivo().name() : null;
        if (motivo != null) return new PublicacaoProdutoLojaResultadoDTO(produto.getId(), false,
                existente != null && existente.isPublicado(), false, motivo);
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
        return new PublicacaoProdutoLojaResultadoDTO(produto.getId(), true, publicar, alterado, null);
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
        if (usuario == null || !Objects.equals(usuario.getEmpresa().getId(), vinculo.getEmpresa().getId()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Usuário responsável indisponível para auditar publicação.");
        var registro = new ProdutoAuditoriaEntity();
        registro.empresa=vinculo.getEmpresa(); registro.produto=vinculo.getProduto(); registro.usuario=usuario;
        registro.campo="publicacao_loja_"+vinculo.getLoja().getId(); registro.valorAnterior=antes;
        registro.valorNovo=String.valueOf(depois); registro.dataHora=TempoNovexa.agora();
        auditoria.save(registro);
    }

    private PublicacaoProdutoLojaResponseDTO resposta(LojaVirtualEntity loja, ProdutoEntity produto, PublicacaoProdutoLojaEntity vinculo) {
        var estado=disponibilidade.avaliar(produto);
        boolean publicado=vinculo!=null && vinculo.isPublicado();
        var pendencias = new ArrayList<>(elegibilidade.descreverPendencias(produto));
        if (!loja.isAtivo()) pendencias.add(0, new PendenciaPublicacaoLojaDTO(
                "LOJA_INATIVA", PendenciaPublicacaoLojaDTO.Categoria.LOJA,
                "Loja inativa", "A loja está inativa e não aceita novas publicações.",
                List.of("Situação da loja: Inativa"), "Volte à lista de lojas e ative esta loja.",
                PendenciaPublicacaoLojaDTO.Acao.ATIVAR_LOJA));
        String motivo = pendencias.isEmpty() ? null : pendencias.get(0).codigo();
        return new PublicacaoProdutoLojaResponseDTO(produto.getId(), produto.getNome(),
                arquivoStorage.obterUrlPublica(produto.getImagemPath(), loja.getEmpresa().getId(), produto.getId()),
                produto.getCodigoInterno(), produto.getCodigoBarras(), produto.getUnidadeMedida(),
                produto.getPrecoVenda(), publicado,
                publicado && motivo==null, motivo, estado,
                produto.getCategoria() == null ? null : produto.getCategoria().getId(),
                produto.getCategoria() == null ? null : produto.getCategoria().getNome(),
                List.copyOf(pendencias));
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
