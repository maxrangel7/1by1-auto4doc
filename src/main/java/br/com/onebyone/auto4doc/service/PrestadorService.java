package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.entity.EmpresaEstabelecimentoPrestadorEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorPorEmpresaEstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.model.EmpEstabPrestId;
import br.com.onebyone.auto4doc.db.repository.EmpresaEstabelecimentoPrestadorRepository;
import br.com.onebyone.auto4doc.db.repository.PrestadorPorEmpresaEstabelecimentoRepository;
import br.com.onebyone.auto4doc.db.repository.PrestadorRepository;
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
public class PrestadorService {
    private final PrestadorRepository repository;
    // Relacionamento empresa/estabelecimento/prestador
    private final PrestadorPorEmpresaEstabelecimentoRepository porEmpresaEstabelecimentoRepository;
    private final EmpresaEstabelecimentoPrestadorRepository empresaEstabelecimentoPrestadorRepository;
    private final DateFormat dateFormat = new SimpleDateFormat("yyyyMMddHHmmss");

    public PrestadorService(PrestadorRepository repository, PrestadorPorEmpresaEstabelecimentoRepository porEmpresaEstabelecimentoRepository, EmpresaEstabelecimentoPrestadorRepository empresaEstabelecimentoPrestadorRepository) {
        this.repository = repository;
        this.porEmpresaEstabelecimentoRepository = porEmpresaEstabelecimentoRepository;
        this.empresaEstabelecimentoPrestadorRepository = empresaEstabelecimentoPrestadorRepository;
    }

    public Page<PrestadorEntity> getAll(Pageable page) {
        return repository.findAll(page);
    }

    public Optional<PrestadorEntity> findById(String codigo) {
        return repository.findById(codigo);
    }

    public PrestadorEntity update(String codigo, PrestadorEntity prestador){
        return repository.findById(codigo)
                .map(record -> {
                    record.setNome(prestador.getNome());
                    return repository.save(record);
                }).orElse(null);
    }

    public File export(List<PrestadorEntity> prestadores) throws Exception {
        String filename = String.format("prestadores_%s.xlsx", dateFormat.format(new Date()));
        return new ExcelFileCreator().createFile(prestadores, filename);
    }

    public PrestadorEntity save(PrestadorEntity prestador) {
        return this.repository.save(prestador);
    }

    /*
    Abaixo metodos para tratar Prestador por Empresa e Estabelecimento
    */
    public EmpresaEstabelecimentoPrestadorEntity addPrestadorPorEmpresaEstabelecimento(String empresa, String estabelecimento, String prestador){
        EmpEstabPrestId empEstabPrestId = new EmpEstabPrestId(empresa,estabelecimento,prestador);
        EmpresaEstabelecimentoPrestadorEntity empresaEstabelecimentoPrestador =
                new EmpresaEstabelecimentoPrestadorEntity (empEstabPrestId, false);
        return empresaEstabelecimentoPrestadorRepository.save(empresaEstabelecimentoPrestador);
    }

    public PrestadorPorEmpresaEstabelecimentoEntity updatePrestadorPorEmpresaEstabelecimento(PrestadorPorEmpresaEstabelecimentoEntity porEmpresaEstabelecimento){
        EmpEstabPrestId empEstabPrestId = new EmpEstabPrestId(
                porEmpresaEstabelecimento.getEmpresa(),
                porEmpresaEstabelecimento.getEstabelecimento(),
                porEmpresaEstabelecimento.getId());

        Optional<EmpresaEstabelecimentoPrestadorEntity> optEmpresaEstabelecimentoPrestador =
                empresaEstabelecimentoPrestadorRepository.findById(empEstabPrestId);
        if (optEmpresaEstabelecimentoPrestador.isPresent()){
            EmpresaEstabelecimentoPrestadorEntity empresaEstabelecimentoPrestador =
                    optEmpresaEstabelecimentoPrestador.get();

            // Update
            empresaEstabelecimentoPrestador.setUploadBloqueado(porEmpresaEstabelecimento.isUploadBloqueado());
            empresaEstabelecimentoPrestadorRepository.save(empresaEstabelecimentoPrestador);

            return porEmpresaEstabelecimentoRepository.findByEmpresaAndEstabelecimentoAndId(
                    empresaEstabelecimentoPrestador.getId().getEmpId(),
                    empresaEstabelecimentoPrestador.getId().getEstabId(),
                    empresaEstabelecimentoPrestador.getId().getPrestId());
        } else {
            return null;
        }
    }

    public Page<PrestadorPorEmpresaEstabelecimentoEntity> getPrestadorByEmpresaEstabelecimento(String empresa, String estabelecimento, String search, Pageable page) {
        if (estabelecimento != null) {
            if (search != null){
                return porEmpresaEstabelecimentoRepository.findByEmpresaAndEstabelecimentoAndNomeContaining(empresa, estabelecimento, search, page);
            }
            return porEmpresaEstabelecimentoRepository.findByEmpresaAndEstabelecimento(empresa, estabelecimento, page);
        }
        return porEmpresaEstabelecimentoRepository.findByEmpresa(empresa, page);
    }

    public File exportByEmpresaEstabelecimento(List<PrestadorPorEmpresaEstabelecimentoEntity> prestadores) throws Exception {
        String filename = String.format("prestadores_%s.xlsx", dateFormat.format(new Date()));
        return new ExcelFileCreator().createFile(prestadores, filename);
    }

    public Page<PrestadorPorEmpresaEstabelecimentoEntity> listaPrestadores(String empresa, String estabelecimento, String prestador, Pageable pageable) {
        return porEmpresaEstabelecimentoRepository.findByEmpresaAndEstabelecimentoAndNomeContaining(
                empresa,
                estabelecimento,
                prestador,
                pageable
        );
    }

}
