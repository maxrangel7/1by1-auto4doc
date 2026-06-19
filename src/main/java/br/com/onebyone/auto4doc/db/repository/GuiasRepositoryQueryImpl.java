package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.GuiasEntity;
import br.com.onebyone.auto4doc.db.entity.GuiasEntity_;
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

public class GuiasRepositoryQueryImpl implements GuiasRepositoryQuery {
    @PersistenceContext
    private EntityManager manager;

    @Override
    public Page<GuiasEntity> search(GuiasFilter guiasFilter, Pageable pageable) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<GuiasEntity> criteria = builder.createQuery(GuiasEntity.class);
        Root<GuiasEntity> root = criteria.from(GuiasEntity.class);

        Predicate[] predicates = createConstraints(guiasFilter, builder, root);
        criteria.where(predicates);
        Sort sort = pageable.getSort();
        if (sort.isSorted()) {
            criteria.orderBy(QueryUtils.toOrders(pageable.getSort(), root, builder));
        }

        TypedQuery<GuiasEntity> query = manager.createQuery(criteria);

        addPageableConstraints(query, pageable);

        return new PageImpl<>(query.getResultList(), pageable, totalRecords(guiasFilter));
    }

    @Override
    public List<GuiasEntity> search(GuiasFilter guiasFilter) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<GuiasEntity> criteria = builder.createQuery(GuiasEntity.class);
        Root<GuiasEntity> root = criteria.from(GuiasEntity.class);

        Predicate[] predicates = createConstraints(guiasFilter, builder, root);
        criteria.where(predicates);

        TypedQuery<GuiasEntity> query = manager.createQuery(criteria);

        return query.getResultList();
    }

    private void addPageableConstraints(TypedQuery<GuiasEntity> query, Pageable pageable) {
        int currentPage = pageable.getPageNumber();
        int recordsPerPage = pageable.getPageSize();
        int firstRecordPage = currentPage * recordsPerPage;

        query.setFirstResult(firstRecordPage);
        query.setMaxResults(recordsPerPage);
    }

    private Long totalRecords(GuiasFilter guiasFilter) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<Long> criteria = builder.createQuery(Long.class);
        Root<GuiasEntity> root = criteria.from(GuiasEntity.class);

        Predicate[] predicates = createConstraints(guiasFilter, builder, root);
        criteria.where(predicates);

        criteria.select(builder.count(root));
        return manager.createQuery(criteria).getSingleResult();
    }

    private Predicate[] createConstraints(GuiasFilter guiasFilter, CriteriaBuilder builder, Root<GuiasEntity> root) {
        List<Predicate> predicates = new ArrayList<>();

        if (guiasFilter.getId() != null) {
            predicates.add(builder.equal(root.get(GuiasEntity_.ID), guiasFilter.getId()));
        } else {
            if (guiasFilter.getNumeroGuia() != null && guiasFilter.getEstabelecimento() != null) {
                if (guiasFilter.isBuscaExata()) {
                    predicates.add(builder.equal(
                            root.get(GuiasEntity_.NUMERO_GUIA),
                            guiasFilter.getNumeroGuia()
                    ));
                } else {
                    predicates.add(builder.like(
                            root.get(GuiasEntity_.NUMERO_GUIA),
                            "%" + guiasFilter.getNumeroGuia()
                    ));
                }
            }

            if (guiasFilter.getEstabelecimento() != null) {
                predicates.add(builder.equal(root.get(GuiasEntity_.ESTABELECIMENTO), guiasFilter.getEstabelecimento()));
            }  else if (guiasFilter.getEstabelecimentos() != null && !guiasFilter.getEstabelecimentos().isEmpty()) {
                Expression<String> exp = root.get(GuiasEntity_.ESTABELECIMENTO);
                predicates.add(exp.in(guiasFilter.getEstabelecimentos()));
            }

            if (guiasFilter.getArrecadador() != null) {
                predicates.add(builder.equal(root.get(GuiasEntity_.ARRECADADOR), guiasFilter.getArrecadador()));
            }

            if (guiasFilter.getStatus() != null) {
                UploadStatus uploadStatus = UploadStatus.valueOf(guiasFilter.getStatus());
                predicates.add(builder.equal(root.get(GuiasEntity_.STATUS), uploadStatus));
            }

            if (guiasFilter.getDataVencimento() != null) {
                predicates.add(builder.lessThanOrEqualTo(root.get(GuiasEntity_.DATA_VENCIMENTO), guiasFilter.getDataVencimento()));
            }

            if (guiasFilter.getDataUpload() != null) {
                predicates.add(builder.lessThanOrEqualTo(root.get(GuiasEntity_.DATA_UPLOAD), guiasFilter.getDataUpload()));
            }
        }

        return predicates.toArray(Predicate[]::new);
    }
}
