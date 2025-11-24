package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.KeystoreEntity;
import br.com.onebyone.auto4doc.db.entity.KeystoreEntity;
import br.com.onebyone.auto4doc.db.entity.KeystoreEntity_;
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

public class KeystoreRepositoryQueryImpl implements KeystoreRepositoryQuery {
    @PersistenceContext
    private EntityManager manager;

    @Override
    public Page<KeystoreEntity> search(KeystoreFilter keystoreFilter, Pageable pageable) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<KeystoreEntity> criteria = builder.createQuery(KeystoreEntity.class);
        Root<KeystoreEntity> root = criteria.from(KeystoreEntity.class);

        Predicate[] predicates = createConstraints(keystoreFilter, builder, root);
        criteria.where(predicates);
        Sort sort = pageable.getSort();
        if (sort.isSorted()) {
            criteria.orderBy(QueryUtils.toOrders(pageable.getSort(), root, builder));
        }

        TypedQuery<KeystoreEntity> query = manager.createQuery(criteria);

        addPageableConstraints(query, pageable);

        return new PageImpl<>(query.getResultList(), pageable, totalRecords(keystoreFilter));
    }

    @Override
    public List<KeystoreEntity> search(KeystoreFilter keystoreFilter) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<KeystoreEntity> criteria = builder.createQuery(KeystoreEntity.class);
        Root<KeystoreEntity> root = criteria.from(KeystoreEntity.class);

        Predicate[] predicates = createConstraints(keystoreFilter, builder, root);
        criteria.where(predicates);

        TypedQuery<KeystoreEntity> query = manager.createQuery(criteria);

        return query.getResultList();
    }

    private void addPageableConstraints(TypedQuery<KeystoreEntity> query, Pageable pageable) {
        int currentPage = pageable.getPageNumber();
        int recordsPerPage = pageable.getPageSize();
        int firstRecordPage = currentPage * recordsPerPage;

        query.setFirstResult(firstRecordPage);
        query.setMaxResults(recordsPerPage);
    }

    private Long totalRecords(KeystoreFilter keystoreFilter) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<Long> criteria = builder.createQuery(Long.class);
        Root<KeystoreEntity> root = criteria.from(KeystoreEntity.class);

        Predicate[] predicates = createConstraints(keystoreFilter, builder, root);
        criteria.where(predicates);

        criteria.select(builder.count(root));
        return manager.createQuery(criteria).getSingleResult();
    }

    private Predicate[] createConstraints(KeystoreFilter keystoreFilter, CriteriaBuilder builder, Root<KeystoreEntity> root) {
        List<Predicate> predicates = new ArrayList<>();

        if (keystoreFilter.getEmpresaId() != null) {
            predicates.add(builder.equal(root.get(KeystoreEntity_.EMPRESA_ID), keystoreFilter.getEmpresaId()));
        } 

        return predicates.toArray(Predicate[]::new);
    }
}
