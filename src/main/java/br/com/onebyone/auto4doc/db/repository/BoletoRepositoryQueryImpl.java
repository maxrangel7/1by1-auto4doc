package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.BoletoEntity;
import br.com.onebyone.auto4doc.db.entity.BoletoEntity_;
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
public class BoletoRepositoryQueryImpl implements BoletoRepositoryQuery {
    @PersistenceContext
    private EntityManager manager;

    private static final int MAX_DAYS_INTERVAL = 30;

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
            applyEmissionPeriod(boletoFilter, builder, root, predicates);
            applyReceptionPeriod(boletoFilter, builder, root, predicates);
            applyExpirationPeriod(boletoFilter, builder, root, predicates);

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
        }

        return predicates.toArray(Predicate[]::new);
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

        final LocalDate start;
        final LocalDate end;

        if (from != null && to != null) {
            start = normalizePeriodEmissao(from, to, false);
            end = normalizePeriodEmissao(from, to, true);
        } else if (from != null) {
            start = from;
            end = from.plusDays(MAX_DAYS_INTERVAL);
        } else {
            start = to.minusDays(MAX_DAYS_INTERVAL);
            end = to;
        }

        log.info("Boleto search - período {}: de {} até {}", label, start, end);

        predicates.add(builder.greaterThanOrEqualTo(field, start));
        predicates.add(builder.lessThanOrEqualTo(field, end));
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

        final LocalDateTime start;
        final LocalDateTime end;

        if (from != null && to != null) {
            start = normalizePeriodUpload(from, to, false);
            end = normalizePeriodUpload(from, to, true);
        } else if (from != null) {
            start = from;
            end = from.plusDays(MAX_DAYS_INTERVAL);
        } else {
            start = to.minusDays(MAX_DAYS_INTERVAL);
            end = to;
        }

        log.info("Boleto search - período {}: de {} até {}", label, start, end);

        predicates.add(builder.greaterThanOrEqualTo(field, start));
        predicates.add(builder.lessThanOrEqualTo(field, end));
    }

    private void applyEmissionPeriod(BoletoFilter boletoFilter, CriteriaBuilder builder, Root<BoletoEntity> root, List<Predicate> predicates) {
        LocalDate from = boletoFilter.getDhEmiDe();
        LocalDate to = boletoFilter.getDhEmiAte();

        if (from == null && to == null && boletoFilter.getDhRecDe() == null && boletoFilter.getDhRecAte() == null) {
            to = LocalDate.now();
            from = to.minusDays(MAX_DAYS_INTERVAL);
        }

        applyPeriodEmissao(from, to, root.get(BoletoEntity_.DATA_DOCUMENTO), "emissão", builder, predicates);
    }

    private void applyExpirationPeriod(BoletoFilter boletoFilter, CriteriaBuilder builder, Root<BoletoEntity> root, List<Predicate> predicates) {
        LocalDate from = boletoFilter.getDhVenDe();
        LocalDate to = boletoFilter.getDhVenAte();

        if (from == null && to == null && boletoFilter.getDhRecDe() == null && boletoFilter.getDhRecAte() == null) {
            to = LocalDate.now();
            from = to.minusDays(MAX_DAYS_INTERVAL);
        }

        applyPeriodEmissao(from, to, root.get(BoletoEntity_.DATA_VENCIMENTO), "vencimento", builder, predicates);
    }

    private void applyReceptionPeriod(BoletoFilter boletoFilter, CriteriaBuilder builder, Root<BoletoEntity> root, List<Predicate> predicates) {
        applyPeriodUpload(
                boletoFilter.getDhRecDe(),
                boletoFilter.getDhRecAte(),
                root.get(BoletoEntity_.DATA_UPLOAD),
                "upload",
                builder,
                predicates
        );
    }
}
