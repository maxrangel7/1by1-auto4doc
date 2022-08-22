package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.EstabelecimentoPorUsuarioEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.db.repository.PrestadorRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Slf4j
@Service
public class PrestadorService {
    private final PrestadorRepository repository;

    public PrestadorService(PrestadorRepository repository) {
        this.repository = repository;
    }

    public Page<PrestadorEntity> getAll(Pageable page) {
        return repository.findAll(page);
    }

    public PrestadorEntity getById(String codigo) {
        Optional<PrestadorEntity> optionalPrestador = repository.findById(codigo);
        return optionalPrestador.orElse(null);
    }

    public PrestadorEntity update(String codigo, PrestadorEntity prestador){
        return repository.findById(codigo)
                .map(record -> {
                    record.setIndUploadBloqueado(prestador.getIndUploadBloqueado());
                    return repository.save(record);
                }).orElse(null);
    }
}
