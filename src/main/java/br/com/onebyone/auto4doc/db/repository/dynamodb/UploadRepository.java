package br.com.onebyone.auto4doc.db.repository.dynamodb;

import br.com.onebyone.auto4doc.db.entity.UploadEntity;
import org.socialsignin.spring.data.dynamodb.repository.EnableScan;
import org.springframework.data.repository.CrudRepository;

@EnableScan
public interface UploadRepository extends CrudRepository<UploadEntity, String> {
}
