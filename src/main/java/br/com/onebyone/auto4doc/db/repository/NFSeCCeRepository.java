package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.NFSeCCeEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeCCeId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NFSeCCeRepository extends JpaRepository<NFSeCCeEntity, NFSeCCeId>{
    List<NFSeCCeEntity> findByNfseId(Long nfseId);

    List<NFSeCCeEntity> findByNfseIdOrderBySequenciaAsc(Long nfseId);
}
