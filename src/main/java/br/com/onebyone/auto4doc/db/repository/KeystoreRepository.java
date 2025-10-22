package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.EmpresaEntity;
import br.com.onebyone.auto4doc.db.entity.KeystoreEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface KeystoreRepository extends JpaRepository<KeystoreEntity, String> {

    Optional<KeystoreEntity> findByEmpresaId(String empresaId);

    List<KeystoreEntity> findByNomeArquivo(String nomeArquivo);

    List<KeystoreEntity> findByDhUltimaAtualizacao(LocalDateTime dhUltimaAtualizacao);
}
