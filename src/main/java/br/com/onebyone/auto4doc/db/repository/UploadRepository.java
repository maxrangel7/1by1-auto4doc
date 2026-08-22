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

    @Query(value = "SELECT u.id, CASE WHEN EXISTS (SELECT 1 FROM nfse_tab nf WHERE nf.upload_id = u.id) THEN 'NFSe' WHEN EXISTS (SELECT 1 FROM boleto_tab b WHERE b.upload_id = u.id) THEN 'Boleto' WHEN EXISTS (SELECT 1 FROM guias_tab g WHERE g.upload_id = u.id) THEN 'Guia' WHEN EXISTS (SELECT 1 FROM fatura_tab f WHERE f.upload_id = u.id) THEN 'Fatura' WHEN EXISTS (SELECT 1 FROM nota_debito_tab nd WHERE nd.upload_id = u.id) THEN 'Nota de Débito' WHEN EXISTS (SELECT 1 FROM nota_cobranca_tab nc WHERE nc.upload_id = u.id) THEN 'Nota de Cobrança' ELSE NULL END AS tipo_doc FROM upload_tab u WHERE u.id IN (:ids)", nativeQuery = true)
    List<Object[]> findTiposDocumentos(@Param("ids") List<String> ids);

    List<UploadEntity> findBySituacaoIn(List<UploadStatus> situacoes);
}
