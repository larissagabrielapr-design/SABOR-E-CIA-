package br.com.saborecia.dto;

import br.com.saborecia.dto.EstoqueDto.Unidade;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;

public final class ComprasDto {
    private ComprasDto() {}
    public enum StatusCompra { RASCUNHO, ENVIADO, RECEBIDO, CANCELADO }
    public record FornecedorInput(@NotBlank @Size(max=160) String razaoSocial, @NotBlank @Size(max=18) String cnpj,
        @NotBlank @Size(max=30) String telefone, @NotBlank @Email @Size(max=254) String email,
        @Size(max=500) String categorias) {}
    public record Fornecedor(long id, String razaoSocial, String cnpj, String telefone, String email,
        String categorias, String status) {}
    public record OfertaInput(@Positive long ingredienteId, @NotNull @Positive @Digits(integer=6,fraction=4) BigDecimal preco,
        @NotNull Unidade unidade) {}
    public record Oferta(long id, long fornecedorId, String fornecedor, long ingredienteId, String ingrediente,
        BigDecimal preco, Unidade unidade, BigDecimal precoPadrao, String status) {}
    public record Historico(BigDecimal preco, Unidade unidade, Instant data) {}
    public record ItemInput(@Positive long ingredienteId, @NotNull @Positive @Digits(integer=10,fraction=4) BigDecimal quantidade) {}
    public record CompraInput(@Positive long fornecedorId, @NotEmpty @Size(max=50) List<@NotNull @Valid ItemInput> itens) {}
    public record Item(long id, long ingredienteId, String nome, BigDecimal quantidade, BigDecimal preco, BigDecimal subtotal) {}
    public record Compra(long id, long fornecedorId, String fornecedor, StatusCompra status, BigDecimal total, Instant data, List<Item> itens) {}
    public record Lote(@Positive long itemId, @NotBlank @Size(max=50) String lote, @NotNull LocalDate validade) {}
    public record Receber(@NotEmpty @Size(max=50) List<@NotNull @Valid Lote> lotes) {}
}
