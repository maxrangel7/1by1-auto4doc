package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.entity.EmpresaEntity;
import br.com.onebyone.auto4doc.db.entity.EmpresaPorUsuarioEntity;
import br.com.onebyone.auto4doc.db.repository.EmpresaPorUsuarioRepository;
import br.com.onebyone.auto4doc.db.repository.EmpresaRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
public class EmpresaService {
    private final EmpresaRepository empresaRepository;
    private final EmpresaPorUsuarioRepository empresaPorUsuarioRepository;

    public EmpresaService(EmpresaRepository repository, EmpresaPorUsuarioRepository empresaPorUsuarioRepository) {
        this.empresaRepository = repository;
        this.empresaPorUsuarioRepository = empresaPorUsuarioRepository;
    }

    public List<EmpresaEntity> getAll(){
        return empresaRepository.findAll();
    }

    public EmpresaEntity getByCodigo(String codigo){
        Optional<EmpresaEntity> optionalEmpresa = empresaRepository.findById(codigo);
        return optionalEmpresa.orElse(null);
    }

    public List<EmpresaPorUsuarioEntity> getEmpresasPorUsuario(Integer usuarioId) {
        return empresaPorUsuarioRepository.findByUsuarioId(usuarioId);
    }
}
