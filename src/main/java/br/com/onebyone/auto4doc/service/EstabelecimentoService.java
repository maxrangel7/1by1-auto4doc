package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.EstabelecimentoPorUsuarioEntity;
import br.com.onebyone.auto4doc.db.repository.EstabelecimentoPorUsuarioRepository;
import br.com.onebyone.auto4doc.db.repository.EstabelecimentoRepository;
import br.com.onebyone.auto4doc.model.UpdateEstabelecimentoDTO;
import br.com.onebyone.auto4doc.util.ExcelFileCreator;
import lombok.extern.slf4j.Slf4j;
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

    public EstabelecimentoService(EstabelecimentoPorUsuarioRepository estabelecimentoPorUsuarioRepository, EstabelecimentoRepository estabelecimentoRepository) {
        this.estabelecimentoPorUsuarioRepository = estabelecimentoPorUsuarioRepository;
        this.estabelecimentoRepository = estabelecimentoRepository;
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

    public Page<EstabelecimentoPorUsuarioEntity> getEstabelecimentosPorUsuario(Integer userId, String empId, Pageable page) {
        //return estabelecimentoPorUsuarioRepository.findByUserId(userId, page);
        return estabelecimentoPorUsuarioRepository.findByUserIdAndEmpresaId(userId, empId, page);
    }

/*
    private static PageRequest interceptPageable(Pageable page) {
        Sort sort = page.getSort();
        for (Sort.Order order : page.getSort()) {
            if (order.getProperty().equals("id")) {
                List<Sort.Order> orders = new ArrayList<>();
                orders.add(new Sort.Order(order.getDirection(), "cpfCnpj"));
                sort = Sort.by(orders);
            }
        }
        return PageRequest.of(page.getPageNumber(), page.getPageSize(), sort);
    }
*/

    public EstabelecimentoEntity update(String codigo, UpdateEstabelecimentoDTO estabelecimento) {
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
