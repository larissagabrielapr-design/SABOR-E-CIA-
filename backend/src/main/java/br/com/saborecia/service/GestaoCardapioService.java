package br.com.saborecia.service;

import br.com.saborecia.dto.GestaoCardapioDto.*;
import br.com.saborecia.repository.GestaoCardapioRepository;
import br.com.saborecia.repository.EstoqueRepository;
import java.math.*;
import java.util.HashSet;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class GestaoCardapioService {
    private final GestaoCardapioRepository menu;
    private final EstoqueRepository estoque;

    public GestaoCardapioService(GestaoCardapioRepository menu, EstoqueRepository estoque) {
        this.menu = menu;
        this.estoque = estoque;
    }

    @Transactional(readOnly=true)
    public Page<Categoria> categorias(Pageable page) { return menu.categorias(page); }

    @Transactional(readOnly=true)
    public Page<Prato> pratos(Long categoria, Pageable page) { return menu.pratos(categoria, page); }

    public Categoria criarCategoria(CategoriaInput input) { return categoria(menu.criarCategoria(input)); }

    public Categoria editarCategoria(long id, CategoriaInput input) {
        categoria(id);
        menu.editarCategoria(id, input);
        return categoria(id);
    }

    public void desativarCategoria(long id) { categoria(id); menu.desativarCategoria(id); }

    public Prato criarPrato(PratoInput input) {
        validarPrato(0, input);
        return prato(menu.criarPrato(input), false);
    }

    public Prato editarPrato(long id, PratoInput input) {
        prato(id, true);
        validarPrato(id, input);
        menu.editarPrato(id, input);
        return prato(id, false);
    }

    public void desativarPrato(long id) { prato(id, true); menu.desativarPrato(id); }

    @Transactional(readOnly=true)
    public Ficha ficha(long id) {
        prato(id, false);
        return menu.ficha(id).orElseThrow(() -> erro(HttpStatus.NOT_FOUND, "Ficha técnica não cadastrada"));
    }

    public Ficha salvarFicha(long id, FichaInput input) {
        prato(id, true);
        validarIngredientes(input);
        menu.salvarFicha(id, input);
        return ficha(id);
    }

    private void validarIngredientes(FichaInput input) {
        var ingredientes = new HashSet<Long>();
        for (ItemFicha item : input.itens()) {
            if (!ingredientes.add(item.ingredienteId())) throw erro(HttpStatus.UNPROCESSABLE_ENTITY, "Ingrediente repetido");
            if (estoque.buscar(item.ingredienteId()).filter(i -> i.status().equals("ATIVO")).isEmpty())
                throw erro(HttpStatus.UNPROCESSABLE_ENTITY, "Ingrediente inexistente ou inativo");
        }
    }

    @Transactional(readOnly=true)
    public Custo previa(long id, FichaInput input) {
        Prato p = prato(id, false);
        validarIngredientes(input);
        BigDecimal total = input.itens().stream().map(item -> item.quantidade().multiply(item.fatorCorrecao())
            .multiply(estoque.buscar(item.ingredienteId()).orElseThrow().custo())).reduce(BigDecimal.ZERO, BigDecimal::add);
        return calcular(total, input.rendimento(), p.preco());
    }

    @Transactional(readOnly=true)
    public Custo custo(long id) {
        Prato prato = prato(id, false);
        Ficha ficha = ficha(id);
        BigDecimal total = ficha.itens().stream().map(item -> item.quantidade().multiply(item.fatorCorrecao())
            .multiply(item.custo())).reduce(BigDecimal.ZERO, BigDecimal::add);
        return calcular(total, ficha.rendimento(), prato.preco());
    }

    private Custo calcular(BigDecimal total, int rendimento, BigDecimal preco) {
        BigDecimal custo = total.divide(BigDecimal.valueOf(rendimento), 8, RoundingMode.HALF_UP);
        BigDecimal foodCost = custo.movePointRight(2).divide(preco, 2, RoundingMode.HALF_UP);
        boolean aviso = foodCost.compareTo(BigDecimal.valueOf(35)) > 0;
        String cor = aviso ? "VERMELHO" : foodCost.compareTo(BigDecimal.valueOf(30)) > 0 ? "AMARELO" : "VERDE";
        return new Custo(custo.setScale(2, RoundingMode.HALF_UP), foodCost, cor, aviso ? "Food cost acima de 35%" : null);
    }

    private void validarPrato(long id, PratoInput input) {
        Categoria categoria = categoria(input.categoriaId());
        if (input.status() != Status.ATIVO) return;
        if (!categoria.status().equals("ATIVO"))
            throw erro(HttpStatus.UNPROCESSABLE_ENTITY, "Categoria inativa");
        if (menu.ficha(id).filter(ficha -> !ficha.itens().isEmpty()).isEmpty())
            throw erro(HttpStatus.UNPROCESSABLE_ENTITY, "Cadastre uma ficha técnica antes de ativar o prato");
    }

    private Categoria categoria(long id) {
        return menu.categoria(id).orElseThrow(() -> erro(HttpStatus.NOT_FOUND, "Categoria não encontrada"));
    }

    private Prato prato(long id, boolean lock) {
        return menu.prato(id, lock).orElseThrow(() -> erro(HttpStatus.NOT_FOUND, "Prato não encontrado"));
    }

    private static ResponseStatusException erro(HttpStatus status, String mensagem) {
        return new ResponseStatusException(status, mensagem);
    }
}
