package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.entity.UfEntity;
import br.com.onebyone.auto4doc.db.repository.UfRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Slf4j
@Service
public class UfService {
    private final UfRepository ufRepository;

    public UfService(UfRepository ufRepository) {
        this.ufRepository = ufRepository;
    }

    public UfEntity get(String codigo){
        Optional<UfEntity> optionalUf = ufRepository.findById(codigo);
        return optionalUf.orElse(null);
    }
}
