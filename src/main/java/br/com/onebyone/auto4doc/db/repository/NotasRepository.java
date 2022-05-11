package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.NotaFiscalEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface NotasRepository extends JpaRepository<NotaFiscalEntity, Long>, JpaSpecificationExecutor<NotaFiscalEntity> {

    List<NotaFiscalEntity>findByTomador(String cnpjTomador);

    @Query(value = "select * from notas where cnpj_cpf_tomador = ?1 and cnpj_cpf_prestador = ?2 and numero_nota>= ?3 and numero_nota<= ?4 and dh_emissao>= ?5 and dh_emissao<= ?6",nativeQuery = true)
    List<NotaFiscalEntity>findByTomadorNumNfData(String tomador, String prestador, Long numNfInicio,Long numNfFim, LocalDate dhInicio, LocalDate dhFim);
}
