package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.NotaDebitoHistoricoEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotaDebitoHistoricoRepository extends JpaRepository<NotaDebitoHistoricoEntity, Long>{
    Page<NotaDebitoHistoricoEntity> findByNotaId(Long notaId, Pageable page);
    List<NotaDebitoHistoricoEntity> findByNotaId(Long notaId);
}
