package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.PrestadorPorEmpresaEstabelecimentoEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PrestadorPorEmpresaEstabelecimentoRepository extends JpaRepository<PrestadorPorEmpresaEstabelecimentoEntity, String> {
    Page<PrestadorPorEmpresaEstabelecimentoEntity> findByEmpresa(String empresa, Pageable pageable);
    List<PrestadorPorEmpresaEstabelecimentoEntity> findByEmpresa(String empresa);

    Page<PrestadorPorEmpresaEstabelecimentoEntity> findByEmpresaAndEstabelecimento(String empresa, String estabelecimento, Pageable pageable);
    List<PrestadorPorEmpresaEstabelecimentoEntity> findByEmpresaAndEstabelecimento(String empresa, String estabelecimento);

    PrestadorPorEmpresaEstabelecimentoEntity findByEmpresaAndEstabelecimentoAndPrestador(String empresa, String estabelecimento, String prestador);

    Page<PrestadorPorEmpresaEstabelecimentoEntity> findByEmpresaAndEstabelecimentoAndNomeContaining(String empresa, String estabelecimento, String prestador, Pageable pageable);
}
