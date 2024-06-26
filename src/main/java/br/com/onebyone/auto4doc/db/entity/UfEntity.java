package br.com.onebyone.auto4doc.db.entity;

import br.com.onebyone.auto4doc.util.SheetColumnName;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.ToString;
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
@Table(name = "uf_tab")
public class UfEntity {
    @Id
    @Column(name = "codigo_ibge")
    private String codigoIbge;
    private String nome;
    private String sigla;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        UfEntity ufEntity = (UfEntity) o;
        return Objects.equals(codigoIbge, ufEntity.codigoIbge) && Objects.equals(nome, ufEntity.nome) && Objects.equals(sigla, ufEntity.sigla);
    }

    @Override
    public int hashCode() {
        return Objects.hash(codigoIbge, nome, sigla);
    }
}
