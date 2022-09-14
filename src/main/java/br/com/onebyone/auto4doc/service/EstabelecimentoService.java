package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.EstabelecimentoPorUsuarioEntity;
import br.com.onebyone.auto4doc.db.repository.EstabelecimentoPorUsuarioRepository;
import br.com.onebyone.auto4doc.db.repository.EstabelecimentoRepository;
import br.com.onebyone.auto4doc.util.ExcelFileCreator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.io.File;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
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

    public Page<EstabelecimentoEntity> getAll(Pageable page) {
        PageRequest pageRequest = interceptPageable(page);
        return estabelecimentoRepository.findAll(pageRequest);
    }

    public EstabelecimentoEntity findById(String codigo) {
        return estabelecimentoRepository.findById(codigo).orElse(null);
    }

    public Page<EstabelecimentoEntity> getEstabelecimentos(String codigoEmpresa, Pageable page) {
        PageRequest pageRequest = interceptPageable(page);
        return estabelecimentoRepository.findByEmpresaId(codigoEmpresa, pageRequest);
    }

    public Page<EstabelecimentoPorUsuarioEntity> getEstabelecimentosPorUsuario(Integer userId, String empId, Pageable page) {
        //return estabelecimentoPorUsuarioRepository.findByUserId(userId, page);
        PageRequest pageRequest = interceptPageable(page);
        return estabelecimentoPorUsuarioRepository.findByUserIdAndEmpId(userId, empId, pageRequest);
    }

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

    public EstabelecimentoEntity update(String codigo, EstabelecimentoPorUsuarioEntity estabelecimento) {
        return estabelecimentoRepository.findById(codigo)
                .map(record -> {
                    record.setDia(estabelecimento.getEstDia());
                    record.setHora(estabelecimento.getEstHora());

                    return estabelecimentoRepository.save(record);
                }).orElse(null);
    }

    public File export(List<EstabelecimentoEntity> estabelecimentos) throws Exception {
        DateFormat dateFormat = new SimpleDateFormat("dd-MM-yyyy");
        String filename = String.format("Estabelecimentos_%s.xlsx", dateFormat.format(new Date()));

        return new ExcelFileCreator().createFile(estabelecimentos, filename);
    }

    public EstabelecimentoEntity save(EstabelecimentoEntity estabelecimento) {
        return this.estabelecimentoRepository.save(estabelecimento);
    }
}
