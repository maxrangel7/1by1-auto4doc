package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.NotaDebitoEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface NotaDebitoRepository extends JpaRepository<NotaDebitoEntity, UUID> {
    Page<NotaDebitoEntity> findByEstabelecimento(String estabelecimento, Pageable pageable);
}
