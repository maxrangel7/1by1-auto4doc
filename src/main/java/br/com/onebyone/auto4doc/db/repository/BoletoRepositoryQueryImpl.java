package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.BoletoEntity;
import br.com.onebyone.auto4doc.db.entity.BoletoEntity_;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity_;
import br.com.onebyone.auto4doc.db.model.UploadStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.query.QueryUtils;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.persistence.TypedQuery;
import javax.persistence.criteria.*;
import java.util.ArrayList;
import java.util.List;

public class BoletoRepositoryQueryImpl implements BoletoRepositoryQuery {
    @PersistenceContext
    private EntityManager manager;

    @Override
    public Page<BoletoEntity> search(BoletoFilter boletoFilter, Pageable pageable) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<BoletoEntity> criteria = builder.createQuery(BoletoEntity.class);
        Root<BoletoEntity> root = criteria.from(BoletoEntity.class);

        Predicate[] predicates = createConstraints(boletoFilter, builder, root);
        criteria.where(predicates);
        Sort sort = pageable.getSort();
        if (sort.isSorted()) {
            criteria.orderBy(QueryUtils.toOrders(pageable.getSort(), root, builder));
        }

        TypedQuery<BoletoEntity> query = manager.createQuery(criteria);

        addPageableConstraints(query, pageable);

        return new PageImpl<>(query.getResultList(), pageable, totalRecords(boletoFilter));
    }

    @Override
    public List<BoletoEntity> search(BoletoFilter boletoFilter) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<BoletoEntity> criteria = builder.createQuery(BoletoEntity.class);
        Root<BoletoEntity> root = criteria.from(BoletoEntity.class);

        Predicate[] predicates = createConstraints(boletoFilter, builder, root);
        criteria.where(predicates);

        TypedQuery<BoletoEntity> query = manager.createQuery(criteria);

        return query.getResultList();
    }

    private void addPageableConstraints(TypedQuery<BoletoEntity> query, Pageable pageable) {
        int currentPage = pageable.getPageNumber();
        int recordsPerPage = pageable.getPageSize();
        int firstRecordPage = currentPage * recordsPerPage;

        query.setFirstResult(firstRecordPage);
        query.setMaxResults(recordsPerPage);
    }

    private Long totalRecords(BoletoFilter boletoFilter) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<Long> criteria = builder.createQuery(Long.class);
        Root<BoletoEntity> root = criteria.from(BoletoEntity.class);

        Predicate[] predicates = createConstraints(boletoFilter, builder, root);
        criteria.where(predicates);

        criteria.select(builder.count(root));
        return manager.createQuery(criteria).getSingleResult();
    }

    private Predicate[] createConstraints(BoletoFilter boletoFilter, CriteriaBuilder builder, Root<BoletoEntity> root) {
        List<Predicate> predicates = new ArrayList<>();

        if (boletoFilter.getId() != null) {
            predicates.add(builder.equal(root.get(BoletoEntity_.ID), boletoFilter.getId()));
        } else {
            if (boletoFilter.getNumeroDocumento() != null && boletoFilter.getEstabelecimento() != null) {
                if (boletoFilter.isBuscaExata()) {
                    predicates.add(builder.equal(
                            root.get(BoletoEntity_.NUMERO_DOCUMENTO),
                            boletoFilter.getNumeroDocumento()
                    ));
                } else {
                    predicates.add(builder.like(
                            root.get(BoletoEntity_.NUMERO_DOCUMENTO),
                            "%" + boletoFilter.getNumeroDocumento()
                    ));
                }
            }

            if (boletoFilter.getEstabelecimento() != null) {
                predicates.add(builder.equal(root.get(BoletoEntity_.ESTABELECIMENTO), boletoFilter.getEstabelecimento()));
            }  else if (boletoFilter.getEstabelecimentos() != null && !boletoFilter.getEstabelecimentos().isEmpty()) {
                Expression<String> exp = root.get(BoletoEntity_.ESTABELECIMENTO);
                predicates.add(exp.in(boletoFilter.getEstabelecimentos()));
            }

            if (boletoFilter.getBeneficiario() != null) {
                predicates.add(builder.equal(root.get(BoletoEntity_.BENEFICIARIO), boletoFilter.getBeneficiario()));
            }

            if (boletoFilter.getStatus() != null) {
                UploadStatus uploadStatus = UploadStatus.valueOf(boletoFilter.getStatus());
                predicates.add(builder.equal(root.get(BoletoEntity_.STATUS), uploadStatus));
            }

            if (boletoFilter.getDataDocumento() != null) {
                predicates.add(builder.greaterThanOrEqualTo(root.get(BoletoEntity_.DATA_DOCUMENTO), boletoFilter.getDataDocumento()));
            }

            if (boletoFilter.getDataVencimento() != null) {
                predicates.add(builder.lessThanOrEqualTo(root.get(BoletoEntity_.DATA_VENCIMENTO), boletoFilter.getDataVencimento()));
            }

            if (boletoFilter.getDataProcessamento() != null) {
                predicates.add(builder.lessThanOrEqualTo(root.get(BoletoEntity_.DATA_PROCESSAMENTO), boletoFilter.getDataProcessamento()));
            }

            if (boletoFilter.getDataUpload() != null) {
                predicates.add(builder.lessThanOrEqualTo(root.get(BoletoEntity_.DATA_UPLOAD), boletoFilter.getDataUpload()));
            }
        }

        return predicates.toArray(Predicate[]::new);
    }
}
