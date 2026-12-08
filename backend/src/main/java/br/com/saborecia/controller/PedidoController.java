package br.com.saborecia.controller;

import br.com.saborecia.dto.PedidoDto.*;
import br.com.saborecia.service.PedidoService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@io.swagger.v3.oas.annotations.security.SecurityRequirement(name="jwt")
@RestController
@RequestMapping("/api")
public class PedidoController {
    private static final String EQUIPE = "hasAnyRole('ADMIN','GERENTE','COZINHEIRO')";
    private final PedidoService pedidos;
    public PedidoController(PedidoService pedidos) { this.pedidos = pedidos; }

    @PostMapping("/pedidos")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CLIENTE')")
    public Pedido criar(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Novo input) {
        return pedidos.criar(usuario(jwt), input);
    }

    @GetMapping("/pedidos/meus")
    @PreAuthorize("hasRole('CLIENTE')")
    public PagedModel<Pedido> meus(@AuthenticationPrincipal Jwt jwt, Pageable page) {
        return new PagedModel<>(pedidos.listar(usuario(jwt), null, null, null, page));
    }

    @GetMapping("/pedidos/{id}/status")
    @PreAuthorize("hasRole('CLIENTE')")
    public Pedido status(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return pedidos.consultar(id, usuario(jwt));
    }

    @PatchMapping("/pedidos/{id}/cancelar")
    @PreAuthorize("hasRole('CLIENTE')")
    public Pedido cancelarMeu(@AuthenticationPrincipal Jwt jwt, @PathVariable long id, @Valid @RequestBody Cancela input) {
        return pedidos.cancelar(id, usuario(jwt), jwt.getClaimAsString("role"), input.motivo());
    }

    @GetMapping("/admin/pedidos")
    @PreAuthorize(EQUIPE)
    public PagedModel<Pedido> lista(@RequestParam(required=false) Status status,
        @RequestParam(required=false) LocalDate data, @RequestParam(required=false) String canal, Pageable page) {
        return new PagedModel<>(pedidos.listar(null, status, data, canal, page));
    }

    @GetMapping("/admin/pedidos/{id}")
    @PreAuthorize(EQUIPE)
    public Pedido detalhe(@PathVariable long id) { return pedidos.consultar(id, null); }

    @PatchMapping("/admin/pedidos/{id}/status")
    @PreAuthorize(EQUIPE)
    public Pedido mudar(@AuthenticationPrincipal Jwt jwt, @PathVariable long id, @Valid @RequestBody Mudanca input) {
        return pedidos.mudar(id, usuario(jwt), jwt.getClaimAsString("role"), input.status());
    }

    @PatchMapping("/admin/pedidos/{id}/cancelar")
    @PreAuthorize(EQUIPE)
    public Pedido cancelar(@AuthenticationPrincipal Jwt jwt, @PathVariable long id, @Valid @RequestBody Cancela input) {
        return pedidos.cancelar(id, usuario(jwt), jwt.getClaimAsString("role"), input.motivo());
    }

    @GetMapping("/entregas")
    @PreAuthorize("hasRole('ENTREGADOR')")
    public PagedModel<Entrega> entregas(@AuthenticationPrincipal Jwt jwt,
        @RequestParam(defaultValue = "false") boolean historico, Pageable page) {
        return new PagedModel<>(pedidos.filaDeEntrega(usuario(jwt), historico, page));
    }

    @PostMapping("/entregas/{id}/reservar")
    @PreAuthorize("hasRole('ENTREGADOR')")
    public Entrega reservar(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return pedidos.reservar(id, usuario(jwt));
    }

    @PostMapping("/entregas/{id}/retirar")
    @PreAuthorize("hasRole('ENTREGADOR')")
    public Entrega retirar(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return pedidos.retirar(id, usuario(jwt));
    }

    @PostMapping("/entregas/{id}/concluir")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ENTREGADOR')")
    public void concluir(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        pedidos.concluirEntrega(id, usuario(jwt));
    }

    private static long usuario(Jwt jwt) { return Long.parseLong(jwt.getSubject()); }
}
