package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.UsuarioEmpresaEstabelecimentoEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioEmpresaEstabelecimentoRepository extends JpaRepository<UsuarioEmpresaEstabelecimentoEntity, Integer> {
    Optional<UsuarioEmpresaEstabelecimentoEntity> findByEmpresaId(String empresaId);
    List<UsuarioEmpresaEstabelecimentoEntity> findByUsuarioId(Integer usuarioId);
}
