package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.entity.NFSeCCeEntity;
import br.com.onebyone.auto4doc.db.repository.NFSeCCeRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
public class NFSeCCeService {
    private final NFSeCCeRepository nfSeCCeRepository;

    public NFSeCCeService(NFSeCCeRepository nfSeCCeRepository) {
        this.nfSeCCeRepository = nfSeCCeRepository;
    }

    public NFSeCCeEntity save(NFSeCCeEntity nfSeCCeEntity){
        return this.nfSeCCeRepository.save(nfSeCCeEntity);
    }

    public NFSeCCeEntity save(Long nfseId, LocalDateTime dhCorrecao, LocalDateTime dhRecepcao, String caminhoPDF) {
        NFSeCCeEntity nfSeCCeEntity = new NFSeCCeEntity();
        nfSeCCeEntity.setNfseId(nfseId);
        nfSeCCeEntity.setSequencia(this.getNextSequence(nfseId));
        nfSeCCeEntity.setDhCorrecao(dhCorrecao);
        nfSeCCeEntity.setDhRecepcao(dhRecepcao);
        nfSeCCeEntity.setCaminhoPDF(caminhoPDF);

        return this.save(nfSeCCeEntity);
    }

    public Integer getNextSequence(Long nfseId) {
        int result = 1;

        List<NFSeCCeEntity> nfSeCCeEntityList = nfSeCCeRepository.findByNfseIdOrderBySequenciaAsc(nfseId);
        if (nfSeCCeEntityList != null && !nfSeCCeEntityList.isEmpty()) {
            result = nfSeCCeEntityList.get(nfSeCCeEntityList.size()-1).getSequencia() + 1;
        }
        return result;
    }

    public boolean isLoaded(NFSeCCeEntity nfseCCe) {
        boolean result = false;

        List<NFSeCCeEntity> nfSeCCeEntityList = nfSeCCeRepository.findByNfseId(nfseCCe.getNfseId());
        for (NFSeCCeEntity item : nfSeCCeEntityList) {
            if (item.getDhCorrecao().equals(nfseCCe.getDhCorrecao())) {
                result = true;
                break;
            }
        }

        return result;
    }
}
