package br.com.saborecia.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public final class DescontoDto {
    private DescontoDto() {}
    public record Cupom(long id, String codigo, int desconto, int usos, boolean ativo) {}
    public record CupomInput(@NotBlank @Pattern(regexp="[A-Za-z0-9_-]{1,30}") String codigo,
        @Min(1) @Max(90) int desconto, @Min(1) int usos, boolean ativo) {}
    public record Promocao(long id, String nome, int desconto, LocalDate validade, boolean ativa) {}
    public record PromocaoInput(@NotBlank @Size(max=120) String nome, @Min(1) @Max(90) int desconto,
        @NotNull LocalDate validade, boolean ativa) {}
    public record Ativacao(boolean ativo) {}
    public record Consulta(int desconto) {}
}
