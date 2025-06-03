package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.UploadEntity;
import br.com.onebyone.auto4doc.db.model.UploadStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface UploadRepository extends JpaRepository<UploadEntity, UUID>, UploadRepositoryQuery {

    Page<UploadEntity> findByUsuarioEmail(String email, Pageable pageable);

    @Query("SELECT n FROM UploadEntity n WHERE n.situacao = 'REJECTED' AND n.mensagem.codigo IN (:codigos)")
    List<UploadEntity> findRejectedWithSpecificErrorCodes(@Param("codigos") List<String> codigos);

    List<UploadEntity> findBySituacaoIn(List<UploadStatus> situacoes);
}
