package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity_;
import br.com.onebyone.auto4doc.db.entity.NotaFiscalEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity_;
import br.com.onebyone.auto4doc.db.repository.NotaFiscalFilter;
import br.com.onebyone.auto4doc.db.repository.NotasRepository;
import br.com.onebyone.auto4doc.util.CriaExcel;
import lombok.extern.slf4j.Slf4j;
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
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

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

    private final DocumentService documentService;

    public NFSeService(NotasRepository notasRepository, DocumentService documentService) {
        this.notasRepository = notasRepository;
        this.documentService = documentService;
    }

    public Page<NotaFiscalEntity> findAll(NotaFiscalFilter notaFiscalFilter, Pageable page) {

        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<NotaFiscalEntity> criteria = builder.createQuery(NotaFiscalEntity.class);
        Root<NotaFiscalEntity> root = criteria.from(NotaFiscalEntity.class);

        Predicate[] predicates = createConstraints(notaFiscalFilter, builder, root);

        Sort sort = page.isPaged() ? page.getSort() : Sort.unsorted();

        if (sort.isSorted())
            criteria.orderBy(toOrders(sort, root, builder));

        criteria.distinct(true);

        criteria.where(predicates);

        TypedQuery<NotaFiscalEntity> query = manager.createQuery(criteria);

        if (page == null)
            return new PageImpl<>(query.getResultList());
        else {
            int total = query.getResultList().size();

            // Sets the offset position in the result set to start pagination
            query.setFirstResult((int) page.getOffset());

            // Sets the maximum number of entities that should be included in the page
            query.setMaxResults(page.getPageSize());

            List<NotaFiscalEntity> content = total > page.getOffset() ? query.getResultList() : Collections.emptyList();

            return new PageImpl<>(content, page, total);
        }

    }

    private Predicate[] createConstraints(NotaFiscalFilter notaFiscalFilter, CriteriaBuilder builder, Root root) {
        List<Predicate> predicates = new ArrayList<>();

        /*if (notaFiscalFilter.getEmpresa() != null) {
            predicates.add(builder.equal(root.get(empresa).get(EmpresaEntity_.cnpjCpfEmp), notaFiscalFilter.getEmpresa()));
        }*/
        if (notaFiscalFilter.getTomador() != null) {
            predicates.add(builder.equal(root.get(estabelecimento).get(EstabelecimentoEntity_.cpf_cnpj), notaFiscalFilter.getTomador()));
        }
        if (notaFiscalFilter.getPrestador() != null) {
            predicates.add(builder.equal(root.get(prestador).get(PrestadorEntity_.cnpjCpfPrest), notaFiscalFilter.getPrestador()));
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

    public File exportAll(NotaFiscalFilter notaFiscalFilter) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<NotaFiscalEntity> criteria = builder.createQuery(NotaFiscalEntity.class);
        Root<NotaFiscalEntity> root = criteria.from(NotaFiscalEntity.class);

        Predicate[] predicates = createConstraints(notaFiscalFilter, builder, root);

        criteria.distinct(true);
        criteria.where(predicates);

        TypedQuery<NotaFiscalEntity> query = manager.createQuery(criteria);

        List<NotaFiscalEntity> notas = query.getResultList();

        return new CriaExcel().criaFile(notas);

    }

    public String saveNFSe(NotaFiscalEntity notaFiscalEntity) {
        String response;
        try {
            notasRepository.save(notaFiscalEntity);
            response = "Nota salva com sucesso!";
        } catch (Exception ex) {
            log.error(ex.getMessage());
            return ex.getMessage();
        }
        return response;
    }

    public boolean sendNFSeToS3(MultipartFile[] pdfNota) {
        return this.documentService.sendFileToS3(pdfNota, bucketName);
    }

    public File downloadNFSe(List<String> filesToDownload) {
        return this.documentService.download(filesToDownload, bucketName);
    }
}
