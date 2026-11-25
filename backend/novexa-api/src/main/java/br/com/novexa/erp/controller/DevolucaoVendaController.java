package br.com.novexa.erp.controller;

import br.com.novexa.erp.dto.*;
import br.com.novexa.erp.entity.PerfilUsuario;
import br.com.novexa.erp.security.UsuarioAutenticado;
import br.com.novexa.erp.service.DevolucaoVendaService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/devolucoes")
public class DevolucaoVendaController {
    private final DevolucaoVendaService service;
    private final boolean validacaoFiscalConfirmada;
    private final boolean ativacaoComercialAutorizada;

    public DevolucaoVendaController(DevolucaoVendaService service,
            @Value("${novexa.devolucoes.validacao-fiscal-confirmada:false}") boolean validacaoFiscalConfirmada,
            @Value("${novexa.devolucoes.ativacao-comercial-autorizada:false}") boolean ativacaoComercialAutorizada) {
        this.service = service;
        this.validacaoFiscalConfirmada = validacaoFiscalConfirmada;
        this.ativacaoComercialAutorizada = ativacaoComercialAutorizada;
    }

    @GetMapping
    public PaginaResponseDTO<DevolucaoVendaResumoDTO> listar(
            @RequestParam(required = false) Long vendaId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicial,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFinal,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "25") int size,
            @RequestParam(defaultValue = "dataHora,desc") String sort,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        exigirAtivacao();
        return service.listar(usuario.empresaId(), vendaId, dataInicial, dataFinal, page, size, sort);
    }

    @GetMapping("/{id}")
    public DevolucaoVendaResponseDTO consultar(@PathVariable Long id,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        exigirAtivacao();
        return service.consultar(id, usuario.empresaId());
    }

    @GetMapping("/vendas/{vendaId}/elegibilidade")
    public DevolucaoVendaElegibilidadeDTO elegibilidade(@PathVariable Long vendaId,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        exigirAtivacao();
        return service.elegibilidade(vendaId, usuario);
    }

    @PostMapping
    public ResponseEntity<DevolucaoVendaResponseDTO> confirmar(
            @RequestHeader("Idempotency-Key") UUID chaveIdempotencia,
            @Valid @RequestBody RegistrarDevolucaoVendaRequestDTO pedido,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        exigirAtivacao();
        if (usuario == null || (usuario.perfil() != PerfilUsuario.ADMIN && usuario.perfil() != PerfilUsuario.GERENTE))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Somente ADMIN ou GERENTE pode confirmar devoluções.");
        var request = new DevolucaoVendaRequestDTO(pedido.vendaId(), chaveIdempotencia,
                pedido.sessaoCaixaId(), pedido.motivo(), pedido.itens().stream()
                .map(i -> new DevolucaoVendaRequestDTO.Item(i.itemVendaId(), i.quantidade(), i.condicao())).toList(),
                pedido.valorReembolso(), pedido.meioReembolso(), pedido.valorCredito());
        return ResponseEntity.status(HttpStatus.CREATED).body(service.confirmar(request, usuario));
    }

    @PostMapping("/reembolsos-externos/{id}/confirmacao")
    public DevolucaoVendaResponseDTO confirmarReembolsoExterno(@PathVariable Long id,
            @Valid @RequestBody ConfirmarReembolsoExternoRequestDTO pedido,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        exigirAtivacao();
        if (usuario == null || (usuario.perfil() != PerfilUsuario.ADMIN && usuario.perfil() != PerfilUsuario.GERENTE))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Somente ADMIN ou GERENTE pode confirmar reembolsos.");
        return service.confirmarReembolsoExterno(id, pedido, usuario);
    }

    private void exigirAtivacao() {
        if (!validacaoFiscalConfirmada || !ativacaoComercialAutorizada)
            throw new ResponseStatusException(HttpStatus.LOCKED,
                    "Devoluções indisponíveis: aguardam validação fiscal e autorização de ativação comercial.");
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<String> erro(ResponseStatusException e) {
        return ResponseEntity.status(e.getStatusCode()).body(e.getReason());
    }
}
