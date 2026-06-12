package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.NotaCobrancaEntity;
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

public class NotaCobrancaRepositoryQueryImpl implements NotaCobrancaRepositoryQuery {
    @PersistenceContext
    private EntityManager manager;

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

    private Predicate[] createConstraints(NotaCobrancaFilter filter, CriteriaBuilder builder, Root<NotaCobrancaEntity> root) {
        List<Predicate> predicates = new ArrayList<>();

        if (filter.getId() != null) {
            predicates.add(builder.equal(root.get("id"), filter.getId()));
        } else {
            if (filter.getFornecedor() != null) {
                predicates.add(builder.equal(root.get("fornecedor"), filter.getFornecedor()));
            }

            if (filter.getNumeroNota() != null) {
                if (filter.isBuscaExata()) {
                    predicates.add(builder.equal(root.get("numeroNota"), filter.getNumeroNota()));
                } else {
                    predicates.add(builder.like(root.get("numeroNota"), "%" + filter.getNumeroNota() + "%"));
                }
            }

            if (filter.getEstabelecimento() != null) {
                predicates.add(builder.equal(root.get("estabelecimento"), filter.getEstabelecimento()));
            }

            if (filter.getSituacao() != null && !filter.getSituacao().isBlank()) {
                UploadStatus uploadStatus = UploadStatus.valueOf(filter.getSituacao());
                predicates.add(builder.equal(root.get("status"), uploadStatus));
            }

            if (filter.getDataEmissaoInicio() != null) {
                predicates.add(builder.greaterThanOrEqualTo(
                        root.get("dataEmissao"),
                        filter.getDataEmissaoInicio().toLocalDate()
                ));
            }

            if (filter.getDataEmissaoFim() != null) {
                predicates.add(builder.lessThanOrEqualTo(
                        root.get("dataEmissao"),
                        filter.getDataEmissaoFim().toLocalDate()
                ));
            }

            if (filter.getDataEnvioInicio() != null) {
                predicates.add(builder.greaterThanOrEqualTo(
                        root.get("dataUpload"),
                        filter.getDataEnvioInicio()
                ));
            }

            if (filter.getDataEnvioFim() != null) {
                predicates.add(builder.lessThanOrEqualTo(
                        root.get("dataUpload"),
                        filter.getDataEnvioFim()
                ));
            }

            if (filter.getDhPrevisaoPagamentoInicio() != null) {
                predicates.add(builder.greaterThanOrEqualTo(
                        root.get("dataVencimento"),
                        filter.getDhPrevisaoPagamentoInicio().toLocalDate()
                ));
            }

            if (filter.getDhPrevisaoPagamentoFim() != null) {
                predicates.add(builder.lessThanOrEqualTo(
                        root.get("dataVencimento"),
                        filter.getDhPrevisaoPagamentoFim().toLocalDate()
                ));
            }
        }

        return predicates.toArray(Predicate[]::new);
    }
}
