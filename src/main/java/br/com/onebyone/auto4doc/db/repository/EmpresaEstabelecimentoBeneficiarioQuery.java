package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.EmpresaEstabelecimentoPrestadorEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface EmpresaEstabelecimentoBeneficiarioQuery {
    Page<EmpresaEstabelecimentoPrestadorEntity> search(EmpresaEstabelecimentoBeneficiarioFilter filter, Pageable pageable);
    List<EmpresaEstabelecimentoPrestadorEntity> search(EmpresaEstabelecimentoBeneficiarioFilter filter);
}
