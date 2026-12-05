package br.com.saborecia.controller;

import br.com.saborecia.dto.GestaoCardapioDto.*;
import br.com.saborecia.service.GestaoCardapioService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@io.swagger.v3.oas.annotations.security.SecurityRequirement(name="jwt")
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasAnyRole('ADMIN','GERENTE')")
public class GestaoCardapioController {
    private final GestaoCardapioService menu;
    public GestaoCardapioController(GestaoCardapioService menu) { this.menu = menu; }

    @GetMapping("/categorias")
    public PagedModel<Categoria> categorias(Pageable page) { return new PagedModel<>(menu.categorias(page)); }

    @PostMapping("/categorias")
    @ResponseStatus(HttpStatus.CREATED)
    public Categoria criarCategoria(@Valid @RequestBody CategoriaInput input) { return menu.criarCategoria(input); }

    @PutMapping("/categorias/{id}")
    public Categoria editarCategoria(@PathVariable long id, @Valid @RequestBody CategoriaInput input) { return menu.editarCategoria(id, input); }

    @DeleteMapping("/categorias/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desativarCategoria(@PathVariable long id) { menu.desativarCategoria(id); }

    @GetMapping("/pratos")
    public PagedModel<Prato> pratos(@RequestParam(required=false) Long categoria, Pageable page) {
        return new PagedModel<>(menu.pratos(categoria, page));
    }

    @PostMapping("/pratos")
    @ResponseStatus(HttpStatus.CREATED)
    public Prato criarPrato(@Valid @RequestBody PratoInput input) { return menu.criarPrato(input); }

    @PutMapping("/pratos/{id}")
    public Prato editarPrato(@PathVariable long id, @Valid @RequestBody PratoInput input) { return menu.editarPrato(id, input); }

    @DeleteMapping("/pratos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desativarPrato(@PathVariable long id) { menu.desativarPrato(id); }

    @GetMapping("/pratos/{id}/ficha")
    public Ficha ficha(@PathVariable long id) { return menu.ficha(id); }

    @RequestMapping(path="/pratos/{id}/ficha", method={RequestMethod.POST, RequestMethod.PUT})
    public Ficha salvarFicha(@PathVariable long id, @Valid @RequestBody FichaInput input) { return menu.salvarFicha(id, input); }

    @PostMapping("/pratos/{id}/custo")
    public Custo previa(@PathVariable long id, @Valid @RequestBody FichaInput input) { return menu.previa(id, input); }

    @GetMapping("/pratos/{id}/custo")
    public Custo custo(@PathVariable long id) { return menu.custo(id); }
}
