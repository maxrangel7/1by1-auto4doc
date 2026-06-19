package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.model.UploadStatus;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import br.com.onebyone.auto4doc.db.entity.GuiasEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface GuiasRepository extends JpaRepository<GuiasEntity, Long>, GuiasRepositoryQuery{
    List<GuiasEntity> findByIdIn(List<Long> ids);

    Optional<GuiasEntity> findByUploadId(UUID id);
}
