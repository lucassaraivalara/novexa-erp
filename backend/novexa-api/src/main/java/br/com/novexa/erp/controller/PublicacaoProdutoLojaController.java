package br.com.novexa.erp.controller;

import br.com.novexa.erp.dto.*;
import br.com.novexa.erp.security.UsuarioAutenticado;
import br.com.novexa.erp.service.PublicacaoProdutoLojaService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/lojas-virtuais/{lojaId}/produtos")
public class PublicacaoProdutoLojaController {
    private final PublicacaoProdutoLojaService service;
    public PublicacaoProdutoLojaController(PublicacaoProdutoLojaService service) { this.service=service; }

    @GetMapping
    public PaginaResponseDTO<PublicacaoProdutoLojaResponseDTO> listar(@PathVariable Long lojaId,
            @RequestParam(required=false) String busca, @RequestParam(required=false) String situacao,
            @RequestParam(defaultValue="0") int page,
            @RequestParam(defaultValue="25") int size, @RequestParam(defaultValue="nome,asc") String sort,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return service.listar(lojaId, usuario.empresaId(), busca, situacao, page, size, sort);
    }

    @GetMapping("/resumo")
    public PublicacaoProdutoLojaResumoDTO resumo(@PathVariable Long lojaId,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return service.resumo(lojaId, usuario.empresaId());
    }

    @GetMapping("/{produtoId}")
    public PublicacaoProdutoLojaResponseDTO consultar(@PathVariable Long lojaId, @PathVariable Long produtoId,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return service.consultar(lojaId, produtoId, usuario.empresaId());
    }

    @PutMapping("/{produtoId}/publicacao")
    public PublicacaoProdutoLojaResultadoDTO alterar(@PathVariable Long lojaId, @PathVariable Long produtoId,
            @Valid @RequestBody PublicacaoProdutoLojaRequestDTO pedido, @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return service.alterar(lojaId, produtoId, pedido.publicado(), Boolean.TRUE.equals(pedido.confirmarAvisos()), usuario);
    }

    @PutMapping("/publicacoes")
    public List<PublicacaoProdutoLojaResultadoDTO> lote(@PathVariable Long lojaId,
            @Valid @RequestBody PublicacaoProdutoLojaLoteRequestDTO pedido, @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return service.alterarLote(lojaId, pedido.produtoIds(), pedido.publicado(), Boolean.TRUE.equals(pedido.confirmarAvisos()), usuario);
    }

    @PutMapping("/{produtoId}/classificacao-online")
    public ClassificacaoOnlineDTO revisarClassificacao(@PathVariable Long lojaId, @PathVariable Long produtoId,
            @Valid @RequestBody RevisaoClassificacaoOnlineRequestDTO pedido,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return service.revisarClassificacao(lojaId, produtoId, pedido, usuario);
    }
}
