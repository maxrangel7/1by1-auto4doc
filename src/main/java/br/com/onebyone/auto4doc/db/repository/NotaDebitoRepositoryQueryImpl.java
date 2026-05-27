package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.NotaDebitoEntity;
import br.com.onebyone.auto4doc.db.entity.NotaDebitoEntity_;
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

public class NotaDebitoRepositoryQueryImpl implements NotaDebitoRepositoryQuery {
    @PersistenceContext
    private EntityManager manager;

    @Override
    public Page<NotaDebitoEntity> search(NotaDebitoFilter notaDebitoFilter, Pageable pageable) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<NotaDebitoEntity> criteria = builder.createQuery(NotaDebitoEntity.class);
        Root<NotaDebitoEntity> root = criteria.from(NotaDebitoEntity.class);

        Predicate[] predicates = createConstraints(notaDebitoFilter, builder, root);
        criteria.where(predicates);
        Sort sort = pageable.getSort();
        if (sort.isSorted()) {
            criteria.orderBy(QueryUtils.toOrders(pageable.getSort(), root, builder));
        }

        TypedQuery<NotaDebitoEntity> query = manager.createQuery(criteria);

        addPageableConstraints(query, pageable);

        return new PageImpl<>(query.getResultList(), pageable, totalRecords(notaDebitoFilter));
    }

    @Override
    public List<NotaDebitoEntity> search(NotaDebitoFilter notaDebitoFilter) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<NotaDebitoEntity> criteria = builder.createQuery(NotaDebitoEntity.class);
        Root<NotaDebitoEntity> root = criteria.from(NotaDebitoEntity.class);

        Predicate[] predicates = createConstraints(notaDebitoFilter, builder, root);
        criteria.where(predicates);

        TypedQuery<NotaDebitoEntity> query = manager.createQuery(criteria);

        return query.getResultList();
    }

    private void addPageableConstraints(TypedQuery<NotaDebitoEntity> query, Pageable pageable) {
        int currentPage = pageable.getPageNumber();
        int recordsPerPage = pageable.getPageSize();
        int firstRecordPage = currentPage * recordsPerPage;

        query.setFirstResult(firstRecordPage);
        query.setMaxResults(recordsPerPage);
    }

    private Long totalRecords(NotaDebitoFilter notaDebitoFilter) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<Long> criteria = builder.createQuery(Long.class);
        Root<NotaDebitoEntity> root = criteria.from(NotaDebitoEntity.class);

        Predicate[] predicates = createConstraints(notaDebitoFilter, builder, root);
        criteria.where(predicates);

        criteria.select(builder.count(root));
        return manager.createQuery(criteria).getSingleResult();
    }

    private Predicate[] createConstraints(NotaDebitoFilter notaDebitoFilter, CriteriaBuilder builder, Root<NotaDebitoEntity> root) {
        List<Predicate> predicates = new ArrayList<>();

        if (notaDebitoFilter.getId() != null) {
            predicates.add(builder.equal(root.get(NotaDebitoEntity_.ID), notaDebitoFilter.getId()));
        } else {
            if (notaDebitoFilter.getNumeroNota() != null && notaDebitoFilter.getEstabelecimento() != null) {
                if (notaDebitoFilter.isBuscaExata()) {
                    predicates.add(builder.equal(
                            root.get(NotaDebitoEntity_.NUMERO_NOTA),
                            notaDebitoFilter.getNumeroNota()
                    ));
                } else {
                    predicates.add(builder.like(
                            root.get(NotaDebitoEntity_.NUMERO_NOTA),
                            "%" + notaDebitoFilter.getNumeroNota()
                    ));
                }
            }

            if (notaDebitoFilter.getEstabelecimento() != null) {
                predicates.add(builder.equal(root.get(NotaDebitoEntity_.ESTABELECIMENTO), notaDebitoFilter.getEstabelecimento()));
            }  else if (notaDebitoFilter.getEstabelecimentos() != null && !notaDebitoFilter.getEstabelecimentos().isEmpty()) {
                Expression<String> exp = root.get(NotaDebitoEntity_.ESTABELECIMENTO);
                predicates.add(exp.in(notaDebitoFilter.getEstabelecimentos()));
            }

            if (notaDebitoFilter.getFornecedor() != null) {
                predicates.add(builder.equal(root.get(NotaDebitoEntity_.FORNECEDOR), notaDebitoFilter.getFornecedor()));
            }

            if (notaDebitoFilter.getStatus() != null) {
                UploadStatus uploadStatus = UploadStatus.valueOf(notaDebitoFilter.getStatus());
                predicates.add(builder.equal(root.get(NotaDebitoEntity_.STATUS), uploadStatus));
            }

            if (notaDebitoFilter.getDhEmissao() != null) {
                predicates.add(builder.lessThanOrEqualTo(root.get(NotaDebitoEntity_.DATA_EMISSAO), notaDebitoFilter.getDhEmissao()));
            }

            if (notaDebitoFilter.getDataUpload() != null) {
                predicates.add(builder.lessThanOrEqualTo(root.get(NotaDebitoEntity_.DATA_UPLOAD), notaDebitoFilter.getDataUpload()));
            }
        }

        return predicates.toArray(Predicate[]::new);
    }
}
