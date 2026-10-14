package br.com.onebyone.rec4doc.db.repository;

import br.com.onebyone.rec4doc.db.entity.NotaCobrancaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface NotaCobrancaRepository extends JpaRepository<NotaCobrancaEntity, Long>, NotaCobrancaRepositoryQuery {
    List<NotaCobrancaEntity> findByIdIn(List<Long> ids);

    Optional<NotaCobrancaEntity> findByUploadId(UUID id);
}
