package br.com.saborecia.controller;

import br.com.saborecia.dto.EntregadorDto.*;
import br.com.saborecia.service.EntregadorService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/entregadores")
@PreAuthorize("hasRole('ADMIN')")
@io.swagger.v3.oas.annotations.security.SecurityRequirement(name="jwt")
public class EntregadorController {
    private final EntregadorService entregadores;
    public EntregadorController(EntregadorService entregadores) { this.entregadores = entregadores; }

    @GetMapping
    public PagedModel<Entregador> lista(Pageable page) { return new PagedModel<>(entregadores.listar(page)); }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public Entregador criar(@Valid @RequestBody Novo input) { return entregadores.criar(input); }

    @PutMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void status(@PathVariable long id,@Valid @RequestBody Mudanca input) { entregadores.mudar(id,input.status()); }

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remover(@PathVariable long id) { entregadores.mudar(id,Status.INATIVO); }
}
