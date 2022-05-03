package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.NotaFiscalEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotasRepository extends JpaRepository<NotaFiscalEntity, Long>, NotaFiscalRepositoryQuery {

    List<NotaFiscalEntity>findByTomador(String cnpjTomador);
}
