package br.com.onebyone.rec4doc.db.repository;

import br.com.onebyone.rec4doc.db.entity.UsuarioEmpresaEstabelecimentoEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioEmpresaEstabelecimentoRepository extends JpaRepository<UsuarioEmpresaEstabelecimentoEntity, Integer> {
    Optional<UsuarioEmpresaEstabelecimentoEntity> findByEmpresaId(String empresaId);
    List<UsuarioEmpresaEstabelecimentoEntity> findByUsuarioId(Integer usuarioId);
    boolean existsByUsuarioIdAndEmpresaId(Integer usuarioId, String empresaId);
}
