package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.entity.BoletoHistoricoEntity;
import br.com.onebyone.auto4doc.db.repository.BoletoHistoricoRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
public class BoletoHistoricoService {
    private final BoletoHistoricoRepository boletoHistoricoRepository;

    public BoletoHistoricoService(BoletoHistoricoRepository boletoHistoricoRepository) {
        this.boletoHistoricoRepository = boletoHistoricoRepository;
    }

    public Optional<BoletoHistoricoEntity> findById(Long boletoId) {
        return boletoHistoricoRepository.findById(boletoId);
    }

    public Page<BoletoHistoricoEntity> findByBoletoId(Long boletoId, Pageable pageable) {
        return boletoHistoricoRepository.findByBoletoId(boletoId, pageable);
    }

    public List<BoletoHistoricoEntity> findByBoletoId(Long boletoId) {
        return boletoHistoricoRepository.findByBoletoId(boletoId);
    }

    public void save(BoletoHistoricoEntity boletoHistorico) {
        this.boletoHistoricoRepository.save(boletoHistorico);
    }

    public void save(Long boletoId, String historico, String origem, LocalDateTime dhHistorico) {
        BoletoHistoricoEntity boletoHistoricoEntity = new BoletoHistoricoEntity();
        boletoHistoricoEntity.setBoletoId(boletoId);
        boletoHistoricoEntity.setHistorico(historico);
        boletoHistoricoEntity.setBeneficiarioOrigem(origem);
        boletoHistoricoEntity.setDhHistorico(dhHistorico);

        this.save(boletoHistoricoEntity);
    }
}