package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.UploadEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface UploadRepositoryQuery {
    Page<UploadEntity> search(UploadFilter uploadFilter, Pageable pageable);
    List<UploadEntity> search(UploadFilter uploadFilter);
    Page<UploadEntity> searchParaAnalise(UploadFilter filter, Pageable pageable);
}
