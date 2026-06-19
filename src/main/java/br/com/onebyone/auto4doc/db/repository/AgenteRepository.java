package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AgenteRepository extends JpaRepository<AgenteEntity, String> {
    Optional<AgenteEntity> findById(String id);
}
