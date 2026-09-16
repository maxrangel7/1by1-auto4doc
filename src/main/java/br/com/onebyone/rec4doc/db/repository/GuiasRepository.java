package br.com.onebyone.rec4doc.db.repository;

import br.com.onebyone.rec4doc.db.entity.GuiasEntity;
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
