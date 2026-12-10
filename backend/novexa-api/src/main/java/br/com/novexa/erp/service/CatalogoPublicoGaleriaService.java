package br.com.novexa.erp.service;

import br.com.novexa.erp.dto.CatalogoPublicoGaleriaDTO;
import br.com.novexa.erp.entity.ProdutoEntity;
import br.com.novexa.erp.repository.LojaVirtualRepository;
import br.com.novexa.erp.repository.ProdutoAuditoriaRepository;
import br.com.novexa.erp.repository.ProdutoImagemRepository;
import br.com.novexa.erp.repository.ProdutoRepository;
import br.com.novexa.erp.repository.PublicacaoProdutoLojaRepository;
import br.com.novexa.erp.storage.ArquivoStorageService;
import br.com.novexa.erp.storage.ProdutoImagemLinkSigner;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class CatalogoPublicoGaleriaService {
    public static final Duration TTL = Duration.ofSeconds(60);
    private static final int MAXIMO_CACHE = 256;
    private record Chave(Long empresaId, Long lojaId, UUID publicId, String productRef) { }
    private record Entrada(byte[] corpo, String etag, Instant expiraEm, Long empresaId, Set<String> objetoPaths) { }
    private record Acesso(Long empresaId, Long lojaId, ProdutoEntity produto,
                          br.com.novexa.erp.entity.PublicacaoProdutoLojaEntity publicacao,
                          Set<String> objetosRetirados) { }
    public record Resultado(byte[] corpo, String etag) { }

    private final LojaVirtualRepository lojas;
    private final PublicacaoProdutoLojaRepository publicacoes;
    private final ProdutoRepository produtos;
    private final DisponibilidadeLojaVirtualService disponibilidade;
    private final ProdutoAuditoriaRepository auditoria;
    private final ProdutoImagemRepository imagens;
    private final ArquivoStorageService storage;
    private final ProdutoImagemLinkSigner links;
    private final ObjectMapper json;
    private final Clock clock;
    private final jakarta.persistence.EntityManager entityManager;
    private final ConcurrentHashMap<Chave, Entrada> cache = new ConcurrentHashMap<>();

    @Autowired
    public CatalogoPublicoGaleriaService(LojaVirtualRepository lojas,
            PublicacaoProdutoLojaRepository publicacoes,
            ProdutoRepository produtos,
            DisponibilidadeLojaVirtualService disponibilidade,
            ProdutoImagemRepository imagens, ArquivoStorageService storage,
            ProdutoImagemLinkSigner links, ProdutoAuditoriaRepository auditoria, ObjectMapper json,
            jakarta.persistence.EntityManager entityManager) {
        this(lojas, publicacoes, produtos, disponibilidade, imagens, storage, links, auditoria, json,
                Clock.systemUTC(), entityManager);
    }

    CatalogoPublicoGaleriaService(LojaVirtualRepository lojas,
            PublicacaoProdutoLojaRepository publicacoes,
            ProdutoRepository produtos,
            DisponibilidadeLojaVirtualService disponibilidade,
            ProdutoImagemRepository imagens, ArquivoStorageService storage,
            ProdutoImagemLinkSigner links, ProdutoAuditoriaRepository auditoria, ObjectMapper json, Clock clock,
            jakarta.persistence.EntityManager entityManager) {
        this.lojas = lojas;
        this.publicacoes = publicacoes;
        this.produtos = produtos;
        this.disponibilidade = disponibilidade;
        this.auditoria = auditoria;
        this.imagens = imagens;
        this.storage = storage;
        this.links = links;
        this.json = json;
        this.clock = clock;
        this.entityManager = entityManager;
    }

    @Transactional
    public Resultado consultar(UUID publicId, String productRef) {
        if (productRef == null || productRef.isBlank() || productRef.length() > 120) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Referência de produto inválida.");
        }
        Instant agora = clock.instant();
        cache.entrySet().removeIf(item -> !item.getValue().expiraEm().isAfter(agora));
        Acesso acesso = autorizar(publicId, productRef);
        Chave chave = new Chave(acesso.empresaId(), acesso.lojaId(), publicId, productRef);
        Entrada entrada = cache.get(chave);
        if (entrada != null && entrada.objetoPaths().stream().anyMatch(acesso.objetosRetirados()::contains)) {
            cache.remove(chave, entrada);
            entrada = null;
        }
        if (entrada == null || !entrada.expiraEm().isAfter(agora)) {
            entrada = carregar(acesso, productRef, agora);
            cache.put(chave, entrada);
        }
        limitarCache();
        return new Resultado(entrada.corpo(), entrada.etag());
    }

    public void invalidarEmpresa(Long empresaId) {
        if (empresaId != null) cache.entrySet().removeIf(item -> Objects.equals(item.getValue().empresaId(), empresaId));
    }

    private Acesso autorizar(UUID publicId, String productRef) {
        var loja = lojas.findByPublicIdAndAtivoTrueWithReadLock(publicId)
                .orElseThrow(() -> naoEncontrado());
        Long empresaId = loja.getEmpresa().getId();
        var candidata = publicacoes.buscarCatalogoPublicadoPorReferencia(empresaId, loja.getId(), productRef)
                .orElseThrow(this::naoEncontrado);
        Long produtoId = candidata.getProduto().getId();
        ProdutoEntity produto = produtos.findByIdAndEmpresaIdWithReadLock(produtoId, empresaId)
                .orElseThrow(this::naoEncontrado);
        entityManager.refresh(produto);
        var publicacao = publicacoes.buscarCatalogoPublicadoPorReferencia(empresaId, loja.getId(), productRef)
                .orElseThrow(this::naoEncontrado);
        entityManager.refresh(publicacao);
        if (!publicacao.isPublicado() || !Boolean.TRUE.equals(produto.getAtivo())
                || !Objects.equals(publicacao.getProduto().getId(), produtoId)) throw naoEncontrado();
        if (publicacao.getEmpresa() == null || produto.getEmpresa() == null
                || !Objects.equals(publicacao.getEmpresa().getId(), empresaId)
                || !Objects.equals(produto.getEmpresa().getId(), empresaId)
                || !disponibilidade.avaliar(produto, publicacao.isPublicado()).elegibilidade().elegivel()) {
            throw naoEncontrado();
        }
        Set<String> objetosRetirados = auditoria.findAllByEmpresa_IdAndProduto_IdAndCampoAndValorNovo(
                        empresaId, produto.getId(), ProdutoImagemRetiradaEmergencialService.CAMPO_AUDITORIA,
                        ProdutoImagemRetiradaEmergencialService.ESTADO_RETIRADA).stream()
                .map(registro -> registro.valorAnterior)
                .filter(Objects::nonNull)
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
        return new Acesso(empresaId, loja.getId(), produto, publicacao, objetosRetirados);
    }

    private Entrada carregar(Acesso acesso, String productRef, Instant agora) {
        Long empresaId = acesso.empresaId();
        ProdutoEntity produto = acesso.produto();
        var publicacao = acesso.publicacao();
        publicacao.registrarExposicaoProductRef();
        List<br.com.novexa.erp.entity.ProdutoImagemEntity> todas =
                imagens.findAllByEmpresaIdAndProduto_IdOrderByPosicaoAsc(empresaId, produto.getId());
        if (!Objects.equals(produto.getImagemPath(), todas.isEmpty() ? null : todas.get(0).getObjetoPath())) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "A galeria está em reconciliação; tente novamente.");
        }
        List<br.com.novexa.erp.entity.ProdutoImagemEntity> lista = todas.stream()
                .filter(imagem -> !acesso.objetosRetirados().contains(imagem.getObjetoPath())).toList();

        CatalogoPublicoGaleriaDTO.Link principal = null;
        List<CatalogoPublicoGaleriaDTO.ImagemComplementar> complementares = new ArrayList<>();
        List<Instant> expiracoes = new ArrayList<>();
        for (var imagem : lista) {
            ProdutoImagemLinkSigner.LinkAssinado link = imagem.getPosicao() == 0
                    ? links.urlAssinado(imagem.getObjetoPath(), empresaId, produto.getId())
                    : links.urlGaleria(imagem.getId(), imagem.getObjetoPath(), empresaId, produto.getId());
            String url = link == null
                    ? storage.obterUrlPublica(imagem.getObjetoPath(), empresaId, produto.getId())
                    : link.url();
            Instant expiraEm = link == null ? null : link.expiraEm();
            if (expiraEm != null) expiracoes.add(expiraEm);
            if (imagem.getPosicao() == 0) principal = new CatalogoPublicoGaleriaDTO.Link(url, expiraEm);
            else complementares.add(new CatalogoPublicoGaleriaDTO.ImagemComplementar(
                    url, imagem.getPosicao(), expiraEm));
        }
        Instant expiraLinks = expiracoes.stream().min(Instant::compareTo).orElse(null);
        var corpoDTO = new CatalogoPublicoGaleriaDTO(productRef, principal, complementares, expiraLinks);
        try {
            byte[] corpo = json.writeValueAsBytes(corpoDTO);
            Instant expiraCache = agora.plus(TTL);
            if (expiraLinks != null && expiraLinks.isBefore(expiraCache)) expiraCache = expiraLinks;
            Set<String> pathsIncluidos = lista.stream().map(br.com.novexa.erp.entity.ProdutoImagemEntity::getObjetoPath)
                    .collect(java.util.stream.Collectors.toUnmodifiableSet());
            return new Entrada(corpo, etag(corpo), expiraCache, empresaId, pathsIncluidos);
        } catch (JsonProcessingException erro) {
            throw new IllegalStateException("Não foi possível gerar a galeria pública.", erro);
        }
    }

    private ResponseStatusException naoEncontrado() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Produto não encontrado no catálogo.");
    }

    private String etag(byte[] corpo) {
        try {
            return "\"" + HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(corpo)) + "\"";
        } catch (NoSuchAlgorithmException erro) {
            throw new IllegalStateException("SHA-256 indisponível.", erro);
        }
    }

    private void limitarCache() {
        while (cache.size() > MAXIMO_CACHE) {
            var maisAntiga = cache.entrySet().stream()
                    .min(java.util.Comparator.comparing(item -> item.getValue().expiraEm())).orElse(null);
            if (maisAntiga == null || !cache.remove(maisAntiga.getKey(), maisAntiga.getValue())) break;
        }
    }
}
