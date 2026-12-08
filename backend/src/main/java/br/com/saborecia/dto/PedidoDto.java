package br.com.saborecia.dto;

import br.com.saborecia.dto.AuthDto.Endereco;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class PedidoDto {
    private PedidoDto() {}

    public enum Status {
        RECEBIDO, CONFIRMADO, EM_PREPARO, PRONTO, SAIU_ENTREGA, FINALIZADO, CANCELADO
    }

    public enum Pagamento { PIX, CARTAO, DEBITO, DINHEIRO, ENTREGA }
    public record Linha(@Positive long pratoId, @Min(1) @Max(100) int quantidade, @Size(max=500) String observacoes) {}
    public record Novo(@NotNull @Valid Endereco endereco, @NotNull Pagamento pagamento,
        @Size(max=30) String cupom, @NotEmpty @Size(max=50) List<@NotNull @Valid Linha> itens) {}
    public record Item(long pratoId, String nome, int quantidade, BigDecimal preco, String observacoes) {}
    public record Evento(Status status, Instant data) {}
    public record Pedido(long numero, String cliente, Instant data, Status status, BigDecimal total,
        Pagamento pagamento, Endereco endereco, String canal, String motivoCancelamento,
        List<Item> itens, List<Evento> timeline) {}
    public record Entrega(long numero, Status status, boolean minha, boolean reservada, Endereco endereco, Pagamento pagamento,
        BigDecimal total) {}
    public record Mudanca(@NotNull Status status) {}
    public record Cancela(@NotBlank @Size(max=500) String motivo) {}
}
