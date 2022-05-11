package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.entity.NotaFiscalEntity;
import br.com.onebyone.auto4doc.db.repository.NotasRepository;
import br.com.onebyone.auto4doc.db.repository.SearchCriteria;

import br.com.onebyone.auto4doc.util.CriaExcel;
import com.amazonaws.services.s3.AmazonS3;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Autowired;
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

import java.io.*;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.springframework.data.jpa.repository.query.QueryUtils.toOrders;

@Service
public class NotaService {

    @Autowired
    private NotasRepository notasRepository;

    @PersistenceContext
    private EntityManager manager;

    private final AmazonS3 amazonS3;

    @Value("${cloud.aws.s3.files-bucketname}")
    private String bucketname;

    private static final Logger LOGGER = LoggerFactory.getLogger(NotaService.class);

    public NotaService(AmazonS3 amazonS3) {
        this.amazonS3 = amazonS3;
    }

    public boolean salvaPdfnoS3(MultipartFile[] pdfNota, String recibo) throws IOException {

        System.out.println(pdfNota.length);
        Arrays.stream(pdfNota).forEach(e -> {
            System.out.println(e.getSize());
            System.out.println(e.getOriginalFilename());
            try{
                byte[] pdfByte = e.getBytes();
                File file = new File(e.getOriginalFilename());
                OutputStream out = new FileOutputStream(file);
                out.write(pdfByte);
                out.close();
                amazonS3.putObject(bucketname, e.getOriginalFilename(), file);
                file.delete();
            } catch (Exception ex){
                LOGGER.info(ex.getMessage());
            }
        });
        return true;
    }

    public Page<NotaFiscalEntity> findAll(List<SearchCriteria> params, Pageable page) {

        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<NotaFiscalEntity> criteria = builder.createQuery(NotaFiscalEntity.class);
        Root<NotaFiscalEntity> root = criteria.from(NotaFiscalEntity.class);

        Predicate predicate = this.predicateRootBuilder(builder, params, root);

        Sort sort = page.isPaged() ? page.getSort() : Sort.unsorted();

        if (sort.isSorted())
            criteria.orderBy(toOrders(sort, root, builder));

        criteria.distinct(true);
        criteria.where(predicate);

        TypedQuery<NotaFiscalEntity> query = manager.createQuery(criteria);

        if(page == null)
            return new PageImpl<NotaFiscalEntity>(query.getResultList());
        else {
            Long total = (long) query.getResultList().size();

            // Sets the offset position in the result set to start pagination
            query.setFirstResult((int) page.getOffset());

            // Sets the maximum number of entities that should be included in the page
            query.setMaxResults(page.getPageSize());

            List<NotaFiscalEntity> content = total > page.getOffset() ? query.getResultList() : Collections.<NotaFiscalEntity> emptyList();

            return new PageImpl<NotaFiscalEntity>(content, page, total);
        }

    }

    public Predicate predicateRootBuilder(CriteriaBuilder builder, List<SearchCriteria> params, Root<NotaFiscalEntity> root) {
        Predicate predicate = builder.conjunction();

        for (SearchCriteria param : params) {
            switch(param.getOperation().toLowerCase()) {
                case ">":
                    predicate = builder.and(predicate,
                            builder.greaterThan(root.get(param.getKey()),
                                    param.getValue().toString()));
                    break;
                case ">:":
                    predicate = builder.and(predicate,
                            builder.greaterThanOrEqualTo(root.get(param.getKey()),
                                    param.getValue().toString()));
                    break;
                case "<":
                    predicate = builder.and(predicate,
                            builder.lessThan(root.get(param.getKey()),
                                    param.getValue().toString()));
                    break;
                case "<:":
                    predicate = builder.and(predicate,
                            builder.lessThanOrEqualTo(root.get(param.getKey()),
                                    param.getValue().toString()));
                    break;
                case ":":
                    if (root.get(param.getKey()).getJavaType() == String.class) {
                        predicate = builder.and(predicate,
                                builder.like(root.get(param.getKey()),
                                        "%" + param.getValue() + "%"));
                    } else {
                        predicate = builder.and(predicate,
                                builder.equal(root.get(param.getKey()), param.getValue()));
                    }
                    break;
                case "!:":
                    if (root.get(param.getKey()).getJavaType() == String.class) {
                        predicate = builder.and(predicate,
                                builder.notLike(root.get(param.getKey()),
                                        "%" + param.getValue() + "%"));
                    } else {
                        predicate = builder.and(predicate,
                                builder.notEqual(root.get(param.getKey()), param.getValue()));
                    }
                    break;
            }
        }
        return predicate;
    }

    public File exportarAll(List<SearchCriteria> params){
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<NotaFiscalEntity> criteria = builder.createQuery(NotaFiscalEntity.class);
        Root<NotaFiscalEntity> root = criteria.from(NotaFiscalEntity.class);

        Predicate predicate = this.predicateRootBuilder(builder, params, root);

        criteria.distinct(true);
        criteria.where(predicate);

        TypedQuery<NotaFiscalEntity> query = manager.createQuery(criteria);

        List<NotaFiscalEntity> notas = query.getResultList();

        File file  = new CriaExcel().criaFile(notas);

        return file;

    }
}
