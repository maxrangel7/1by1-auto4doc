package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.SumarioEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SumarioRepository extends CrudRepository<SumarioEntity, Long> {
    Page<SumarioEntity> porEmpresa(List<String> listEstabelecimentos, String periodoDe, String periodoAte, Pageable pageable);
    Page<SumarioEntity> porEstabelecimento(String estabelecimento, String periodoDe, String periodoAte, Pageable pageable);
    Page<SumarioEntity> porPeriodo(String periodoDe, String periodoAte, Pageable pageable);
}
