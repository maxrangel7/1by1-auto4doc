package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.UsuarioEmpresaEstabelecimentoEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UsuarioEmpresaEstabelecimentoRepository extends JpaRepository<UsuarioEmpresaEstabelecimentoEntity, Integer> {
    List<UsuarioEmpresaEstabelecimentoEntity> findByUsuarioId(Integer id);
}
