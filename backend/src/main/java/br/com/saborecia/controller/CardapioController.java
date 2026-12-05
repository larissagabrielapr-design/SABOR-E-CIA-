package br.com.saborecia.controller;

import br.com.saborecia.dto.CardapioDto;
import br.com.saborecia.service.CardapioService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cardapio")
public class CardapioController {
    private final CardapioService cardapio;

    public CardapioController(CardapioService cardapio) { this.cardapio = cardapio; }

    @GetMapping
    public PagedModel<CardapioDto> listar(@RequestParam(defaultValue = "") String categoria, Pageable page) {
        return new PagedModel<>(cardapio.listar(categoria, page));
    }

    @GetMapping("/{id}")
    public CardapioDto detalhe(@PathVariable long id) { return cardapio.detalhe(id); }
}
