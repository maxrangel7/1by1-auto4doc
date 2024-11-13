package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.NFSeHistoricoEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NFSeHistoricoRepository extends JpaRepository<NFSeHistoricoEntity, Long>{
    Page<NFSeHistoricoEntity> findByNfseId(Long nfseId, Pageable page);
    List<NFSeHistoricoEntity> findByNfseId(Long nfseId);
}
