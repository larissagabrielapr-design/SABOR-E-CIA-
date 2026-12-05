package br.com.saborecia.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;

public final class GestaoCardapioDto {
    private GestaoCardapioDto() {}
    public enum Status { ATIVO, INATIVO, PAUSADO }
    public record CategoriaInput(@NotBlank @Size(max=100) String nome, @Size(max=500) String descricao, @PositiveOrZero int ordem) {}
    public record Categoria(long id, String nome, String descricao, int ordem, String status) {}
    public record PratoInput(@Positive long categoriaId, @NotBlank @Size(max=120) String nome,
        @NotBlank @Size(max=2000) String descricao,
        @NotBlank @Size(max=2000) @Pattern(regexp="https?://[^\\s]+") String foto,
        @NotNull @Positive @Digits(integer=8,fraction=2) BigDecimal preco,
        @Min(1) @Max(240) int minutos, @NotNull Status status, boolean destaque) {}
    public record Prato(long id, long categoriaId, String categoria, String nome, String descricao,
        String foto, BigDecimal preco, int minutos, Status status, boolean destaque) {}
    public record ItemFicha(@Positive long ingredienteId, @NotNull @Positive @Digits(integer=10,fraction=4) BigDecimal quantidade,
        @NotNull @DecimalMin("1.0") @Digits(integer=4,fraction=4) BigDecimal fatorCorrecao) {}
    public record FichaInput(@Min(1) @Max(1000) int rendimento, @Size(max=6000) String modoPreparo,
        @NotEmpty @Size(max=100) List<@NotNull @Valid ItemFicha> itens) {}
    public record LinhaFicha(long ingredienteId, String nome, String unidade, BigDecimal quantidade, BigDecimal fatorCorrecao, BigDecimal custo) {}
    public record Ficha(int rendimento, String modoPreparo, List<LinhaFicha> itens) {}
    public record Custo(BigDecimal custo, BigDecimal foodCost, String cor, String aviso) {}
}
