package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.FaturaEntity;
import br.com.onebyone.auto4doc.db.model.UploadStatus;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.persistence.TypedQuery;
import javax.persistence.criteria.CriteriaBuilder;
import javax.persistence.criteria.CriteriaQuery;
import javax.persistence.criteria.Predicate;
import javax.persistence.criteria.Root;
import java.util.ArrayList;
import java.util.List;

public class FaturaRepositoryQueryImpl implements FaturaRepositoryQuery {
    @PersistenceContext
    private EntityManager manager;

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

    private Predicate[] createConstraints(FaturaFilter faturaFilter, CriteriaBuilder builder, Root<FaturaEntity> root) {
        List<Predicate> predicates = new ArrayList<>();

        if (faturaFilter.getId() != null) {
            predicates.add(builder.equal(root.get("id"), faturaFilter.getId()));
        } else {
            if (faturaFilter.getFornecedor() != null) {
                predicates.add(builder.equal(root.get("fornecedor"), faturaFilter.getFornecedor()));
            }

            if (faturaFilter.getNumeroFatura() != null) {
                if (faturaFilter.isBuscaExata()) {
                    predicates.add(builder.equal(root.get("numeroFatura"), faturaFilter.getNumeroFatura()));
                } else {
                    predicates.add(builder.like(root.get("numeroFatura"), "%" + faturaFilter.getNumeroFatura() + "%"));
                }
            }

            if (faturaFilter.getEstabelecimento() != null) {
                predicates.add(builder.equal(root.get("estabelecimento"), faturaFilter.getEstabelecimento()));
            }

            if (faturaFilter.getSituacao() != null && !faturaFilter.getSituacao().isBlank()) {
                UploadStatus uploadStatus = UploadStatus.valueOf(faturaFilter.getSituacao());
                predicates.add(builder.equal(root.get("status"), uploadStatus));
            }

            if (faturaFilter.getDataEmissaoInicio() != null) {
                predicates.add(builder.greaterThanOrEqualTo(
                        root.get("dataEmissao"),
                        faturaFilter.getDataEmissaoInicio().toLocalDate()
                ));
            }

            if (faturaFilter.getDataEmissaoFim() != null) {
                predicates.add(builder.lessThanOrEqualTo(
                        root.get("dataEmissao"),
                        faturaFilter.getDataEmissaoFim().toLocalDate()
                ));
            }

            if (faturaFilter.getDataEnvioInicio() != null) {
                predicates.add(builder.greaterThanOrEqualTo(
                        root.get("dataUpload"),
                        faturaFilter.getDataEnvioInicio()
                ));
            }

            if (faturaFilter.getDataEnvioFim() != null) {
                predicates.add(builder.lessThanOrEqualTo(
                        root.get("dataUpload"),
                        faturaFilter.getDataEnvioFim()
                ));
            }

            if (faturaFilter.getDhPrevisaoPagamentoInicio() != null) {
                predicates.add(builder.greaterThanOrEqualTo(
                        root.get("dataVencimento"),
                        faturaFilter.getDhPrevisaoPagamentoInicio().toLocalDate()
                ));
            }

            if (faturaFilter.getDhPrevisaoPagamentoFim() != null) {
                predicates.add(builder.lessThanOrEqualTo(
                        root.get("dataVencimento"),
                        faturaFilter.getDhPrevisaoPagamentoFim().toLocalDate()
                ));
            }
        }

        return predicates.toArray(Predicate[]::new);
    }
}
