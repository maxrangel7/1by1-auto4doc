package br.com.onebyone.rec4doc.db.repository;

import br.com.onebyone.rec4doc.db.entity.NFeEventoEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NFeEventoRepository extends JpaRepository<NFeEventoEntity, String> {
    List<NFeEventoEntity> findByChaveNfeOrderByDhEventoDesc(String chaveNfe);
}
