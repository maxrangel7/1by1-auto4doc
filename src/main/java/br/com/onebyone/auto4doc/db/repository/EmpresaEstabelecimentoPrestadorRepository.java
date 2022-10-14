package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.EmpresaEstabelecimentoPrestadorEntity;
import br.com.onebyone.auto4doc.db.model.EmpEstabPrestId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface EmpresaEstabelecimentoPrestadorRepository extends JpaRepository<EmpresaEstabelecimentoPrestadorEntity, EmpEstabPrestId> {
}
