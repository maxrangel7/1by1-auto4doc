package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MunicipioRepository extends JpaRepository<MunicipioEntity, String> {
    MunicipioEntity findByNomeIgnoreCase(String nome);
}
