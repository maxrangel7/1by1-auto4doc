package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.entity.EmpresaEntity;
import br.com.onebyone.auto4doc.db.entity.EmpresaPorUsuarioEntity;
import br.com.onebyone.auto4doc.db.repository.EmpresaPorUsuarioRepository;
import br.com.onebyone.auto4doc.db.repository.EmpresaRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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

    public Page<EmpresaEntity> getAll(Pageable page) {
        return empresaRepository.findAll(page);
    }

    public EmpresaEntity getById(String codigo) {
        Optional<EmpresaEntity> optionalEmpresa = empresaRepository.findById(codigo);
        return optionalEmpresa.orElse(null);
    }

    public Page<EmpresaPorUsuarioEntity> getEmpresasPorUsuario(Integer userId, Pageable page) {
        return empresaPorUsuarioRepository.findByUserId(userId, page);
    }
}
