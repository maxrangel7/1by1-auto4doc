package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.entity.*;
import br.com.onebyone.auto4doc.db.repository.NotaFiscalFilter;
import br.com.onebyone.auto4doc.db.repository.NotasRepository;
import br.com.onebyone.auto4doc.db.repository.ServicoRepository;
import br.com.onebyone.auto4doc.db.repository.dynamodb.UploadRepository;
import br.com.onebyone.auto4doc.util.ExcelFileCreator;
import com.amazonaws.services.s3.model.PutObjectResult;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.joda.time.DateTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.persistence.TypedQuery;
import javax.persistence.criteria.CriteriaBuilder;
import javax.persistence.criteria.CriteriaQuery;
import javax.persistence.criteria.Predicate;
import javax.persistence.criteria.Root;
import java.io.File;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.*;

import static br.com.onebyone.auto4doc.db.entity.NotaFiscalEntity_.*;
import static org.springframework.data.jpa.repository.query.QueryUtils.toOrders;

@Slf4j
@Service
public class NFSeService {

    @PersistenceContext
    private EntityManager manager;
    @Value("${cloud.aws.s3.files-bucketname}")
    private String bucketName;

    private final NotasRepository notasRepository;
    private final ServicoRepository servicoRepository;
    private final DocumentService documentService;
    private final UploadRepository uploadRepository;

    public NFSeService(NotasRepository notasRepository, ServicoRepository servicoRepository, DocumentService documentService, UploadRepository uploadRepository) {
        this.notasRepository = notasRepository;
        this.servicoRepository = servicoRepository;
        this.documentService = documentService;
        this.uploadRepository = uploadRepository;
    }

    public Page<NFSeEntity> findAll(NotaFiscalFilter notaFiscalFilter, Pageable page) {

        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<NFSeEntity> criteria = builder.createQuery(NFSeEntity.class);
        Root<NFSeEntity> root = criteria.from(NFSeEntity.class);

        Predicate[] predicates = createConstraints(notaFiscalFilter, builder, root);

        Sort sort = page.isPaged() ? page.getSort() : Sort.unsorted();

        if (sort.isSorted())
            criteria.orderBy(toOrders(sort, root, builder));

        criteria.distinct(true);

        criteria.where(predicates);

        TypedQuery<NFSeEntity> query = manager.createQuery(criteria);

        if (page == null)
            return new PageImpl<>(query.getResultList());
        else {
            int total = query.getResultList().size();

            // Sets the offset position in the result set to start pagination
            query.setFirstResult((int) page.getOffset());

            // Sets the maximum number of entities that should be included in the page
            query.setMaxResults(page.getPageSize());

            List<NFSeEntity> content = total > page.getOffset() ? query.getResultList() : Collections.emptyList();

            return new PageImpl<>(content, page, total);
        }

    }

    private Predicate[] createConstraints(NotaFiscalFilter notaFiscalFilter, CriteriaBuilder builder, Root root) {
        List<Predicate> predicates = new ArrayList<>();

        /*if (notaFiscalFilter.getEmpresa() != null) {
            predicates.add(builder.equal(root.get(empresa).get(EmpresaEntity_.cnpjCpfEmp), notaFiscalFilter.getEmpresa()));
        }*/
        if (notaFiscalFilter.getTomador() != null) {
            predicates.add(builder.equal(root.get(estabelecimento).get(EstabelecimentoEntity_.cpfCnpj), notaFiscalFilter.getTomador()));
        }
        if (notaFiscalFilter.getPrestador() != null) {
            predicates.add(builder.equal(root.get(prestador).get(PrestadorEntity_.cpfCnpj), notaFiscalFilter.getPrestador()));
        }
        if (notaFiscalFilter.getNumeroNotaInicio() != null) {
            predicates.add(builder.greaterThanOrEqualTo(root.get(numeroNota.getName()), notaFiscalFilter.getNumeroNotaInicio()));
        }
        if (notaFiscalFilter.getNumeroNotaFim() != null) {
            predicates.add(builder.lessThanOrEqualTo(root.get(numeroNota.getName()), notaFiscalFilter.getNumeroNotaFim()));
        }
        if (notaFiscalFilter.getDataInicio() != null) {
            predicates.add(builder.greaterThanOrEqualTo(root.get(dhEmissao.getName()).as(LocalDate.class), notaFiscalFilter.getDataInicio()));
        }
        if (notaFiscalFilter.getDataFim() != null) {
            predicates.add(builder.lessThanOrEqualTo(root.get(dhEmissao.getName()).as(LocalDate.class), notaFiscalFilter.getDataFim()));
        }

        return predicates.toArray(new Predicate[predicates.size()]);
    }

