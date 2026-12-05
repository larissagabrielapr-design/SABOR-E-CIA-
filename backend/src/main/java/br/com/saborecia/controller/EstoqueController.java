package br.com.saborecia.controller;

import br.com.saborecia.dto.EstoqueDto.*;
import br.com.saborecia.service.EstoqueService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@io.swagger.v3.oas.annotations.security.SecurityRequirement(name="jwt")
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasAnyRole('ADMIN','GERENTE')")
public class EstoqueController {
    private final EstoqueService estoque;
    public EstoqueController(EstoqueService estoque) { this.estoque = estoque; }

    @GetMapping({"/ingredientes","/estoque/saldo"})
    public PagedModel<Ingrediente> ingredientes(@RequestParam(defaultValue="") String busca, Pageable page) {
        return new PagedModel<>(estoque.listar(busca, false, page));
    }

    @GetMapping("/estoque/alertas")
    public PagedModel<Ingrediente> alertas(Pageable page) { return new PagedModel<>(estoque.listar("", true, page)); }

    @PostMapping("/ingredientes")
    @ResponseStatus(HttpStatus.CREATED)
    public Ingrediente criar(@Valid @RequestBody Entrada input) { return estoque.criar(input); }

    @PutMapping("/ingredientes/{id}")
    public Ingrediente editar(@PathVariable long id, @Valid @RequestBody Entrada input) { return estoque.editar(id, input); }

    @DeleteMapping("/ingredientes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desativar(@PathVariable long id) { estoque.desativar(id); }

    @PostMapping("/estoque/movimentacao")
    @ResponseStatus(HttpStatus.CREATED)
    public Ingrediente movimentar(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Movimentar input) {
        return estoque.movimentar(Long.parseLong(jwt.getSubject()), input);
    }

    @GetMapping("/estoque/movimentacao")
    public PagedModel<Movimento> movimentos(@RequestParam(required=false) Long ingrediente, Pageable page) {
        return new PagedModel<>(estoque.movimentos(ingrediente, page));
    }
}
