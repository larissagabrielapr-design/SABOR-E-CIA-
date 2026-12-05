package br.com.saborecia.controller;

import br.com.saborecia.dto.DescontoDto.*;
import br.com.saborecia.service.DescontoService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@io.swagger.v3.oas.annotations.security.SecurityRequirement(name="jwt")
@RestController
@RequestMapping("/api")
public class DescontoController {
    private static final String GESTAO = "hasAnyRole('ADMIN','GERENTE')";
    private final DescontoService descontos;
    public DescontoController(DescontoService descontos) { this.descontos = descontos; }

    @GetMapping("/cupons/validar") @PreAuthorize("hasRole('CLIENTE')")
    public Consulta validar(@RequestParam String codigo) { return new Consulta(descontos.consultar(codigo)); }

    @GetMapping("/admin/cupons") @PreAuthorize(GESTAO)
    public PagedModel<Cupom> cupons(Pageable page) { return new PagedModel<>(descontos.cupons(page)); }

    @PostMapping("/admin/cupons") @PreAuthorize(GESTAO) @ResponseStatus(HttpStatus.CREATED)
    public Cupom cupom(@Valid @RequestBody CupomInput input) { return descontos.criarCupom(input); }

    @PutMapping("/admin/cupons/{id}") @PreAuthorize(GESTAO) @ResponseStatus(HttpStatus.NO_CONTENT)
    public void ativarCupom(@PathVariable long id,@RequestBody Ativacao input) { descontos.ativarCupom(id,input.ativo()); }

    @DeleteMapping("/admin/cupons/{id}") @PreAuthorize(GESTAO) @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removerCupom(@PathVariable long id) { descontos.removerCupom(id); }

    @GetMapping("/admin/promocoes") @PreAuthorize(GESTAO)
    public PagedModel<Promocao> promocoes(Pageable page) { return new PagedModel<>(descontos.promocoes(page)); }

    @PostMapping("/admin/promocoes") @PreAuthorize(GESTAO) @ResponseStatus(HttpStatus.CREATED)
    public Promocao promocao(@Valid @RequestBody PromocaoInput input) { return descontos.criarPromocao(input); }

    @PutMapping("/admin/promocoes/{id}") @PreAuthorize(GESTAO) @ResponseStatus(HttpStatus.NO_CONTENT)
    public void ativarPromocao(@PathVariable long id,@RequestBody Ativacao input) { descontos.ativarPromocao(id,input.ativo()); }

    @DeleteMapping("/admin/promocoes/{id}") @PreAuthorize(GESTAO) @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removerPromocao(@PathVariable long id) { descontos.removerPromocao(id); }
}
