package br.com.saborecia.service;

import br.com.saborecia.dto.UsuarioInternoDto.*;
import br.com.saborecia.model.Usuario;
import br.com.saborecia.repository.UsuarioRepository;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class UsuarioInternoService {
    private static final List<String> PERFIS = List.of("GERENTE", "COZINHEIRO", "ENTREGADOR");
    private final UsuarioRepository usuarios;
    private final BCryptPasswordEncoder encoder;

    public UsuarioInternoService(UsuarioRepository usuarios, BCryptPasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.encoder = encoder;
    }

    @Transactional(readOnly=true)
    public Page<UsuarioInterno> lista(Pageable page) {
        var ordenado = PageRequest.of(page.getPageNumber(), page.getPageSize(), Sort.by("nome", "id"));
        return usuarios.findByPerfilIn(PERFIS, ordenado).map(UsuarioInternoService::dto);
    }

    public UsuarioInterno criar(Entrada input) {
        String email = input.email().strip().toLowerCase(Locale.ROOT);
        if (usuarios.existsByEmail(email)) throw new ResponseStatusException(HttpStatus.CONFLICT, "E-mail já cadastrado");
        if (input.senha() == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe a senha inicial");
        Usuario usuario = new Usuario(input.nome().strip(), email, hash(input.senha()), null, null);
        usuario.definirInterno(input.nome().strip(), email, input.perfil().name(), input.ativo());
        return dto(usuarios.saveAndFlush(usuario));
    }

    public UsuarioInterno editar(long id, Entrada input) {
        Usuario usuario = interno(id);
        String email = input.email().strip().toLowerCase(Locale.ROOT);
        if (!usuario.getEmail().equals(email) && usuarios.existsByEmail(email))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "E-mail já cadastrado");
        usuario.definirInterno(input.nome().strip(), email, input.perfil().name(), input.ativo());
        if (input.senha() != null) usuario.trocarSenha(hash(input.senha()));
        usuarios.flush();
        return dto(usuario);
    }

    public void desativar(long id) {
        Usuario usuario = interno(id);
        usuario.definirInterno(usuario.getNome(), usuario.getEmail(), usuario.getPerfil(), false);
    }

    private Usuario interno(long id) {
        return usuarios.findById(id).filter(u -> PERFIS.contains(u.getPerfil()))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário interno não encontrado"));
    }

    private String hash(String senha) {
        if (senha.getBytes(StandardCharsets.UTF_8).length > 72)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Senha excede 72 bytes");
        return encoder.encode(senha);
    }

    private static UsuarioInterno dto(Usuario usuario) {
        return new UsuarioInterno(usuario.getId(), usuario.getNome(), usuario.getEmail(), usuario.getPerfil(), usuario.getStatus().equals("ATIVO"));
    }
}
