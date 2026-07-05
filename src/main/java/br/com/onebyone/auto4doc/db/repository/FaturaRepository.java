package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.FaturaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface FaturaRepository extends JpaRepository<FaturaEntity, Long>, FaturaRepositoryQuery {
    List<FaturaEntity> findByIdIn(List<Long> ids);

    Optional<FaturaEntity> findByUploadId(UUID id);
}
