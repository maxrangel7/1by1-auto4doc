package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.EmpresaEstabelecimentoPrestadorEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface EmpresaEstabelecimentoBeneficiarioRepository extends JpaRepository<EmpresaEstabelecimentoPrestadorEntity, String>, EmpresaEstabelecimentoBeneficiarioQuery {
    EmpresaEstabelecimentoPrestadorEntity findByEmpresaAndEstabelecimentoAndPrestador(String empresa, String estabelecimento, String beneficiario);
}
