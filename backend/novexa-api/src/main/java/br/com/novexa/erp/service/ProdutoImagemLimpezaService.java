package br.com.novexa.erp.service;

import br.com.novexa.erp.entity.ProdutoImagemLimpezaPendenteEntity;
import br.com.novexa.erp.repository.ProdutoImagemLimpezaPendenteRepository;
import br.com.novexa.erp.repository.ProdutoRepository;
import br.com.novexa.erp.storage.ArquivoStorageService;
import com.oracle.bmc.model.BmcException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ProdutoImagemLimpezaService {
    private static final Logger log = LoggerFactory.getLogger(ProdutoImagemLimpezaService.class);
    private static final Pattern CHAVE_OCI = Pattern.compile(
            "^empresas/(\\d+)/produtos/(\\d+)/[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.webp$");
    private static final int TAMANHO_LOTE = 25;

    private final ProdutoImagemLimpezaPendenteRepository pendencias;
    private final ProdutoRepository produtos;
    private final ArquivoStorageService storage;
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private br.com.novexa.erp.repository.ProdutoImagemRepository imagens;
    private final TransactionTemplate transacaoNova;

    public ProdutoImagemLimpezaService(ProdutoImagemLimpezaPendenteRepository pendencias,
                                       ProdutoRepository produtos,
                                       @org.springframework.context.annotation.Lazy ArquivoStorageService storage,
                                       PlatformTransactionManager transactionManager) {
        this.pendencias = pendencias;
        this.produtos = produtos;
        this.storage = storage;
        this.transacaoNova = new TransactionTemplate(transactionManager);
        this.transacaoNova.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /** Persiste a tarefa antes da tentativa remota; se a API cair, o scheduler retomará depois. */
    public void agendar(String chaveObjeto, Long empresaId, Long produtoId) {
        Matcher chave = CHAVE_OCI.matcher(chaveObjeto == null ? "" : chaveObjeto);
        if (!chave.matches() || !chave.group(1).equals(String.valueOf(empresaId))
                || !chave.group(2).equals(String.valueOf(produtoId))) {
            return; // Mantém referências legadas do Supabase intocadas.
        }

        ProdutoImagemLimpezaPendenteEntity tarefa = transacaoNova.execute(status ->
                pendencias.findByChaveObjeto(chaveObjeto).orElseGet(() -> {
                    var nova = new ProdutoImagemLimpezaPendenteEntity();
                    nova.setEmpresaId(empresaId);
                    nova.setProdutoId(produtoId);
                    nova.setChaveObjeto(chaveObjeto);
                    nova.setCriadaEm(LocalDateTime.now());
                    nova.setProximaTentativaEm(LocalDateTime.now());
                    return pendencias.save(nova);
                }));
        if (tarefa != null) processar(tarefa);
    }

    @Scheduled(fixedDelayString = "${produto.imagens.limpeza.intervalo-ms:60000}")
    public void reprocessarPendentes() {
        List<ProdutoImagemLimpezaPendenteEntity> lote = transacaoNova.execute(status ->
                pendencias.findTop25ByProximaTentativaEmLessThanEqualOrderByCriadaEmAsc(
                        LocalDateTime.now(), PageRequest.of(0, TAMANHO_LOTE)));
        if (lote != null) lote.forEach(this::processar);
    }

    private void processar(ProdutoImagemLimpezaPendenteEntity tarefa) {
        try {
            transacaoNova.executeWithoutResult(status -> {
                if (tarefa.getId() != null && pendencias.findById(tarefa.getId()).isEmpty()) return;
                // O mesmo lock é usado por galeria, cadastro e edição legados; mantê-lo até o delete
                // remoto impede que uma transação autorizada crie nova referência durante a checagem.
                produtos.findByIdAndEmpresaIdWithLock(tarefa.getProdutoId(), tarefa.getEmpresaId());
                boolean aindaReferenciada = produtos.existsByImagemPath(tarefa.getChaveObjeto())
                        || (imagens != null && imagens.existsByObjetoPath(tarefa.getChaveObjeto()));
                if (!aindaReferenciada) {
                    storage.removerImagem(tarefa.getChaveObjeto(), tarefa.getEmpresaId(), tarefa.getProdutoId());
                }
                if (tarefa.getId() != null) pendencias.deleteById(tarefa.getId());
            });
        } catch (RuntimeException erro) {
            registrarFalha(tarefa, erro);
        }
    }

    private void registrarFalha(ProdutoImagemLimpezaPendenteEntity tarefa, RuntimeException erro) {
        try {
            transacaoNova.executeWithoutResult(status -> pendencias.findById(tarefa.getId()).ifPresent(atual -> {
                int tentativas = atual.getTentativas() + 1;
                atual.setTentativas(tentativas);
                long minutos = Math.min(60, 1L << Math.min(tentativas - 1, 6));
                atual.setProximaTentativaEm(LocalDateTime.now().plusMinutes(minutos));
                atual.setUltimoErro(codigoErro(erro));
                pendencias.save(atual);
            }));
            log.warn("Limpeza de imagem OCI pendente; nova tentativa agendada (empresa={}, produto={}, tipo={})",
                    tarefa.getEmpresaId(), tarefa.getProdutoId(), codigoErro(erro));
        } catch (RuntimeException erroAoRegistrar) {
            log.error("Não foi possível reagendar limpeza de imagem OCI (empresa={}, produto={})",
                    tarefa.getEmpresaId(), tarefa.getProdutoId());
        }
    }

    private String codigoErro(RuntimeException erro) {
        for (Throwable causa = erro; causa != null; causa = causa.getCause()) {
            if (causa instanceof BmcException oci) return "OCI_HTTP_" + oci.getStatusCode();
            if (causa instanceof java.net.SocketTimeoutException) return "STORAGE_TIMEOUT";
            if (causa instanceof java.net.ConnectException) return "STORAGE_CONNECTION";
        }
        return erro.getClass().getSimpleName().substring(0, Math.min(120, erro.getClass().getSimpleName().length()));
    }
}
