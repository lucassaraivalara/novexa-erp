package br.com.novexa.erp.service;

import br.com.novexa.erp.dto.CatalogoPublicoLojaDTO;
import br.com.novexa.erp.entity.ProdutoEntity;
import br.com.novexa.erp.repository.LojaVirtualRepository;
import br.com.novexa.erp.repository.PublicacaoProdutoLojaRepository;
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
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class CatalogoPublicoLojaService {
    public static final Duration TTL = Duration.ofSeconds(60);
    private static final int MAX_CATALOGOS_EM_CACHE = 256;

    public record CatalogoCache(byte[] corpo, String etag) { }
    private record Entrada(byte[] corpo, String etag, Instant expiraEm, Long empresaId) { }

    private final LojaVirtualRepository lojas;
    private final PublicacaoProdutoLojaRepository publicacoes;
    private final DisponibilidadeLojaVirtualService disponibilidade;
    private final ArquivoStorageService imagens;
    private final ObjectMapper json;
    private final Clock clock;
    private final ConcurrentHashMap<UUID, Entrada> cache = new ConcurrentHashMap<>();
    @Autowired(required = false)
    private CatalogoPublicoGaleriaService galerias;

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
        Entrada entrada = cache.compute(publicId, (id, atual) ->
                atual != null && atual.expiraEm().isAfter(agora) ? atual : carregar(id, agora));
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
        Long empresaId = loja.getEmpresa().getId();
        for (var vinculo : publicacoes.listarCatalogoPublicado(empresaId, loja.getId())) {
            var produto = projetar(vinculo, empresaId);
            if (produto != null) {
                vinculo.registrarExposicaoProductRef();
                produtos.add(produto);
            }
        }
        try {
            byte[] corpo = json.writeValueAsBytes(new CatalogoPublicoLojaDTO(produtos));
            return new Entrada(corpo, etag(corpo), agora.plus(TTL), empresaId);
        } catch (JsonProcessingException erro) {
            throw new IllegalStateException("Não foi possível gerar o catálogo público.", erro);
        }
    }

    private CatalogoPublicoLojaDTO.Produto projetar(
            br.com.novexa.erp.entity.PublicacaoProdutoLojaEntity vinculo, Long empresaId) {
        ProdutoEntity produto = vinculo.getProduto();
        if (produto.getEmpresa() == null || vinculo.getEmpresa() == null
                || !Objects.equals(produto.getEmpresa().getId(), empresaId)
                || !Objects.equals(vinculo.getEmpresa().getId(), empresaId)) return null;
        var estado = disponibilidade.avaliar(produto, vinculo.isPublicado());
        if (!estado.elegibilidade().elegivel()) return null;
        return new CatalogoPublicoLojaDTO.Produto(
                vinculo.getProductRef(), produto.getNome(), produto.getUnidadeMedida(),
                produto.getCategoria() == null ? null : produto.getCategoria().getNome(),
                produto.getMarca() == null ? null : produto.getMarca().getNome(),
                produto.getPrecoVenda(), imagens.obterUrlPublica(
                        produto.getImagemPath(), empresaId, produto.getId()),
                estado.disponibilidade(), estado.quantidadeMaxima(), estado.estoqueBaixo(),
                estado.elegibilidade().elegibilidadeOnline(), estado.elegibilidade().motivoElegibilidade());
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
