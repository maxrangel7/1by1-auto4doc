package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.NotaDebitoEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface NotaDebitoRepositoryQuery {
    Page<NotaDebitoEntity> search(NotaDebitoFilter notaDebitoFilter, Pageable pageable);
    List<NotaDebitoEntity> search(NotaDebitoFilter notaDebitoFilter);
}
