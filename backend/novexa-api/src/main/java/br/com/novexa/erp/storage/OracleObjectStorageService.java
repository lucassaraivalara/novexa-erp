package br.com.novexa.erp.storage;

import br.com.novexa.erp.exception.FalhaArmazenamentoException;
import br.com.novexa.erp.repository.ProdutoAuditoriaRepository;
import com.oracle.bmc.model.BmcException;
import com.oracle.bmc.objectstorage.ObjectStorageClient;
import com.oracle.bmc.objectstorage.requests.DeleteObjectRequest;
import com.oracle.bmc.objectstorage.requests.GetObjectRequest;
import com.oracle.bmc.objectstorage.requests.PutObjectRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
@Profile("!local")
public class OracleObjectStorageService implements ArquivoStorageService {
    private static final int LIMITE_BYTES = 2 * 1024 * 1024;
    private static final Pattern CHAVE_OCI = Pattern.compile(
            "^empresas/(\\d+)/produtos/(\\d+)/[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.webp$");
    private static final Pattern CHAVE_SUPABASE_LEGADA = Pattern.compile(
            "^empresa-(\\d+)/produto-(\\d+)/[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}\\.[a-zA-Z0-9]{1,8}$");

    private final ObjectStorageClient client;
    private final String namespace;
    private final String bucket;
    private final String supabaseUrl;
    private final String supabaseBucket;
    private final ProdutoImagemLinkSigner links;
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private ProdutoAuditoriaRepository auditoria;
    private ObjectProvider<br.com.novexa.erp.service.ProdutoImagemLimpezaService> limpezaImagens;

    public OracleObjectStorageService(
            @org.springframework.context.annotation.Lazy ObjectStorageClient client,
            ProdutoImagemLinkSigner links,
            @Value("${oci.namespace}") String namespace,
            @Value("${oci.bucket}") String bucket,
            @Value("${supabase.url:}") String supabaseUrl,
            @Value("${supabase.bucket:}") String supabaseBucket) {
        this.client = client;
        this.links = links;
        this.namespace = namespace;
        this.bucket = bucket;
        this.supabaseUrl = supabaseUrl == null ? "" : supabaseUrl.replaceAll("/+$", "");
        this.supabaseBucket = supabaseBucket == null ? "" : supabaseBucket;
    }

    @Override
    public String salvarImagemProduto(Long empresaId, Long produtoId, MultipartFile arquivo) {
        String chave = "empresas/" + empresaId + "/produtos/" + produtoId + "/" + UUID.randomUUID() + ".webp";
        try {
            byte[] bytes = arquivo.getBytes();
            client.putObject(PutObjectRequest.builder()
                    .namespaceName(namespace)
                    .bucketName(bucket)
                    .objectName(chave)
                    .contentType("image/webp")
                    .contentLength((long) bytes.length)
                    .putObjectBody(new ByteArrayInputStream(bytes))
                    .build());
            return chave;
        } catch (IOException erro) {
            throw new FalhaArmazenamentoException("Não foi possível ler a imagem recebida.", erro);
        } catch (BmcException erro) {
            removerObjetoAposFalhaDeUpload(chave, empresaId, produtoId);
            throw falhaOci("enviar", erro);
        }
    }

    @Override
    public byte[] lerImagem(String caminho) {
        validarChaveOci(caminho);
        try {
            var resposta = client.getObject(GetObjectRequest.builder()
                    .namespaceName(namespace).bucketName(bucket).objectName(caminho).build());
            Long tamanho = resposta.getContentLength();
            if (tamanho != null && tamanho > LIMITE_BYTES) {
                throw new FalhaArmazenamentoException("A imagem armazenada excede o limite permitido.", null);
            }
            try (var conteudo = resposta.getInputStream()) {
                if (conteudo == null) throw new FalhaArmazenamentoException("A imagem armazenada está vazia.", null);
                byte[] bytes = conteudo.readNBytes(LIMITE_BYTES + 1);
                if (bytes.length > LIMITE_BYTES) {
                    throw new FalhaArmazenamentoException("A imagem armazenada excede o limite permitido.", null);
                }
                return bytes;
            }
        } catch (BmcException erro) {
            throw falhaOci("ler", erro);
        } catch (IOException erro) {
            throw new FalhaArmazenamentoException("Não foi possível ler a imagem do Object Storage.", erro);
        }
    }

