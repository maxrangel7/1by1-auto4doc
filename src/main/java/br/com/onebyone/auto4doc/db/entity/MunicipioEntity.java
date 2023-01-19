package br.com.onebyone.auto4doc.db.entity;

import lombok.*;
import org.hibernate.Hibernate;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;
import java.util.Objects;

@Getter
@Setter
@ToString
@RequiredArgsConstructor
@Entity
@Table(name = "municipio_tab")
public class MunicipioEntity implements Serializable {
    private static final long serialVersionUID = 1905122041950251207L;
    @Id
    @Column(name = "codigo")
    private String codigo;

    @Column(name = "nome")
    private String nome;

    public MunicipioEntity(String codigo, String nome) {
        this.codigo = codigo;
        this.nome = nome;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        MunicipioEntity that = (MunicipioEntity) o;
        return codigo != null && Objects.equals(codigo, that.codigo);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
