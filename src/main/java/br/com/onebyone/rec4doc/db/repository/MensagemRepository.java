package br.com.onebyone.rec4doc.db.repository;

import br.com.onebyone.rec4doc.db.entity.MensagemEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MensagemRepository extends JpaRepository<MensagemEntity, String> {
}
