package br.com.saborecia.dto;

import jakarta.validation.constraints.*;

public final class EntregadorDto {
    private EntregadorDto() {}
    public enum Status { DISPONIVEL, EM_ENTREGA, OFFLINE, INATIVO }
    public record Novo(@NotBlank @Size(max=120) String nome, @NotBlank @Size(max=30) String telefone,
        @NotBlank @Size(max=30) String veiculo) {}
    public record Mudanca(@NotNull Status status) {}
    public record Entregador(long id, String nome, String telefone, String veiculo, Status status) {}
}
