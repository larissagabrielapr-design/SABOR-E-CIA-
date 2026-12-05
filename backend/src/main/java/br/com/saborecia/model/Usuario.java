package br.com.saborecia.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
public class Usuario {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nome;
    private String email;
    private String senhaHash;
    private String perfil;
    private String telefone;
    private String endereco;
    private String status;
    private Instant createdAt;
    private Instant updatedAt;
    private long credencialVersao;

    protected Usuario() {}

    public Usuario(String nome, String email, String senhaHash, String telefone, String endereco) {
        this.nome = nome;
        this.email = email;
        this.senhaHash = senhaHash;
        this.telefone = telefone;
        this.endereco = endereco;
        perfil = "CLIENTE";
        status = "ATIVO";
        createdAt = updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public String getEmail() { return email; }
    public String getSenhaHash() { return senhaHash; }
    public String getPerfil() { return perfil; }
    public String getTelefone() { return telefone; }
    public String getEndereco() { return endereco; }

    public void atualizar(String nome, String telefone, String endereco) {
        this.nome = nome;
        this.telefone = telefone;
        this.endereco = endereco;
        updatedAt = Instant.now();
    }

    public long getCredencialVersao() { return credencialVersao; }

    public String getStatus() { return status; }

    public void definirInterno(String nome, String email, String perfil, boolean ativo) {
        this.nome = nome;
        this.email = email;
        this.perfil = perfil;
        status = ativo ? "ATIVO" : "INATIVO";
        updatedAt = Instant.now();
    }

    public void trocarSenha(String hash) {
        senhaHash = hash;
        credencialVersao++;
        updatedAt = Instant.now();
    }
}
