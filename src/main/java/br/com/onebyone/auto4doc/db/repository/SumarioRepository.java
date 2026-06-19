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
    @Query(value = "SELECT ROW_NUMBER() OVER () AS id, estab.emp_id AS empresa, NULL AS estabelecimento, NULL AS estabelecimento_nome, COUNT(*) AS qtd, SUM(nfse.vlr_servico) AS tot_vlr_servico, nfse.status AS status \n" +
            "FROM nfse_tab AS nfse \n" +
            "  INNER JOIN estabelecimento_tab estab ON nfse.tomador = estab.cpf_cnpj \n" +
            "WHERE nfse.tomador IN ?1 \n" +
            "  AND nfse.dh_recepcao BETWEEN ?2 AND ?3 \n" +
            "GROUP BY estab.emp_id, nfse.status", nativeQuery = true)
    Page<SumarioEntity> porEmpresa(List<String> listEstabelecimentos, String periodoDe, String periodoAte, Pageable pageable);

    @Query(value = "SELECT ROW_NUMBER() OVER () AS id, estab.emp_id AS empresa, nfse.tomador estabelecimento, estab.nome AS estabelecimento_nome, COUNT(*) AS qtd, SUM(nfse.vlr_servico) AS tot_vlr_servico, nfse.status AS status \n" +
            "FROM nfse_tab AS nfse \n" +
            "  INNER JOIN estabelecimento_tab estab ON nfse.tomador = estab.cpf_cnpj \n" +
            "WHERE nfse.tomador = ? \n" +
            "  AND nfse.dh_recepcao BETWEEN ? AND ? \n" +
            "GROUP BY estab.emp_id, nfse.tomador, estab.nome, nfse.status", nativeQuery = true)
    Page<SumarioEntity> porEstabelecimento(String estabelecimento, String periodoDe, String periodoAte, Pageable pageable);

    @Query(value = "SELECT ROW_NUMBER() OVER () AS id, estab.emp_id AS empresa, nfse.tomador estabelecimento, estab.nome AS estabelecimento_nome, COUNT(*) AS qtd, SUM(nfse.vlr_servico) AS tot_vlr_servico, nfse.status AS status \n" +
            "FROM nfse_tab AS nfse \n" +
            "  INNER JOIN estabelecimento_tab estab ON nfse.tomador = estab.cpf_cnpj \n" +
            "WHERE nfse.dh_recepcao BETWEEN ? AND ? \n" +
            "GROUP BY nfse.tomador, nfse.status\n" +
            "GROUP BY estab.emp_id, nfse.tomador, estab.nome, nfse.status", nativeQuery = true)
    Page<SumarioEntity> porPeriodo(String periodoDe, String periodoAte, Pageable pageable);
}
