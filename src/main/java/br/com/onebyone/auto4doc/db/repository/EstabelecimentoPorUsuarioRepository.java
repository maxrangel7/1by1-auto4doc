package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoPorUsuarioEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EstabelecimentoPorUsuarioRepository extends JpaRepository<EstabelecimentoPorUsuarioEntity, Integer> {
    List<EstabelecimentoPorUsuarioEntity> findByUserId(Integer userId);
}
