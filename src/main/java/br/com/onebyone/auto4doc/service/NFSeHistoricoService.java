package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.entity.NFSeHistoricoEntity;
import br.com.onebyone.auto4doc.db.repository.NFSeHistoricoRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
public class NFSeHistoricoService {
    private final NFSeHistoricoRepository nfSeHistoricoRepository;

    public NFSeHistoricoService(NFSeHistoricoRepository nfSeHistoricoRepository) {
        this.nfSeHistoricoRepository = nfSeHistoricoRepository;
    }

    public Optional<NFSeHistoricoEntity> findById(Long nfseId) {
        return nfSeHistoricoRepository.findById(nfseId);
    }

    public Page<NFSeHistoricoEntity> findByNfseId(Long nfseId, Pageable pageable) {
        return nfSeHistoricoRepository.findByNfseId(nfseId, pageable);
    }

    public List<NFSeHistoricoEntity> findByNfseId(Long nfseId) {
        return nfSeHistoricoRepository.findByNfseId(nfseId);
    }

    public void save(NFSeHistoricoEntity nfSeHistorico) {
        this.nfSeHistoricoRepository.save(nfSeHistorico);
    }

    public void save(Long nfseId, String historico, String origem, LocalDateTime dhHistorico, String caminhoPDF) {
        NFSeHistoricoEntity nfSeHistoricoEntity = new NFSeHistoricoEntity();
        nfSeHistoricoEntity.setNfseId(nfseId);
        nfSeHistoricoEntity.setHistorico(historico);
        nfSeHistoricoEntity.setExecutanteOrigem(origem);
        nfSeHistoricoEntity.setDhHistorico(dhHistorico);
        nfSeHistoricoEntity.setCaminhoPDF(caminhoPDF);

        this.save(nfSeHistoricoEntity);
    }
}