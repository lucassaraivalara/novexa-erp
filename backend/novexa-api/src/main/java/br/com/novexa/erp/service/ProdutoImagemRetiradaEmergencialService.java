package br.com.novexa.erp.service;

import br.com.novexa.erp.entity.PerfilUsuario;
import br.com.novexa.erp.entity.ProdutoAuditoriaEntity;
import br.com.novexa.erp.repository.ProdutoAuditoriaRepository;
import br.com.novexa.erp.repository.ProdutoImagemRepository;
import br.com.novexa.erp.repository.ProdutoRepository;
import br.com.novexa.erp.repository.UsuarioRepository;
import br.com.novexa.erp.security.UsuarioAutenticado;
import br.com.novexa.erp.time.TempoNovexa;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class ProdutoImagemRetiradaEmergencialService {
    private static final Logger log = LoggerFactory.getLogger(ProdutoImagemRetiradaEmergencialService.class);
    public static final String CAMPO_AUDITORIA = "IMAGEM_EMERGENCIAL";
    public static final String ESTADO_RETIRADA = "RETIRADA";
    private static final Pattern CHAVE_SERVIDA_PELO_ERP = Pattern.compile(
            "^empresas/(\\d+)/produtos/(\\d+)/[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.webp$");

    public enum Resultado { CONCLUIDA, ORIGEM_EXTERNA_PENDENTE }

    private final ProdutoRepository produtos;
    private final ProdutoImagemRepository imagens;
    private final ProdutoAuditoriaRepository auditoria;
    private final UsuarioRepository usuarios;

    public ProdutoImagemRetiradaEmergencialService(ProdutoRepository produtos, ProdutoImagemRepository imagens,
            ProdutoAuditoriaRepository auditoria, UsuarioRepository usuarios) {
        this.produtos = produtos;
        this.imagens = imagens;
        this.auditoria = auditoria;
        this.usuarios = usuarios;
    }

    @Transactional
    public Resultado retirar(Long produtoId, UUID imagemId, String motivo, UsuarioAutenticado usuario) {
        if (usuario == null || (usuario.perfil() != PerfilUsuario.ADMIN && usuario.perfil() != PerfilUsuario.GERENTE)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Somente ADMIN ou GERENTE pode retirar uma imagem emergencialmente.");
        }
        String motivoNormalizado = motivo == null ? "" : motivo.trim();
        if (motivoNormalizado.isBlank() || motivoNormalizado.length() > 255) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe um motivo de até 255 caracteres.");
        }

        var produto = produtos.findByIdAndEmpresaIdWithLock(produtoId, usuario.empresaId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        var imagem = imagens.findByIdAndEmpresaIdAndProduto_Id(imagemId, usuario.empresaId(), produtoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!imagem.getProduto().getId().equals(produto.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        String objetoPath = imagem.getObjetoPath();
        Resultado resultado = servidaPeloErp(objetoPath, usuario.empresaId(), produtoId)
                ? Resultado.CONCLUIDA : Resultado.ORIGEM_EXTERNA_PENDENTE;
        if (auditoria.existsByEmpresa_IdAndProduto_IdAndCampoAndValorAnteriorAndValorNovo(
                usuario.empresaId(), produtoId, CAMPO_AUDITORIA, objetoPath, ESTADO_RETIRADA)) {
            return resultado;
        }

        var responsavel = usuarios.findByIdAndEmpresaId(usuario.usuarioId(), usuario.empresaId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Usuário responsável indisponível para registrar a retirada."));
        var registro = new ProdutoAuditoriaEntity();
        registro.empresa = produto.getEmpresa();
        registro.produto = produto;
        registro.campo = CAMPO_AUDITORIA;
        // Vincula a retirada ao objeto atual, pois substituições podem manter o UUID da linha.
        registro.valorAnterior = objetoPath;
        registro.valorNovo = ESTADO_RETIRADA;
        registro.motivo = motivoNormalizado;
        registro.usuario = responsavel;
        registro.dataHora = TempoNovexa.agora();
        var salvo = auditoria.save(registro);
        if (resultado == Resultado.ORIGEM_EXTERNA_PENDENTE && TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() {
                    log.warn("Retirada emergencial pendente na origem externa; ERP bloqueou novas emissões e leituras "
                                    + "(auditoriaId={}, empresaId={}, produtoId={}, imagemId={}); retirada na origem "
                                    + "Supabase ainda requer acompanhamento externo.",
                            salvo.id, usuario.empresaId(), produtoId, imagemId);
                }
            });
        }
        return resultado;
    }

    private boolean servidaPeloErp(String objetoPath, Long empresaId, Long produtoId) {
        if (objetoPath == null) return false;
        var matcher = CHAVE_SERVIDA_PELO_ERP.matcher(objetoPath);
        return matcher.matches() && matcher.group(1).equals(String.valueOf(empresaId))
                && matcher.group(2).equals(String.valueOf(produtoId));
    }
}
