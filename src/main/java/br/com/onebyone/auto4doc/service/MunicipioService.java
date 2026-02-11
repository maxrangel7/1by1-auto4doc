package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.repository.MunicipioRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Slf4j
@Service
public class MunicipioService {
    private final MunicipioRepository municipioRepository;

    public MunicipioService(MunicipioRepository municipioRepository) {
        this.municipioRepository = municipioRepository;
    }

    public MunicipioEntity get(String codigo){
        Optional<MunicipioEntity> optionalMunicipio = municipioRepository.findById(codigo);
        return optionalMunicipio.orElse(null);
    }

    public MunicipioEntity getNome(String nome){
        return municipioRepository.findByNomeIgnoreCase(nome);
    }

}
