package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.SumarioEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SumarioRepository extends CrudRepository<SumarioEntity, String> {
    @Query(value = "select emp_id as empresa, tomador as estabelecimento, estab.nome, count(*) as qtd_notas, sum(vlr_servico) as tot_vlr_servico \n" +
            "from nfse_tab as nfse, estabelecimento_tab estab\n" +
            "where nfse.tomador = estab.cpf_cnpj and nfse.tomador in ?1 and dh_recepcao >= ?2 and dh_recepcao <= ?3\n" +
            "group by tomador", nativeQuery = true)
    Page<SumarioEntity> porEmpresa(List<String> listEstabelecimentos, String periodoDe, String periodoAte, Pageable pageable);

    @Query(value = "select emp_id as empresa, tomador as estabelecimento, estab.nome, count(*) as qtd_notas, sum(vlr_servico) as tot_vlr_servico \n" +
            "from nfse_tab as nfse, estabelecimento_tab estab\n" +
            "where nfse.tomador = estab.cpf_cnpj and nfse.tomador = ? and dh_recepcao >= ? and dh_recepcao <= ?", nativeQuery = true)
    Page<SumarioEntity> porEstabelecimento(String estabelecimento, String periodoDe, String periodoAte, Pageable pageable);

    @Query(value = "select emp_id as empresa, tomador as estabelecimento, estab.nome, count(*) as qtd_notas, sum(vlr_servico) as tot_vlr_servico \n" +
            "from nfse_tab as nfse, estabelecimento_tab estab\n" +
            "where nfse.tomador = estab.cpf_cnpj and dh_recepcao >= ? and dh_recepcao <= ?\n" +
            "group by tomador", nativeQuery = true)
    Page<SumarioEntity> porPeriodo(String periodoDe, String periodoAte, Pageable pageable);
}
