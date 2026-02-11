package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EstabelecimentoRepository extends JpaRepository<EstabelecimentoEntity, String> {
    Page<EstabelecimentoEntity> findByEmpresaId(String empresa, Pageable page);
    List<EstabelecimentoEntity> findByEmpresaId(String empresa);

    Optional<EstabelecimentoEntity> findById(String id);
}
