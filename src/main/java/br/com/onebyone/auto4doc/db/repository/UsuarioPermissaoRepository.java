package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.UsuarioPermissaoEntity;
import br.com.onebyone.auto4doc.db.model.UsuarioPermissaoId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UsuarioPermissaoRepository extends JpaRepository<UsuarioPermissaoEntity, UsuarioPermissaoId> {
    @Query(value = "SELECT * FROM usuario_permissao_tab WHERE usuario_id = ?1",
            nativeQuery = true)
    List<UsuarioPermissaoEntity> findByUsuarioId(Integer usuarioId);
}