    public File exportAll(NotaFiscalFilter notaFiscalFilter) throws Exception {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<NFSeEntity> criteria = builder.createQuery(NFSeEntity.class);
        Root<NFSeEntity> root = criteria.from(NFSeEntity.class);

        Predicate[] predicates = createConstraints(notaFiscalFilter, builder, root);

        criteria.distinct(true);
        criteria.where(predicates);

        TypedQuery<NFSeEntity> query = manager.createQuery(criteria);

        List<NFSeEntity> notas = query.getResultList();
        DateFormat dateFormat = new SimpleDateFormat("dd-MM-yyyy");
        String filename = String.format("NFSe_%s.xls", dateFormat.format(new Date()));

        return new ExcelFileCreator().createFile(notas, filename);

    }

    public NFSeEntity saveNFSe(NFSeEntity NFSeEntity) {
        try {
            return notasRepository.save(NFSeEntity);
        } catch (Exception ex) {
            log.error(ex.getMessage());
            return null;
        }
    }

    public boolean sendNFSeToS3(String user, MultipartFile[] filesToUpload) {
        for (MultipartFile file : filesToUpload) {
            UploadEntity upload = createBaseUploadEntity(user, file);
            upload = uploadRepository.save(upload);
            String filenameToSend = upload.getId().concat(".pdf");

            PutObjectResult result = this.documentService.sendFileToS3(file, filenameToSend, bucketName);
            if (result.getETag() == null) {
                upload.setSituacao("Rejeitado");
                return false;
            }

        }
        return true;
    }

    private UploadEntity createBaseUploadEntity(String user, MultipartFile file) {
        UploadEntity upload = new UploadEntity();
        upload.setUsuario(user);
        upload.setDataEnvio(new DateTime().toString());
        upload.setNomeArquivo(file.getOriginalFilename());
        upload.setSituacao("Processando");
        return upload;
    }

    public File downloadNFSe(List<String> filesToDownload) {
        return this.documentService.download(filesToDownload, bucketName);
    }

    public NFSeEntity createNFSeByUpload(JsonNode root) throws Exception {
        String processId = null;
        NFSeEntity nfse = new NFSeEntity();
        Iterator<Map.Entry<String, JsonNode>> elementsIterator = root.fields();
        while (elementsIterator.hasNext()) {
            Map.Entry<String, JsonNode> field = elementsIterator.next();
            if (field.getKey().equals("PID")) {
                processId = root.get(field.getKey()).asText();
            }
            if (field.getKey().equals("Número da Nota")) {
                nfse.setNumeroNota(root.get(field.getKey()).asLong());
            }
            if (field.getKey().equals("Código do Serviço")) {
                String codigoServico = root.get(field.getKey()).asText().split(" ")[0];
                ServicoEntity servico = servicoRepository.findById(codigoServico).orElseThrow(() -> new Exception("Serviço não encontrado"));
                nfse.setServico(servico);
            }
        }
        assert processId != null;
        UploadEntity uploadEntity = uploadRepository.findById(processId).orElse(new UploadEntity());
        uploadEntity.setSituacao("Processado");
        uploadRepository.save(uploadEntity);
        return saveNFSe(nfse);
    }

    public Page<UploadEntity> listUploadStatus(String usuario, Pageable pageable) {
        return uploadRepository.findByUsuario(usuario, pageable);
    }
}
