package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.model.UploadStatus;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface NFSeRepository extends JpaRepository<NFSeEntity, Long>, NFSeRepositoryQuery{
    List<NFSeEntity> findByIdIn(List<Long> ids);

    Optional<NFSeEntity> findByUploadId(UUID id);

    @Query("SELECT n FROM NFSeEntity n WHERE n.status = 'REJECTED' AND n.mensagem.codigo IN (:codigos)")
    List<NFSeEntity> findRejectedWithSpecificErrorCodes(@Param("codigos") List<String> codigos);
}
