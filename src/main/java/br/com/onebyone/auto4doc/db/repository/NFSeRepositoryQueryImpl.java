package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity_;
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
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Slf4j
public class NFSeRepositoryQueryImpl implements NFSeRepositoryQuery {

    private static final int MAX_NFSES_LIMIT = 500;
    private static final int MAX_DAYS_INTERVAL = 30;

    @PersistenceContext
    private EntityManager manager;

    @Override
    public Page<NFSeEntity> search(NFSeFilter nfseFilter, Pageable pageable) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<NFSeEntity> criteria = builder.createQuery(NFSeEntity.class);
        Root<NFSeEntity> root = criteria.from(NFSeEntity.class);

        Predicate[] predicates = createConstraints(nfseFilter, builder, root);
        criteria.where(predicates);
        Sort sort = pageable.getSort();
        if (sort.isSorted()) {
            criteria.orderBy(QueryUtils.toOrders(pageable.getSort(), root, builder));
        }

        TypedQuery<NFSeEntity> query = manager.createQuery(criteria);
        addPageableConstraints(query, pageable);

        List<NFSeEntity> result = query.getResultList();
        Long total = totalRecords(nfseFilter);

        log.info(
                "NFSe search (paged) - page={}, size={}, pageCount={}, total={}",
                pageable.getPageNumber(),
                pageable.getPageSize(),
                result.size(),
                total
        );

