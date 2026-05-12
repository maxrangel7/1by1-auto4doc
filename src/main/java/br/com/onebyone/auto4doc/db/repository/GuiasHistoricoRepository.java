package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.GuiasHistoricoEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GuiasHistoricoRepository extends JpaRepository<GuiasHistoricoEntity, Long>{
    Page<GuiasHistoricoEntity> findByGuiasId(Long guiasId, Pageable page);
    List<GuiasHistoricoEntity> findByGuiasId(Long guiasId);
}
