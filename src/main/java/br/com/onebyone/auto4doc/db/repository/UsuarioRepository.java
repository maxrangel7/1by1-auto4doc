package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.Usuario;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario,Long> {

    Optional<Usuario> findById(Long id);
    Optional<Usuario> findByEmail(String email);

    Page<Usuario> findByNomeContainingOrEmailContaining(String nome, String email, Pageable pageable);

}
