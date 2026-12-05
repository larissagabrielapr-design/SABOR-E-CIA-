package br.com.saborecia.repository;

import br.com.saborecia.model.Usuario;
import java.util.Optional;
import java.util.List;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByEmailAndStatus(String email, String status);
    Optional<Usuario> findByIdAndStatus(Long id, String status);
    Page<Usuario> findByPerfilIn(List<String> perfis, Pageable page);
    boolean existsByEmail(String email);
}
