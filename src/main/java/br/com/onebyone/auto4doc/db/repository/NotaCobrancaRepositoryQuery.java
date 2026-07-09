package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.FaturaEntity;
import br.com.onebyone.auto4doc.db.entity.NotaCobrancaEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface NotaCobrancaRepositoryQuery {
    Page<NotaCobrancaEntity> search(NotaCobrancaFilter notaCobrancaFilter, Pageable pageable);
    List<NotaCobrancaEntity> search(NotaCobrancaFilter notaCobrancaFilter);
}
