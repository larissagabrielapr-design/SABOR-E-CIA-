package br.com.saborecia.service;

import br.com.saborecia.dto.AuthDto.*;
import br.com.saborecia.model.Usuario;
import br.com.saborecia.repository.UsuarioRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {
    private final UsuarioRepository usuarios;
    private final BCryptPasswordEncoder passwords;
    private final JwtEncoder jwt;
    private final ObjectMapper json;
    private final String dummyHash;

    public AuthService(UsuarioRepository usuarios, BCryptPasswordEncoder passwords, JwtEncoder jwt, ObjectMapper json) {
        this.usuarios = usuarios;
        this.passwords = passwords;
        this.jwt = jwt;
        this.json = json;
        dummyHash = passwords.encode(java.util.UUID.randomUUID().toString());
    }

    public Sessao login(Login input) {
        validarTamanhoSenha(input.senha());
        Usuario usuario = usuarios.findByEmailAndStatus(email(input.email()), "ATIVO").orElse(null);
        boolean correta = passwords.matches(input.senha(), usuario == null ? dummyHash : usuario.getSenhaHash());
        if (!correta || usuario == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "E-mail ou senha incorretos");
        return sessao(usuario);
    }

    @Transactional
    public Sessao cadastrar(Cadastro input) {
        validarTamanhoSenha(input.senha());
        String email = email(input.email());
        if (usuarios.existsByEmail(email))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "E-mail já cadastrado");
        return sessao(usuarios.saveAndFlush(new Usuario(input.nome().strip(), email,
            passwords.encode(input.senha()), input.telefone(), serializar(input.endereco()))));
    }

    @Transactional
    public Perfil atualizar(long id, PerfilUpdate input) {
        Usuario usuario = usuarios.findByIdAndStatus(id, "ATIVO")
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sessão inválida"));
        if (input.novaSenha() != null) {
            validarTamanhoSenha(input.novaSenha());
            if (input.senhaAtual() == null || !passwords.matches(input.senhaAtual(), usuario.getSenhaHash()))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Senha atual incorreta");
            usuario.trocarSenha(passwords.encode(input.novaSenha()));
        }
        usuario.atualizar(input.nome().strip(), input.telefone(), serializar(input.endereco()));
        return perfil(usuario);
    }

    private Sessao sessao(Usuario usuario) {
        Instant agora = Instant.now();
        Instant expira = agora.plus(Duration.ofHours(8));
        JwtClaimsSet claims = JwtClaimsSet.builder().subject(usuario.getId().toString())
            .issuedAt(agora).expiresAt(expira).claim("role", usuario.getPerfil())
            .claim("cred", usuario.getCredencialVersao()).build();
        String token = jwt.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return new Sessao(token, expira.toEpochMilli(), perfil(usuario));
    }

    private Perfil perfil(Usuario usuario) {
        try {
            Endereco endereco = usuario.getEndereco() == null ? null : json.readValue(usuario.getEndereco(), Endereco.class);
            return new Perfil(usuario.getId(), usuario.getNome(), usuario.getEmail(), usuario.getPerfil(), usuario.getTelefone(), endereco);
        } catch (JsonProcessingException error) {
            throw new IllegalStateException("Endereço armazenado inválido", error);
        }
    }

    private String serializar(Endereco endereco) {
        if (endereco == null) return null;
        try {
            return json.writeValueAsString(endereco);
        } catch (JsonProcessingException error) {
            throw new IllegalStateException("Falha ao serializar endereço", error);
        }
    }

    private static String email(String value) {
        return value.strip().toLowerCase(Locale.ROOT);
    }

    private static void validarTamanhoSenha(String senha) {
        if (senha.getBytes(StandardCharsets.UTF_8).length > 72)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Senha excede 72 bytes");
    }
}
