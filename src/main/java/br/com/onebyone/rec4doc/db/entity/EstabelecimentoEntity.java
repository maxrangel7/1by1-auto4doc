package br.com.onebyone.rec4doc.db.entity;

import br.com.onebyone.rec4doc.util.SheetColumnName;
import br.com.onebyone.rec4doc.util.SheetName;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;
import java.util.Objects;

@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Entity
@SheetName(name = "Estabelecimentos")
@Table(name = "estabelecimento_tab")
public class EstabelecimentoEntity implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    @JsonProperty("id")
    @Column(name = "CPF_CNPJ")
    @SheetColumnName(name = "CPF/CNPJ")
    private String id;

    @SheetColumnName(name = "Nome/Razão Social")
    private String nome;

    @Column(name = "EMP_ID")
    @SheetColumnName(name = "ID da Empresa")
    private String empresaId;

    @Column(name = "uf")
    @SheetColumnName(name = "UF")
    private String uf;

    @Column(name = "dia")
    @SheetColumnName(name = "Dia")
    private String dia;

    @Column(name = "hora")
    @SheetColumnName(name = "Hora")
    private String hora;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        EstabelecimentoEntity that = (EstabelecimentoEntity) o;
        return id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
