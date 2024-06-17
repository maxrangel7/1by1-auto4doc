package br.com.onebyone.auto4doc.db.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import javax.persistence.*;
import java.util.Objects;

@Getter
@Setter
@ToString
@RequiredArgsConstructor
@Entity
@Table(name = "usu_emp_est_tab")
public class UsuarioEmpresaEstabelecimentoEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "usu_id")
    private Integer usuarioId;

    @Column(name = "emp_id")
    private String empresaId;

    @Column(name = "est_id")
    private String estabelecimentoId;

    public UsuarioEmpresaEstabelecimentoEntity(Integer usuarioId, String empresaId, String estabelecimentoId) {
        this.usuarioId = usuarioId;
        this.empresaId = empresaId;
        this.estabelecimentoId = estabelecimentoId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        UsuarioEmpresaEstabelecimentoEntity that = (UsuarioEmpresaEstabelecimentoEntity) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
