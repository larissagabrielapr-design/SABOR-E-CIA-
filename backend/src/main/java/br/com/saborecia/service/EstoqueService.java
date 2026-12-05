package br.com.saborecia.service;

import br.com.saborecia.dto.EstoqueDto.*;
import br.com.saborecia.repository.EstoqueRepository;
import br.com.saborecia.repository.PedidoRepository;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class EstoqueService {
    private final EstoqueRepository estoque;
    private final PedidoRepository pedidos;

    public EstoqueService(EstoqueRepository estoque, PedidoRepository pedidos) {
        this.estoque = estoque;
        this.pedidos = pedidos;
    }

    @Transactional(readOnly=true)
    public Page<Ingrediente> listar(String busca, boolean alertas, Pageable page) { return estoque.listar(busca, alertas, page); }

    @Transactional(readOnly=true)
    public Page<Movimento> movimentos(Long id, Pageable page) { return estoque.movimentos(id, page); }

    public Ingrediente criar(Entrada input) { return buscar(estoque.criar(input)); }

    public Ingrediente editar(long id, Entrada input) {
        Ingrediente ingrediente = buscar(id);
        pedidos.bloquearIngrediente(id);
        if (input.unidade() != ingrediente.unidade())
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "A unidade de um ingrediente existente é fixa");
        estoque.editar(id, input);
        return buscar(id);
    }

    public void desativar(long id) {
        buscar(id);
        pedidos.bloquearIngrediente(id);
        estoque.desativar(id);
    }

    public Ingrediente movimentar(long usuario, Movimentar input) {
        long id = input.ingredienteId();
        buscar(id);
        pedidos.bloquearIngrediente(id);
        Ingrediente ingrediente = buscar(id);
        if (!ingrediente.status().equals("ATIVO"))
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Ingrediente inativo");
        if ((input.tipo() == Tipo.ENTRADA) != (input.motivo() == Motivo.AJUSTE))
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Informe ajuste para entrada ou motivo de perda para saída");
        if (input.tipo() == Tipo.ENTRADA && (input.lote() == null || input.lote().isBlank() || input.validade() == null || input.custo() == null))
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Informe lote, validade e custo da entrada");
        if (input.tipo() == Tipo.SAIDA && ingrediente.saldo().compareTo(input.quantidade()) < 0)
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Estoque insuficiente");
        estoque.movimento(input, usuario);
        return buscar(id);
    }

    private Ingrediente buscar(long id) {
        return estoque.buscar(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ingrediente não encontrado"));
    }
}
