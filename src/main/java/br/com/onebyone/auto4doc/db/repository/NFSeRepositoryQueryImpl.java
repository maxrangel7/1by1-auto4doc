package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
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

public class NFSeRepositoryQueryImpl implements NFSeRepositoryQuery {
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

        return new PageImpl<>(query.getResultList(), pageable, totalRecords(nfseFilter));
    }

    @Override
    public List<NFSeEntity> search(NFSeFilter nfSeFilter) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<NFSeEntity> criteria = builder.createQuery(NFSeEntity.class);
        Root<NFSeEntity> root = criteria.from(NFSeEntity.class);

        Predicate[] predicates = createConstraints(nfSeFilter, builder, root);
        criteria.where(predicates);

        TypedQuery<NFSeEntity> query = manager.createQuery(criteria);

        return query.getResultList();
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

            } else {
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

            if (nfSeFilter.getDhEmiDe() != null) {
                predicates.add(builder.greaterThanOrEqualTo(root.get(NFSeEntity_.DH_EMISSAO), nfSeFilter.getDhEmiDe()));
            }

            if (nfSeFilter.getDhEmiAte() != null) {
                predicates.add(builder.lessThanOrEqualTo(root.get(NFSeEntity_.DH_EMISSAO), nfSeFilter.getDhEmiAte()));
            }

            if (nfSeFilter.getDhRecDe() != null) {
                predicates.add(builder.greaterThanOrEqualTo(root.get(NFSeEntity_.DH_RECEPCAO), nfSeFilter.getDhRecDe()));
            }

            if (nfSeFilter.getDhRecAte() != null) {
                predicates.add(builder.lessThanOrEqualTo(root.get(NFSeEntity_.DH_RECEPCAO), nfSeFilter.getDhRecAte()));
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
}
