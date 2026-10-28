package br.com.onebyone.rec4doc.db.repository;

import br.com.onebyone.rec4doc.db.entity.NFeEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface NFeRepository extends JpaRepository<NFeEntity, String> {

    Optional<NFeEntity> findByChaveNfe(String chaveNfe);

    @Query("SELECT n FROM NFeEntity n WHERE " +
            "(:#{#f.destinatario} IS NULL OR n.destinatario = :#{#f.destinatario}) AND " +
            "(:#{#f.estabelecimentos} IS NULL OR n.destinatario IN :#{#f.estabelecimentos}) AND " +
            "(:#{#f.emitente} IS NULL OR n.emitente = :#{#f.emitente}) AND " +
            "(:#{#f.numero} IS NULL OR n.numero = :#{#f.numero}) AND " +
            "(:#{#f.chave} IS NULL OR n.chaveNfe = :#{#f.chave}) AND " +
            "(:#{#f.status} IS NULL OR n.status = :#{#f.status}) AND " +
            "(:#{#f.dhEmiDe} IS NULL OR n.dhEmissao >= :#{#f.dhEmiDe}) AND " +
            "(:#{#f.dhEmiAte} IS NULL OR n.dhEmissao <= :#{#f.dhEmiAte}) AND " +
            "(:#{#f.dhRecDe} IS NULL OR n.dhRecepcao >= :#{#f.dhRecDe}) AND " +
            "(:#{#f.dhRecAte} IS NULL OR n.dhRecepcao <= :#{#f.dhRecAte})")
    Page<NFeEntity> search(@Param("f") NFeFilter filter, Pageable pageable);

    @Query(value = "SELECT caminho_xml FROM nfe_tab WHERE id = :id", nativeQuery = true)
    Optional<String> findCaminhoXmlById(@Param("id") String id);
}
