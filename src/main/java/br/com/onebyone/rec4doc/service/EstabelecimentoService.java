package br.com.onebyone.rec4doc.service;

import br.com.onebyone.rec4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.rec4doc.db.entity.EstabelecimentoPorUsuarioEntity;
import br.com.onebyone.rec4doc.db.entity.UsuarioEntity;
import br.com.onebyone.rec4doc.db.repository.EstabelecimentoPorUsuarioRepository;
import br.com.onebyone.rec4doc.db.repository.EstabelecimentoRepository;
import br.com.onebyone.rec4doc.model.EstabelecimentoDTO;
import br.com.onebyone.rec4doc.util.ExcelFileCreator;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.io.File;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
public class EstabelecimentoService {
    private final EstabelecimentoPorUsuarioRepository estabelecimentoPorUsuarioRepository;
    private final EstabelecimentoRepository estabelecimentoRepository;
    private final UsuarioService usuarioService;

    public EstabelecimentoService(EstabelecimentoPorUsuarioRepository estabelecimentoPorUsuarioRepository, EstabelecimentoRepository estabelecimentoRepository, UsuarioService usuarioService) {
        this.estabelecimentoPorUsuarioRepository = estabelecimentoPorUsuarioRepository;
        this.estabelecimentoRepository = estabelecimentoRepository;
        this.usuarioService = usuarioService;
    }

    public Page<EstabelecimentoEntity> getAll(Pageable page) {
        //PageRequest pageRequest = interceptPageable(page);
        return estabelecimentoRepository.findAll(page);
    }

    public Optional<EstabelecimentoEntity> findById(String codigo) {
        return estabelecimentoRepository.findById(codigo);
    }

    public Page<EstabelecimentoEntity> getEstabelecimentos(String codigoEmpresa, Pageable page) {
        //PageRequest pageRequest = interceptPageable(page);
        return estabelecimentoRepository.findByEmpresaId(codigoEmpresa, page);
    }

    public List<EstabelecimentoEntity> getEstabelecimentos(String codigoEmpresa) {
        return estabelecimentoRepository.findByEmpresaId(codigoEmpresa);
    }

    public Page<EstabelecimentoPorUsuarioEntity> getEstabelecimentosPorUsuario(Integer userId, String empId, Pageable page) {
        return estabelecimentoPorUsuarioRepository.findByUserIdAndEmpresaId(userId, empId, page);
    }

    public EstabelecimentoEntity update(String codigo, EstabelecimentoDTO estabelecimentoDTO, String usuarioName) {
        if (estabelecimentoDTO.isReplicarTodosEstabelecimentos() && StringUtils.isNotEmpty(usuarioName)) {
            UsuarioEntity usuario = usuarioService.findByEmail(usuarioName);

            List<EstabelecimentoPorUsuarioEntity> estabelecimentoPorUsuarioEntityList = estabelecimentoPorUsuarioRepository.findByUserIdAndEmpresaId(usuario.getId(), estabelecimentoDTO.getEmpresaId());

            for (EstabelecimentoPorUsuarioEntity estabelecimentoPorUsuario : estabelecimentoPorUsuarioEntityList) {
                Optional<EstabelecimentoEntity> optionalEstabelecimento =
                estabelecimentoRepository.findById(estabelecimentoPorUsuario.getId());
                if (optionalEstabelecimento.isPresent()) {
                    EstabelecimentoEntity estabelecimento = optionalEstabelecimento.get();
                    estabelecimento.setDia(estabelecimentoDTO.getDia());
                    estabelecimento.setHora(estabelecimentoDTO.getHora());

                    estabelecimentoRepository.save(estabelecimento);
                }
            }
        }
        return estabelecimentoRepository.findById(codigo)
                .map(record -> {
                    record.setDia(estabelecimentoDTO.getDia());
                    record.setHora(estabelecimentoDTO.getHora());
                    if (estabelecimentoDTO.getUf() != null && !estabelecimentoDTO.getUf().isBlank()) {
                        record.setUf(estabelecimentoDTO.getUf().trim().toUpperCase());
                    }

                    return estabelecimentoRepository.save(record);
                }).orElse(null);
    }

    public EstabelecimentoEntity update(String codigo, EstabelecimentoDTO estabelecimento) {
        return estabelecimentoRepository.findById(codigo)
                .map(record -> {
                    record.setDia(estabelecimento.getDia());
                    record.setHora(estabelecimento.getHora());

                    return estabelecimentoRepository.save(record);
                }).orElse(null);
    }

    public File export(List<EstabelecimentoEntity> estabelecimentos) throws Exception {
        DateFormat dateFormat = new SimpleDateFormat("yyyyMMddHHmmss");
        String filename = String.format("estabelecimentos_%s.xlsx", dateFormat.format(new Date()));

        return new ExcelFileCreator().createFile(estabelecimentos, filename);
    }

    public EstabelecimentoEntity save(EstabelecimentoEntity estabelecimento) {
        return this.estabelecimentoRepository.save(estabelecimento);
    }
}
