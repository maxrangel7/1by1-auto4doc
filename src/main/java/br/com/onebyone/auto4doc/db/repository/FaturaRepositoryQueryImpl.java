package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.FaturaEntity;
import br.com.onebyone.auto4doc.db.entity.FaturaEntity_;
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
public class FaturaRepositoryQueryImpl implements FaturaRepositoryQuery {
    @PersistenceContext
    private EntityManager manager;

    private static final int MAX_DAYS_INTERVAL = 30;

    @Override
    public Page<FaturaEntity> search(FaturaFilter faturaFilter, Pageable pageable) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<FaturaEntity> criteria = builder.createQuery(FaturaEntity.class);
        Root<FaturaEntity> root = criteria.from(FaturaEntity.class);

        Predicate[] predicates = createConstraints(faturaFilter, builder, root);
        criteria.where(predicates);
        Sort sort = pageable.getSort();
        if (sort.isSorted()) {
            criteria.orderBy(QueryUtils.toOrders(pageable.getSort(), root, builder));
        }

        TypedQuery<FaturaEntity> query = manager.createQuery(criteria);

        addPageableConstraints(query, pageable);

        return new PageImpl<>(query.getResultList(), pageable, totalRecords(faturaFilter));
    }

    @Override
    public List<FaturaEntity> search(FaturaFilter faturaFilter) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<FaturaEntity> criteria = builder.createQuery(FaturaEntity.class);
        Root<FaturaEntity> root = criteria.from(FaturaEntity.class);

        Predicate[] predicates = createConstraints(faturaFilter, builder, root);
        criteria.where(predicates);

        TypedQuery<FaturaEntity> query = manager.createQuery(criteria);

        return query.getResultList();
    }

    private void addPageableConstraints(TypedQuery<FaturaEntity> query, Pageable pageable) {
        int currentPage = pageable.getPageNumber();
        int recordsPerPage = pageable.getPageSize();
        int firstRecordPage = currentPage * recordsPerPage;

        query.setFirstResult(firstRecordPage);
        query.setMaxResults(recordsPerPage);
    }

    private Long totalRecords(FaturaFilter faturaFilter) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<Long> criteria = builder.createQuery(Long.class);
        Root<FaturaEntity> root = criteria.from(FaturaEntity.class);

        Predicate[] predicates = createConstraints(faturaFilter, builder, root);
        criteria.where(predicates);

        criteria.select(builder.count(root));
        return manager.createQuery(criteria).getSingleResult();
    }

    private Predicate[] createConstraints(FaturaFilter faturaFilter, CriteriaBuilder builder, Root<FaturaEntity> root) {
        List<Predicate> predicates = new ArrayList<>();

        if (faturaFilter.getId() != null) {
            predicates.add(builder.equal(root.get(FaturaEntity_.ID), faturaFilter.getId()));
        } else {
            applyEmissionPeriod(faturaFilter, builder, root, predicates);
            applyReceptionPeriod(faturaFilter, builder, root, predicates);
            applyExpirationPeriod(faturaFilter, builder, root, predicates);

            if (faturaFilter.getNumeroFatura() != null) {
                if (faturaFilter.isBuscaExata()) {
                    predicates.add(builder.equal(
                            root.get(FaturaEntity_.NUMERO_FATURA),
                            faturaFilter.getNumeroFatura()
                    ));
                } else {
                    predicates.add(builder.like(
                            root.get(FaturaEntity_.NUMERO_FATURA),
                            "%" + faturaFilter.getNumeroFatura()
                    ));
                }
            }

            if (faturaFilter.getEstabelecimento() != null) {
                predicates.add(builder.equal(root.get(FaturaEntity_.ESTABELECIMENTO), faturaFilter.getEstabelecimento()));
            }  else if (faturaFilter.getEstabelecimentos() != null && !faturaFilter.getEstabelecimentos().isEmpty()) {
                Expression<String> exp = root.get(FaturaEntity_.ESTABELECIMENTO);
                predicates.add(exp.in(faturaFilter.getEstabelecimentos()));
            }

            if (faturaFilter.getFornecedor() != null) {
                predicates.add(builder.equal(root.get(FaturaEntity_.FORNECEDOR), faturaFilter.getFornecedor()));
            }

            if (faturaFilter.getStatus() != null) {
                UploadStatus uploadStatus = UploadStatus.valueOf(faturaFilter.getStatus());
                predicates.add(builder.equal(root.get(FaturaEntity_.STATUS), uploadStatus));
            }
        }

        return predicates.toArray(Predicate[]::new);
    }

    private boolean hasAnyFilter(FaturaFilter filter) {
        return filter.getNumeroFatura() != null
                || filter.getFornecedor() != null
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

    private boolean shouldApplyDefaultPeriod(FaturaFilter filter) {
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

            log.info("Fatura search - período {}: de {} até {}", label, start, end);

            predicates.add(builder.greaterThanOrEqualTo(field, start));
            predicates.add(builder.lessThanOrEqualTo(field, end));
        } else if (from != null) {
            log.info("Fatura search - período {}: a partir de {}", label, from);

            predicates.add(builder.greaterThanOrEqualTo(field, from));
        } else {
            log.info("Fatura search - período {}: até {}", label, to);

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

            log.info("Fatura search - período {}: de {} até {}", label, start, end);

            predicates.add(builder.greaterThanOrEqualTo(field, start));
            predicates.add(builder.lessThanOrEqualTo(field, end));
        } else if (from != null) {
            log.info("Fatura search - período {}: a partir de {}", label, from);

            predicates.add(builder.greaterThanOrEqualTo(field, from));
        } else {
            log.info("Fatura search - período {}: até {}", label, from);

            predicates.add(builder.lessThanOrEqualTo(field, from));
        }
    }

    private void applyEmissionPeriod(FaturaFilter faturaFilter, CriteriaBuilder builder, Root<FaturaEntity> root, List<Predicate> predicates) {
        LocalDate from = faturaFilter.getDhEmiDe();
        LocalDate to = faturaFilter.getDhEmiAte();

        if (shouldApplyDefaultPeriod(faturaFilter)) {
            to = LocalDate.now();
            from = to.minusDays(MAX_DAYS_INTERVAL);
        }

        applyPeriodEmissao(from, to, root.get(FaturaEntity_.DATA_EMISSAO), "emissão", builder, predicates);
    }

    private void applyExpirationPeriod(FaturaFilter faturaFilter, CriteriaBuilder builder, Root<FaturaEntity> root, List<Predicate> predicates) {
        LocalDate from = faturaFilter.getDhVenDe();
        LocalDate to = faturaFilter.getDhVenAte();

        applyPeriodEmissao(from, to, root.get(FaturaEntity_.DATA_VENCIMENTO), "vencimento", builder, predicates);
    }

    private void applyReceptionPeriod(FaturaFilter faturaFilter, CriteriaBuilder builder, Root<FaturaEntity> root, List<Predicate> predicates) {
        applyPeriodUpload(
                faturaFilter.getDhRecDe(),
                faturaFilter.getDhRecAte(),
                root.get(FaturaEntity_.DATA_UPLOAD),
                "upload",
                builder,
                predicates
        );
    }
}
