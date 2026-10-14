package br.com.onebyone.rec4doc.db.repository;

import br.com.onebyone.rec4doc.db.entity.NotaCobrancaEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface NotaCobrancaRepositoryQuery {
    Page<NotaCobrancaEntity> search(NotaCobrancaFilter notaCobrancaFilter, Pageable pageable);
    List<NotaCobrancaEntity> search(NotaCobrancaFilter notaCobrancaFilter);
}
