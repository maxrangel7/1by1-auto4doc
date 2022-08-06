package br.com.onebyone.auto4doc.db.entity;

import lombok.*;
import org.hibernate.Hibernate;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.util.Objects;

@Getter
@Setter
@ToString
@RequiredArgsConstructor
@Entity
@Table(name = "EMPRESA_TAB")
public class EmpresaEntity {
    @Id
    @Column(name = "CPF_CNPJ")
    private String cpf_cnpj;

    @Column(name = "NOME")
    private String nome;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        EmpresaEntity that = (EmpresaEntity) o;
        return cpf_cnpj != null && Objects.equals(cpf_cnpj, that.cpf_cnpj);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
