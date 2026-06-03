package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.entity.FaturaHistoricoEntity;
import br.com.onebyone.auto4doc.db.repository.FaturaHistoricoRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
public class FaturaHistoricoService {
    private final FaturaHistoricoRepository faturaHistoricoRepository;

    public FaturaHistoricoService(FaturaHistoricoRepository faturaHistoricoRepository) {
        this.faturaHistoricoRepository = faturaHistoricoRepository;
    }

    public Optional<FaturaHistoricoEntity> findById(Long faturaHistoricoId) {
        return faturaHistoricoRepository.findById(faturaHistoricoId);
    }

    public Page<FaturaHistoricoEntity> findByFaturaId(Long faturaId, Pageable pageable) {
        return faturaHistoricoRepository.findByFaturaId(faturaId, pageable);
    }

    public List<FaturaHistoricoEntity> findByFaturaId(Long faturaId) {
        return faturaHistoricoRepository.findByFaturaId(faturaId);
    }

    public void save(FaturaHistoricoEntity faturaHistoricoEntity) {
        faturaHistoricoRepository.save(faturaHistoricoEntity);
    }

    public void save(Long faturaId, String historico, String origem, LocalDateTime dhHistorico) {
        save(faturaId, historico, origem, dhHistorico, null);
    }

    public void save(Long faturaId, String historico, String origem, LocalDateTime dhHistorico, Integer fornecedorOrigemId) {
        FaturaHistoricoEntity faturaHistoricoEntity = new FaturaHistoricoEntity();
        faturaHistoricoEntity.setFaturaId(faturaId);
        faturaHistoricoEntity.setHistorico(historico);
        faturaHistoricoEntity.setFornecedorOrigem(origem);
        faturaHistoricoEntity.setFornecedorOrigemId(fornecedorOrigemId);
        faturaHistoricoEntity.setDhHistorico(dhHistorico);
        save(faturaHistoricoEntity);
    }
}
