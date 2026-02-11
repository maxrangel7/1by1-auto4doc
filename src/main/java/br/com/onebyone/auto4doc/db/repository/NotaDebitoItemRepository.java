package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.NotaDebitoItemEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotaDebitoItemRepository extends JpaRepository<NotaDebitoItemEntity, Long> {
}
