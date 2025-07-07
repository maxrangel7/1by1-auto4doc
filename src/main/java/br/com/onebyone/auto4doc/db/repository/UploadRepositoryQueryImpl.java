package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.UploadEntity;
import br.com.onebyone.auto4doc.db.entity.UploadEntity_;
import br.com.onebyone.auto4doc.db.model.UploadStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.query.QueryUtils;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.persistence.TypedQuery;
import javax.persistence.criteria.CriteriaBuilder;
import javax.persistence.criteria.CriteriaQuery;
import javax.persistence.criteria.Predicate;
import javax.persistence.criteria.Root;
import java.util.ArrayList;
import java.util.List;

public class UploadRepositoryQueryImpl implements UploadRepositoryQuery {
    @PersistenceContext
    private EntityManager manager;

    @Override
    public Page<UploadEntity> search(UploadFilter uploadFilter, Pageable pageable) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<UploadEntity> criteria = builder.createQuery(UploadEntity.class);

        Root<UploadEntity> root = criteria.from(UploadEntity.class);

        Predicate[] predicates = createConstraints(uploadFilter, builder, root);

        criteria.where(predicates);
        Sort sort = pageable.getSort();
        if (sort.isSorted()) {
            criteria.orderBy(QueryUtils.toOrders(pageable.getSort(), root, builder));
        }

        TypedQuery<UploadEntity> query = manager.createQuery(criteria);

        addPageableConstraints(query, pageable);

