package br.com.saborecia.controller;

import br.com.saborecia.dto.UsuarioInternoDto.*;
import br.com.saborecia.service.UsuarioInternoService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@io.swagger.v3.oas.annotations.security.SecurityRequirement(name="jwt")
@RestController
@RequestMapping("/api/admin/usuarios")
@PreAuthorize("hasRole('ADMIN')")
public class UsuarioInternoController {
    private final UsuarioInternoService usuarios;
    public UsuarioInternoController(UsuarioInternoService usuarios) { this.usuarios = usuarios; }

    @GetMapping
    public PagedModel<UsuarioInterno> listar(Pageable page) { return new PagedModel<>(usuarios.lista(page)); }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public UsuarioInterno criar(@Valid @RequestBody Entrada input) { return usuarios.criar(input); }

    @PutMapping("/{id}")
    public UsuarioInterno editar(@PathVariable long id, @Valid @RequestBody Entrada input) { return usuarios.editar(id, input); }

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desativar(@PathVariable long id) { usuarios.desativar(id); }
}
