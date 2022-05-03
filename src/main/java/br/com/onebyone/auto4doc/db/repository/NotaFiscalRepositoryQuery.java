package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.NotaFiscalEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface NotaFiscalRepositoryQuery{
    public Page<NotaFiscalEntity> tomador(NotaFiscalFilter notaFiscalFilter, Pageable pageable);
}
