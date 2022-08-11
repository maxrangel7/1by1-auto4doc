package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.EstabelecimentoPorUsuarioEntity;
import br.com.onebyone.auto4doc.db.repository.EstabelecimentoPorUsuarioRepository;
import br.com.onebyone.auto4doc.db.repository.EstabelecimentoRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
public class EstabelecimentoService {
    private final EstabelecimentoPorUsuarioRepository estabelecimentoPorUsuarioRepository;
    private final EstabelecimentoRepository estabelecimentoRepository;

    public EstabelecimentoService(EstabelecimentoPorUsuarioRepository estabelecimentoPorUsuarioRepository, EstabelecimentoRepository estabelecimentoRepository) {
        this.estabelecimentoPorUsuarioRepository = estabelecimentoPorUsuarioRepository;
        this.estabelecimentoRepository = estabelecimentoRepository;
    }

    public List<EstabelecimentoEntity> getAll() { return estabelecimentoRepository.findAll(); }

    public EstabelecimentoEntity getById(String codigo) {
        return estabelecimentoRepository.getById(codigo);
    }

    public List<EstabelecimentoEntity> getEstabelecimentos(String codigoEmpresa) {
        return estabelecimentoRepository.findByEmpresa(codigoEmpresa);
    }

    public List<EstabelecimentoPorUsuarioEntity> getEstabelecimentosPorUsuario(Integer userId) {
        return estabelecimentoPorUsuarioRepository.findByUserId(userId);
    }
}
