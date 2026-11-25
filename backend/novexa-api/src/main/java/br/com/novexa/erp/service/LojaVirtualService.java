package br.com.novexa.erp.service;

import br.com.novexa.erp.dto.LojaVirtualAtualizarRequestDTO;
import br.com.novexa.erp.dto.LojaVirtualCriarRequestDTO;
import br.com.novexa.erp.dto.LojaVirtualResponseDTO;
import br.com.novexa.erp.dto.PaginaResponseDTO;
import br.com.novexa.erp.entity.EmpresaEntity;
import br.com.novexa.erp.entity.LojaVirtualEntity;
import br.com.novexa.erp.entity.TipoIntegracaoLoja;
import br.com.novexa.erp.repository.EmpresaRepository;
import br.com.novexa.erp.repository.LojaVirtualRepository;
import br.com.novexa.erp.util.Paginacao;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Set;

@Service
@Transactional(readOnly = true)
public class LojaVirtualService {
    private static final String LOJA_NAO_ENCONTRADA = "Loja virtual não encontrada.";

    private final LojaVirtualRepository lojas;
    private final EmpresaRepository empresas;

    public LojaVirtualService(LojaVirtualRepository lojas, EmpresaRepository empresas) {
        this.lojas = lojas;
        this.empresas = empresas;
    }

    public PaginaResponseDTO<LojaVirtualResponseDTO> listar(
            Long empresaId, Boolean ativo, int page, int size, String sort) {
        var pageable = Paginacao.criar(
                page,
                size,
                sort,
                Set.of("id", "nome", "ativo", "dataCadastro", "dataAtualizacao"),
                Sort.Direction.ASC
        );
        return PaginaResponseDTO.de(
                lojas.listarPorEmpresa(empresaId, ativo, pageable),
                LojaVirtualResponseDTO::de
        );
    }

    public LojaVirtualResponseDTO consultar(Long id, Long empresaId) {
        return LojaVirtualResponseDTO.de(buscarLoja(id, empresaId));
    }

    @Transactional
    public LojaVirtualResponseDTO criar(Long empresaId, LojaVirtualCriarRequestDTO pedido) {
        if (pedido.tipoIntegracao() != null && pedido.tipoIntegracao() != TipoIntegracaoLoja.SITE_LOJA) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tipo de integração não suportado.");
        }

        var loja = new LojaVirtualEntity();
        loja.setEmpresa(buscarEmpresa(empresaId));
        loja.setTipoIntegracao(TipoIntegracaoLoja.SITE_LOJA);
        loja.setNome(pedido.nome().trim());
        return LojaVirtualResponseDTO.de(lojas.saveAndFlush(loja));
    }

    @Transactional
    public LojaVirtualResponseDTO atualizar(Long id, Long empresaId, LojaVirtualAtualizarRequestDTO pedido) {
        var loja = buscarLoja(id, empresaId);
        loja.setNome(pedido.nome().trim());
        return LojaVirtualResponseDTO.de(lojas.saveAndFlush(loja));
    }

    @Transactional
    public LojaVirtualResponseDTO alterarSituacao(Long id, Long empresaId, boolean ativo) {
        var loja = buscarLoja(id, empresaId);
        loja.setAtivo(ativo);
        return LojaVirtualResponseDTO.de(lojas.saveAndFlush(loja));
    }

    private LojaVirtualEntity buscarLoja(Long id, Long empresaId) {
        return lojas.findByIdAndEmpresaId(id, empresaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, LOJA_NAO_ENCONTRADA));
    }

    private EmpresaEntity buscarEmpresa(Long empresaId) {
        return empresas.findById(empresaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Empresa não encontrada."));
    }
}
