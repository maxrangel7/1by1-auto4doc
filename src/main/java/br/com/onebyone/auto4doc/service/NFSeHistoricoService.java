package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.entity.NFSeHistoricoEntity;
import br.com.onebyone.auto4doc.db.repository.NFSeHistoricoRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
public class NFSeHistoricoService {
    private final NFSeHistoricoRepository nfSeHistoricoRepository;

    public NFSeHistoricoService(NFSeHistoricoRepository nfSeHistoricoRepository) {
        this.nfSeHistoricoRepository = nfSeHistoricoRepository;
    }

    public Optional<NFSeHistoricoEntity> findById(Long nfse_id) {
        return nfSeHistoricoRepository.findById(nfse_id);
    }

    public Page<NFSeHistoricoEntity> findByNfseId(Long nfse_id, Pageable pageable) {
        return nfSeHistoricoRepository.findByNfseId(nfse_id, pageable);
    }

    public List<NFSeHistoricoEntity> findByNfseId(Long nfse_id) {
        return nfSeHistoricoRepository.findByNfseId(nfse_id);
    }

    public void save(NFSeHistoricoEntity nfSeHistorico) {
        this.nfSeHistoricoRepository.save(nfSeHistorico);
    }
}