        return new PageImpl<>(query.getResultList(), pageable, totalRecords(uploadFilter));
    }

    @Override
    public List<UploadEntity> search(UploadFilter uploadFilter) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<UploadEntity> criteria = builder.createQuery(UploadEntity.class);
        Root<UploadEntity> root = criteria.from(UploadEntity.class);

        Predicate[] predicates = createConstraints(uploadFilter, builder, root);
        criteria.where(predicates);

        TypedQuery<UploadEntity> query = manager.createQuery(criteria);

        return query.getResultList();
    }

    private void addPageableConstraints(TypedQuery<UploadEntity> query, Pageable pageable) {
        int currentPage = pageable.getPageNumber();
        int recordsPerPage = pageable.getPageSize();
        int firstRecordPage = currentPage * recordsPerPage;

        query.setFirstResult(firstRecordPage);
        query.setMaxResults(recordsPerPage);
    }

    private Long totalRecords(UploadFilter uploadFilter) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<Long> criteria = builder.createQuery(Long.class);
        Root<UploadEntity> root = criteria.from(UploadEntity.class);

        Predicate[] predicates = createConstraints(uploadFilter, builder, root);
        criteria.where(predicates);

        criteria.select(builder.count(root));
        return manager.createQuery(criteria).getSingleResult();
    }

    @Override
    public Page<UploadEntity> searchParaAnalise(UploadFilter uploadFilter, Pageable pageable) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<UploadEntity> criteria = builder.createQuery(UploadEntity.class);

        Root<UploadEntity> root = criteria.from(UploadEntity.class);
        List<Predicate> predicates = new ArrayList<>();

        // Filtros padrões do filtro de pesquisa
        predicates.addAll(List.of(createConstraints(uploadFilter, builder, root)));

        // >>> Filtro adicional exclusivo da análise <<<
        Predicate notReceived = builder.notEqual(root.get(UploadEntity_.SITUACAO), UploadStatus.RECEIVED);
        Predicate notAccepted = builder.notEqual(root.get(UploadEntity_.SITUACAO), UploadStatus.ACCEPTED);

        Predicate baseStatusFilter = builder.and(notReceived, notAccepted);

        Predicate rejectedWithValidCodes = builder.and(
                builder.equal(root.get(UploadEntity_.SITUACAO), UploadStatus.REJECTED),
                root.get("mensagem").get("codigo").in("001", "002", "003", "004", "005")
        );

        Predicate statusFiltro = builder.or(
                builder.not(root.get(UploadEntity_.SITUACAO).in(UploadStatus.RECEIVED, UploadStatus.ACCEPTED)),
                rejectedWithValidCodes
        );

        predicates.add(statusFiltro);

        criteria.where(predicates.toArray(Predicate[]::new));

        if (pageable.getSort().isSorted()) {
            criteria.orderBy(QueryUtils.toOrders(pageable.getSort(), root, builder));
        }

        TypedQuery<UploadEntity> query = manager.createQuery(criteria);
        addPageableConstraints(query, pageable);

        Long total = totalRecordsParaAnalise(uploadFilter);
        return new PageImpl<>(query.getResultList(), pageable, total);
    }

    private Long totalRecordsParaAnalise(UploadFilter uploadFilter) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<Long> criteria = builder.createQuery(Long.class);
        Root<UploadEntity> root = criteria.from(UploadEntity.class);

        List<Predicate> predicates = new ArrayList<>();
        predicates.addAll(List.of(createConstraints(uploadFilter, builder, root)));

        Predicate rejectedWithValidCodes = builder.and(
                builder.equal(root.get(UploadEntity_.SITUACAO), UploadStatus.REJECTED),
                root.get("mensagem").get("codigo").in("001", "002", "003", "004", "005")
        );

        Predicate statusFiltro = builder.or(
                builder.not(root.get(UploadEntity_.SITUACAO).in(UploadStatus.RECEIVED, UploadStatus.ACCEPTED)),
                rejectedWithValidCodes
        );

        predicates.add(statusFiltro);

        criteria.where(predicates.toArray(Predicate[]::new));
        criteria.select(builder.count(root));
        return manager.createQuery(criteria).getSingleResult();
    }


    private Predicate[] createConstraints(UploadFilter uploadFilter, CriteriaBuilder builder, Root<UploadEntity> root) {
        List<Predicate> predicates = new ArrayList<>();

        if (uploadFilter.getId() != null) {
            predicates.add(builder.equal(root.get(UploadEntity_.ID), uploadFilter.getId()));
        } else {
            if (uploadFilter.getNomeArquivo() != null && !uploadFilter.getNomeArquivo().isBlank()) {
                predicates.add(builder.like(builder.lower(root.get(UploadEntity_.NOME_ARQUIVO)), "%" + uploadFilter.getNomeArquivo().toLowerCase() + "%"));
            }
            if (uploadFilter.getUsuario() != null) {
                predicates.add(builder.equal(root.get(UploadEntity_.USUARIO).get("id"), uploadFilter.getUsuario()));
            }

            if (uploadFilter.getPrestador() != null) {
                predicates.add(builder.equal(root.get(UploadEntity_.PRESTADOR).get("id"), uploadFilter.getPrestador()));
            }

            if (uploadFilter.getTomador() != null) {
                predicates.add(builder.equal(root.get(UploadEntity_.TOMADOR).get("id"), uploadFilter.getTomador()));
            }

            if (uploadFilter.getSituacao() != null) {
                predicates.add(builder.equal(root.get(UploadEntity_.SITUACAO), UploadStatus.valueOf(uploadFilter.getSituacao())));
            }

            if (uploadFilter.getDataEmissaoInicio() != null) {
                predicates.add(builder.greaterThanOrEqualTo(root.get(UploadEntity_.DATA_EMISSAO), uploadFilter.getDataEmissaoInicio()));
            }

            if (uploadFilter.getDataEmissaoFim() != null) {
                predicates.add(builder.lessThanOrEqualTo(root.get(UploadEntity_.DATA_EMISSAO), uploadFilter.getDataEmissaoFim()));
            }

            if (uploadFilter.getDataEnvioInicio() != null) {
                predicates.add(builder.greaterThanOrEqualTo(root.get(UploadEntity_.DATA_ENVIO), uploadFilter.getDataEnvioInicio()));
            }

            if (uploadFilter.getDataEnvioFim() != null) {
                predicates.add(builder.lessThanOrEqualTo(root.get(UploadEntity_.DATA_ENVIO), uploadFilter.getDataEnvioFim()));
            }
        }
        return predicates.toArray(Predicate[]::new);
    }
}