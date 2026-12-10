package br.com.novexa.erp.storage;

import br.com.novexa.erp.exception.FalhaArmazenamentoException;
import br.com.novexa.erp.repository.ProdutoAuditoriaRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@Profile("local")
public class LocalFileStorageService implements ArquivoStorageService {
    private static final Pattern CHAVE = Pattern.compile(
            "^empresas/(\\d+)/produtos/(\\d+)/([0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12})\\.webp$");

    private final Path diretorio;
    private final ProdutoImagemLinkSigner links;
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private ProdutoAuditoriaRepository auditoria;

    public LocalFileStorageService(
            @Value("${novexa.images.local-directory}") String diretorio,
            ProdutoImagemLinkSigner links) {
        this.diretorio = Path.of(diretorio).toAbsolutePath().normalize();
        this.links = links;
    }

    @Override
    public String salvarImagemProduto(Long empresaId, Long produtoId, MultipartFile arquivo) {
        String chave = "empresas/" + empresaId + "/produtos/" + produtoId + "/" + UUID.randomUUID() + ".webp";
        Path destino = resolver(chave, empresaId, produtoId);
        try {
            Files.createDirectories(destino.getParent());
            Files.write(destino, arquivo.getBytes());
            return chave;
        } catch (IOException erro) {
            throw new FalhaArmazenamentoException("Não foi possível salvar a imagem no armazenamento local.", erro);
        }
    }

    @Override
    public void removerImagem(String caminho, Long empresaId, Long produtoId) {
        if (caminho == null || caminho.isBlank()) return;
        try {
            Files.deleteIfExists(resolver(caminho, empresaId, produtoId));
        } catch (IOException erro) {
            throw new FalhaArmazenamentoException("Não foi possível remover a imagem do armazenamento local.", erro);
        }
    }

    @Override
    public byte[] lerImagem(String caminho) {
        try {
            return Files.readAllBytes(resolver(caminho, null, null));
        } catch (IOException erro) {
            throw new FalhaArmazenamentoException("Não foi possível ler a imagem do armazenamento local.", erro);
        }
    }

    @Override
    public String obterUrlPublica(String caminho, Long empresaId, Long produtoId) {
        if (caminho == null || caminho.isBlank()) return null;
        if (auditoria != null && auditoria.existsByEmpresa_IdAndProduto_IdAndCampoAndValorAnteriorAndValorNovo(
                empresaId, produtoId, br.com.novexa.erp.service.ProdutoImagemRetiradaEmergencialService.CAMPO_AUDITORIA,
                caminho, br.com.novexa.erp.service.ProdutoImagemRetiradaEmergencialService.ESTADO_RETIRADA)) return null;
        resolver(caminho, empresaId, produtoId);
        return links.url(caminho, empresaId, produtoId);
    }

    private Path resolver(String caminho, Long empresaId, Long produtoId) {
        Matcher matcher = CHAVE.matcher(caminho == null ? "" : caminho);
        if (!matcher.matches()
                || (empresaId != null && !matcher.group(1).equals(empresaId.toString()))
                || (produtoId != null && !matcher.group(2).equals(produtoId.toString()))) {
            throw new FalhaArmazenamentoException("A referência da imagem é inválida.", null);
        }
        Path arquivo = diretorio.resolve(caminho).normalize();
        if (!arquivo.startsWith(diretorio)) {
            throw new FalhaArmazenamentoException("A referência da imagem é inválida.", null);
        }
        return arquivo;
    }
}
