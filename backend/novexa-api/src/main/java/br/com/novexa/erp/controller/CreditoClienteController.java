package br.com.novexa.erp.controller;

import br.com.novexa.erp.dto.CreditoClienteEventoDTO;
import br.com.novexa.erp.dto.CreditoClienteSaldoDTO;
import br.com.novexa.erp.dto.PaginaResponseDTO;
import br.com.novexa.erp.repository.ClienteRepository;
import br.com.novexa.erp.security.UsuarioAutenticado;
import br.com.novexa.erp.service.CreditoClienteService;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/creditos-clientes")
public class CreditoClienteController {
    private final CreditoClienteService creditoCliente;
    private final ClienteRepository clientes;

    public CreditoClienteController(CreditoClienteService creditoCliente, ClienteRepository clientes) {
        this.creditoCliente = creditoCliente;
        this.clientes = clientes;
    }

    @GetMapping("/saldo")
    public CreditoClienteSaldoDTO saldo(@RequestParam Long clienteId,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        exigirClienteDaEmpresa(clienteId, usuario.empresaId());
        return new CreditoClienteSaldoDTO(clienteId,
                creditoCliente.saldoDisponivel(clienteId, usuario.empresaId()));
    }

    @GetMapping("/historico")
    public PaginaResponseDTO<CreditoClienteEventoDTO> historico(@RequestParam Long clienteId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "25") int size,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        exigirClienteDaEmpresa(clienteId, usuario.empresaId());
        var pageable = Pageable.ofSize(Math.min(Math.max(size, 1), 100)).withPage(Math.max(page, 0));
        return PaginaResponseDTO.de(creditoCliente.eventos().listarPorCliente(clienteId, usuario.empresaId(), pageable),
                CreditoClienteEventoDTO::de);
    }

    private void exigirClienteDaEmpresa(Long clienteId, Long empresaId) {
        clientes.findByIdAndEmpresaId(clienteId, empresaId)
                .filter(c -> Boolean.TRUE.equals(c.getAtivo()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente não encontrado."));
    }
}
