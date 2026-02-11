package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.entity.EmpresaEstabelecimentoPrestadorEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorPorEmpresaEstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.model.PrestadorPorEmpresaEstabelecimentoInteface;
import br.com.onebyone.auto4doc.db.repository.*;
import br.com.onebyone.auto4doc.model.EmpresaEstabelecimentoPrestadorDTO;
import br.com.onebyone.auto4doc.model.UpdateEmpresaEstabelecimentoPrestadorDTO;
import br.com.onebyone.auto4doc.util.ExcelFileCreator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.io.File;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.*;

@Slf4j
@Service
public class PrestadorService {
    private final PrestadorRepository repository;
    // Relacionamento empresa/estabelecimento/prestador
    private final PrestadorPorEmpresaEstabelecimentoRepository prestadorPorEmpresaEstabelecimentoRepository;
    private final EmpresaEstabelecimentoPrestadorRepository empresaEstabelecimentoPrestadorRepository;
    private final DateFormat dateFormat = new SimpleDateFormat("yyyyMMddHHmmss");

    public PrestadorService(PrestadorRepository repository, PrestadorPorEmpresaEstabelecimentoRepository porEmpresaEstabelecimentoRepository, EmpresaEstabelecimentoPrestadorRepository empresaEstabelecimentoPrestadorRepository) {
        this.repository = repository;
        this.prestadorPorEmpresaEstabelecimentoRepository = porEmpresaEstabelecimentoRepository;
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

    public void save(PrestadorEntity prestador) {
        this.repository.save(prestador);
    }

    /*
    Abaixo metodos para tratar Prestador por Empresa e Estabelecimento
    */
    public EmpresaEstabelecimentoPrestadorEntity addPrestadorPorEmpresaEstabelecimento(String empresa, String estabelecimento, String prestador){
        EmpresaEstabelecimentoPrestadorEntity empresaEstabelecimentoPrestador =
                new EmpresaEstabelecimentoPrestadorEntity();

        empresaEstabelecimentoPrestador.setId(UUID.randomUUID().toString());
        empresaEstabelecimentoPrestador.setEmpresa(empresa);
        empresaEstabelecimentoPrestador.setEstabelecimento(estabelecimento);
        empresaEstabelecimentoPrestador.setPrestador(prestador);
        empresaEstabelecimentoPrestador.setUploadBloqueado(false);

        return empresaEstabelecimentoPrestadorRepository.save(empresaEstabelecimentoPrestador);
    }

    public PrestadorPorEmpresaEstabelecimentoEntity updatePrestadorPorEmpresaEstabelecimento(String id, UpdateEmpresaEstabelecimentoPrestadorDTO updateDTO){
        String databaseId = Base64.getEncoder().encodeToString(id.getBytes());
        Optional<EmpresaEstabelecimentoPrestadorEntity> optEmpresaEstabelecimentoPrestador =
                empresaEstabelecimentoPrestadorRepository.findById(databaseId);

        if (optEmpresaEstabelecimentoPrestador.isPresent()){
            EmpresaEstabelecimentoPrestadorEntity empresaEstabelecimentoPrestador =
                    optEmpresaEstabelecimentoPrestador.get();

            // Update nome
            Optional<PrestadorEntity> optionalPrestador = findById(empresaEstabelecimentoPrestador.getPrestador());
            if (optionalPrestador.isPresent()){
                PrestadorEntity prestadorEntity = optionalPrestador.get();
                if (!Objects.equals(prestadorEntity.getNome(), updateDTO.getNome())){
                    prestadorEntity.setNome(updateDTO.getNome());
                    update(empresaEstabelecimentoPrestador.getPrestador(), prestadorEntity);
                }
            }

            // Update
            empresaEstabelecimentoPrestador.setUploadBloqueado(updateDTO.isUploadBloqueado());
            empresaEstabelecimentoPrestadorRepository.saveAndFlush(empresaEstabelecimentoPrestador);

            return prestadorPorEmpresaEstabelecimentoRepository.findById(databaseId).orElse(null);

        } else {
            return null;
        }
    }

    public Page<PrestadorPorEmpresaEstabelecimentoEntity> getPrestadorByEmpresaEstabelecimento(String empresa, String estabelecimento, String prestador, Pageable page) {
        if (estabelecimento != null) {
            if (prestador != null){
                return prestadorPorEmpresaEstabelecimentoRepository.findByEmpresaAndEstabelecimentoAndPrestador(empresa, estabelecimento, prestador, page);
            }
            return prestadorPorEmpresaEstabelecimentoRepository.findByEmpresaAndEstabelecimento(empresa, estabelecimento, page);
        } else {
            if (prestador != null){
                return prestadorPorEmpresaEstabelecimentoRepository.findByEmpresaAndPrestador(empresa, prestador, page);
            }
        }
        return prestadorPorEmpresaEstabelecimentoRepository.findByEmpresa(empresa, page);
    }

    public List<PrestadorPorEmpresaEstabelecimentoEntity> getPrestadorByEmpresaEstabelecimento(String empresa, String estabelecimento) {
        List<PrestadorPorEmpresaEstabelecimentoInteface> list;
        if (estabelecimento != null) {
            return prestadorPorEmpresaEstabelecimentoRepository.findByEmpresaAndEstabelecimento(empresa, estabelecimento);
        }
        return prestadorPorEmpresaEstabelecimentoRepository.findByEmpresa(empresa);
    }

    public File exportByEmpresaEstabelecimento(List<PrestadorPorEmpresaEstabelecimentoEntity> prestadores) throws Exception {
        String filename = String.format("prestadores_%s.xlsx", dateFormat.format(new Date()));
        return new ExcelFileCreator().createFile(prestadores, filename);
    }

    public List<EmpresaEstabelecimentoPrestadorDTO> findByEmpresa(String empresa) {
        List<PrestadorPorEmpresaEstabelecimentoInteface> list = prestadorPorEmpresaEstabelecimentoRepository.listByEmpresa(empresa);

        List<EmpresaEstabelecimentoPrestadorDTO> dtoList = new ArrayList<>();
        for (PrestadorPorEmpresaEstabelecimentoInteface prestadorPorEmpresaInteface : list) {
            EmpresaEstabelecimentoPrestadorDTO dto =
                    EmpresaEstabelecimentoPrestadorDTO
                            .builder()
                            .empresa(prestadorPorEmpresaInteface.getEmpresa())
                            .prestador(prestadorPorEmpresaInteface.getPrestador())
                            .prestadorNome(prestadorPorEmpresaInteface.getPrestadorNome())
                            .build();
            dtoList.add(dto);
        }
        return dtoList;
    }

    public List<EmpresaEstabelecimentoPrestadorDTO> findByEmpresaAndEstabelecimento(String empresa, String estabelecimento) {
        List<PrestadorPorEmpresaEstabelecimentoInteface> list = prestadorPorEmpresaEstabelecimentoRepository.listByEmpresaAndEstabelecimento(empresa, estabelecimento);

        List<EmpresaEstabelecimentoPrestadorDTO> dtoList = new ArrayList<>();
        for (PrestadorPorEmpresaEstabelecimentoInteface prestadorPorEmpresaInteface : list) {
            EmpresaEstabelecimentoPrestadorDTO dto =
                    EmpresaEstabelecimentoPrestadorDTO
                            .builder()
                            .empresa(prestadorPorEmpresaInteface.getEmpresa())
                            .estabelecimento(prestadorPorEmpresaInteface.getEstabelecimento())
                            .prestador(prestadorPorEmpresaInteface.getPrestador())
                            .prestadorNome(prestadorPorEmpresaInteface.getPrestadorNome())
                            .build();
            dtoList.add(dto);
        }
        return dtoList;
    }

    public List<EmpresaEstabelecimentoPrestadorDTO> listByEmpresaAndEstabelecimento(String empresa, String estabelecimento) {
        List<PrestadorPorEmpresaEstabelecimentoInteface> list;

        if (estabelecimento != null) {
            list =  prestadorPorEmpresaEstabelecimentoRepository.listByEmpresaAndEstabelecimento(empresa, estabelecimento);
        } else {
            list = prestadorPorEmpresaEstabelecimentoRepository.listByEmpresa(empresa);
        }

        List<EmpresaEstabelecimentoPrestadorDTO> dtoList = new ArrayList<>();
        for (PrestadorPorEmpresaEstabelecimentoInteface prestadorPorEmpresaInteface : list) {
            EmpresaEstabelecimentoPrestadorDTO dto =
                    EmpresaEstabelecimentoPrestadorDTO
                            .builder()
                            .empresa(prestadorPorEmpresaInteface.getEmpresa())
                            .estabelecimento(prestadorPorEmpresaInteface.getEstabelecimento())
                            .prestador(prestadorPorEmpresaInteface.getPrestador())
                            .prestadorNome(prestadorPorEmpresaInteface.getPrestadorNome())
                            .build();
            dtoList.add(dto);
        }
        return dtoList;
    }

    public Page<EmpresaEstabelecimentoPrestadorDTO> search(EmpresaEstabelecimentoPrestadorFilter filter, Pageable pageable) {
        // Get paged data
        Page<EmpresaEstabelecimentoPrestadorEntity> empresaEstabelecimentoPrestadorEntityPage =
                empresaEstabelecimentoPrestadorRepository.search(filter, pageable);

        // Generate new list
        List<EmpresaEstabelecimentoPrestadorDTO> dtoList = new ArrayList<>();
        EmpresaEstabelecimentoPrestadorDTO prestadorDTO;
        for (EmpresaEstabelecimentoPrestadorEntity prestadorEntity : empresaEstabelecimentoPrestadorEntityPage.getContent()) {
            EmpresaEstabelecimentoPrestadorDTO dto =
                    EmpresaEstabelecimentoPrestadorDTO
                            .builder()
                            .empresa(prestadorEntity.getEmpresa())
                            .estabelecimento(prestadorEntity.getEstabelecimento())
                            .prestador(prestadorEntity.getPrestador())
                            .uploadBloqueado(prestadorEntity.isUploadBloqueado())
                            .build();
            dtoList.add(dto);
        }

        // return new PageImpl
        return new PageImpl<>(dtoList, pageable, empresaEstabelecimentoPrestadorEntityPage.getTotalElements());
    }
}
