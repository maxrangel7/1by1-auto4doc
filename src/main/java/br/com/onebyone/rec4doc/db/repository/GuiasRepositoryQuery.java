package br.com.onebyone.rec4doc.db.repository;

import br.com.onebyone.rec4doc.db.entity.GuiasEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface GuiasRepositoryQuery {
    Page<GuiasEntity> search(GuiasFilter guiasFilter, Pageable pageable);
    List<GuiasEntity> search(GuiasFilter guiasFilter);
}
