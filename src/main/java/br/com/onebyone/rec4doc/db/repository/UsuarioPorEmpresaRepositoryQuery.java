package br.com.onebyone.rec4doc.db.repository;

import br.com.onebyone.rec4doc.db.entity.UsuarioPorEmpresaEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface UsuarioPorEmpresaRepositoryQuery {
    Page<UsuarioPorEmpresaEntity> search(UsuarioPorEmpresaFilter usuarioPorEmpresaFilter, Pageable pageable);
}
