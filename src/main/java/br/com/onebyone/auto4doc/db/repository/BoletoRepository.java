package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.model.UploadStatus;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import br.com.onebyone.auto4doc.db.entity.BoletoEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BoletoRepository extends JpaRepository<BoletoEntity, Long>, BoletoRepositoryQuery{
    List<BoletoEntity> findByIdIn(List<Long> ids);

    Optional<BoletoEntity> findByUploadId(UUID id);
}
