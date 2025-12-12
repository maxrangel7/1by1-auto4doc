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
    private EntityManager entityManager;

    @Override
    public Page<KeystoreEntity> search(KeystoreFilter filter, Pageable pageable) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<KeystoreEntity> cq = cb.createQuery(KeystoreEntity.class);
        Root<KeystoreEntity> root = cq.from(KeystoreEntity.class);

        List<Predicate> predicates = createPredicates(filter, cb, root);

        cq.where(predicates.toArray(new Predicate[0]));
        cq.orderBy(cb.asc(root.get("alias"))); // ajuste se quiser outro sort padrão

        TypedQuery<KeystoreEntity> query = entityManager.createQuery(cq);

        // Paginação
        query.setFirstResult((int) pageable.getOffset());
        query.setMaxResults(pageable.getPageSize());

        List<KeystoreEntity> results = query.getResultList();
        long total = count(filter);

        return new PageImpl<>(results, pageable, total);
    }

    @Override
    public List<KeystoreEntity> search(KeystoreFilter filter) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<KeystoreEntity> cq = cb.createQuery(KeystoreEntity.class);
        Root<KeystoreEntity> root = cq.from(KeystoreEntity.class);

        List<Predicate> predicates = createPredicates(filter, cb, root);

        cq.where(predicates.toArray(new Predicate[0]));
        cq.orderBy(cb.asc(root.get("alias")));

        return entityManager.createQuery(cq).getResultList();
    }

    private long count(KeystoreFilter filter) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Long> cq = cb.createQuery(Long.class);
        Root<KeystoreEntity> root = cq.from(KeystoreEntity.class);

        List<Predicate> predicates = createPredicates(filter, cb, root);

        cq.where(predicates.toArray(new Predicate[0]));
        cq.select(cb.count(root));

        return entityManager.createQuery(cq).getSingleResult();
    }

    private List<Predicate> createPredicates(KeystoreFilter filter, CriteriaBuilder cb, Root<KeystoreEntity> root) {
        List<Predicate> predicates = new ArrayList<>();

        // empresaId (obrigatório)
        if (filter.getEmpresaId() != null) {
            predicates.add(cb.equal(root.get("empresaId"), filter.getEmpresaId()));
        }

        // alias (opcional)
        if (filter.getAlias() != null && !filter.getAlias().isBlank()) {
            predicates.add(cb.like(cb.lower(root.get("alias")),
                    "%" + filter.getAlias().toLowerCase() + "%"));
        }

        // expired (opcional) — se for booleano na tabela, ajuste
        if (filter.getExpired() != null && !filter.getExpired().isBlank()) {
            predicates.add(cb.equal(root.get("expired"), filter.getExpired()));
        }

        return predicates;
    }
}