        return new PageImpl<>(result, pageable, total);
    }

    @Override
    public List<NFSeEntity> search(NFSeFilter nfSeFilter) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<NFSeEntity> criteria = builder.createQuery(NFSeEntity.class);
        Root<NFSeEntity> root = criteria.from(NFSeEntity.class);

        Predicate[] predicates = createConstraints(nfSeFilter, builder, root);
        criteria.where(predicates);

        TypedQuery<NFSeEntity> query = manager.createQuery(criteria);
        query.setMaxResults(MAX_NFSES_LIMIT);

        List<NFSeEntity> result = query.getResultList();

        log.info(
                "NFSe search (list) - emissãoDe={}, emissãoAté={}, recepçãoDe={}, recepçãoAté={}, returned={}",
                nfSeFilter.getDhEmiDe(),
                nfSeFilter.getDhEmiAte(),
                nfSeFilter.getDhRecDe(),
                nfSeFilter.getDhRecAte(),
                result.size()
        );

        return result;
    }

    private void addPageableConstraints(TypedQuery<NFSeEntity> query, Pageable pageable) {
        int currentPage = pageable.getPageNumber();
        int recordsPerPage = pageable.getPageSize();
        int firstRecordPage = currentPage * recordsPerPage;

        query.setFirstResult(firstRecordPage);
        query.setMaxResults(recordsPerPage);
    }

    private Long totalRecords(NFSeFilter nfSeFilter) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<Long> criteria = builder.createQuery(Long.class);
        Root<NFSeEntity> root = criteria.from(NFSeEntity.class);

        Predicate[] predicates = createConstraints(nfSeFilter, builder, root);
        criteria.where(predicates);

        criteria.select(builder.count(root));
        return manager.createQuery(criteria).getSingleResult();
    }

    private Predicate[] createConstraints(NFSeFilter nfSeFilter, CriteriaBuilder builder, Root<NFSeEntity> root) {
        List<Predicate> predicates = new ArrayList<>();

        if (nfSeFilter.getId() != null) {
            predicates.add(builder.equal(root.get(NFSeEntity_.ID), nfSeFilter.getId()));
        } else {
//            applyEmissionPeriod(nfSeFilter, builder, root, predicates);
//            applyReceptionPeriod(nfSeFilter, builder, root, predicates);

            if (nfSeFilter.getNumeroNota() != null && nfSeFilter.getEstabelecimento() != null) {
                //predicates.add(builder.equal(root.get(NFSeEntity_.NUMERO_NOTA), nfSeFilter.getNumeroNota()));
                if (nfSeFilter.isBuscaExata()) {
                    predicates.add(builder.equal(
                            root.get(NFSeEntity_.NUMERO_NOTA),
                            nfSeFilter.getNumeroNota()
                    ));
                } else {
                    predicates.add(builder.like(
                            root.get(NFSeEntity_.NUMERO_NOTA),
                            "%" + nfSeFilter.getNumeroNota()
                    ));
                }
            }

            if (nfSeFilter.getEstabelecimento() != null) {
                predicates.add(builder.equal(root.get(NFSeEntity_.ESTABELECIMENTO), nfSeFilter.getEstabelecimento()));
            } else if (nfSeFilter.getEstabelecimentos() != null && !nfSeFilter.getEstabelecimentos().isEmpty()) {
                Expression<String> exp = root.get(NFSeEntity_.ESTABELECIMENTO);
                predicates.add(exp.in(nfSeFilter.getEstabelecimentos()));
            }

            if (nfSeFilter.getPrestador() != null) {
                predicates.add(builder.equal(root.get(NFSeEntity_.PRESTADOR), nfSeFilter.getPrestador()));
            }

            if (nfSeFilter.getStatus() != null) {
                UploadStatus uploadStatus = UploadStatus.valueOf(nfSeFilter.getStatus());
                predicates.add(builder.equal(root.get(NFSeEntity_.STATUS), uploadStatus));
            }

            if (nfSeFilter.getDhUltimaAlteracaoPrestador() != null) {
                predicates.add(builder.greaterThanOrEqualTo(root.get(NFSeEntity_.DH_ULTIMA_ALTERACAO_PRESTADOR), nfSeFilter.getDhUltimaAlteracaoPrestador()));
            }

            if (nfSeFilter.getIndBaixado() != null) {
                predicates.add(builder.equal(root.get(NFSeEntity_.IND_BAIXADO), nfSeFilter.getIndBaixado().toUpperCase()));
            }

            if (nfSeFilter.getIndIntegrado() != null) {
                predicates.add(builder.equal(root.get(NFSeEntity_.IND_INTEGRADO), nfSeFilter.getIndIntegrado().toUpperCase()));
            }

            if (nfSeFilter.getCancelada() != null) {
                if (nfSeFilter.getCancelada().equalsIgnoreCase("N")) {
                    predicates.add(builder.or((builder.equal(root.get(NFSeEntity_.CANCELADA), "N")), (builder.isNull(root.get(NFSeEntity_.CANCELADA)))));
                } else {
                    predicates.add(builder.equal(root.get(NFSeEntity_.CANCELADA), "S"));
                }
            }

            if (nfSeFilter.getIndPossuiCce() != null) {
                predicates.add(builder.equal(root.get(NFSeEntity_.IND_POSSUI_CCE), nfSeFilter.getIndPossuiCce().toUpperCase()));
            }
        }

        return predicates.toArray(Predicate[]::new);
    }

    private LocalDateTime normalizePeriod(LocalDateTime from, LocalDateTime to, boolean returnMoreRecent) {
        LocalDateTime oldest = from.isAfter(to) ? to : from;
        LocalDateTime latest = from.isAfter(to) ? from : to;

        LocalDateTime maxLatest = oldest.plusDays(MAX_DAYS_INTERVAL);
        if (latest.isAfter(maxLatest)) {
            throw new IllegalArgumentException("Período máximo permitido é de " + MAX_DAYS_INTERVAL + " dias.");
        }

        return returnMoreRecent ? latest : oldest;
    }

    private void applyPeriod(LocalDateTime from,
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
            start = normalizePeriod(from, to, false);
            end = normalizePeriod(from, to, true);
        } else if (from != null) {
            start = from;
            end = from.plusDays(MAX_DAYS_INTERVAL);
        } else {
            start = to.minusDays(MAX_DAYS_INTERVAL);
            end = to;
        }

        log.info("NFSe search - período {}: de {} até {}", label, start, end);

        predicates.add(builder.greaterThanOrEqualTo(field, start));
        predicates.add(builder.lessThanOrEqualTo(field, end));
    }

    private void applyEmissionPeriod(NFSeFilter nfSeFilter, CriteriaBuilder builder, Root<NFSeEntity> root, List<Predicate> predicates) {
        LocalDateTime from = nfSeFilter.getDhEmiDe();
        LocalDateTime to = nfSeFilter.getDhEmiAte();

        if (from == null && to == null && nfSeFilter.getDhRecDe() == null && nfSeFilter.getDhRecAte() == null) {
            to = LocalDateTime.now();
            from = to.minusDays(MAX_DAYS_INTERVAL);
        }

        applyPeriod(from, to, root.get(NFSeEntity_.DH_EMISSAO), "emissão", builder, predicates);
    }

    private void applyReceptionPeriod(NFSeFilter nfSeFilter, CriteriaBuilder builder, Root<NFSeEntity> root, List<Predicate> predicates) {
        applyPeriod(
                nfSeFilter.getDhRecDe(),
                nfSeFilter.getDhRecAte(),
                root.get(NFSeEntity_.DH_RECEPCAO),
                "recepção",
                builder,
                predicates
        );
    }
}
