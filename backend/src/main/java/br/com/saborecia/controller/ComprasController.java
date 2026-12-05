package br.com.saborecia.controller;

import br.com.saborecia.dto.ComprasDto.*;
import br.com.saborecia.service.ComprasService;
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
public class ComprasController {
    private final ComprasService compras;
    public ComprasController(ComprasService compras) { this.compras = compras; }

    @GetMapping("/fornecedores")
    public PagedModel<Fornecedor> fornecedores(Pageable page) { return new PagedModel<>(compras.fornecedores(page)); }

    @PostMapping("/fornecedores") @ResponseStatus(HttpStatus.CREATED)
    public Fornecedor criarFornecedor(@Valid @RequestBody FornecedorInput input) { return compras.criarFornecedor(input); }

    @PutMapping("/fornecedores/{id}")
    public Fornecedor editarFornecedor(@PathVariable long id,@Valid @RequestBody FornecedorInput input) { return compras.editarFornecedor(id,input); }

    @DeleteMapping("/fornecedores/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desativarFornecedor(@PathVariable long id) { compras.desativarFornecedor(id); }

    @GetMapping("/fornecedores/{id}/catalogo")
    public PagedModel<Oferta> catalogo(@PathVariable long id,Pageable page) { return new PagedModel<>(compras.ofertas(id,false,page)); }

    @PostMapping("/fornecedores/{id}/catalogo")
    public Oferta salvarOferta(@PathVariable long id,@Valid @RequestBody OfertaInput input) { return compras.salvarOferta(id,input); }

    @DeleteMapping("/fornecedores/{id}/catalogo/{ingrediente}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desativarOferta(@PathVariable long id,@PathVariable long ingrediente) { compras.desativarOferta(id,ingrediente); }

    @GetMapping("/fornecedores/{id}/catalogo/{ingrediente}/historico")
    public PagedModel<Historico> historico(@PathVariable long id,@PathVariable long ingrediente,Pageable page) {
        return new PagedModel<>(compras.historico(id,ingrediente,page));
    }

    @GetMapping("/cotacao/{id}")
    public PagedModel<Oferta> cotacao(@PathVariable long id,Pageable page) { return new PagedModel<>(compras.ofertas(id,true,page)); }

    @GetMapping("/compras")
    public PagedModel<Compra> compras(Pageable page) { return new PagedModel<>(compras.compras(page)); }

    @GetMapping("/compras/{id}")
    public Compra compra(@PathVariable long id) { return compras.compra(id); }

    @PostMapping("/compras") @ResponseStatus(HttpStatus.CREATED)
    public Compra criar(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody CompraInput input) {
        return compras.salvar(null,Long.parseLong(jwt.getSubject()),input);
    }

    @PutMapping("/compras/{id}")
    public Compra editar(@PathVariable long id,@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody CompraInput input) {
        return compras.salvar(id,Long.parseLong(jwt.getSubject()),input);
    }

    @PostMapping("/compras/{id}/enviar")
    public Compra enviar(@PathVariable long id) { return compras.enviar(id); }

    @PostMapping("/compras/{id}/receber")
    public Compra receber(@PathVariable long id,@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody Receber input) {
        return compras.receber(id,Long.parseLong(jwt.getSubject()),input);
    }

    @DeleteMapping("/compras/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelar(@PathVariable long id) { compras.cancelar(id); }
}
