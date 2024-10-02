package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.UsuarioPorEmpresaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UsuarioPorEmpresaRepository extends JpaRepository<UsuarioPorEmpresaEntity, Long>, UsuarioPorEmpresaRepositoryQuery {
}
