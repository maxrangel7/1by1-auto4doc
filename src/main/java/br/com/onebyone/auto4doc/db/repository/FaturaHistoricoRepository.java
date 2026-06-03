package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.FaturaHistoricoEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FaturaHistoricoRepository extends JpaRepository<FaturaHistoricoEntity, Long> {
    Page<FaturaHistoricoEntity> findByFaturaId(Long faturaId, Pageable pageable);

    List<FaturaHistoricoEntity> findByFaturaId(Long faturaId);
}
