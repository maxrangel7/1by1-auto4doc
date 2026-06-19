package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.db.entity.EmpresaEstabelecimentoPrestadorEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorPorEmpresaEstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.model.BeneficiarioPorEmpresaEstabelecimentoInterface;
import br.com.onebyone.auto4doc.db.repository.*;
import br.com.onebyone.auto4doc.model.EmpresaEstabelecimentoBeneficiarioDTO;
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
public class BeneficiarioService {
    private final AgenteRepository repository;
    // Relacionamento empresa/estabelecimento/beneficiario
    private final BeneficiarioPorEmpresaEstabelecimentoRepository beneficiarioPorEmpresaEstabelecimentoRepository;
    private final EmpresaEstabelecimentoBeneficiarioRepository empresaEstabelecimentoBeneficiarioRepository;
    private final DateFormat dateFormat = new SimpleDateFormat("yyyyMMdd");

    public BeneficiarioService(AgenteRepository repository, BeneficiarioPorEmpresaEstabelecimentoRepository porEmpresaEstabelecimentoRepository, EmpresaEstabelecimentoBeneficiarioRepository empresaEstabelecimentoBeneficiarioRepository) {
        this.repository = repository;
        this.beneficiarioPorEmpresaEstabelecimentoRepository = porEmpresaEstabelecimentoRepository;
        this.empresaEstabelecimentoBeneficiarioRepository = empresaEstabelecimentoBeneficiarioRepository;
    }

    public Page<AgenteEntity> getAll(Pageable page) {
        return repository.findAll(page);
    }

    public Optional<AgenteEntity> findById(String codigo) {
        return repository.findById(codigo);
    }

    public AgenteEntity update(String codigo, AgenteEntity beneficiario){
        return repository.findById(codigo)
                .map(record -> {
                    record.setNome(beneficiario.getNome());
                    return repository.save(record);
                }).orElse(null);
    }

    public File export(List<AgenteEntity> beneficiarios) throws Exception {
        String filename = String.format("beneficiarios_%s.xlsx", dateFormat.format(new Date()));
        return new ExcelFileCreator().createFile(beneficiarios, filename);
    }

    public AgenteEntity save(AgenteEntity beneficiario) {
         return repository.save(beneficiario);
    }

    /*
    Abaixo metodos para tratar Beneficiario por Empresa e Estabelecimento
    */
    public EmpresaEstabelecimentoPrestadorEntity addBeneficiarioPorEmpresaEstabelecimento(String empresa, String estabelecimento, String beneficiario){
        EmpresaEstabelecimentoPrestadorEntity empresaEstabelecimentoBeneficiario =
                new EmpresaEstabelecimentoPrestadorEntity();

        empresaEstabelecimentoBeneficiario.setId(UUID.randomUUID().toString());
        empresaEstabelecimentoBeneficiario.setEmpresa(empresa);
        empresaEstabelecimentoBeneficiario.setEstabelecimento(estabelecimento);
        empresaEstabelecimentoBeneficiario.setPrestador(beneficiario);
        empresaEstabelecimentoBeneficiario.setUploadBloqueado(false);

        return empresaEstabelecimentoBeneficiarioRepository.save(empresaEstabelecimentoBeneficiario);
    }

