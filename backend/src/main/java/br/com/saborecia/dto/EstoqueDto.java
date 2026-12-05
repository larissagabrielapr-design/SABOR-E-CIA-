package br.com.saborecia.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;

public final class EstoqueDto {
    private EstoqueDto() {}
    public enum Unidade { G, ML, UN, KG, L }
    public enum Motivo { DESPERDICIO, VENCIMENTO, QUEBRA, USO_INTERNO, AJUSTE }
    public enum Tipo { ENTRADA, SAIDA }
    public record Entrada(@NotBlank @Size(max=120) String nome, @NotBlank @Size(max=40) String sku,
        @NotNull Unidade unidade, @NotNull @PositiveOrZero @Digits(integer=12,fraction=4) BigDecimal minimo,
        @NotNull @PositiveOrZero @Digits(integer=6,fraction=4) BigDecimal custo) {}
    public record Ingrediente(long id, String nome, String sku, Unidade unidade, BigDecimal minimo,
        BigDecimal custo, String status, BigDecimal saldo) {}
    public record Movimentar(@Positive long ingredienteId, @NotNull Tipo tipo, @NotNull Motivo motivo,
        @NotNull @Positive @Digits(integer=12,fraction=4) BigDecimal quantidade, @Size(max=50) String lote,
        LocalDate validade, @PositiveOrZero @Digits(integer=6,fraction=4) BigDecimal custo) {}
    public record Movimento(long id, long ingredienteId, String ingrediente, String tipo, String motivo,
        BigDecimal quantidade, String lote, LocalDate validade, BigDecimal custo, Long pedidoId,
        Long compraId, String usuario, Instant data) {}
}
