package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoPorUsuarioEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EstabelecimentoPorUsuarioRepository extends JpaRepository<EstabelecimentoPorUsuarioEntity, Integer> {
    Page<EstabelecimentoPorUsuarioEntity> findByUserId(Integer userId, Pageable page);
    Page<EstabelecimentoPorUsuarioEntity> findByUserIdAndEmpresaId(Integer userId, String empresaId, Pageable page);
    List<EstabelecimentoPorUsuarioEntity> findByUserIdAndEmpresaId(Integer userId, String empresaId);
}
