package br.com.novexa.erp.service;

import br.com.novexa.erp.dto.CatalogoPublicoLojaDTO;
import br.com.novexa.erp.entity.ProdutoEntity;
import br.com.novexa.erp.repository.LojaVirtualRepository;
import br.com.novexa.erp.repository.PublicacaoProdutoLojaRepository;
import br.com.novexa.erp.repository.ProdutoAuditoriaRepository;
import br.com.novexa.erp.storage.ArquivoStorageService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.net.URI;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class CatalogoPublicoLojaService {
    public static final Duration TTL = Duration.ofSeconds(60);
    private static final int MAX_CATALOGOS_EM_CACHE = 256;

    public record CatalogoCache(byte[] corpo, String etag) { }
    private record Referencia(Long produtoId, String imagemPath) { }
    private record Entrada(byte[] corpo, String etag, Instant expiraEm, Long empresaId, Long lojaId,
                           Map<String, Referencia> referencias) { }

    private final LojaVirtualRepository lojas;
    private final PublicacaoProdutoLojaRepository publicacoes;
    private final DisponibilidadeLojaVirtualService disponibilidade;
    private final ArquivoStorageService imagens;
    private final ObjectMapper json;
    private final Clock clock;
    private final ConcurrentHashMap<UUID, Entrada> cache = new ConcurrentHashMap<>();
    @Autowired(required = false)
    private CatalogoPublicoGaleriaService galerias;
    @Autowired(required = false)
    private ProdutoAuditoriaRepository auditoria;

    @Autowired
    public CatalogoPublicoLojaService(LojaVirtualRepository lojas,
            PublicacaoProdutoLojaRepository publicacoes,
            DisponibilidadeLojaVirtualService disponibilidade,
            ArquivoStorageService imagens, ObjectMapper json) {
        this(lojas, publicacoes, disponibilidade, imagens, json, Clock.systemUTC());
    }

    CatalogoPublicoLojaService(LojaVirtualRepository lojas,
            PublicacaoProdutoLojaRepository publicacoes,
            DisponibilidadeLojaVirtualService disponibilidade,
            ArquivoStorageService imagens, ObjectMapper json, Clock clock) {
        this.lojas = lojas;
        this.publicacoes = publicacoes;
        this.disponibilidade = disponibilidade;
        this.imagens = imagens;
        this.json = json;
        this.clock = clock;
    }

    @Transactional
    public CatalogoCache consultar(UUID publicId) {
        Instant agora = clock.instant();
        cache.entrySet().removeIf(item -> !item.getValue().expiraEm().isAfter(agora));
        Entrada entrada = cache.get(publicId);
        if (entrada == null || !entrada.expiraEm().isAfter(agora) || !autorizadoAgora(publicId, entrada)) {
            entrada = carregar(publicId, agora);
            cache.put(publicId, entrada);
        }
        limitarCache();
        return new CatalogoCache(entrada.corpo(), entrada.etag());
    }

    public void invalidarEmpresa(Long empresaId) {
        if (empresaId == null) return;
        cache.entrySet().removeIf(item -> Objects.equals(item.getValue().empresaId(), empresaId));
        if (galerias != null) galerias.invalidarEmpresa(empresaId);
    }

    public void invalidarEmpresaAposCommit(Long empresaId) {
        if (empresaId == null) return;
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            invalidarEmpresa(empresaId);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                invalidarEmpresa(empresaId);
            }
        });
    }

    private Entrada carregar(UUID publicId, Instant agora) {
        var loja = lojas.findByPublicIdAndAtivoTrue(publicId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Loja virtual não encontrada."));
        List<CatalogoPublicoLojaDTO.Produto> produtos = new java.util.ArrayList<>();
        Map<String, Referencia> referencias = new HashMap<>();
        Long empresaId = loja.getEmpresa().getId();
        for (var vinculo : publicacoes.listarCatalogoPublicado(empresaId, loja.getId())) {
            var produto = projetar(vinculo, empresaId);
            if (produto != null) {
                vinculo.registrarExposicaoProductRef();
                produtos.add(produto);
                referencias.put(vinculo.getProductRef(),
                        new Referencia(vinculo.getProduto().getId(), vinculo.getProduto().getImagemPath()));
            }
        }
        try {
            byte[] corpo = json.writeValueAsBytes(new CatalogoPublicoLojaDTO(produtos));
            Instant expiraEm = agora.plus(TTL);
            for (CatalogoPublicoLojaDTO.Produto produto : produtos) {
                Instant expiraImagem = expiraImagemAssinada(produto.imagemUrl(), agora);
                if (expiraImagem != null && expiraImagem.isBefore(expiraEm)) expiraEm = expiraImagem;
            }
            return new Entrada(corpo, etag(corpo), expiraEm, empresaId, loja.getId(),
                    java.util.Collections.unmodifiableMap(new HashMap<>(referencias)));
        } catch (JsonProcessingException erro) {
            throw new IllegalStateException("Não foi possível gerar o catálogo público.", erro);
        }
    }

    private Instant expiraImagemAssinada(String url, Instant agora) {
        if (url == null || url.isBlank()) return null;
        try {
            URI uri = URI.create(url);
            if (uri.getPath() == null || !uri.getPath().contains("/imagens/produtos/")) return null;
            String query = uri.getRawQuery();
            if (query != null) {
                for (String parametro : query.split("&")) {
                    if (parametro.startsWith("expires=")) {
                        return Instant.ofEpochSecond(Long.parseLong(parametro.substring("expires=".length())));
                    }
                }
            }
        } catch (IllegalArgumentException erro) {
            return agora;
        }
        // Never keep an ERP image URL in the public snapshot without a detectable expiry.
        return agora;
    }

    private CatalogoPublicoLojaDTO.Produto projetar(
            br.com.novexa.erp.entity.PublicacaoProdutoLojaEntity vinculo, Long empresaId) {
        ProdutoEntity produto = vinculo.getProduto();
        if (produto.getEmpresa() == null || vinculo.getEmpresa() == null
                || !Objects.equals(produto.getEmpresa().getId(), empresaId)
                || !Objects.equals(vinculo.getEmpresa().getId(), empresaId)) return null;
        var estado = disponibilidade.avaliar(produto, vinculo.isPublicado());
        if (!estado.elegibilidade().elegivel()) return null;
        String imagemUrl = imagemRetirada(empresaId, produto.getId(), produto.getImagemPath())
                ? null : imagens.obterUrlPublica(produto.getImagemPath(), empresaId, produto.getId());
        return new CatalogoPublicoLojaDTO.Produto(
                vinculo.getProductRef(), produto.getNome(), produto.getUnidadeMedida(),
                produto.getCategoria() == null ? null : produto.getCategoria().getNome(),
                produto.getMarca() == null ? null : produto.getMarca().getNome(),
                produto.getPrecoVenda(), imagemUrl,
                estado.disponibilidade(), estado.quantidadeMaxima(), estado.estoqueBaixo(),
                estado.elegibilidade().elegibilidadeOnline(), estado.elegibilidade().motivoElegibilidade());
    }

    private boolean autorizadoAgora(UUID publicId, Entrada entrada) {
        var loja = lojas.findByPublicIdAndAtivoTrue(publicId).orElse(null);
        if (loja == null || !Objects.equals(loja.getId(), entrada.lojaId())
                || loja.getEmpresa() == null || !Objects.equals(loja.getEmpresa().getId(), entrada.empresaId())) {
            return false;
        }
        Map<String, Referencia> atuais = new HashMap<>();
        for (var vinculo : publicacoes.listarCatalogoPublicado(entrada.empresaId(), loja.getId())) {
            ProdutoEntity produto = vinculo.getProduto();
            if (produto.getEmpresa() == null || vinculo.getEmpresa() == null
                    || !Objects.equals(produto.getEmpresa().getId(), entrada.empresaId())
                    || !Objects.equals(vinculo.getEmpresa().getId(), entrada.empresaId())
                    || !disponibilidade.avaliar(produto, vinculo.isPublicado()).elegibilidade().elegivel()) {
                continue;
            }
            atuais.put(vinculo.getProductRef(), new Referencia(produto.getId(), produto.getImagemPath()));
        }
        if (!atuais.equals(entrada.referencias())) return false;
        if (auditoria != null) {
            for (var referencia : atuais.values()) {
                if (imagemRetirada(entrada.empresaId(), referencia.produtoId(), referencia.imagemPath())) return false;
            }
        }
        return true;
    }

    private boolean imagemRetirada(Long empresaId, Long produtoId, String objetoPath) {
        return objetoPath != null && auditoria != null
                && auditoria.existsByEmpresa_IdAndProduto_IdAndCampoAndValorAnteriorAndValorNovo(
                empresaId, produtoId, ProdutoImagemRetiradaEmergencialService.CAMPO_AUDITORIA, objetoPath,
                ProdutoImagemRetiradaEmergencialService.ESTADO_RETIRADA);
    }

    private String etag(byte[] corpo) {
        try {
            return "\"" + HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(corpo)) + "\"";
        } catch (NoSuchAlgorithmException erro) {
            throw new IllegalStateException("SHA-256 indisponível.", erro);
        }
    }

    private void limitarCache() {
        while (cache.size() > MAX_CATALOGOS_EM_CACHE) {
            var maisProximoDeExpirar = cache.entrySet().stream()
                    .min(java.util.Comparator.comparing(item -> item.getValue().expiraEm()))
                    .orElse(null);
            if (maisProximoDeExpirar == null || !cache.remove(maisProximoDeExpirar.getKey(), maisProximoDeExpirar.getValue())) break;
        }
    }
}
