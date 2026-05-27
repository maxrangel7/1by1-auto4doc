package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.entity.NotaDebitoHistoricoEntity;
import br.com.onebyone.auto4doc.db.repository.NotaDebitoHistoricoRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
public class NotaDebitoHistoricoService {
    private final NotaDebitoHistoricoRepository notaDebitoHistoricoRepository;

    public NotaDebitoHistoricoService(NotaDebitoHistoricoRepository notaDebitoHistoricoRepository) {
        this.notaDebitoHistoricoRepository = notaDebitoHistoricoRepository;
    }

    public Optional<NotaDebitoHistoricoEntity> findById(Long notaDebitoId) {
        return notaDebitoHistoricoRepository.findById(notaDebitoId);
    }

    public Page<NotaDebitoHistoricoEntity> findByNotaDebitoId(Long notaDebitoId, Pageable pageable) {
        return notaDebitoHistoricoRepository.findByNotaId(notaDebitoId, pageable);
    }

    public List<NotaDebitoHistoricoEntity> findByNotaDebitoId(Long notaDebitoId) {
        return notaDebitoHistoricoRepository.findByNotaId(notaDebitoId);
    }

    public void save(NotaDebitoHistoricoEntity notaDebitoHistorico) {
        this.notaDebitoHistoricoRepository.save(notaDebitoHistorico);
    }

    public void save(Long notaDebitoId, String historico, String origem, LocalDateTime dhHistorico) {
        NotaDebitoHistoricoEntity notaDebitoHistoricoEntity = new NotaDebitoHistoricoEntity();
        notaDebitoHistoricoEntity.setNotaId(notaDebitoId);
        notaDebitoHistoricoEntity.setHistorico(historico);
        notaDebitoHistoricoEntity.setFornecedorOrigem(origem);
        notaDebitoHistoricoEntity.setDhHistorico(dhHistorico);

        this.save(notaDebitoHistoricoEntity);
    }
}