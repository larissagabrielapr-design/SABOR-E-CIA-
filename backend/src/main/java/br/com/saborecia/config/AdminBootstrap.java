package br.com.saborecia.config;

import br.com.saborecia.repository.UsuarioRepository;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminBootstrap implements ApplicationRunner {
    private final Environment env;
    private final UsuarioRepository usuarios;
    private final BCryptPasswordEncoder encoder;
    private final JdbcClient jdbc;

    public AdminBootstrap(Environment env, UsuarioRepository usuarios, BCryptPasswordEncoder encoder, JdbcClient jdbc) {
        this.env = env;
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        String email = env.getProperty("SABOR_ADMIN_EMAIL", "").strip().toLowerCase(Locale.ROOT);
        String senha = env.getProperty("SABOR_ADMIN_PASSWORD", "");
        if (email.isEmpty() && senha.isEmpty()) return;
        if (!email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+") || email.length() > 254 ||
            senha.length() < 16 || senha.getBytes(StandardCharsets.UTF_8).length > 72)
            throw new IllegalArgumentException("Informe SABOR_ADMIN_EMAIL válido e senha inicial de 16 a 72 bytes");
        if (usuarios.existsByEmail(email)) return;
        jdbc.sql("""
            insert into usuario(nome,email,senha_hash,perfil)
            values('Administrador',?,?,'ADMIN') on conflict (email) do nothing
            """).params(email, encoder.encode(senha)).update();
    }
}
