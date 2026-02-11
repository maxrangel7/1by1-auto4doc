package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.KeystoreEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface KeystoreRepositoryQuery {
    Page<KeystoreEntity> search(KeystoreFilter keystoreFilter, Pageable pageable);
    List<KeystoreEntity> search(KeystoreFilter keystoreFilter);
}
