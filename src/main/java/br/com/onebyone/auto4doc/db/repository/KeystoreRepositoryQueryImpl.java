package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.KeystoreEntity;
import br.com.onebyone.auto4doc.db.entity.KeystoreEntity;
import br.com.onebyone.auto4doc.db.entity.KeystoreEntity_;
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

public class KeystoreRepositoryQueryImpl implements KeystoreRepositoryQuery {

    @PersistenceContext
    private EntityManager manager;

    @Override
    public Page<KeystoreEntity> search(KeystoreFilter filter, Pageable pageable) {
        List<KeystoreEntity> resultados = filtrar(filter, pageable);
        Long total = total(filter);
        return new PageImpl<>(resultados, pageable, total);
    }

    @Override
    public List<KeystoreEntity> search(KeystoreFilter filter) {
        return filtrar(filter, null);
    }

    // ------------------------------------------------------
    // MÉTODOS PRIVADOS
    // ------------------------------------------------------

    private List<KeystoreEntity> filtrar(KeystoreFilter filter, Pageable pageable) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<KeystoreEntity> criteria = builder.createQuery(KeystoreEntity.class);
        Root<KeystoreEntity> root = criteria.from(KeystoreEntity.class);

        List<Predicate> predicates = criarRestricoes(filter, builder, root);
        criteria.where(predicates.toArray(new Predicate[0]));

        TypedQuery<KeystoreEntity> typedQuery = manager.createQuery(criteria);

        if (pageable != null) {
            typedQuery.setFirstResult((int) pageable.getOffset());
            typedQuery.setMaxResults(pageable.getPageSize());
        }

        return typedQuery.getResultList();
    }

    private Long total(KeystoreFilter filter) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<Long> criteria = builder.createQuery(Long.class);
        Root<KeystoreEntity> root = criteria.from(KeystoreEntity.class);

        List<Predicate> predicates = criarRestricoes(filter, builder, root);
        criteria.where(predicates.toArray(new Predicate[0]));
        criteria.select(builder.count(root));

        return manager.createQuery(criteria).getSingleResult();
    }

    private List<Predicate> criarRestricoes(
            KeystoreFilter filter,
            CriteriaBuilder builder,
            Root<KeystoreEntity> root
    ) {
        List<Predicate> predicates = new ArrayList<>();

        if (filter.getEmpresaId() != null) {
            predicates.add(
                    builder.equal(root.get("empresaId"), filter.getEmpresaId())
            );
        }

        return predicates;
    }
}
