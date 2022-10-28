package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.SumarioEntity;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SumarioRepository extends CrudRepository<SumarioEntity, Long> {
    List<SumarioEntity> porEmpresa(List<String> listEstabelecimentos, String periodoDe, String periodoAte);
    List<SumarioEntity> porEstabelecimento(String estabelecimento, String periodoDe, String periodoAte);
    List<SumarioEntity> porPeriodo(String periodoDe, String periodoAte);
}
