package br.com.saborecia.service;

import br.com.saborecia.dto.ComprasDto.*;
import br.com.saborecia.dto.EstoqueDto.Unidade;
import br.com.saborecia.repository.*;
import java.math.*;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class ComprasService {
    private final ComprasRepository compras;
    private final EstoqueRepository estoque;
    private final PedidoRepository pedidos;

    public ComprasService(ComprasRepository compras, EstoqueRepository estoque, PedidoRepository pedidos) {
        this.compras = compras;
        this.estoque = estoque;
        this.pedidos = pedidos;
    }

    public Page<Fornecedor> fornecedores(Pageable page) { return compras.fornecedores(page); }
    public Page<Oferta> ofertas(long id, boolean cotacao, Pageable page) { return compras.ofertas(id,cotacao,page); }
    public Page<Historico> historico(long f, long i, Pageable page) { return compras.historico(f,i,page); }
    public Page<Compra> compras(Pageable page) { return compras.compras(page); }
    public Compra compra(long id) { return compra(id,false); }

    public Fornecedor criarFornecedor(FornecedorInput input) {
        return fornecedor(compras.criarFornecedor(input,cnpj(input.cnpj())),false);
    }

    public Fornecedor editarFornecedor(long id, FornecedorInput input) {
        fornecedor(id,false);
        compras.editarFornecedor(id,input,cnpj(input.cnpj()));
        return fornecedor(id,false);
    }

    public void desativarFornecedor(long id) {
        fornecedor(id,false);
        compras.desativarFornecedor(id);
    }

    public Oferta salvarOferta(long id, OfertaInput input) {
        fornecedor(id,true);
        var ingrediente = estoque.buscar(input.ingredienteId()).filter(i -> i.status().equals("ATIVO"))
            .orElseThrow(() -> invalid("Ingrediente inexistente ou inativo"));
        if (!compativel(ingrediente.unidade(),input.unidade())) throw invalid("Unidades incompatíveis");
        return compras.salvarOferta(id,input);
    }

    public void desativarOferta(long fornecedor, long ingrediente) {
        compras.oferta(fornecedor,ingrediente).orElseThrow(() -> naoEncontrado("Oferta não encontrada"));
        compras.desativarOferta(fornecedor,ingrediente);
    }

    public Compra salvar(Long id, long usuario, CompraInput input) {
        if (id != null && compra(id,true).status() != StatusCompra.RASCUNHO)
            throw invalid("Apenas rascunhos podem ser editados");
        fornecedor(input.fornecedorId(),true);
        List<Item> itens = new ArrayList<>();
        Set<Long> ingredientes = new HashSet<>();
        BigDecimal total = BigDecimal.ZERO;
        for (ItemInput item : input.itens()) {
            if (!ingredientes.add(item.ingredienteId())) throw invalid("Ingrediente repetido");
            Oferta oferta = compras.oferta(input.fornecedorId(),item.ingredienteId())
                .orElseThrow(() -> invalid("Ingrediente indisponível no fornecedor"));
            BigDecimal preco = oferta.precoPadrao().setScale(4,RoundingMode.HALF_UP);
            BigDecimal subtotal = item.quantidade().multiply(preco).setScale(2,RoundingMode.HALF_UP);
            if (preco.signum() <= 0) throw invalid("Preço por unidade padrão abaixo da precisão aceita");
            itens.add(new Item(0,item.ingredienteId(),oferta.ingrediente(),item.quantidade(),preco,subtotal));
            total = total.add(subtotal);
        }
        long compraId = id == null ? compras.novo(input.fornecedorId(),usuario,total) : id;
        if (id != null) compras.editar(id,input.fornecedorId(),total);
        for (Item item : itens) compras.item(compraId,item);
        return compra(compraId);
    }

    public Compra enviar(long id) {
        Compra compra = compra(id,true);
        if (compra.status() != StatusCompra.RASCUNHO) throw invalid("Compra fora do status rascunho");
        fornecedor(compra.fornecedorId(),true);
        compras.mudar(id,StatusCompra.ENVIADO);
        return compra(id);
    }

    public void cancelar(long id) {
        StatusCompra status = compra(id,true).status();
        if (status == StatusCompra.RECEBIDO || status == StatusCompra.CANCELADO) throw invalid("Compra já encerrada");
        compras.mudar(id,StatusCompra.CANCELADO);
    }

    public Compra receber(long id, long usuario, Receber input) {
        Compra compra = compra(id,true);
        if (compra.status() != StatusCompra.ENVIADO) throw invalid("A compra precisa estar enviada");
        Map<Long,Lote> lotes = new HashMap<>();
        for (Lote lote : input.lotes()) {
            if (lotes.put(lote.itemId(),lote) != null) throw invalid("Lote duplicado para o item");
        }
        if (lotes.size() != compra.itens().size() || compra.itens().stream().anyMatch(i -> !lotes.containsKey(i.id())))
            throw invalid("Informe lote e validade de todos os itens");
        compra.itens().stream().map(Item::ingredienteId).sorted().forEach(pedidos::bloquearIngrediente);
        for (Item item : compra.itens()) compras.receber(id,usuario,item,lotes.get(item.id()));
        compras.mudar(id,StatusCompra.RECEBIDO);
        return compra(id);
    }

    static String cnpj(String value) {
        String digits = value.replaceAll("[./-]","");
        if (!digits.matches("[0-9]{14}") || digits.chars().distinct().count() == 1)
            throw invalid("CNPJ inválido");
        if (verificador(digits,12) != digits.charAt(12)-'0' || verificador(digits,13) != digits.charAt(13)-'0')
            throw invalid("CNPJ inválido");
        return digits;
    }

    private static int verificador(String digits, int tamanho) {
        int total = 0;
        for (int i=0; i<tamanho; i++) total += (digits.charAt(i)-'0') * (2 + (tamanho - 1 - i) % 8);
        int resto = total % 11;
        return resto < 2 ? 0 : 11-resto;
    }

    private static boolean compativel(Unidade a, Unidade b) {
        return a == b || List.of(Unidade.G,Unidade.KG).containsAll(List.of(a,b))
            || List.of(Unidade.ML,Unidade.L).containsAll(List.of(a,b));
    }

    private Fornecedor fornecedor(long id, boolean ativo) {
        Fornecedor f = compras.fornecedor(id).orElseThrow(() -> naoEncontrado("Fornecedor não encontrado"));
        if (ativo && !f.status().equals("ATIVO")) throw invalid("Fornecedor inativo");
        return f;
    }

    private Compra compra(long id, boolean lock) {
        return compras.compra(id,lock).orElseThrow(() -> naoEncontrado("Compra não encontrada"));
    }

    private static ResponseStatusException invalid(String erro) { return new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,erro); }
    private static ResponseStatusException naoEncontrado(String erro) { return new ResponseStatusException(HttpStatus.NOT_FOUND,erro); }
}
