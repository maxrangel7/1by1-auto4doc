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
public class NotaDebitoRepositoryQueryImpl implements NotaDebitoRepositoryQuery {
    @PersistenceContext
    private EntityManager manager;

    private static final int MAX_DAYS_INTERVAL = 30;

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
            applyEmissionPeriod(notaDebitoFilter, builder, root, predicates);
            applyReceptionPeriod(notaDebitoFilter, builder, root, predicates);
            applyExpirationPeriod(notaDebitoFilter, builder, root, predicates);

            if (notaDebitoFilter.getNumeroNota() != null) {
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
        }

        return predicates.toArray(Predicate[]::new);
    }

    private boolean hasAnyFilter(NotaDebitoFilter filter) {
        return filter.getNumeroNota() != null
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

    private boolean shouldApplyDefaultPeriod(NotaDebitoFilter filter) {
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

            log.info("Nota de Débito search - período {}: de {} até {}", label, start, end);

            predicates.add(builder.greaterThanOrEqualTo(field, start));
            predicates.add(builder.lessThanOrEqualTo(field, end));
        } else if (from != null) {
            log.info("Nota de Débito search - período {}: a partir de {}", label, from);

            predicates.add(builder.greaterThanOrEqualTo(field, from));
        } else {
            log.info("Nota de Débito search - período {}: até {}", label, to);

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

            log.info("Nota de Débito search - período {}: de {} até {}", label, start, end);

            predicates.add(builder.greaterThanOrEqualTo(field, start));
            predicates.add(builder.lessThanOrEqualTo(field, end));
        } else if (from != null) {
            log.info("Nota de Débito search - período {}: a partir de {}", label, from);

            predicates.add(builder.greaterThanOrEqualTo(field, from));
        } else {
            log.info("Nota de Débito search - período {}: até {}", label, from);

            predicates.add(builder.lessThanOrEqualTo(field, from));
        }
    }

    private void applyEmissionPeriod(NotaDebitoFilter notaDebitoFilter, CriteriaBuilder builder, Root<NotaDebitoEntity> root, List<Predicate> predicates) {
        LocalDate from = notaDebitoFilter.getDhEmiDe();
        LocalDate to = notaDebitoFilter.getDhEmiAte();

        if (shouldApplyDefaultPeriod(notaDebitoFilter)) {
            to = LocalDate.now();
            from = to.minusDays(MAX_DAYS_INTERVAL);
        }

        applyPeriodEmissao(from, to, root.get(NotaDebitoEntity_.DATA_EMISSAO), "emissão", builder, predicates);
    }

    private void applyExpirationPeriod(NotaDebitoFilter notaDebitoFilter, CriteriaBuilder builder, Root<NotaDebitoEntity> root, List<Predicate> predicates) {
        LocalDate from = notaDebitoFilter.getDhVenDe();
        LocalDate to = notaDebitoFilter.getDhVenAte();

        applyPeriodEmissao(from, to, root.get(NotaDebitoEntity_.DATA_VENCIMENTO), "vencimento", builder, predicates);
    }

    private void applyReceptionPeriod(NotaDebitoFilter notaDebitoFilter, CriteriaBuilder builder, Root<NotaDebitoEntity> root, List<Predicate> predicates) {
        applyPeriodUpload(
                notaDebitoFilter.getDhRecDe(),
                notaDebitoFilter.getDhRecAte(),
                root.get(NotaDebitoEntity_.DATA_UPLOAD),
                "upload",
                builder,
                predicates
        );
    }
}
