package br.com.onebyone.auto4doc.db.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.ToString;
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
@Table(name = "PRESTADOR_TAB")
public class PrestadorEntity implements Serializable {
    @Id
    @Column(name = "CPF_CNPJ")
    private String cpf_cnpj;

    @Column(name = "NOME")
    private String nome;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        PrestadorEntity that = (PrestadorEntity) o;
        return cpf_cnpj != null && Objects.equals(cpf_cnpj, that.cpf_cnpj);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
