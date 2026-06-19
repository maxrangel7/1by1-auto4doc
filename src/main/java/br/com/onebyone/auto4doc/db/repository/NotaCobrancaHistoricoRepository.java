package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.NotaCobrancaHistoricoEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotaCobrancaHistoricoRepository extends JpaRepository<NotaCobrancaHistoricoEntity, Long> {
    Page<NotaCobrancaHistoricoEntity> findByNotaId(Long notaId, Pageable pageable);

    List<NotaCobrancaHistoricoEntity> findByNotaId(Long notaId);
}
