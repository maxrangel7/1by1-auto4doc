package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.BoletoHistoricoEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BoletoHistoricoRepository extends JpaRepository<BoletoHistoricoEntity, Long>{
    Page<BoletoHistoricoEntity> findByBoletoId(Long boletoId, Pageable page);
    List<BoletoHistoricoEntity> findByBoletoId(Long boletoId);
}
