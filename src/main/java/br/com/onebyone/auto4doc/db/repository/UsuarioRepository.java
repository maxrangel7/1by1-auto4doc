package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.UsuarioEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UsuarioRepository extends JpaRepository<UsuarioEntity,Integer> {
    Optional<UsuarioEntity> findById(Integer id);
    Optional<UsuarioEntity> findByEmail(String email);

    Page<UsuarioEntity> findByNomeContainingOrEmailContaining(String nome, String email, Pageable pageable);

    @Query(value = "SELECT * FROM empresa_usu_view WHERE emp_id = ?1",
            countQuery = "SELECT count(*) FROM empresa_usu_view WHERE emp_id = ?1",
            nativeQuery = true)
    Page<UsuarioEntity> findAllByEmpresa(String codigoEmpresa, Pageable pageable);

    @Query(value = "SELECT * FROM empresa_usu_view WHERE emp_id = ?1",
            nativeQuery = true)
    List<UsuarioEntity> listAllByEmpresa(String codigoEmpresa);
}
