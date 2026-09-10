package br.com.onebyone.rec4doc.db.repository;

import br.com.onebyone.rec4doc.db.entity.NotaDebitoEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotaDebitoRepository extends JpaRepository<NotaDebitoEntity, Long>, NotaDebitoRepositoryQuery {
    List<NotaDebitoEntity> findByIdIn(List<Long> ids);

    Optional<NotaDebitoEntity> findByUploadId(UUID id);
}
