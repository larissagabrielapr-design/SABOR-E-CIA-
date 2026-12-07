package br.com.saborecia.dto;

import jakarta.validation.constraints.*;

public final class UsuarioInternoDto {
    private UsuarioInternoDto() {}
    public enum Perfil { GERENTE, COZINHEIRO, ENTREGADOR }
    public record Entrada(@NotBlank @Size(max=120) String nome, @NotBlank @Email @Size(max=254) String email,
        @Size(min=8,max=72) String senha, @NotNull Perfil perfil, boolean ativo) {}
    public record UsuarioInterno(long id, String nome, String email, String perfil, boolean ativo) {}
}