    public PrestadorPorEmpresaEstabelecimentoEntity updateBeneficiarioPorEmpresaEstabelecimento(String id, UpdateEmpresaEstabelecimentoPrestadorDTO updateDTO){
        String databaseId = Base64.getEncoder().encodeToString(id.getBytes());
        Optional<EmpresaEstabelecimentoPrestadorEntity> optEmpresaEstabelecimentoBeneficiario =
                empresaEstabelecimentoBeneficiarioRepository.findById(databaseId);

        if (optEmpresaEstabelecimentoBeneficiario.isPresent()){
            EmpresaEstabelecimentoPrestadorEntity empresaEstabelecimentoBeneficiario =
                    optEmpresaEstabelecimentoBeneficiario.get();

            // Update nome
            Optional<AgenteEntity> optionalBeneficiario = findById(empresaEstabelecimentoBeneficiario.getPrestador());
            if (optionalBeneficiario.isPresent()){
                AgenteEntity AgenteEntity = optionalBeneficiario.get();
                if (!Objects.equals(AgenteEntity.getNome(), updateDTO.getNome())){
                    AgenteEntity.setNome(updateDTO.getNome());
                    update(empresaEstabelecimentoBeneficiario.getPrestador(), AgenteEntity);
                }
            }

            // Update
            empresaEstabelecimentoBeneficiario.setUploadBloqueado(updateDTO.isUploadBloqueado());
            empresaEstabelecimentoBeneficiarioRepository.saveAndFlush(empresaEstabelecimentoBeneficiario);

            return beneficiarioPorEmpresaEstabelecimentoRepository.findById(databaseId).orElse(null);

        } else {
            return null;
        }
    }

    public Page<PrestadorPorEmpresaEstabelecimentoEntity> getBeneficiarioByEmpresaEstabelecimento(String empresa, String estabelecimento, String beneficiario, Pageable page) {
        if (estabelecimento != null) {
            if (beneficiario != null){
                return beneficiarioPorEmpresaEstabelecimentoRepository.findByEmpresaAndEstabelecimentoAndPrestador(empresa, estabelecimento, beneficiario, page);
            }
            return beneficiarioPorEmpresaEstabelecimentoRepository.findByEmpresaAndEstabelecimento(empresa, estabelecimento, page);
        } else {
            if (beneficiario != null){
                return beneficiarioPorEmpresaEstabelecimentoRepository.findByEmpresaAndPrestador(empresa, beneficiario, page);
            }
        }
        return beneficiarioPorEmpresaEstabelecimentoRepository.findByEmpresa(empresa, page);
    }

    public List<PrestadorPorEmpresaEstabelecimentoEntity> getBeneficiarioByEmpresaEstabelecimento(String empresa, String estabelecimento) {
        List<BeneficiarioPorEmpresaEstabelecimentoInterface> list;
        if (estabelecimento != null) {
            return beneficiarioPorEmpresaEstabelecimentoRepository.findByEmpresaAndEstabelecimento(empresa, estabelecimento);
        }
        return beneficiarioPorEmpresaEstabelecimentoRepository.findByEmpresa(empresa);
    }

    public File exportByEmpresaEstabelecimento(List<PrestadorPorEmpresaEstabelecimentoEntity> beneficiarios) throws Exception {
        String filename = String.format("beneficiarios_%s.xlsx", dateFormat.format(new Date()));
        return new ExcelFileCreator().createFile(beneficiarios, filename);
    }

    public List<EmpresaEstabelecimentoBeneficiarioDTO> findByEmpresa(String empresa) {
        List<BeneficiarioPorEmpresaEstabelecimentoInterface> list = beneficiarioPorEmpresaEstabelecimentoRepository.listByEmpresa(empresa);

        List<EmpresaEstabelecimentoBeneficiarioDTO> dtoList = new ArrayList<>();
        for (BeneficiarioPorEmpresaEstabelecimentoInterface beneficiarioPorEmpresaInteface : list) {
            EmpresaEstabelecimentoBeneficiarioDTO dto =
                    EmpresaEstabelecimentoBeneficiarioDTO
                            .builder()
                            .empresa(beneficiarioPorEmpresaInteface.getEmpresa())
                            .beneficiario(beneficiarioPorEmpresaInteface.getBeneficiario())
                            .beneficiarioNome(beneficiarioPorEmpresaInteface.getBeneficiarioNome())
                            .build();
            dtoList.add(dto);
        }
        return dtoList;
    }

