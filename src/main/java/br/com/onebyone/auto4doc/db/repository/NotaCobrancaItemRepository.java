package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.NotaCobrancaItemEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotaCobrancaItemRepository extends JpaRepository<NotaCobrancaItemEntity, Long> {
    List<NotaCobrancaItemEntity> findByNotaIdOrderByNumeroItemAsc(Long notaId);
}
