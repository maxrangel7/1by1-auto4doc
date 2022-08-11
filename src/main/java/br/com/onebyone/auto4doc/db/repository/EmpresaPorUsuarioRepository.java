package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.EmpresaPorUsuarioEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EmpresaPorUsuarioRepository extends JpaRepository<EmpresaPorUsuarioEntity, Integer> {
    List<EmpresaPorUsuarioEntity> findByUserId(Integer userId);
}
