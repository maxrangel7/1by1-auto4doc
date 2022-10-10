package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PrestadorRepository extends JpaRepository<PrestadorEntity, String> {
    Optional<PrestadorEntity> findByDocumento(String documento);
}
