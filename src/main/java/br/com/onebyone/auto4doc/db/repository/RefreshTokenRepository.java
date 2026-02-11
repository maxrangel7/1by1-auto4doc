package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.RefreshToken;
import br.com.onebyone.auto4doc.db.entity.UsuarioEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
    Optional<RefreshToken> findByToken(String token);

    @Modifying
    int deleteByUsuario(UsuarioEntity usuario);
}