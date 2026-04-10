package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.BeneficiarioEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface BeneficiarioRepository extends JpaRepository<BeneficiarioEntity, String> {
    Optional<BeneficiarioEntity> findById(String id);
}
