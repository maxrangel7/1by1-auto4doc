package br.com.onebyone.rec4doc.db.repository;

import br.com.onebyone.rec4doc.db.entity.NFSeEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface NFSeRepository extends JpaRepository<NFSeEntity, Long>, NFSeRepositoryQuery{
    List<NFSeEntity> findByIdIn(List<Long> ids);

    Optional<NFSeEntity> findByUploadId(UUID id);

    @Query(value = "SELECT caminho_xml FROM nfse_tab WHERE id = :id", nativeQuery = true)
    Optional<String> findCaminhoXmlById(@Param("id") Long id);
}
