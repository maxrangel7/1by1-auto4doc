package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.entity.MensagemEntity;
import br.com.onebyone.auto4doc.db.repository.MensagemRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Slf4j
@Service
public class MensagemService {
    private final MensagemRepository mensagemRepository;

    public MensagemService(MensagemRepository mensagemRepository) {
        this.mensagemRepository = mensagemRepository;
    }

    public MensagemEntity get(String codigo){
        Optional<MensagemEntity> optionalMensagemEntity = mensagemRepository.findById(codigo);
        return optionalMensagemEntity.orElse(null);
    }
}
