package br.com.onebyone.auto4doc.db.repository.dynamodb;

import br.com.onebyone.auto4doc.db.entity.UploadEntity;
import org.socialsignin.spring.data.dynamodb.repository.EnableScanCount;
import org.socialsignin.spring.data.dynamodb.repository.EnableScan;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.PagingAndSortingRepository;

@EnableScanCount
@EnableScan
public interface UploadRepository extends PagingAndSortingRepository<UploadEntity, String> {

    Page<UploadEntity> findByUsuario(String usuario, Pageable pageable);
}
