package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.UploadEntity;
import br.com.onebyone.auto4doc.db.entity.UsuarioPorEmpresaEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface UsuarioPorEmpresaRepositoryQuery {
    Page<UsuarioPorEmpresaEntity> search(UsuarioPorEmpresaFilter usuarioPorEmpresaFilter, Pageable pageable);
}
