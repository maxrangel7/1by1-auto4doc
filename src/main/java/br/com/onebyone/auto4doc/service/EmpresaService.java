package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.entity.EmpresaEntity;
import br.com.onebyone.auto4doc.db.repository.EmpresaRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
public class EmpresaService {
    private final EmpresaRepository repository;

    public EmpresaService(EmpresaRepository repository) {
        this.repository = repository;
    }

    public List<EmpresaEntity> getAll(){
        return repository.findAll();
    }

    public EmpresaEntity getByCodigo(String codigo){
        Optional<EmpresaEntity> optionalEmpresa = repository.findById(codigo);
        return optionalEmpresa.orElse(null);
    }
}
