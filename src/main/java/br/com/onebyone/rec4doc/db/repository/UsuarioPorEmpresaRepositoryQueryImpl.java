package br.com.onebyone.rec4doc.db.repository;

import br.com.onebyone.rec4doc.db.entity.UsuarioPorEmpresaEntity;
import br.com.onebyone.rec4doc.db.entity.UsuarioPorEmpresaEntity_;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.query.QueryUtils;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.persistence.TypedQuery;
import javax.persistence.criteria.CriteriaBuilder;
import javax.persistence.criteria.CriteriaQuery;
import javax.persistence.criteria.Predicate;
import javax.persistence.criteria.Root;
import java.util.ArrayList;
import java.util.List;

public class UsuarioPorEmpresaRepositoryQueryImpl implements UsuarioPorEmpresaRepositoryQuery {
    @PersistenceContext
    private EntityManager manager;

    @Override
    public Page<UsuarioPorEmpresaEntity> search(UsuarioPorEmpresaFilter usuarioPorEmpresaFilter, Pageable pageable) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<UsuarioPorEmpresaEntity> criteria = builder.createQuery(UsuarioPorEmpresaEntity.class);

        Root<UsuarioPorEmpresaEntity> root = criteria.from(UsuarioPorEmpresaEntity.class);

        Predicate[] predicates = createConstraints(usuarioPorEmpresaFilter, builder, root);

        criteria.where(predicates);
        Sort sort = pageable.getSort();
        if (sort.isSorted()) {
            criteria.orderBy(QueryUtils.toOrders(pageable.getSort(), root, builder));
        }

        TypedQuery<UsuarioPorEmpresaEntity> query = manager.createQuery(criteria);

        addPageableConstraints(query, pageable);

        return new PageImpl<>(query.getResultList(), pageable, totalRecords(usuarioPorEmpresaFilter));
    }

    private void addPageableConstraints(TypedQuery<UsuarioPorEmpresaEntity> query, Pageable pageable) {
        int currentPage = pageable.getPageNumber();
        int recordsPerPage = pageable.getPageSize();
        int firstRecordPage = currentPage * recordsPerPage;

        query.setFirstResult(firstRecordPage);
        query.setMaxResults(recordsPerPage);
    }

    private Long totalRecords(UsuarioPorEmpresaFilter usuarioPorEmpresaFilter) {
        CriteriaBuilder builder = manager.getCriteriaBuilder();
        CriteriaQuery<Long> criteria = builder.createQuery(Long.class);
        Root<UsuarioPorEmpresaEntity> root = criteria.from(UsuarioPorEmpresaEntity.class);

        Predicate[] predicates = createConstraints(usuarioPorEmpresaFilter, builder, root);
        criteria.where(predicates);

        criteria.select(builder.count(root));
        return manager.createQuery(criteria).getSingleResult();
    }
    
    private Predicate[] createConstraints(
            UsuarioPorEmpresaFilter usuarioPorEmpresaFilter,
            CriteriaBuilder builder,
            Root<UsuarioPorEmpresaEntity> root
    ) {
        List<Predicate> predicates = new ArrayList<>();

        // Exclui usuários com perfil ADMIN (100)
        predicates.add(
                builder.notEqual(
                        root.get(UsuarioPorEmpresaEntity_.PERFIL),
                        "100"
                )
        );

        if (usuarioPorEmpresaFilter.getId() != null) {
            predicates.add(
                    builder.equal(
                            root.get(UsuarioPorEmpresaEntity_.ID_USUARIO),
                            usuarioPorEmpresaFilter.getId()
                    )
            );
        } else {
            if (usuarioPorEmpresaFilter.getEmail() != null) {
                predicates.add(
                        builder.like(
                                root.get(UsuarioPorEmpresaEntity_.EMAIL),
                                "%" + usuarioPorEmpresaFilter.getEmail() + "%"
                        )
                );
            }

            if (usuarioPorEmpresaFilter.getNome() != null) {
                predicates.add(
                        builder.like(
                                root.get(UsuarioPorEmpresaEntity_.NOME),
                                "%" + usuarioPorEmpresaFilter.getNome() + "%"
                        )
                );
            }

            if (usuarioPorEmpresaFilter.getEmpresa() != null) {
                predicates.add(
                        builder.equal(
                                root.get(UsuarioPorEmpresaEntity_.EMPRESA),
                                usuarioPorEmpresaFilter.getEmpresa()
                        )
                );
            }

            if (usuarioPorEmpresaFilter.getPerfil() != null) {
                predicates.add(
                        builder.equal(
                                root.get(UsuarioPorEmpresaEntity_.PERFIL),
                                usuarioPorEmpresaFilter.getPerfil()
                        )
                );
            }
        }

        return predicates.toArray(Predicate[]::new);
    }

}