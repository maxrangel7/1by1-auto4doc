package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.SumarioEntity;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SumarioRepository extends CrudRepository<SumarioEntity, Long> {
    SumarioEntity porEmpresa(String name);
    SumarioEntity porEstabelecimento(String name);
}
