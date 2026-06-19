package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.EmpresaEstabelecimentoPrestadorEntity;
import br.com.onebyone.auto4doc.db.entity.EmpresaEstabelecimentoPrestadorEntity_;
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

public class EmpresaEstabelecimentoBeneficiarioQueryImpl implements EmpresaEstabelecimentoBeneficiarioQuery {
    @PersistenceContext
    private EntityManager manager;

    @Override
    public Page<EmpresaEstabelecimentoPrestadorEntity> search(EmpresaEstabelecimentoBeneficiarioFilter filter, Pageable pageable) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<EmpresaEstabelecimentoPrestadorEntity> criteria = builder.createQuery(EmpresaEstabelecimentoPrestadorEntity.class);
        Root<EmpresaEstabelecimentoPrestadorEntity> root = criteria.from(EmpresaEstabelecimentoPrestadorEntity.class);

        Predicate[] predicates = createConstraints(filter, builder, root);
        criteria.where(predicates);
        Sort sort = pageable.getSort();
        if (sort.isSorted()) {
            criteria.orderBy(QueryUtils.toOrders(pageable.getSort(), root, builder));
        }

        TypedQuery<EmpresaEstabelecimentoPrestadorEntity> query = manager.createQuery(criteria);

        addPageableConstraints(query, pageable);

        return new PageImpl<>(query.getResultList(), pageable, totalRecords(filter));
    }

    @Override
    public List<EmpresaEstabelecimentoPrestadorEntity> search(EmpresaEstabelecimentoBeneficiarioFilter filter) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<EmpresaEstabelecimentoPrestadorEntity> criteria = builder.createQuery(EmpresaEstabelecimentoPrestadorEntity.class);
        Root<EmpresaEstabelecimentoPrestadorEntity> root = criteria.from(EmpresaEstabelecimentoPrestadorEntity.class);

        Predicate[] predicates = createConstraints(filter, builder, root);
        criteria.where(predicates);

        TypedQuery<EmpresaEstabelecimentoPrestadorEntity> query = manager.createQuery(criteria);

        return query.getResultList();
    }

    private void addPageableConstraints(TypedQuery<EmpresaEstabelecimentoPrestadorEntity> query, Pageable pageable) {
        int currentPage = pageable.getPageNumber();
        int recordsPerPage = pageable.getPageSize();
        int firstRecordPage = currentPage * recordsPerPage;

        query.setFirstResult(firstRecordPage);
        query.setMaxResults(recordsPerPage);
    }

    private Long totalRecords(EmpresaEstabelecimentoBeneficiarioFilter filter) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<Long> criteria = builder.createQuery(Long.class);
        Root<EmpresaEstabelecimentoPrestadorEntity> root = criteria.from(EmpresaEstabelecimentoPrestadorEntity.class);

        Predicate[] predicates = createConstraints(filter, builder, root);
        criteria.where(predicates);

        criteria.select(builder.count(root));
        return manager.createQuery(criteria).getSingleResult();
    }

    private Predicate[] createConstraints(EmpresaEstabelecimentoBeneficiarioFilter filter, CriteriaBuilder builder, Root<EmpresaEstabelecimentoPrestadorEntity> root) {
        List<Predicate> predicates = new ArrayList<>();

        if (filter.getId() != null) {
            predicates.add(builder.equal(root.get(EmpresaEstabelecimentoPrestadorEntity_.ID), filter.getId()));
        } else {
            if (filter.getEstabelecimento() != null) {
                predicates.add(builder.equal(root.get(EmpresaEstabelecimentoPrestadorEntity_.EMPRESA), filter.getEmpresa()));
            }

            if (filter.getEstabelecimento() != null) {
                predicates.add(builder.equal(root.get(EmpresaEstabelecimentoPrestadorEntity_.ESTABELECIMENTO), filter.getEstabelecimento()));
            }

            if (filter.getBeneficiario() != null) {
                predicates.add(builder.equal(root.get(EmpresaEstabelecimentoPrestadorEntity_.PRESTADOR), filter.getBeneficiario()));
            }

            if (filter.isUploadBloqueado()) {
                predicates.add(builder.equal(root.get(EmpresaEstabelecimentoPrestadorEntity_.UPLOAD_BLOQUEADO), true));
            }

        }
        return predicates.toArray(Predicate[]::new);
    }
}
