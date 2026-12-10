package br.com.novexa.erp.service;

import br.com.novexa.erp.entity.EmpresaEntity;
import br.com.novexa.erp.entity.PerfilUsuario;
import br.com.novexa.erp.entity.ProdutoAuditoriaEntity;
import br.com.novexa.erp.entity.ProdutoEntity;
import br.com.novexa.erp.entity.ProdutoImagemEntity;
import br.com.novexa.erp.entity.UsuarioEntity;
import br.com.novexa.erp.repository.ProdutoAuditoriaRepository;
import br.com.novexa.erp.repository.ProdutoImagemRepository;
import br.com.novexa.erp.repository.ProdutoRepository;
import br.com.novexa.erp.repository.UsuarioRepository;
import br.com.novexa.erp.security.UsuarioAutenticado;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProdutoImagemRetiradaEmergencialServiceTest {
    @Mock ProdutoRepository produtos;
    @Mock ProdutoImagemRepository imagens;
    @Mock ProdutoAuditoriaRepository auditoria;
    @Mock UsuarioRepository usuarios;

    @Test
    void gravaRetiradaComMotivoEUsuarioSobLockDoProduto() {
        var service = service();
        var empresa = new EmpresaEntity();
        empresa.setId(21L);
        var produto = new ProdutoEntity();
        produto.setId(42L);
        produto.setEmpresa(empresa);
        var imagemId = UUID.randomUUID();
        var imagem = new ProdutoImagemEntity();
        ReflectionTestUtils.setField(imagem, "id", imagemId);
        imagem.setProduto(produto);
        imagem.setEmpresaId(21L);
        imagem.setObjetoPath("empresas/21/produtos/42/00000000-0000-0000-0000-000000000001.webp");
        var ator = new UsuarioEntity();
        ator.setEmpresa(empresa);
        var usuario = new UsuarioAutenticado(9L, "synthetic", 21L, PerfilUsuario.GERENTE);
        when(produtos.findByIdAndEmpresaIdWithLock(42L, 21L)).thenReturn(Optional.of(produto));
        when(imagens.findByIdAndEmpresaIdAndProduto_Id(imagemId, 21L, 42L)).thenReturn(Optional.of(imagem));
        when(usuarios.findByIdAndEmpresaId(9L, 21L)).thenReturn(Optional.of(ator));

        assertThat(service.retirar(42L, imagemId, "  denúncia confirmada  ", usuario))
                .isEqualTo(ProdutoImagemRetiradaEmergencialService.Resultado.CONCLUIDA);

        ArgumentCaptor<ProdutoAuditoriaEntity> captor = ArgumentCaptor.forClass(ProdutoAuditoriaEntity.class);
        verify(auditoria).save(captor.capture());
        assertThat(captor.getValue().empresa).isSameAs(empresa);
        assertThat(captor.getValue().produto).isSameAs(produto);
        assertThat(captor.getValue().campo).isEqualTo("IMAGEM_EMERGENCIAL");
        assertThat(captor.getValue().valorAnterior).isEqualTo(imagem.getObjetoPath());
        assertThat(captor.getValue().valorNovo).isEqualTo("RETIRADA");
        assertThat(captor.getValue().motivo).isEqualTo("denúncia confirmada");
        assertThat(captor.getValue().usuario).isSameAs(ator);
        assertThat(captor.getValue().dataHora).isNotNull();
        verify(produtos).findByIdAndEmpresaIdWithLock(42L, 21L);
    }

    @Test
    void sinalizaQueLinkSupabaseAindaExigeRetiradaNaOrigem() {
        var service = service();
        var empresa = new EmpresaEntity();
        empresa.setId(21L);
        var produto = new ProdutoEntity();
        produto.setId(42L);
        produto.setEmpresa(empresa);
        var imagemId = UUID.randomUUID();
        var imagem = new ProdutoImagemEntity();
        imagem.setEmpresaId(21L);
        imagem.setProduto(produto);
        imagem.setObjetoPath("empresa-21/produto-42/01234567-89ab-cdef-0123-456789abcdef.png");
        var ator = new UsuarioEntity();
        ator.setEmpresa(empresa);
        var usuario = new UsuarioAutenticado(9L, "synthetic", 21L, PerfilUsuario.ADMIN);
        when(produtos.findByIdAndEmpresaIdWithLock(42L, 21L)).thenReturn(Optional.of(produto));
        when(imagens.findByIdAndEmpresaIdAndProduto_Id(imagemId, 21L, 42L)).thenReturn(Optional.of(imagem));
        when(usuarios.findByIdAndEmpresaId(9L, 21L)).thenReturn(Optional.of(ator));

        var resultado = service.retirar(42L, imagemId, "retirada urgente", usuario);

        assertThat(resultado).isEqualTo(ProdutoImagemRetiradaEmergencialService.Resultado.ORIGEM_EXTERNA_PENDENTE);
        verify(auditoria).save(any(ProdutoAuditoriaEntity.class));
    }

    @Test
    void negaPerfilSemPermissaoEImagemDeOutraEmpresa() {
        var service = service();
        var imagemId = UUID.randomUUID();
        var operador = new UsuarioAutenticado(9L, "synthetic", 21L, PerfilUsuario.OPERADOR);
        assertThatThrownBy(() -> service.retirar(42L, imagemId, "motivo válido", operador))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(erro -> assertThat(((ResponseStatusException) erro).getStatusCode().value()).isEqualTo(403));
        verifyNoInteractions(produtos, imagens, auditoria, usuarios);

        var admin = new UsuarioAutenticado(9L, "synthetic", 21L, PerfilUsuario.ADMIN);
        var produto = new ProdutoEntity();
        produto.setId(42L);
        when(produtos.findByIdAndEmpresaIdWithLock(42L, 21L)).thenReturn(Optional.of(produto));
        when(imagens.findByIdAndEmpresaIdAndProduto_Id(imagemId, 21L, 42L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.retirar(42L, imagemId, "motivo válido", admin))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(erro -> assertThat(((ResponseStatusException) erro).getStatusCode().value()).isEqualTo(404));
        verifyNoInteractions(auditoria, usuarios);
    }

    @Test
    void exigeMotivoEOperacaoRepetidaNaoCriaAuditoriaDuplicada() {
        var service = service();
        var admin = new UsuarioAutenticado(9L, "synthetic", 21L, PerfilUsuario.ADMIN);
        var imagemId = UUID.randomUUID();
        assertThatThrownBy(() -> service.retirar(42L, imagemId, " ", admin))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(erro -> assertThat(((ResponseStatusException) erro).getStatusCode().value()).isEqualTo(400));
        verifyNoInteractions(produtos, auditoria);

        var produto = new ProdutoEntity();
        produto.setId(42L);
        var imagem = new ProdutoImagemEntity();
        imagem.setProduto(produto);
        imagem.setObjetoPath("empresas/21/produtos/42/00000000-0000-0000-0000-000000000002.webp");
        when(produtos.findByIdAndEmpresaIdWithLock(42L, 21L)).thenReturn(Optional.of(produto));
        when(imagens.findByIdAndEmpresaIdAndProduto_Id(imagemId, 21L, 42L)).thenReturn(Optional.of(imagem));
        when(auditoria.existsByEmpresa_IdAndProduto_IdAndCampoAndValorAnteriorAndValorNovo(
                21L, 42L, "IMAGEM_EMERGENCIAL", imagem.getObjetoPath(), "RETIRADA")).thenReturn(true);

        service.retirar(42L, imagemId, "motivo válido", admin);

        verify(auditoria, never()).save(any());
        verifyNoInteractions(usuarios);
    }

    private ProdutoImagemRetiradaEmergencialService service() {
        return new ProdutoImagemRetiradaEmergencialService(produtos, imagens, auditoria, usuarios);
    }
}