    public List<EmpresaEstabelecimentoBeneficiarioDTO> findByEmpresaAndEstabelecimento(String empresa, String estabelecimento) {
        List<BeneficiarioPorEmpresaEstabelecimentoInterface> list = beneficiarioPorEmpresaEstabelecimentoRepository.listByEmpresaAndEstabelecimento(empresa, estabelecimento);

        List<EmpresaEstabelecimentoBeneficiarioDTO> dtoList = new ArrayList<>();
        for (BeneficiarioPorEmpresaEstabelecimentoInterface beneficiarioPorEmpresaInteface : list) {
            EmpresaEstabelecimentoBeneficiarioDTO dto =
                    EmpresaEstabelecimentoBeneficiarioDTO
                            .builder()
                            .empresa(beneficiarioPorEmpresaInteface.getEmpresa())
                            .estabelecimento(beneficiarioPorEmpresaInteface.getEstabelecimento())
                            .beneficiario(beneficiarioPorEmpresaInteface.getBeneficiario())
                            .beneficiarioNome(beneficiarioPorEmpresaInteface.getBeneficiarioNome())
                            .build();
            dtoList.add(dto);
        }
        return dtoList;
    }

    public List<EmpresaEstabelecimentoBeneficiarioDTO> listByEmpresaAndEstabelecimento(String empresa, String estabelecimento) {
        List<BeneficiarioPorEmpresaEstabelecimentoInterface> list;

        if (estabelecimento != null) {
            list =  beneficiarioPorEmpresaEstabelecimentoRepository.listByEmpresaAndEstabelecimento(empresa, estabelecimento);
        } else {
            list = beneficiarioPorEmpresaEstabelecimentoRepository.listByEmpresa(empresa);
        }

        List<EmpresaEstabelecimentoBeneficiarioDTO> dtoList = new ArrayList<>();
        for (BeneficiarioPorEmpresaEstabelecimentoInterface beneficiarioPorEmpresaInteface : list) {
            EmpresaEstabelecimentoBeneficiarioDTO dto =
                    EmpresaEstabelecimentoBeneficiarioDTO
                            .builder()
                            .empresa(beneficiarioPorEmpresaInteface.getEmpresa())
                            .estabelecimento(beneficiarioPorEmpresaInteface.getEstabelecimento())
                            .beneficiario(beneficiarioPorEmpresaInteface.getBeneficiario())
                            .beneficiarioNome(beneficiarioPorEmpresaInteface.getBeneficiarioNome())
                            .build();
            dtoList.add(dto);
        }
        return dtoList;
    }

    public Page<EmpresaEstabelecimentoBeneficiarioDTO> search(EmpresaEstabelecimentoBeneficiarioFilter filter, Pageable pageable) {
        // Get paged data
        Page<EmpresaEstabelecimentoPrestadorEntity> EmpresaEstabelecimentoPrestadorEntityPage =
                empresaEstabelecimentoBeneficiarioRepository.search(filter, pageable);

        // Generate new list
        List<EmpresaEstabelecimentoBeneficiarioDTO> dtoList = new ArrayList<>();
        EmpresaEstabelecimentoBeneficiarioDTO beneficiarioDTO;
        for (EmpresaEstabelecimentoPrestadorEntity beneficiarioEntity : EmpresaEstabelecimentoPrestadorEntityPage.getContent()) {
            EmpresaEstabelecimentoBeneficiarioDTO dto =
                    EmpresaEstabelecimentoBeneficiarioDTO
                            .builder()
                            .empresa(beneficiarioEntity.getEmpresa())
                            .estabelecimento(beneficiarioEntity.getEstabelecimento())
                            .beneficiario(beneficiarioEntity.getPrestador())
                            .uploadBloqueado(beneficiarioEntity.isUploadBloqueado())
                            .build();
            dtoList.add(dto);
        }

        // return new PageImpl
        return new PageImpl<>(dtoList, pageable, EmpresaEstabelecimentoPrestadorEntityPage.getTotalElements());
    }
}
