package br.com.saborecia.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

public final class AuthDto {
    private AuthDto() {}

    public record Login(@NotBlank @Email @Size(max=254) String email, @NotBlank @Size(max=72) String senha) {}
    public record Endereco(@NotBlank @Size(max=120) String rua, @NotBlank @Size(max=20) String numero,
        @Size(max=100) String complemento, @NotBlank @Size(max=80) String bairro,
        @NotBlank @Size(max=80) String cidade, @Pattern(regexp="[0-9]{5}-?[0-9]{3}") @NotBlank String cep, @Size(max=2) String estado) {}
    public record Cadastro(@NotBlank @Size(max=120) String nome, @NotBlank @Email @Size(max=254) String email,
        @NotBlank @Size(min=8, max=72) String senha, @NotBlank @Size(max=30) String telefone,
        @NotNull @Valid Endereco endereco) {}
    public record PerfilUpdate(@NotBlank @Size(max=120) String nome, @Size(max=30) String telefone,
        @Valid Endereco endereco, @Size(max=72) String senhaAtual, @Size(min=8, max=72) String novaSenha) {}
    public record Perfil(Long id, String nome, String email, String perfil, String telefone, Endereco endereco) {}
    public record Sessao(String token, long expiraEm, Perfil usuario) {}
}
