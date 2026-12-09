package br.com.novexa.erp.controller;

import br.com.novexa.erp.dto.MovimentacaoEstoqueRequestDTO;
import br.com.novexa.erp.dto.MovimentacaoEstoqueResponseDTO;
import br.com.novexa.erp.dto.EstadoEstoqueDTO;
import br.com.novexa.erp.entity.OrigemMovimentacaoEstoque;
import br.com.novexa.erp.entity.TipoMovimentacaoEstoque;
import br.com.novexa.erp.mapper.MovimentacaoEstoqueMapper;
import br.com.novexa.erp.security.UsuarioAutenticado;
import br.com.novexa.erp.service.MovimentacaoEstoqueService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/estoque/movimentacoes")
public class MovimentacaoEstoqueController {

    private final MovimentacaoEstoqueService service;
    private final MovimentacaoEstoqueMapper mapper;

    public MovimentacaoEstoqueController(
            MovimentacaoEstoqueService service,
            MovimentacaoEstoqueMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    @PostMapping("/entrada")
    public ResponseEntity<MovimentacaoEstoqueResponseDTO> entrada(
            @Valid @RequestBody MovimentacaoEstoqueRequestDTO request,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {

        var movimentacao = service.movimentar(
                usuario.empresaId(),
                request.getProdutoId(),
                usuario.usuarioId(),
                TipoMovimentacaoEstoque.ENTRADA,
                OrigemMovimentacaoEstoque.MANUAL,
                quantidadePositiva(request.getQuantidade()),
                request.getMotivo()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(mapper.toResponse(movimentacao));
    }

    @PostMapping("/saida")
    public ResponseEntity<MovimentacaoEstoqueResponseDTO> saida(
            @Valid @RequestBody MovimentacaoEstoqueRequestDTO request,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {

        var movimentacao = service.movimentar(
                usuario.empresaId(),
                request.getProdutoId(),
                usuario.usuarioId(),
                TipoMovimentacaoEstoque.SAIDA,
                OrigemMovimentacaoEstoque.MANUAL,
                quantidadePositiva(request.getQuantidade()),
                request.getMotivo()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(mapper.toResponse(movimentacao));
    }

    @PostMapping("/ajuste")
    public ResponseEntity<MovimentacaoEstoqueResponseDTO> ajuste(
            @Valid @RequestBody MovimentacaoEstoqueRequestDTO request,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {

        var movimentacao = service.movimentar(
                usuario.empresaId(),
                request.getProdutoId(),
                usuario.usuarioId(),
                TipoMovimentacaoEstoque.AJUSTE,
                OrigemMovimentacaoEstoque.AJUSTE,
                request.getQuantidade(),
                request.getMotivo(),
                request.getSaldoEsperado(),
                request.getUltimaMovimentacaoIdEsperada()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(mapper.toResponse(movimentacao));
    }

    @GetMapping("/produto/{produtoId}/estado")
    public EstadoEstoqueDTO estadoDoProduto(@PathVariable Long produtoId,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return service.buscarEstadoEstoque(usuario.empresaId(), produtoId);
    }

    @GetMapping("/produto/{produtoId}")
    public br.com.novexa.erp.dto.PaginaResponseDTO<MovimentacaoEstoqueResponseDTO> historicoPorProduto(
            @PathVariable Long produtoId,
            @RequestParam(required = false) TipoMovimentacaoEstoque tipo,
            @RequestParam(required = false) OrigemMovimentacaoEstoque origem,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate dataInicial,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate dataFinal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size,
            @RequestParam(defaultValue = "dataHora,desc") String sort,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        var resultado = service.listarPagina(usuario.empresaId(), produtoId,
                tipo, origem, dataInicial, dataFinal, page, size, sort);
        var ids = resultado.getContent().stream().map(movimento -> movimento.getId()).toList();
        var entradas = service.buscarEntradasOrigem(usuario.empresaId(), produtoId, ids);
        var kits = service.buscarVendasKitOrigem(usuario.empresaId(),produtoId,ids);
        return br.com.novexa.erp.dto.PaginaResponseDTO.de(resultado, movimento -> {
            var resposta = mapper.toResponse(movimento);
            resposta.setEntradaMercadoriaId(entradas.get(movimento.getId()));
            var kit=kits.get(movimento.getId());
            if(kit!=null){resposta.setVendaId(kit.vendaId());resposta.setProdutoCompostoId(kit.produtoCompostoId());}
            return resposta;
        });
    }
    private BigDecimal quantidadePositiva(BigDecimal quantidade) {
        if (quantidade.signum() <= 0)
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Quantidade deve ser maior que zero.");
        return quantidade;
    }
}
