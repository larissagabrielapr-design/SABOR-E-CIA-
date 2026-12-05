package br.com.saborecia.service;

import br.com.saborecia.dto.CardapioDto;
import br.com.saborecia.repository.CardapioRepository;
import br.com.saborecia.repository.CardapioRepository.Item;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class CardapioService {
    private final CardapioRepository repositorio;

    public CardapioService(CardapioRepository repositorio) { this.repositorio = repositorio; }

    public Page<CardapioDto> listar(String categoria, Pageable page) {
        return repositorio.listar(categoria, PageRequest.of(page.getPageNumber(), page.getPageSize())).map(this::dto);
    }

    public CardapioDto detalhe(long id) {
        return repositorio.detalhe(id).map(this::dto)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Prato não encontrado"));
    }

    private CardapioDto dto(Item item) {
        return new CardapioDto(item.getId(), item.getNome(), item.getDescricao(), item.getCategoria(),
            item.getPreco(), item.getFoto(), item.getMinutos(), item.getAvaliacao(), repositorio.ingredientes(item.getId()));
    }
}
