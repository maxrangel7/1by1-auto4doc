package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.BoletoEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface BoletoRepositoryQuery {
    Page<BoletoEntity> search(BoletoFilter boletoFilter, Pageable pageable);
    List<BoletoEntity> search(BoletoFilter boletoFilter);
}
