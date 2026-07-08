package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.NotaCobrancaEntity;
import br.com.onebyone.auto4doc.db.entity.NotaCobrancaEntity_;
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
public class NotaCobrancaRepositoryQueryImpl implements NotaCobrancaRepositoryQuery {
    @PersistenceContext
    private EntityManager manager;

    private static final int MAX_DAYS_INTERVAL = 30;

    @Override
    public Page<NotaCobrancaEntity> search(NotaCobrancaFilter notaCobrancaFilter, Pageable pageable) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<NotaCobrancaEntity> criteria = builder.createQuery(NotaCobrancaEntity.class);
        Root<NotaCobrancaEntity> root = criteria.from(NotaCobrancaEntity.class);

        Predicate[] predicates = createConstraints(notaCobrancaFilter, builder, root);
        criteria.where(predicates);
        Sort sort = pageable.getSort();
        if (sort.isSorted()) {
            criteria.orderBy(QueryUtils.toOrders(pageable.getSort(), root, builder));
        }

        TypedQuery<NotaCobrancaEntity> query = manager.createQuery(criteria);

        addPageableConstraints(query, pageable);

        return new PageImpl<>(query.getResultList(), pageable, totalRecords(notaCobrancaFilter));
    }

    @Override
    public List<NotaCobrancaEntity> search(NotaCobrancaFilter notaCobrancaFilter) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<NotaCobrancaEntity> criteria = builder.createQuery(NotaCobrancaEntity.class);
        Root<NotaCobrancaEntity> root = criteria.from(NotaCobrancaEntity.class);

        Predicate[] predicates = createConstraints(notaCobrancaFilter, builder, root);
        criteria.where(predicates);

        TypedQuery<NotaCobrancaEntity> query = manager.createQuery(criteria);

        return query.getResultList();
    }

    private void addPageableConstraints(TypedQuery<NotaCobrancaEntity> query, Pageable pageable) {
        int currentPage = pageable.getPageNumber();
        int recordsPerPage = pageable.getPageSize();
        int firstRecordPage = currentPage * recordsPerPage;

        query.setFirstResult(firstRecordPage);
        query.setMaxResults(recordsPerPage);
    }

    private Long totalRecords(NotaCobrancaFilter notaCobrancaFilter) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<Long> criteria = builder.createQuery(Long.class);
        Root<NotaCobrancaEntity> root = criteria.from(NotaCobrancaEntity.class);

        Predicate[] predicates = createConstraints(notaCobrancaFilter, builder, root);
        criteria.where(predicates);

        criteria.select(builder.count(root));
        return manager.createQuery(criteria).getSingleResult();
    }

    private Predicate[] createConstraints(NotaCobrancaFilter notaCobrancaFilter, CriteriaBuilder builder, Root<NotaCobrancaEntity> root) {
        List<Predicate> predicates = new ArrayList<>();

        if (notaCobrancaFilter.getId() != null) {
            predicates.add(builder.equal(root.get(NotaCobrancaEntity_.ID), notaCobrancaFilter.getId()));
        } else {
            applyEmissionPeriod(notaCobrancaFilter, builder, root, predicates);
            applyReceptionPeriod(notaCobrancaFilter, builder, root, predicates);
            applyExpirationPeriod(notaCobrancaFilter, builder, root, predicates);

            if (notaCobrancaFilter.getNumeroNota() != null) {
                if (notaCobrancaFilter.isBuscaExata()) {
                    predicates.add(builder.equal(
                            root.get(NotaCobrancaEntity_.NUMERO_NOTA),
                            notaCobrancaFilter.getNumeroNota()
                    ));
                } else {
                    predicates.add(builder.like(
                            root.get(NotaCobrancaEntity_.NUMERO_NOTA),
                            "%" + notaCobrancaFilter.getNumeroNota()
                    ));
                }
            }

            if (notaCobrancaFilter.getEstabelecimento() != null) {
                predicates.add(builder.equal(root.get(NotaCobrancaEntity_.ESTABELECIMENTO), notaCobrancaFilter.getEstabelecimento()));
            }  else if (notaCobrancaFilter.getEstabelecimentos() != null && !notaCobrancaFilter.getEstabelecimentos().isEmpty()) {
                Expression<String> exp = root.get(NotaCobrancaEntity_.ESTABELECIMENTO);
                predicates.add(exp.in(notaCobrancaFilter.getEstabelecimentos()));
            }

            if (notaCobrancaFilter.getFornecedor() != null) {
                predicates.add(builder.equal(root.get(NotaCobrancaEntity_.FORNECEDOR), notaCobrancaFilter.getFornecedor()));
            }

            if (notaCobrancaFilter.getStatus() != null) {
                UploadStatus uploadStatus = UploadStatus.valueOf(notaCobrancaFilter.getStatus());
                predicates.add(builder.equal(root.get(NotaCobrancaEntity_.STATUS), uploadStatus));
            }
        }

        return predicates.toArray(Predicate[]::new);
    }

    private boolean hasAnyFilter(NotaCobrancaFilter filter) {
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

    private boolean shouldApplyDefaultPeriod(NotaCobrancaFilter filter) {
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

            log.info("Nota de Cobrança search - período {}: de {} até {}", label, start, end);

            predicates.add(builder.greaterThanOrEqualTo(field, start));
            predicates.add(builder.lessThanOrEqualTo(field, end));
        } else if (from != null) {
            log.info("Nota de Cobrança search - período {}: a partir de {}", label, from);

            predicates.add(builder.greaterThanOrEqualTo(field, from));
        } else {
            log.info("Nota de Cobrança search - período {}: até {}", label, to);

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

            log.info("Nota de Cobrança search - período {}: de {} até {}", label, start, end);

            predicates.add(builder.greaterThanOrEqualTo(field, start));
            predicates.add(builder.lessThanOrEqualTo(field, end));
        } else if (from != null) {
            log.info("Nota de Cobrança search - período {}: a partir de {}", label, from);

            predicates.add(builder.greaterThanOrEqualTo(field, from));
        } else {
            log.info("Nota de Cobrança search - período {}: até {}", label, from);

            predicates.add(builder.lessThanOrEqualTo(field, from));
        }
    }

    private void applyEmissionPeriod(NotaCobrancaFilter notaCobrancaFilter, CriteriaBuilder builder, Root<NotaCobrancaEntity> root, List<Predicate> predicates) {
        LocalDate from = notaCobrancaFilter.getDhEmiDe();
        LocalDate to = notaCobrancaFilter.getDhEmiAte();

        if (shouldApplyDefaultPeriod(notaCobrancaFilter)) {
            to = LocalDate.now();
            from = to.minusDays(MAX_DAYS_INTERVAL);
        }

        applyPeriodEmissao(from, to, root.get(NotaCobrancaEntity_.DATA_EMISSAO), "emissão", builder, predicates);
    }

    private void applyExpirationPeriod(NotaCobrancaFilter notaCobrancaFilter, CriteriaBuilder builder, Root<NotaCobrancaEntity> root, List<Predicate> predicates) {
        LocalDate from = notaCobrancaFilter.getDhVenDe();
        LocalDate to = notaCobrancaFilter.getDhVenAte();

        applyPeriodEmissao(from, to, root.get(NotaCobrancaEntity_.DATA_VENCIMENTO), "vencimento", builder, predicates);
    }

    private void applyReceptionPeriod(NotaCobrancaFilter notaCobrancaFilter, CriteriaBuilder builder, Root<NotaCobrancaEntity> root, List<Predicate> predicates) {
        applyPeriodUpload(
                notaCobrancaFilter.getDhRecDe(),
                notaCobrancaFilter.getDhRecAte(),
                root.get(NotaCobrancaEntity_.DATA_UPLOAD),
                "upload",
                builder,
                predicates
        );
    }
}
