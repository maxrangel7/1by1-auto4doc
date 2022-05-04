package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.NotaFiscalEntity;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.persistence.TypedQuery;
import javax.persistence.criteria.CriteriaBuilder;
import javax.persistence.criteria.CriteriaQuery;
import javax.persistence.criteria.Predicate;
import javax.persistence.criteria.Root;

import java.util.ArrayList;
import java.util.List;

import static br.com.onebyone.auto4doc.db.entity.NotaFiscalEntity_.*;

public class NotaFiscalRepositoryImpl implements NotaFiscalRepositoryQuery{

    @PersistenceContext
    private EntityManager manager;

    @Override
    public Page<NotaFiscalEntity> tomador(NotaFiscalFilter notaFiscalFilter, Pageable pageable) {

        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<NotaFiscalEntity> criteria = builder.createQuery(NotaFiscalEntity.class);
        Root<NotaFiscalEntity> root = criteria.from(NotaFiscalEntity.class);

        Predicate[] predicates = createConstraints(notaFiscalFilter, builder, root);

        criteria.where(predicates);

        TypedQuery<NotaFiscalEntity> query = manager.createQuery(criteria);

        addPagingConstraints(query, pageable);

        return new PageImpl<>(query.getResultList(), pageable, totalRecords(notaFiscalFilter));

    }

    private Predicate[] createConstraints(NotaFiscalFilter notaFiscalFilter, CriteriaBuilder builder, Root<NotaFiscalEntity> root) {
        List<Predicate> predicates = new ArrayList<>();

        if (notaFiscalFilter.getTomador() != null) {
            predicates.add(builder.equal(root.get(tomador), notaFiscalFilter.getTomador()));
        }
        if (notaFiscalFilter.getPrestador() != null) {
            predicates.add(builder.equal(root.get(prestador), notaFiscalFilter.getPrestador()));
        }
        if (notaFiscalFilter.getNumeroNotaInicio() != null) {
            predicates.add(builder.greaterThanOrEqualTo(root.get(numeroNota), notaFiscalFilter.getNumeroNotaInicio()));
        }
        if (notaFiscalFilter.getNumeroNotaFim() != null) {
            predicates.add(builder.lessThanOrEqualTo(root.get(numeroNota), notaFiscalFilter.getNumeroNotaFim()));
        }
        if (notaFiscalFilter.getDataInicio() != null) {
            predicates.add(builder.greaterThanOrEqualTo(root.get(dhEmissao), notaFiscalFilter.getDataInicio()));
        }
        if (notaFiscalFilter.getDataFim() != null) {
            predicates.add(builder.lessThanOrEqualTo(root.get(dhEmissao), notaFiscalFilter.getDataFim()));
        }

        return predicates.toArray(new Predicate[predicates.size()]);
    }
    private Long totalRecords(NotaFiscalFilter notaFiscalFilter) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<Long> criteria = builder.createQuery(Long.class);
        Root<NotaFiscalEntity> root = criteria.from(NotaFiscalEntity.class);

        Predicate[] predicates = createConstraints(notaFiscalFilter, builder, root);
        criteria.where(predicates);

        criteria.select(builder.count(root));
        return manager.createQuery(criteria).getSingleResult();
    }

    private void addPagingConstraints(TypedQuery<NotaFiscalEntity> query, Pageable pageable) {
        int currentPage = pageable.getPageNumber();
        int recordsPerPage = pageable.getPageSize();
        int firstRecordPage = currentPage * recordsPerPage;

        query.setFirstResult(firstRecordPage);
        query.setMaxResults(recordsPerPage);
    }

}
