package br.com.onebyone.auto4doc.db.entity;

import br.com.onebyone.auto4doc.util.SheetColumnName;
import com.fasterxml.jackson.annotation.JsonIgnore;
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
@Table(name = "ESTABELECIMENTO_TAB")
public class EstabelecimentoEntity implements Serializable {
    @Id
    @Column(name = "CPF_CNPJ")
    @SheetColumnName(name = "Tomador")
    private String cpf_cnpj;

    private String nome;

    @Column(name = "EMP_ID")
    private String empresa;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        EstabelecimentoEntity that = (EstabelecimentoEntity) o;
        return cpf_cnpj != null && Objects.equals(cpf_cnpj, that.cpf_cnpj);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
