package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface NFSeRepositoryQuery {
    Page<NFSeEntity> search(NFSeFilter nfSeFilter, Pageable pageable);
    List<NFSeEntity> search(NFSeFilter nfSeFilter);
}
