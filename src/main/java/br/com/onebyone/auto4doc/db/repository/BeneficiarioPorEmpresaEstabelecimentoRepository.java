package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.PrestadorPorEmpresaEstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.model.BeneficiarioPorEmpresaEstabelecimentoInterface;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BeneficiarioPorEmpresaEstabelecimentoRepository extends JpaRepository<PrestadorPorEmpresaEstabelecimentoEntity, String> {
    Page<PrestadorPorEmpresaEstabelecimentoEntity> findByEmpresa(String empresa, Pageable pageable);
    List<PrestadorPorEmpresaEstabelecimentoEntity> findByEmpresa(String empresa);

    Page<PrestadorPorEmpresaEstabelecimentoEntity> findByEmpresaAndEstabelecimento(String empresa, String estabelecimento, Pageable pageable);
    List<PrestadorPorEmpresaEstabelecimentoEntity> findByEmpresaAndEstabelecimento(String empresa, String estabelecimento);

    Page<PrestadorPorEmpresaEstabelecimentoEntity> findByEmpresaAndEstabelecimentoAndNomeContaining(String empresa, String estabelecimento, String beneficiario, Pageable pageable);

    Page<PrestadorPorEmpresaEstabelecimentoEntity> findByEmpresaAndEstabelecimentoAndPrestador(String empresa, String estabelecimento, String beneficiario, Pageable pageable);
    Page<PrestadorPorEmpresaEstabelecimentoEntity> findByEmpresaAndPrestador(String empresa, String beneficiario, Pageable pageable);


    @Query(value =
            "SELECT" +
                    "  a.emp_id AS empresa," +
                    "  a.prest_id AS beneficiario," +
                    "  b.nome AS beneficiarioNome" +
                    " FROM " +
                    "  (emp_estab_prest_tab a" +
                    "  JOIN agente_tab b)" +
                    " WHERE " +
                    "  a.emp_id = :empresa" +
                    "  AND (a.prest_id = b.codigo)" +
                    " GROUP BY a.emp_id , a.prest_id;"
            , nativeQuery = true
    )
    List<BeneficiarioPorEmpresaEstabelecimentoInterface> listByEmpresa(@Param("empresa") String empresa);

    @Query(value =
            "SELECT" +
                    "  a.emp_id AS empresa," +
                    "  a.estab_id AS estabelecimento," +
                    "  a.prest_id AS beneficiario," +
                    "  b.nome AS beneficiarioNome" +
                    " FROM " +
                    "  (emp_estab_prest_tab a" +
                    "  JOIN agente_tab b)" +
                    " WHERE " +
                    "  a.emp_id = :empresa" +
                    "  AND a.estab_id = :estabelecimento" +
                    "  AND (a.prest_id = b.codigo);"
            , nativeQuery = true
    )
    List<BeneficiarioPorEmpresaEstabelecimentoInterface> listByEmpresaAndEstabelecimento(@Param("empresa") String empresa, @Param("estabelecimento") String estabelecimento);

}
