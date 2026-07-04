package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.FaturaEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface FaturaRepositoryQuery {
    Page<FaturaEntity> search(FaturaFilter faturaFilter, Pageable pageable);
    List<FaturaEntity> search(FaturaFilter faturaFilter);
}
