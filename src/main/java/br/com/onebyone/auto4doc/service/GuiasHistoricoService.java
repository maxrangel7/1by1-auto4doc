package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.entity.GuiasHistoricoEntity;
import br.com.onebyone.auto4doc.db.repository.GuiasHistoricoRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
public class GuiasHistoricoService {
    private final GuiasHistoricoRepository guiasHistoricoRepository;

    public GuiasHistoricoService(GuiasHistoricoRepository guiasHistoricoRepository) {
        this.guiasHistoricoRepository = guiasHistoricoRepository;
    }

    public Optional<GuiasHistoricoEntity> findById(Long guiasId) {
        return guiasHistoricoRepository.findById(guiasId);
    }

    public Page<GuiasHistoricoEntity> findByGuiasId(Long guiasId, Pageable pageable) {
        return guiasHistoricoRepository.findByGuiasId(guiasId, pageable);
    }

    public List<GuiasHistoricoEntity> findByGuiasId(Long guiasId) {
        return guiasHistoricoRepository.findByGuiasId(guiasId);
    }

    public void save(GuiasHistoricoEntity guiasHistorico) {
        this.guiasHistoricoRepository.save(guiasHistorico);
    }

    public void save(Long guiasId, String historico, String origem, LocalDateTime dhHistorico) {
        GuiasHistoricoEntity guiasHistoricoEntity = new GuiasHistoricoEntity();
        guiasHistoricoEntity.setGuiasId(guiasId);
        guiasHistoricoEntity.setHistorico(historico);
        guiasHistoricoEntity.setArrecadadorOrigem(origem);
        guiasHistoricoEntity.setDhHistorico(dhHistorico);

        this.save(guiasHistoricoEntity);
    }
}