    @Override
    public void removerImagem(String caminho, Long empresaId, Long produtoId) {
        if (caminho == null || caminho.isBlank() || !caminho.startsWith("empresas/")) return;
        validarChaveDaEmpresa(caminho, empresaId, produtoId);
        try {
            client.deleteObject(DeleteObjectRequest.builder()
                    .namespaceName(namespace).bucketName(bucket).objectName(caminho).build());
        } catch (BmcException erro) {
            if (erro.getStatusCode() == 404) return;
            throw falhaOci("excluir", erro);
        }
    }

    @Override
    public String obterUrlPublica(String caminho, Long empresaId, Long produtoId) {
        if (caminho == null || caminho.isBlank()) return null;
        if (imagemRetirada(empresaId, produtoId, caminho)) return null;
        if (caminho.startsWith("empresas/")) {
            validarChaveDaEmpresa(caminho, empresaId, produtoId);
            return links.url(caminho, empresaId, produtoId);
        }
        var legado = CHAVE_SUPABASE_LEGADA.matcher(caminho);
        if (!legado.matches() || !legado.group(1).equals(String.valueOf(empresaId))
                || !legado.group(2).equals(String.valueOf(produtoId))) return null;
        if (supabaseUrl.isBlank() || supabaseBucket.isBlank()) return null;
        return supabaseUrl + "/storage/v1/object/public/" + supabaseBucket + "/" + caminho;
    }

    private boolean imagemRetirada(Long empresaId, Long produtoId, String objetoPath) {
        return auditoria != null && auditoria.existsByEmpresa_IdAndProduto_IdAndCampoAndValorAnteriorAndValorNovo(
                empresaId, produtoId, br.com.novexa.erp.service.ProdutoImagemRetiradaEmergencialService.CAMPO_AUDITORIA,
                objetoPath, br.com.novexa.erp.service.ProdutoImagemRetiradaEmergencialService.ESTADO_RETIRADA);
    }

    private void validarChaveOci(String caminho) {
        if (caminho == null || !CHAVE_OCI.matcher(caminho).matches()) {
            throw new FalhaArmazenamentoException("A referência da imagem é inválida.", null);
        }
    }

    private void validarChaveDaEmpresa(String caminho, Long empresaId, Long produtoId) {
        validarChaveOci(caminho);
        if (!caminho.startsWith("empresas/" + empresaId + "/produtos/" + produtoId + "/")) {
            throw new FalhaArmazenamentoException("A imagem não pertence ao produto solicitado.", null);
        }
    }

    private FalhaArmazenamentoException falhaOci(String operacao, BmcException erro) {
        String detalhe = erro.isTimeout() ? "tempo limite excedido"
                : erro.isClientSide() ? "falha de conexÃ£o"
                : "HTTP " + erro.getStatusCode();
        return new FalhaArmazenamentoException("Falha ao " + operacao
                + " imagem no Oracle Object Storage (" + detalhe + ").", erro);
    }

    @Autowired
    void setLimpezaImagens(ObjectProvider<br.com.novexa.erp.service.ProdutoImagemLimpezaService> limpezaImagens) {
        this.limpezaImagens = limpezaImagens;
    }

    private void removerObjetoAposFalhaDeUpload(String chave, Long empresaId, Long produtoId) {
        try {
            client.deleteObject(DeleteObjectRequest.builder()
                    .namespaceName(namespace).bucketName(bucket).objectName(chave).build());
        } catch (BmcException erroLimpeza) {
            org.slf4j.LoggerFactory.getLogger(OracleObjectStorageService.class)
                    .error("Falha ao compensar upload OCI (HTTP {})", erroLimpeza.getStatusCode());
            if (erroLimpeza.getStatusCode() == 404) return;
            if (limpezaImagens != null) {
                try {
                    limpezaImagens.getObject().agendar(chave, empresaId, produtoId);
                } catch (RuntimeException erroFila) {
                    org.slf4j.LoggerFactory.getLogger(OracleObjectStorageService.class)
                            .error("Falha ao registrar compensação OCI para imagem (empresa={}, produto={})",
                                    empresaId, produtoId);
                }
            }
        }
    }
}
