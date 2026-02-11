package br.com.onebyone.auto4doc.db.entity;

import br.com.onebyone.auto4doc.db.model.MunicipioServicoId;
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
@Table(name = "municipio_servico_lc116_tab")
@IdClass(MunicipioServicoId.class)
public class MunicipioServicoLC116Entity {
    @Id
    @Column(name = "municipio_codigo")
    private String municipioCodigo;
    @Id
    @Column(name = "servico_codigo")
    private String servicoCodigo;
    @Column(name = "servico_lc116_codigo")
    private String servicoLC116Codigo;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        MunicipioServicoLC116Entity that = (MunicipioServicoLC116Entity) o;
        return Objects.equals(municipioCodigo, that.municipioCodigo) && Objects.equals(servicoCodigo, that.servicoCodigo) && Objects.equals(servicoLC116Codigo, that.servicoLC116Codigo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(municipioCodigo, servicoCodigo, servicoLC116Codigo);
    }
}
