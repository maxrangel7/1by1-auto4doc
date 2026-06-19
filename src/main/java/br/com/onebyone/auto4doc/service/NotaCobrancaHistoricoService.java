package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.entity.NotaCobrancaHistoricoEntity;
import br.com.onebyone.auto4doc.db.repository.NotaCobrancaHistoricoRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
public class NotaCobrancaHistoricoService {
    private final NotaCobrancaHistoricoRepository notaCobrancaHistoricoRepository;

    public NotaCobrancaHistoricoService(NotaCobrancaHistoricoRepository notaCobrancaHistoricoRepository) {
        this.notaCobrancaHistoricoRepository = notaCobrancaHistoricoRepository;
    }

    public Optional<NotaCobrancaHistoricoEntity> findById(Long historicoId) {
        return notaCobrancaHistoricoRepository.findById(historicoId);
    }

    public Page<NotaCobrancaHistoricoEntity> findByNotaId(Long notaId, Pageable pageable) {
        return notaCobrancaHistoricoRepository.findByNotaId(notaId, pageable);
    }

    public List<NotaCobrancaHistoricoEntity> findByNotaId(Long notaId) {
        return notaCobrancaHistoricoRepository.findByNotaId(notaId);
    }

    public void save(NotaCobrancaHistoricoEntity entity) {
        notaCobrancaHistoricoRepository.save(entity);
    }

    public void save(Long notaId, String historico, String origem, LocalDateTime dhHistorico) {
        save(notaId, historico, origem, dhHistorico, null);
    }

    public void save(Long notaId, String historico, String origem, LocalDateTime dhHistorico, Integer fornecedorOrigemId) {
        NotaCobrancaHistoricoEntity entity = new NotaCobrancaHistoricoEntity();
        entity.setNotaId(notaId);
        entity.setHistorico(historico);
        entity.setFornecedorOrigem(origem);
        entity.setFornecedorOrigemId(fornecedorOrigemId);
        entity.setDhHistorico(dhHistorico);
        save(entity);
    }
}
