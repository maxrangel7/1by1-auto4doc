package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.*;
import br.com.onebyone.auto4doc.db.model.UploadStatus;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.query.QueryUtils;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.persistence.TypedQuery;
import javax.persistence.criteria.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Slf4j
public class GuiasRepositoryQueryImpl implements GuiasRepositoryQuery {
    @PersistenceContext
    private EntityManager manager;

    private static final int MAX_DAYS_INTERVAL = 30;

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
            applyEmissionPeriod(guiasFilter, builder, root, predicates);
            applyReceptionPeriod(guiasFilter, builder, root, predicates);
            applyExpirationPeriod(guiasFilter, builder, root, predicates);
            if (guiasFilter.getNumeroGuia() != null) {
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
        }

        return predicates.toArray(Predicate[]::new);
    }

    private boolean hasAnyFilter(GuiasFilter filter) {
        return filter.getNumeroGuia() != null
                || filter.getArrecadador() != null
                || filter.getEstabelecimento() != null
                || (filter.getEstabelecimentos() != null && !filter.getEstabelecimentos().isEmpty())
                || filter.getStatus() != null
                || filter.getDhEmiDe() != null
                || filter.getDhEmiAte() != null
                || filter.getDhVenDe() != null
                || filter.getDhVenAte() != null
                || filter.getDhRecDe() != null
                || filter.getDhRecAte() != null;
    }

    private boolean shouldApplyDefaultPeriod(GuiasFilter filter) {
        return !hasAnyFilter(filter);
    }

    private LocalDate normalizePeriodEmissao(LocalDate from, LocalDate to, boolean returnMoreRecent) {
        LocalDate oldest = from.isAfter(to) ? to : from;
        LocalDate latest = from.isAfter(to) ? from : to;

        return returnMoreRecent ? latest : oldest;
    }

    private LocalDateTime normalizePeriodUpload(LocalDateTime from, LocalDateTime to, boolean returnMoreRecent) {
        LocalDateTime oldest = from.isAfter(to) ? to : from;
        LocalDateTime latest = from.isAfter(to) ? from : to;

        return returnMoreRecent ? latest : oldest;
    }

    private void applyPeriodEmissao(LocalDate from,
                                    LocalDate to,
                                    Path<LocalDate> field,
                                    String label,
                                    CriteriaBuilder builder,
                                    List<Predicate> predicates) {

        if (from == null && to == null) {
            return;
        }

        if (from != null && to != null) {
            LocalDate start = normalizePeriodEmissao(from, to, false);
            LocalDate end = normalizePeriodEmissao(from, to, true);

            log.info("Guia search - período {}: de {} até {}", label, start, end);

            predicates.add(builder.greaterThanOrEqualTo(field, start));
            predicates.add(builder.lessThanOrEqualTo(field, end));
        } else if (from != null) {
            log.info("Guia search - período {}: a partir de {}", label, from);

            predicates.add(builder.greaterThanOrEqualTo(field, from));
        } else {
            log.info("Guia search - período {}: até {}", label, to);

            predicates.add(builder.lessThanOrEqualTo(field, to));
        }
    }

    private void applyPeriodUpload(LocalDateTime from,
                                   LocalDateTime to,
                                   Path<LocalDateTime> field,
                                   String label,
                                   CriteriaBuilder builder,
                                   List<Predicate> predicates) {

        if (from == null && to == null) {
            return;
        }

        if (from != null && to != null) {
            LocalDateTime start = normalizePeriodUpload(from, to, false);
            LocalDateTime end = normalizePeriodUpload(from, to, true);

            log.info("Guia search - período {}: de {} até {}", label, start, end);

            predicates.add(builder.greaterThanOrEqualTo(field, start));
            predicates.add(builder.lessThanOrEqualTo(field, end));
        } else if (from != null) {
            log.info("Guia search - período {}: a partir de {}", label, from);

            predicates.add(builder.greaterThanOrEqualTo(field, from));
        } else {
            log.info("Guia search - período {}: até {}", label, from);

            predicates.add(builder.lessThanOrEqualTo(field, from));
        }
    }

    private void applyEmissionPeriod(GuiasFilter guiasFilter, CriteriaBuilder builder, Root<GuiasEntity> root, List<Predicate> predicates) {
        LocalDate from = guiasFilter.getDhEmiDe();
        LocalDate to = guiasFilter.getDhEmiAte();

        if (shouldApplyDefaultPeriod(guiasFilter)) {
            to = LocalDate.now();
            from = to.minusDays(MAX_DAYS_INTERVAL);
        }

        applyPeriodEmissao(from, to, root.get(GuiasEntity_.DATA_DOCUMENTO), "emissão", builder, predicates);
    }

    private void applyExpirationPeriod(GuiasFilter guiasFilter, CriteriaBuilder builder, Root<GuiasEntity> root, List<Predicate> predicates) {
        LocalDate from = guiasFilter.getDhVenDe();
        LocalDate to = guiasFilter.getDhVenAte();

        applyPeriodEmissao(from, to, root.get(GuiasEntity_.DATA_VENCIMENTO), "vencimento", builder, predicates);
    }

    private void applyReceptionPeriod(GuiasFilter guiasFilter, CriteriaBuilder builder, Root<GuiasEntity> root, List<Predicate> predicates) {
        applyPeriodUpload(
                guiasFilter.getDhRecDe(),
                guiasFilter.getDhRecAte(),
                root.get(GuiasEntity_.DATA_UPLOAD),
                "upload",
                builder,
                predicates
        );
    }
}
