package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.NotaCobrancaEntity;

import java.util.List;

public interface NotaCobrancaRepositoryQuery {
    List<NotaCobrancaEntity> search(NotaCobrancaFilter notaCobrancaFilter);
}
