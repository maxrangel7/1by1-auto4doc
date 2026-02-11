package br.com.onebyone.auto4doc.db.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Transient;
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

    @Transient
    private String uf;

    @Transient
    @JsonIgnore
    private String textractQuery;

    public MunicipioEntity(String codigo, String nome, String uf, String textractQuery) {
        this.codigo = codigo;
        this.nome = nome;
        this.uf = uf;
        this.textractQuery = textractQuery;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        MunicipioEntity that = (MunicipioEntity) o;
        return Objects.equals(codigo, that.codigo) && Objects.equals(nome, that.nome) && Objects.equals(uf, that.uf) && Objects.equals(textractQuery, that.textractQuery);
    }

    @Override
    public int hashCode() {
        return Objects.hash(codigo, nome, uf, textractQuery);
    }
}
